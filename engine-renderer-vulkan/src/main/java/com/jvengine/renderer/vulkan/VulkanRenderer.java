package com.jvengine.renderer.vulkan;

import com.jvengine.core.Camera;
import com.jvengine.core.Disposable;
import com.jvengine.core.EngineConfig;
import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.profiler.Profiler;
import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SpriteAnimationComponent;
import com.jvengine.core.ecs.TransformComponent;
import com.jvengine.core.particles.ParticleSystem;
import com.jvengine.core.ui.UIButtonComponent;
import com.jvengine.core.ui.UIImageComponent;
import com.jvengine.core.ui.UITextComponent;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.*;

import static org.lwjgl.glfw.GLFWVulkan.glfwCreateWindowSurface;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.util.shaderc.Shaderc.*;
import static org.lwjgl.vulkan.KHRSurface.vkDestroySurfaceKHR;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;

public final class VulkanRenderer implements Disposable {

    private static final Logger LOG = Logger.create(VulkanRenderer.class);
    private static final long UBO_SIZE = 2 * 64 + 2 * 16;
    private static final int MAX_MATERIALS = 64;
    private static final int PUSH_CONSTANT_SIZE = 96;

    private final Window window;
    private final boolean debug;

    private VulkanInstance instance;
    private long surface;
    private VulkanDevice device;
    private Swapchain swapchain;
    private DepthBuffer depthBuffer;
    private RenderPass renderPass;
    private CommandBuffers commandBuffers;
    private SyncObjects syncObjects;

    private ShaderModule vertShader;
    private ShaderModule fragShader;
    private DescriptorManager descriptorManager;
    private GraphicsPipeline pipeline;
    private GraphicsPipeline overlayPipeline;

    private VulkanBuffer[] uniformBuffers;
    private ByteBuffer[] uniformBuffersMapped;

    private final Map<Texture, long[]> textureDescSets = new HashMap<>();
    private final List<Mesh> managedMeshes = new ArrayList<>();
    private final List<Texture> managedTextures = new ArrayList<>();

    private final Map<String, Mesh> meshByName = new LinkedHashMap<>();
    private final Map<Mesh, String> meshToName = new IdentityHashMap<>();
    private final Map<String, Material> materialByName = new LinkedHashMap<>();
    private final Map<Material, String> materialToName = new IdentityHashMap<>();

    private int currentFrame;

    private BitmapFont bitmapFont;
    private ParticleSystem particleSystem;
    private final Matrix4f invProjView = new Matrix4f();
    private final Matrix4f screenOrtho = new Matrix4f();
    private final Matrix4f tempMat = new Matrix4f();

    private float lightDirX = -0.3f, lightDirY = -0.8f, lightDirZ = -0.5f;
    private float lightIntensity = 1.0f;
    private float ambientR = 0.15f, ambientG = 0.15f, ambientB = 0.2f;

    private final Frustum frustum = new Frustum();
    private final Matrix4f projView = new Matrix4f();

    private static final int MAX_INSTANCES = 1024;
    private static final int INSTANCE_DATA_STRIDE = 96; // mat4(64) + vec4 tint(16) + vec4 uvRect(16)
    private VulkanBuffer[] instanceBuffers;
    private ByteBuffer[] instanceBuffersMapped;
    private long instanceDescLayout;
    private long instanceDescPool;
    private long[] instanceDescSets;

    public VulkanRenderer(Window window, EngineConfig config) {
        this.window = window;
        this.debug = config.debug();
    }

    public void init() {
        instance = new VulkanInstance(debug);
        createSurface();
        device = new VulkanDevice(instance, surface);
        swapchain = new Swapchain(device, surface, window);
        commandBuffers = new CommandBuffers(device.logical(),
                device.graphicsQueueFamily(), SyncObjects.MAX_FRAMES_IN_FLIGHT);

        int depthFormat = DepthBuffer.findDepthFormat(device.physical());
        depthBuffer = new DepthBuffer(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue(),
                swapchain.width(), swapchain.height());

        renderPass = new RenderPass(device.logical(), swapchain.imageFormat(), depthFormat);
        renderPass.createFramebuffers(swapchain, depthBuffer.imageView());

        syncObjects = new SyncObjects(device.logical(), swapchain.imageCount());

        createShaders();
        createUniformBuffers();

        descriptorManager = new DescriptorManager(device.logical());
        descriptorManager.createLayout();
        descriptorManager.createPool(MAX_MATERIALS * SyncObjects.MAX_FRAMES_IN_FLIGHT);

        createInstanceBuffers();

        pipeline = new GraphicsPipeline(device.logical(), renderPass.handle(),
                descriptorManager.layout(), instanceDescLayout, vertShader, fragShader);

        overlayPipeline = new GraphicsPipeline(device.logical(), renderPass.handle(),
                descriptorManager.layout(), instanceDescLayout, vertShader, fragShader, true);

        bitmapFont = new BitmapFont(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue(), 32);
        registerTexture(bitmapFont.atlasTexture());

        LOG.info("Vulkan renderer initialized");
    }

    public void setParticleSystem(ParticleSystem ps) {
        this.particleSystem = ps;
    }

    public BitmapFont bitmapFont() { return bitmapFont; }

    public void setLightDirection(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len > 0) { lightDirX = x / len; lightDirY = y / len; lightDirZ = z / len; }
    }

    public void setLightIntensity(float intensity) { this.lightIntensity = intensity; }

    public void setAmbientColor(float r, float g, float b) {
        this.ambientR = r; this.ambientG = g; this.ambientB = b;
    }

    // --- Resource factory methods ---

    public Mesh createTriangleMesh() {
        Mesh mesh = Mesh.createTriangle(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue());
        managedMeshes.add(mesh);
        return mesh;
    }

    public Mesh createCubeMesh() {
        Mesh mesh = Mesh.createCube(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue());
        managedMeshes.add(mesh);
        return mesh;
    }

    public Mesh createQuadMesh() {
        Mesh mesh = Mesh.createQuad(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue());
        managedMeshes.add(mesh);
        return mesh;
    }

    public Mesh createMesh(float[] vertices, int[] indices) {
        Mesh mesh = Mesh.create(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue(), vertices, indices);
        managedMeshes.add(mesh);
        return mesh;
    }

    public Texture createWhiteTexture() {
        Texture tex = Texture.createWhite(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue());
        managedTextures.add(tex);
        registerTexture(tex);
        return tex;
    }

    public Texture createCheckerboardTexture() {
        Texture tex = Texture.createCheckerboard(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue());
        managedTextures.add(tex);
        registerTexture(tex);
        return tex;
    }

    public Material createMaterial(Texture texture) {
        registerTexture(texture);
        return new Material(texture);
    }

    // --- Resource registry ---

    public void registerMesh(String name, Mesh mesh) {
        meshByName.put(name, mesh);
        meshToName.put(mesh, name);
    }

    public void registerMaterial(String name, Material material) {
        materialByName.put(name, material);
        materialToName.put(material, name);
    }

    public void registerBuiltins() {
        Mesh triangle = createTriangleMesh();
        Mesh cube = createCubeMesh();
        Mesh quad = createQuadMesh();
        Texture white = createWhiteTexture();
        Texture checker = createCheckerboardTexture();

        registerMesh("builtin:triangle", triangle);
        registerMesh("builtin:cube", cube);
        registerMesh("builtin:quad", quad);

        Material whiteMat = createMaterial(white);
        Material checkerMat = createMaterial(checker);
        registerMaterial("builtin:white", whiteMat);
        registerMaterial("builtin:checker", checkerMat);
    }

    public Mesh quadMesh() {
        return meshByName.get("builtin:quad");
    }

    public Mesh getMesh(String name) { return meshByName.get(name); }
    public String getMeshName(Mesh mesh) { return meshToName.get(mesh); }
    public Material getMaterial(String name) { return materialByName.get(name); }
    public String getMaterialName(Material material) { return materialToName.get(material); }

    public Map<String, Mesh> meshRegistry() { return Collections.unmodifiableMap(meshByName); }
    public Map<String, Material> materialRegistry() { return Collections.unmodifiableMap(materialByName); }
    public VulkanDevice device() { return device; }
    public CommandBuffers commandBuffers() { return commandBuffers; }

    private void registerTexture(Texture texture) {
        if (!textureDescSets.containsKey(texture)) {
            long[] sets = descriptorManager.allocateAndWriteSets(
                    SyncObjects.MAX_FRAMES_IN_FLIGHT, uniformBuffers, UBO_SIZE, texture);
            textureDescSets.put(texture, sets);
        }
    }

    // --- Rendering ---

    public void renderFrame(Scene scene, Camera camera) {
        if (window.width() == 0 || window.height() == 0) {
            return;
        }
        Profiler.get().begin("Render");

        try (MemoryStack stack = stackPush()) {
            vkWaitForFences(device.logical(),
                    syncObjects.inFlightFence(currentFrame), true, -1L);

            IntBuffer pImageIndex = stack.ints(0);
            int result = vkAcquireNextImageKHR(device.logical(), swapchain.handle(), -1L,
                    syncObjects.imageAvailableSemaphore(currentFrame), VK_NULL_HANDLE, pImageIndex);

            if (result == VK_ERROR_OUT_OF_DATE_KHR) {
                recreateSwapchain();
                return;
            } else if (result != VK_SUCCESS && result != VK_SUBOPTIMAL_KHR) {
                throw new RuntimeException("Failed to acquire swapchain image: " + result);
            }

            int imageIndex = pImageIndex.get(0);

            vkResetFences(device.logical(), syncObjects.inFlightFence(currentFrame));

            updateUniformBuffer(currentFrame, camera);

            VkCommandBuffer cmd = commandBuffers.buffer(currentFrame);
            vkResetCommandBuffer(cmd, 0);
            recordCommandBuffer(cmd, imageIndex, scene, camera, stack);

            VkSubmitInfo submitInfo = VkSubmitInfo.calloc(stack)
                    .sType$Default()
                    .waitSemaphoreCount(1)
                    .pWaitSemaphores(stack.longs(syncObjects.imageAvailableSemaphore(currentFrame)))
                    .pWaitDstStageMask(stack.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT))
                    .pCommandBuffers(stack.pointers(cmd))
                    .pSignalSemaphores(stack.longs(syncObjects.renderFinishedSemaphore(imageIndex)));

            if (vkQueueSubmit(device.graphicsQueue(), submitInfo,
                    syncObjects.inFlightFence(currentFrame)) != VK_SUCCESS) {
                throw new RuntimeException("Failed to submit draw command buffer");
            }

            VkPresentInfoKHR presentInfo = VkPresentInfoKHR.calloc(stack)
                    .sType$Default()
                    .pWaitSemaphores(stack.longs(syncObjects.renderFinishedSemaphore(imageIndex)))
                    .swapchainCount(1)
                    .pSwapchains(stack.longs(swapchain.handle()))
                    .pImageIndices(pImageIndex);

            result = vkQueuePresentKHR(device.presentQueue(), presentInfo);

            if (result == VK_ERROR_OUT_OF_DATE_KHR || result == VK_SUBOPTIMAL_KHR || window.resized()) {
                window.resetResized();
                recreateSwapchain();
            } else if (result != VK_SUCCESS) {
                throw new RuntimeException("Failed to present swapchain image: " + result);
            }

            currentFrame = (currentFrame + 1) % SyncObjects.MAX_FRAMES_IN_FLIGHT;
        }
        Profiler.get().end("Render");
    }

    private void updateUniformBuffer(int frame, Camera camera) {
        float aspect = (float) swapchain.width() / swapchain.height();
        camera.update(aspect);

        projView.set(camera.projectionMatrix()).mul(camera.viewMatrix());
        frustum.update(projView);

        ByteBuffer ubo = uniformBuffersMapped[frame];
        camera.viewMatrix().get(0, ubo);
        camera.projectionMatrix().get(64, ubo);
        ubo.putFloat(128, lightDirX);
        ubo.putFloat(132, lightDirY);
        ubo.putFloat(136, lightDirZ);
        ubo.putFloat(140, lightIntensity);
        ubo.putFloat(144, ambientR);
        ubo.putFloat(148, ambientG);
        ubo.putFloat(152, ambientB);
        ubo.putFloat(156, 1.0f);
    }

    private void recordCommandBuffer(VkCommandBuffer cmd, int imageIndex,
                                     Scene scene, Camera camera, MemoryStack stack) {
        VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack)
                .sType$Default();

        if (vkBeginCommandBuffer(cmd, beginInfo) != VK_SUCCESS) {
            throw new RuntimeException("Failed to begin recording command buffer");
        }

        VkClearValue.Buffer clearValues = VkClearValue.calloc(2, stack);
        clearValues.get(0).color()
                .float32(0, 0.1f)
                .float32(1, 0.1f)
                .float32(2, 0.15f)
                .float32(3, 1.0f);
        clearValues.get(1).depthStencil()
                .depth(1.0f)
                .stencil(0);

        VkRenderPassBeginInfo rpBeginInfo = VkRenderPassBeginInfo.calloc(stack)
                .sType$Default()
                .renderPass(renderPass.handle())
                .framebuffer(renderPass.framebuffer(imageIndex))
                .pClearValues(clearValues);
        rpBeginInfo.renderArea().offset().set(0, 0);
        rpBeginInfo.renderArea().extent().set(swapchain.width(), swapchain.height());

        vkCmdBeginRenderPass(cmd, rpBeginInfo, VK_SUBPASS_CONTENTS_INLINE);

        VkViewport.Buffer viewport = VkViewport.calloc(1, stack)
                .x(0f).y(0f)
                .width(swapchain.width())
                .height(swapchain.height())
                .minDepth(0f).maxDepth(1f);
        vkCmdSetViewport(cmd, 0, viewport);

        VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
        scissor.get(0).offset().set(0, 0);
        scissor.get(0).extent().set(swapchain.width(), swapchain.height());
        vkCmdSetScissor(cmd, 0, scissor);

        vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline.handle());
        drawScene(cmd, scene, stack);

        vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, overlayPipeline.handle());
        vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, overlayPipeline.layout(),
                1, stack.longs(instanceDescSets[currentFrame]), null);
        drawParticles(cmd, scene, camera, stack);
        drawUI(cmd, scene, camera, stack);

        vkCmdEndRenderPass(cmd);

        if (vkEndCommandBuffer(cmd) != VK_SUCCESS) {
            throw new RuntimeException("Failed to record command buffer");
        }
    }

    private record BatchKey(Mesh mesh, Texture texture) {}

    private void drawScene(VkCommandBuffer cmd, Scene scene, MemoryStack stack) {
        ComponentStore<TransformComponent> transforms =
                scene.componentStore(TransformComponent.class);
        ComponentStore<MeshRendererComponent> renderers =
                scene.componentStore(MeshRendererComponent.class);

        ByteBuffer pushData = stack.malloc(PUSH_CONSTANT_SIZE);

        Map<BatchKey, List<TransformComponent>> batches = new LinkedHashMap<>();

        for (int entity : renderers.entities()) {
            TransformComponent transform = transforms.get(entity);
            MeshRendererComponent renderer = renderers.get(entity);
            if (transform == null) continue;

            Mesh mesh = renderer.mesh();
            float scale = Math.max(Math.max(
                    transform.scale().x, transform.scale().y), transform.scale().z);
            float worldRadius = mesh.boundingRadius() * scale;
            if (!frustum.testSphere(
                    transform.position().x, transform.position().y, transform.position().z,
                    worldRadius)) {
                continue;
            }

            Texture texture = renderer.material().texture();
            long[] descSets = textureDescSets.get(texture);
            if (descSets == null) continue;

            batches.computeIfAbsent(new BatchKey(mesh, texture), k -> new ArrayList<>())
                    .add(transform);
        }

        vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline.layout(),
                1, stack.longs(instanceDescSets[currentFrame]), null);

        for (var entry : batches.entrySet()) {
            BatchKey key = entry.getKey();
            List<TransformComponent> batch = entry.getValue();
            Mesh mesh = key.mesh();
            long[] descSets = textureDescSets.get(key.texture());

            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline.layout(),
                    0, stack.longs(descSets[currentFrame]), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(mesh.vertexBufferHandle()), stack.longs(0));
            vkCmdBindIndexBuffer(cmd, mesh.indexBufferHandle(), 0, VK_INDEX_TYPE_UINT32);

            if (batch.size() == 1) {
                writePushConstants(pushData, batch.get(0).worldMatrix(), 1f, 1f, 1f, 1f);
                vkCmdPushConstants(cmd, pipeline.layout(),
                        VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);
                vkCmdDrawIndexed(cmd, mesh.indexCount(), 1, 0, 0, 0);
            } else {
                int count = Math.min(batch.size(), MAX_INSTANCES);
                ByteBuffer instanceData = instanceBuffersMapped[currentFrame];
                for (int i = 0; i < count; i++) {
                    int off = i * INSTANCE_DATA_STRIDE;
                    batch.get(i).worldMatrix().get(off, instanceData);
                    instanceData.putFloat(off + 64, 1f);
                    instanceData.putFloat(off + 68, 1f);
                    instanceData.putFloat(off + 72, 1f);
                    instanceData.putFloat(off + 76, 1f);
                    instanceData.putFloat(off + 80, 0f);
                    instanceData.putFloat(off + 84, 0f);
                    instanceData.putFloat(off + 88, 1f);
                    instanceData.putFloat(off + 92, 1f);
                }

                writePushConstants(pushData, batch.get(0).worldMatrix(), 1f, 1f, 1f, 1f);
                vkCmdPushConstants(cmd, pipeline.layout(),
                        VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);
                vkCmdDrawIndexed(cmd, mesh.indexCount(), count, 0, 0, 0);
            }
            Profiler.get().recordDrawCall(mesh.indexCount() / 3 * batch.size());
        }

        drawSprites(cmd, scene, stack, pushData);
    }

    private void drawSprites(VkCommandBuffer cmd, Scene scene, MemoryStack stack, ByteBuffer pushData) {
        ComponentStore<TransformComponent> transforms =
                scene.componentStore(TransformComponent.class);
        ComponentStore<SpriteComponent> sprites =
                scene.componentStore(SpriteComponent.class);
        ComponentStore<SpriteAnimationComponent> spriteAnims =
                scene.componentStore(SpriteAnimationComponent.class);
        if (sprites.size() == 0) return;

        Mesh quad = quadMesh();
        if (quad == null) return;

        List<int[]> sorted = new ArrayList<>();
        for (int entity : sprites.entities()) {
            SpriteComponent sc = sprites.get(entity);
            sorted.add(new int[]{entity, sc.layer()});
        }
        sorted.sort(Comparator.comparingInt(a -> a[1]));

        vkCmdBindVertexBuffers(cmd, 0, stack.longs(quad.vertexBufferHandle()), stack.longs(0));
        vkCmdBindIndexBuffer(cmd, quad.indexBufferHandle(), 0, VK_INDEX_TYPE_UINT32);

        for (int[] entry : sorted) {
            int entity = entry[0];
            TransformComponent transform = transforms.get(entity);
            SpriteComponent sprite = sprites.get(entity);
            if (transform == null) continue;

            Texture texture = sprite.material().texture();
            long[] descSets = textureDescSets.get(texture);
            if (descSets == null) continue;

            float uvX = sprite.uvX(), uvY = sprite.uvY();
            float uvW = sprite.uvW(), uvH = sprite.uvH();

            SpriteAnimationComponent anim = spriteAnims.get(entity);
            if (anim != null && anim.currentFrame() != null) {
                SpriteAnimationComponent.Frame frame = anim.currentFrame();
                uvX = frame.uvX();
                uvY = frame.uvY();
                uvW = frame.uvW();
                uvH = frame.uvH();
            }

            if (sprite.flipX()) { uvX = uvX + uvW; uvW = -uvW; }
            if (sprite.flipY()) { uvY = uvY + uvH; uvH = -uvH; }

            writePushConstants(pushData, transform.worldMatrix(),
                    sprite.r(), sprite.g(), sprite.b(), sprite.a(),
                    uvX, uvY, uvW, uvH);
            vkCmdPushConstants(cmd, pipeline.layout(),
                    VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);

            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline.layout(),
                    0, stack.longs(descSets[currentFrame]), null);

            vkCmdDrawIndexed(cmd, quad.indexCount(), 1, 0, 0, 0);
            Profiler.get().recordDrawCall(2);
        }
    }

    private void drawParticles(VkCommandBuffer cmd, Scene scene, Camera camera, MemoryStack stack) {
        if (particleSystem == null || particleSystem.totalParticleCount() == 0) return;

        Mesh quad = quadMesh();
        Texture white = getMaterial("builtin:white").texture();
        long[] descSets = textureDescSets.get(white);
        if (quad == null || descSets == null) return;

        vkCmdBindVertexBuffers(cmd, 0, stack.longs(quad.vertexBufferHandle()), stack.longs(0));
        vkCmdBindIndexBuffer(cmd, quad.indexBufferHandle(), 0, VK_INDEX_TYPE_UINT32);
        vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, overlayPipeline.layout(),
                0, stack.longs(descSets[currentFrame]), null);

        ByteBuffer pushData = stack.malloc(PUSH_CONSTANT_SIZE);

        for (ParticleSystem.DrawData p : particleSystem.drawData()) {
            tempMat.identity().translate(p.x(), p.y(), p.z()).scale(p.size());
            writePushConstants(pushData, tempMat, p.r(), p.g(), p.b(), p.a());
            vkCmdPushConstants(cmd, overlayPipeline.layout(),
                    VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);
            vkCmdDrawIndexed(cmd, quad.indexCount(), 1, 0, 0, 0);
            Profiler.get().recordDrawCall(2);
        }
    }

    private void drawUI(VkCommandBuffer cmd, Scene scene, Camera camera, MemoryStack stack) {
        ComponentStore<UIImageComponent> images = scene.componentStore(UIImageComponent.class);
        ComponentStore<UITextComponent> texts = scene.componentStore(UITextComponent.class);
        ComponentStore<UIButtonComponent> buttons = scene.componentStore(UIButtonComponent.class);

        if (images.size() == 0 && texts.size() == 0 && buttons.size() == 0) return;

        new Matrix4f(camera.projectionMatrix()).mul(camera.viewMatrix()).invert(invProjView);
        screenOrtho.setOrtho(0, swapchain.width(), 0, swapchain.height(), -1f, 1f, true);

        Mesh quad = quadMesh();
        Texture white = getMaterial("builtin:white").texture();
        long[] whiteDescSets = textureDescSets.get(white);
        long[] fontDescSets = textureDescSets.get(bitmapFont.atlasTexture());
        if (quad == null || whiteDescSets == null || fontDescSets == null) return;

        vkCmdBindVertexBuffers(cmd, 0, stack.longs(quad.vertexBufferHandle()), stack.longs(0));
        vkCmdBindIndexBuffer(cmd, quad.indexBufferHandle(), 0, VK_INDEX_TYPE_UINT32);

        ByteBuffer pushData = stack.malloc(PUSH_CONSTANT_SIZE);

        for (int entity : images.entities()) {
            UIImageComponent img = images.get(entity);
            drawUIRect(cmd, stack, pushData, whiteDescSets,
                    img.x(), img.y(), img.width(), img.height(),
                    img.r(), img.g(), img.b(), img.a());
        }

        for (int entity : buttons.entities()) {
            UIButtonComponent btn = buttons.get(entity);
            drawUIRect(cmd, stack, pushData, whiteDescSets,
                    btn.x(), btn.y(), btn.width(), btn.height(),
                    btn.currentR(), btn.currentG(), btn.currentB(), btn.currentA());

            if (!btn.label().isEmpty()) {
                float tw = bitmapFont.textWidth(btn.label(), btn.fontSize());
                float tx = btn.x() + (btn.width() - tw) / 2f;
                float ty = btn.y() + (btn.height() - btn.fontSize()) / 2f;
                drawUIText(cmd, stack, pushData, fontDescSets,
                        btn.label(), tx, ty, btn.fontSize(),
                        btn.textR(), btn.textG(), btn.textB(), 1f);
            }
        }

        for (int entity : texts.entities()) {
            UITextComponent txt = texts.get(entity);
            drawUIText(cmd, stack, pushData, fontDescSets,
                    txt.text(), txt.x(), txt.y(), txt.fontSize(),
                    txt.r(), txt.g(), txt.b(), txt.a());
        }
    }

    private void drawUIRect(VkCommandBuffer cmd, MemoryStack stack, ByteBuffer pushData,
                            long[] descSets, float x, float y, float w, float h,
                            float r, float g, float b, float a) {
        tempMat.set(invProjView).mul(screenOrtho)
                .translate(x + w / 2f, y + h / 2f, 0)
                .scale(w, h, 1);

        writePushConstants(pushData, tempMat, r, g, b, a);
        vkCmdPushConstants(cmd, overlayPipeline.layout(),
                VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);
        vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, overlayPipeline.layout(),
                0, stack.longs(descSets[currentFrame]), null);
        vkCmdDrawIndexed(cmd, quadMesh().indexCount(), 1, 0, 0, 0);
        Profiler.get().recordDrawCall(2);
    }

    private void drawUIText(VkCommandBuffer cmd, MemoryStack stack, ByteBuffer pushData,
                            long[] fontDescSets, String text, float x, float y, float fontSize,
                            float r, float g, float b, float a) {
        float scale = fontSize / bitmapFont.baseFontSize();
        float cx = x;

        vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, overlayPipeline.layout(),
                0, stack.longs(fontDescSets[currentFrame]), null);

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!bitmapFont.hasGlyph(c)) { cx += fontSize * 0.5f; continue; }

            float gu = bitmapFont.glyphU(c);
            float gv = bitmapFont.glyphV(c);
            float gw = bitmapFont.glyphW(c);
            float gh = bitmapFont.glyphH(c);
            float advance = bitmapFont.glyphAdvance(c) * scale;

            float quadW = gw * 512f * scale;
            float quadH = gh * 512f * scale;

            tempMat.set(invProjView).mul(screenOrtho)
                    .translate(cx + quadW / 2f, y + quadH / 2f, 0)
                    .scale(quadW, quadH, 1);

            writePushConstants(pushData, tempMat, r, g, b, a, gu, gv + gh, gw, -gh);
            vkCmdPushConstants(cmd, overlayPipeline.layout(),
                    VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, pushData);
            vkCmdDrawIndexed(cmd, quadMesh().indexCount(), 1, 0, 0, 0);
            Profiler.get().recordDrawCall(2);

            cx += advance;
        }
    }

    private void writePushConstants(ByteBuffer buf, Matrix4f model,
                                    float r, float g, float b, float a) {
        writePushConstants(buf, model, r, g, b, a, 0f, 0f, 1f, 1f);
    }

    private void writePushConstants(ByteBuffer buf, Matrix4f model,
                                    float r, float g, float b, float a,
                                    float uvX, float uvY, float uvW, float uvH) {
        model.get(0, buf);
        buf.putFloat(64, r);
        buf.putFloat(68, g);
        buf.putFloat(72, b);
        buf.putFloat(76, a);
        buf.putFloat(80, uvX);
        buf.putFloat(84, uvY);
        buf.putFloat(88, uvW);
        buf.putFloat(92, uvH);
    }

    // --- Infrastructure ---

    private void createSurface() {
        try (MemoryStack stack = stackPush()) {
            LongBuffer pSurface = stack.longs(0);
            if (glfwCreateWindowSurface(instance.handle(), window.handle(), null, pSurface) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create window surface");
            }
            surface = pSurface.get(0);
        }
    }

    private void createShaders() {
        vertShader = ShaderModule.loadFromResources(device.logical(),
                "/shaders/mesh.vert", shaderc_glsl_vertex_shader);
        fragShader = ShaderModule.loadFromResources(device.logical(),
                "/shaders/mesh.frag", shaderc_glsl_fragment_shader);
    }

    private void createInstanceBuffers() {
        int count = SyncObjects.MAX_FRAMES_IN_FLIGHT;
        long bufSize = (long) MAX_INSTANCES * INSTANCE_DATA_STRIDE;
        instanceBuffers = new VulkanBuffer[count];
        instanceBuffersMapped = new ByteBuffer[count];
        for (int i = 0; i < count; i++) {
            instanceBuffers[i] = VulkanBuffer.create(device.logical(), device.physical(),
                    bufSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            instanceBuffersMapped[i] = instanceBuffers[i].map();
        }

        try (MemoryStack stack = stackPush()) {
            VkDescriptorSetLayoutBinding.Buffer binding = VkDescriptorSetLayoutBinding.calloc(1, stack)
                    .binding(0)
                    .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .descriptorCount(1)
                    .stageFlags(VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT);

            VkDescriptorSetLayoutCreateInfo layoutInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack)
                    .sType$Default()
                    .pBindings(binding);

            LongBuffer pLayout = stack.longs(0);
            if (vkCreateDescriptorSetLayout(device.logical(), layoutInfo, null, pLayout) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create instance descriptor set layout");
            }
            instanceDescLayout = pLayout.get(0);

            VkDescriptorPoolSize.Buffer poolSize = VkDescriptorPoolSize.calloc(1, stack)
                    .type(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .descriptorCount(count);

            VkDescriptorPoolCreateInfo poolInfo = VkDescriptorPoolCreateInfo.calloc(stack)
                    .sType$Default()
                    .pPoolSizes(poolSize)
                    .maxSets(count);

            LongBuffer pPool = stack.longs(0);
            if (vkCreateDescriptorPool(device.logical(), poolInfo, null, pPool) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create instance descriptor pool");
            }
            instanceDescPool = pPool.get(0);

            LongBuffer layouts = stack.mallocLong(count);
            for (int i = 0; i < count; i++) layouts.put(i, instanceDescLayout);

            VkDescriptorSetAllocateInfo allocInfo = VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType$Default()
                    .descriptorPool(instanceDescPool)
                    .pSetLayouts(layouts);

            LongBuffer pSets = stack.mallocLong(count);
            if (vkAllocateDescriptorSets(device.logical(), allocInfo, pSets) != VK_SUCCESS) {
                throw new RuntimeException("Failed to allocate instance descriptor sets");
            }

            instanceDescSets = new long[count];
            for (int i = 0; i < count; i++) {
                instanceDescSets[i] = pSets.get(i);

                VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                        .buffer(instanceBuffers[i].handle())
                        .offset(0)
                        .range(bufSize);

                VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack)
                        .sType$Default()
                        .dstSet(instanceDescSets[i])
                        .dstBinding(0)
                        .dstArrayElement(0)
                        .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                        .descriptorCount(1)
                        .pBufferInfo(bufInfo);

                vkUpdateDescriptorSets(device.logical(), write, null);
            }
        }
    }

    private void createUniformBuffers() {
        int count = SyncObjects.MAX_FRAMES_IN_FLIGHT;
        uniformBuffers = new VulkanBuffer[count];
        uniformBuffersMapped = new ByteBuffer[count];
        for (int i = 0; i < count; i++) {
            uniformBuffers[i] = VulkanBuffer.create(device.logical(), device.physical(),
                    UBO_SIZE, VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT,
                    VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            uniformBuffersMapped[i] = uniformBuffers[i].map();
        }
    }

    private void recreateSwapchain() {
        while (window.width() == 0 || window.height() == 0) {
            window.waitEvents();
        }

        vkDeviceWaitIdle(device.logical());

        renderPass.destroyFramebuffers();
        depthBuffer.dispose();
        swapchain.destroyImageViews();
        syncObjects.dispose();

        swapchain.create();
        depthBuffer = new DepthBuffer(device.logical(), device.physical(),
                commandBuffers, device.graphicsQueue(),
                swapchain.width(), swapchain.height());
        renderPass.createFramebuffers(swapchain, depthBuffer.imageView());
        syncObjects = new SyncObjects(device.logical(), swapchain.imageCount());
        currentFrame = 0;
    }

    @Override
    public void dispose() {
        vkDeviceWaitIdle(device.logical());

        if (bitmapFont != null) bitmapFont.dispose();
        for (Mesh m : managedMeshes) m.dispose();
        for (Texture t : managedTextures) t.dispose();

        for (int i = 0; i < uniformBuffers.length; i++) {
            uniformBuffers[i].unmap();
            uniformBuffers[i].dispose();
        }
        for (int i = 0; i < instanceBuffers.length; i++) {
            instanceBuffers[i].unmap();
            instanceBuffers[i].dispose();
        }
        if (instanceDescPool != VK_NULL_HANDLE) {
            vkDestroyDescriptorPool(device.logical(), instanceDescPool, null);
        }
        if (instanceDescLayout != VK_NULL_HANDLE) {
            vkDestroyDescriptorSetLayout(device.logical(), instanceDescLayout, null);
        }

        overlayPipeline.dispose();
        pipeline.dispose();
        descriptorManager.dispose();
        fragShader.dispose();
        vertShader.dispose();

        syncObjects.dispose();
        commandBuffers.dispose();
        renderPass.dispose();
        depthBuffer.dispose();
        swapchain.dispose();
        vkDestroySurfaceKHR(instance.handle(), surface, null);
        device.dispose();
        instance.dispose();

        LOG.info("Vulkan renderer destroyed");
    }
}

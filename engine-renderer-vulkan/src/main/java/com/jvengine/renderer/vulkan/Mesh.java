package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkQueue;

import java.nio.ByteBuffer;

import static org.lwjgl.vulkan.VK10.*;

public final class Mesh implements Disposable {

    private VulkanBuffer vertexBuffer;
    private VulkanBuffer indexBuffer;
    private final int indexCount;
    private float boundingRadius;

    private Mesh(VulkanBuffer vertexBuffer, VulkanBuffer indexBuffer, int indexCount, float boundingRadius) {
        this.vertexBuffer = vertexBuffer;
        this.indexBuffer = indexBuffer;
        this.indexCount = indexCount;
        this.boundingRadius = boundingRadius;
    }

    public static Mesh create(org.lwjgl.vulkan.VkDevice device,
                              org.lwjgl.vulkan.VkPhysicalDevice physical,
                              CommandBuffers cmdBuffers, VkQueue queue,
                              float[] vertices, int[] indices) {
        int stride = Vertex.FLOATS_PER_VERTEX;
        float maxRadiusSq = 0;
        for (int i = 0; i < vertices.length; i += stride) {
            float x = vertices[i], y = vertices[i + 1], z = vertices[i + 2];
            float rSq = x * x + y * y + z * z;
            if (rSq > maxRadiusSq) maxRadiusSq = rSq;
        }
        float radius = (float) Math.sqrt(maxRadiusSq);

        ByteBuffer vertexData = MemoryUtil.memAlloc(vertices.length * Float.BYTES);
        for (float v : vertices) {
            vertexData.putFloat(v);
        }
        vertexData.flip();

        ByteBuffer indexData = MemoryUtil.memAlloc(indices.length * Integer.BYTES);
        for (int idx : indices) {
            indexData.putInt(idx);
        }
        indexData.flip();

        VulkanBuffer vb = VulkanBuffer.createWithData(device, physical, cmdBuffers, queue,
                vertexData, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT);

        VulkanBuffer ib = VulkanBuffer.createWithData(device, physical, cmdBuffers, queue,
                indexData, VK_BUFFER_USAGE_INDEX_BUFFER_BIT);

        MemoryUtil.memFree(vertexData);
        MemoryUtil.memFree(indexData);

        return new Mesh(vb, ib, indices.length, radius);
    }

    public static Mesh createTriangle(org.lwjgl.vulkan.VkDevice device,
                                      org.lwjgl.vulkan.VkPhysicalDevice physical,
                                      CommandBuffers cmdBuffers, VkQueue queue) {
        // position (xyz), normal (xyz), color (rgb), texcoord (uv) — 11 floats per vertex
        float[] vertices = {
                -0.5f, -0.5f, 0.0f,   0,0,1,   1.0f, 0.0f, 0.0f,   0.0f, 1.0f,
                 0.5f, -0.5f, 0.0f,   0,0,1,   0.0f, 1.0f, 0.0f,   1.0f, 1.0f,
                 0.0f,  0.5f, 0.0f,   0,0,1,   0.0f, 0.0f, 1.0f,   0.5f, 0.0f,
        };
        int[] indices = { 0, 1, 2 };

        return create(device, physical, cmdBuffers, queue, vertices, indices);
    }

    public static Mesh createCube(org.lwjgl.vulkan.VkDevice device,
                                  org.lwjgl.vulkan.VkPhysicalDevice physical,
                                  CommandBuffers cmdBuffers, VkQueue queue) {
        // position (xyz), normal (xyz), color (rgb), texcoord (uv) — 11 floats per vertex
        float[] vertices = {
                // Front face (z=+0.5)
                -0.5f, -0.5f,  0.5f,   0,0,1,   1.0f, 0.3f, 0.3f,   0.0f, 1.0f,
                 0.5f, -0.5f,  0.5f,   0,0,1,   1.0f, 0.3f, 0.3f,   1.0f, 1.0f,
                 0.5f,  0.5f,  0.5f,   0,0,1,   1.0f, 0.3f, 0.3f,   1.0f, 0.0f,
                -0.5f,  0.5f,  0.5f,   0,0,1,   1.0f, 0.3f, 0.3f,   0.0f, 0.0f,

                // Back face (z=-0.5)
                 0.5f, -0.5f, -0.5f,   0,0,-1,   0.3f, 0.3f, 1.0f,   0.0f, 1.0f,
                -0.5f, -0.5f, -0.5f,   0,0,-1,   0.3f, 0.3f, 1.0f,   1.0f, 1.0f,
                -0.5f,  0.5f, -0.5f,   0,0,-1,   0.3f, 0.3f, 1.0f,   1.0f, 0.0f,
                 0.5f,  0.5f, -0.5f,   0,0,-1,   0.3f, 0.3f, 1.0f,   0.0f, 0.0f,

                // Top face (y=+0.5)
                -0.5f,  0.5f,  0.5f,   0,1,0,   0.3f, 1.0f, 0.3f,   0.0f, 1.0f,
                 0.5f,  0.5f,  0.5f,   0,1,0,   0.3f, 1.0f, 0.3f,   1.0f, 1.0f,
                 0.5f,  0.5f, -0.5f,   0,1,0,   0.3f, 1.0f, 0.3f,   1.0f, 0.0f,
                -0.5f,  0.5f, -0.5f,   0,1,0,   0.3f, 1.0f, 0.3f,   0.0f, 0.0f,

                // Bottom face (y=-0.5)
                -0.5f, -0.5f, -0.5f,   0,-1,0,   1.0f, 1.0f, 0.3f,   0.0f, 1.0f,
                 0.5f, -0.5f, -0.5f,   0,-1,0,   1.0f, 1.0f, 0.3f,   1.0f, 1.0f,
                 0.5f, -0.5f,  0.5f,   0,-1,0,   1.0f, 1.0f, 0.3f,   1.0f, 0.0f,
                -0.5f, -0.5f,  0.5f,   0,-1,0,   1.0f, 1.0f, 0.3f,   0.0f, 0.0f,

                // Right face (x=+0.5)
                 0.5f, -0.5f,  0.5f,   1,0,0,   0.3f, 1.0f, 1.0f,   0.0f, 1.0f,
                 0.5f, -0.5f, -0.5f,   1,0,0,   0.3f, 1.0f, 1.0f,   1.0f, 1.0f,
                 0.5f,  0.5f, -0.5f,   1,0,0,   0.3f, 1.0f, 1.0f,   1.0f, 0.0f,
                 0.5f,  0.5f,  0.5f,   1,0,0,   0.3f, 1.0f, 1.0f,   0.0f, 0.0f,

                // Left face (x=-0.5)
                -0.5f, -0.5f, -0.5f,   -1,0,0,   1.0f, 0.3f, 1.0f,   0.0f, 1.0f,
                -0.5f, -0.5f,  0.5f,   -1,0,0,   1.0f, 0.3f, 1.0f,   1.0f, 1.0f,
                -0.5f,  0.5f,  0.5f,   -1,0,0,   1.0f, 0.3f, 1.0f,   1.0f, 0.0f,
                -0.5f,  0.5f, -0.5f,   -1,0,0,   1.0f, 0.3f, 1.0f,   0.0f, 0.0f,
        };

        int[] indices = {
                 0,  1,  2,   2,  3,  0,
                 4,  5,  6,   6,  7,  4,
                 8,  9, 10,  10, 11,  8,
                12, 13, 14,  14, 15, 12,
                16, 17, 18,  18, 19, 16,
                20, 21, 22,  22, 23, 20,
        };

        return create(device, physical, cmdBuffers, queue, vertices, indices);
    }

    public static Mesh createQuad(org.lwjgl.vulkan.VkDevice device,
                                   org.lwjgl.vulkan.VkPhysicalDevice physical,
                                   CommandBuffers cmdBuffers, VkQueue queue) {
        // position (xyz), normal (xyz), color (rgb), texcoord (uv) — 11 floats per vertex
        float[] vertices = {
                -0.5f, -0.5f, 0.0f,   0,0,1,   1.0f, 1.0f, 1.0f,   0.0f, 1.0f,
                 0.5f, -0.5f, 0.0f,   0,0,1,   1.0f, 1.0f, 1.0f,   1.0f, 1.0f,
                 0.5f,  0.5f, 0.0f,   0,0,1,   1.0f, 1.0f, 1.0f,   1.0f, 0.0f,
                -0.5f,  0.5f, 0.0f,   0,0,1,   1.0f, 1.0f, 1.0f,   0.0f, 0.0f,
        };
        int[] indices = { 0, 1, 2, 2, 3, 0 };
        return create(device, physical, cmdBuffers, queue, vertices, indices);
    }

    public long vertexBufferHandle() { return vertexBuffer.handle(); }
    public long indexBufferHandle() { return indexBuffer.handle(); }
    public int indexCount() { return indexCount; }
    public float boundingRadius() { return boundingRadius; }

    @Override
    public void dispose() {
        if (indexBuffer != null) {
            indexBuffer.dispose();
            indexBuffer = null;
        }
        if (vertexBuffer != null) {
            vertexBuffer.dispose();
            vertexBuffer = null;
        }
    }
}

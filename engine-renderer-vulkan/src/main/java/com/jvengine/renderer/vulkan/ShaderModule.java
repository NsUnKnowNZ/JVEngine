package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.nio.charset.StandardCharsets;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.util.shaderc.Shaderc.*;
import static org.lwjgl.vulkan.VK10.*;

public final class ShaderModule implements Disposable {

    private static final Logger LOG = Logger.create(ShaderModule.class);

    private final VkDevice device;
    private long handle;

    private ShaderModule(VkDevice device, long handle) {
        this.device = device;
        this.handle = handle;
    }

    public static ShaderModule loadFromResources(VkDevice device, String resourcePath, int shaderKind) {
        String source = readResource(resourcePath);
        ByteBuffer spirv = compileGlslToSpirv(source, resourcePath, shaderKind);
        try {
            long module = createModule(device, spirv);
            LOG.info("Compiled shader: {} ({} bytes SPIR-V)", resourcePath, spirv.remaining());
            return new ShaderModule(device, module);
        } finally {
            memFree(spirv);
        }
    }

    private static String readResource(String path) {
        try (InputStream is = ShaderModule.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new RuntimeException("Shader resource not found: " + path);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read shader resource: " + path, e);
        }
    }

    private static ByteBuffer compileGlslToSpirv(String source, String fileName, int shaderKind) {
        long compiler = shaderc_compiler_initialize();
        if (compiler == NULL) {
            throw new RuntimeException("Failed to initialize Shaderc compiler");
        }

        try {
            long result = shaderc_compile_into_spv(compiler, source, shaderKind, fileName, "main", NULL);
            if (result == NULL) {
                throw new RuntimeException("Failed to compile shader: " + fileName);
            }

            try {
                int status = shaderc_result_get_compilation_status(result);
                if (status != shaderc_compilation_status_success) {
                    String error = shaderc_result_get_error_message(result);
                    throw new RuntimeException("Shader compilation failed for " + fileName + ": " + error);
                }

                ByteBuffer spirvResult = shaderc_result_get_bytes(result);
                if (spirvResult == null) {
                    throw new RuntimeException("Shader compilation produced no output: " + fileName);
                }

                ByteBuffer spirvCopy = memAlloc(spirvResult.remaining());
                spirvCopy.put(spirvResult);
                spirvCopy.flip();
                return spirvCopy;
            } finally {
                shaderc_result_release(result);
            }
        } finally {
            shaderc_compiler_release(compiler);
        }
    }

    private static long createModule(VkDevice device, ByteBuffer spirv) {
        try (MemoryStack stack = stackPush()) {
            VkShaderModuleCreateInfo createInfo = VkShaderModuleCreateInfo.calloc(stack)
                    .sType$Default()
                    .pCode(spirv);

            LongBuffer pModule = stack.longs(0);
            if (vkCreateShaderModule(device, createInfo, null, pModule) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create shader module");
            }
            return pModule.get(0);
        }
    }

    public long handle() {
        return handle;
    }

    @Override
    public void dispose() {
        if (handle != VK_NULL_HANDLE) {
            vkDestroyShaderModule(device, handle, null);
            handle = VK_NULL_HANDLE;
        }
    }
}

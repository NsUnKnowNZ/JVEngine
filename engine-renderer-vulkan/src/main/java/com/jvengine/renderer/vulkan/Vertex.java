package com.jvengine.renderer.vulkan;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;

import static org.lwjgl.vulkan.VK10.*;

public final class Vertex {

    public static final int FLOATS_PER_VERTEX = 11;
    public static final int SIZE_BYTES = FLOATS_PER_VERTEX * Float.BYTES;
    public static final int OFFSET_POSITION = 0;
    public static final int OFFSET_NORMAL = 3 * Float.BYTES;
    public static final int OFFSET_COLOR = 6 * Float.BYTES;
    public static final int OFFSET_TEXCOORD = 9 * Float.BYTES;

    private Vertex() {}

    public static VkVertexInputBindingDescription.Buffer bindingDescription(MemoryStack stack) {
        return VkVertexInputBindingDescription.calloc(1, stack)
                .binding(0)
                .stride(SIZE_BYTES)
                .inputRate(VK_VERTEX_INPUT_RATE_VERTEX);
    }

    public static VkVertexInputAttributeDescription.Buffer attributeDescriptions(MemoryStack stack) {
        VkVertexInputAttributeDescription.Buffer attrs = VkVertexInputAttributeDescription.calloc(4, stack);

        attrs.get(0)
                .binding(0)
                .location(0)
                .format(VK_FORMAT_R32G32B32_SFLOAT)
                .offset(OFFSET_POSITION);

        attrs.get(1)
                .binding(0)
                .location(1)
                .format(VK_FORMAT_R32G32B32_SFLOAT)
                .offset(OFFSET_NORMAL);

        attrs.get(2)
                .binding(0)
                .location(2)
                .format(VK_FORMAT_R32G32B32_SFLOAT)
                .offset(OFFSET_COLOR);

        attrs.get(3)
                .binding(0)
                .location(3)
                .format(VK_FORMAT_R32G32_SFLOAT)
                .offset(OFFSET_TEXCOORD);

        return attrs;
    }
}

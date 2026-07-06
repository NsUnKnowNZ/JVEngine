package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;

public final class VulkanBuffer implements Disposable {

    private final VkDevice device;
    private long buffer;
    private long memory;
    private final long size;

    private VulkanBuffer(VkDevice device, long buffer, long memory, long size) {
        this.device = device;
        this.buffer = buffer;
        this.memory = memory;
        this.size = size;
    }

    public static VulkanBuffer create(VkDevice device, VkPhysicalDevice physical,
                                      long size, int usage, int memoryProperties) {
        try (MemoryStack stack = stackPush()) {
            VkBufferCreateInfo bufferInfo = VkBufferCreateInfo.calloc(stack)
                    .sType$Default()
                    .size(size)
                    .usage(usage)
                    .sharingMode(VK_SHARING_MODE_EXCLUSIVE);

            LongBuffer pBuffer = stack.longs(0);
            if (vkCreateBuffer(device, bufferInfo, null, pBuffer) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create buffer");
            }
            long buf = pBuffer.get(0);

            VkMemoryRequirements memReqs = VkMemoryRequirements.calloc(stack);
            vkGetBufferMemoryRequirements(device, buf, memReqs);

            VkMemoryAllocateInfo allocInfo = VkMemoryAllocateInfo.calloc(stack)
                    .sType$Default()
                    .allocationSize(memReqs.size())
                    .memoryTypeIndex(findMemoryType(physical, memReqs.memoryTypeBits(), memoryProperties));

            LongBuffer pMemory = stack.longs(0);
            if (vkAllocateMemory(device, allocInfo, null, pMemory) != VK_SUCCESS) {
                throw new RuntimeException("Failed to allocate buffer memory");
            }
            long mem = pMemory.get(0);

            vkBindBufferMemory(device, buf, mem, 0);

            return new VulkanBuffer(device, buf, mem, size);
        }
    }

    public static VulkanBuffer createWithData(VkDevice device, VkPhysicalDevice physical,
                                              CommandBuffers cmdBuffers, VkQueue queue,
                                              ByteBuffer data, int usage) {
        long dataSize = data.remaining();

        VulkanBuffer staging = create(device, physical, dataSize,
                VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);

        ByteBuffer mapped = staging.map();
        mapped.put(data);
        data.rewind();
        staging.unmap();

        VulkanBuffer result = create(device, physical, dataSize,
                usage | VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);

        VkCommandBuffer cmd = cmdBuffers.beginSingleTime();
        try (MemoryStack stack = stackPush()) {
            VkBufferCopy.Buffer region = VkBufferCopy.calloc(1, stack)
                    .srcOffset(0)
                    .dstOffset(0)
                    .size(dataSize);
            vkCmdCopyBuffer(cmd, staging.buffer, result.buffer, region);
        }
        cmdBuffers.endSingleTime(cmd, queue);

        staging.dispose();
        return result;
    }

    public ByteBuffer map() {
        try (MemoryStack stack = stackPush()) {
            PointerBuffer ppData = stack.mallocPointer(1);
            if (vkMapMemory(device, memory, 0, size, 0, ppData) != VK_SUCCESS) {
                throw new RuntimeException("Failed to map buffer memory");
            }
            return ppData.getByteBuffer(0, (int) size);
        }
    }

    public void unmap() {
        vkUnmapMemory(device, memory);
    }

    public static int findMemoryType(VkPhysicalDevice physical, int typeFilter, int properties) {
        try (MemoryStack stack = stackPush()) {
            VkPhysicalDeviceMemoryProperties memProperties = VkPhysicalDeviceMemoryProperties.calloc(stack);
            vkGetPhysicalDeviceMemoryProperties(physical, memProperties);

            for (int i = 0; i < memProperties.memoryTypeCount(); i++) {
                if ((typeFilter & (1 << i)) != 0 &&
                        (memProperties.memoryTypes(i).propertyFlags() & properties) == properties) {
                    return i;
                }
            }
        }
        throw new RuntimeException("Failed to find suitable memory type");
    }

    public long handle() { return buffer; }
    public long size() { return size; }

    @Override
    public void dispose() {
        if (buffer != VK_NULL_HANDLE) {
            vkDestroyBuffer(device, buffer, null);
            buffer = VK_NULL_HANDLE;
        }
        if (memory != VK_NULL_HANDLE) {
            vkFreeMemory(device, memory, null);
            memory = VK_NULL_HANDLE;
        }
    }
}

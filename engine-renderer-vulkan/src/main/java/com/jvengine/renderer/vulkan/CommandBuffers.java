package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkCommandBuffer;

import java.nio.LongBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSubmitInfo;

import static org.lwjgl.vulkan.VK10.*;

public final class CommandBuffers implements Disposable {

    private long commandPool;
    private VkCommandBuffer[] buffers;
    private final VkDevice device;

    public CommandBuffers(VkDevice device, int queueFamily, int count) {
        this.device = device;
        createPool(queueFamily);
        allocateBuffers(count);
    }

    private void createPool(int queueFamily) {
        try (MemoryStack stack = stackPush()) {
            VkCommandPoolCreateInfo poolInfo = VkCommandPoolCreateInfo.calloc(stack)
                    .sType$Default()
                    .flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT)
                    .queueFamilyIndex(queueFamily);

            LongBuffer pPool = stack.longs(0);
            if (vkCreateCommandPool(device, poolInfo, null, pPool) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create command pool");
            }
            commandPool = pPool.get(0);
        }
    }

    private void allocateBuffers(int count) {
        try (MemoryStack stack = stackPush()) {
            VkCommandBufferAllocateInfo allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType$Default()
                    .commandPool(commandPool)
                    .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandBufferCount(count);

            PointerBuffer pBuffers = stack.mallocPointer(count);
            if (vkAllocateCommandBuffers(device, allocInfo, pBuffers) != VK_SUCCESS) {
                throw new RuntimeException("Failed to allocate command buffers");
            }

            buffers = new VkCommandBuffer[count];
            for (int i = 0; i < count; i++) {
                buffers[i] = new VkCommandBuffer(pBuffers.get(i), device);
            }
        }
    }

    public VkCommandBuffer buffer(int index) {
        return buffers[index];
    }

    public long pool() {
        return commandPool;
    }

    public VkCommandBuffer beginSingleTime() {
        try (MemoryStack stack = stackPush()) {
            VkCommandBufferAllocateInfo allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType$Default()
                    .commandPool(commandPool)
                    .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandBufferCount(1);

            PointerBuffer pCmd = stack.mallocPointer(1);
            if (vkAllocateCommandBuffers(device, allocInfo, pCmd) != VK_SUCCESS) {
                throw new RuntimeException("Failed to allocate single-time command buffer");
            }
            VkCommandBuffer cmd = new VkCommandBuffer(pCmd.get(0), device);

            VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack)
                    .sType$Default()
                    .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
            vkBeginCommandBuffer(cmd, beginInfo);

            return cmd;
        }
    }

    public void endSingleTime(VkCommandBuffer cmd, VkQueue queue) {
        try (MemoryStack stack = stackPush()) {
            vkEndCommandBuffer(cmd);

            VkSubmitInfo submitInfo = VkSubmitInfo.calloc(stack)
                    .sType$Default()
                    .pCommandBuffers(stack.pointers(cmd));

            vkQueueSubmit(queue, submitInfo, VK_NULL_HANDLE);
            vkQueueWaitIdle(queue);

            vkFreeCommandBuffers(device, commandPool, cmd);
        }
    }

    @Override
    public void dispose() {
        vkDestroyCommandPool(device, commandPool, null);
    }
}

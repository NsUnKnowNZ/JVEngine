package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkFenceCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;

import java.nio.LongBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;

public final class SyncObjects implements Disposable {

    static final int MAX_FRAMES_IN_FLIGHT = 2;

    private final long[] imageAvailableSemaphores;
    private final long[] renderFinishedSemaphores;
    private final long[] inFlightFences;
    private final VkDevice device;

    public SyncObjects(VkDevice device, int imageCount) {
        this.device = device;
        this.imageAvailableSemaphores = new long[MAX_FRAMES_IN_FLIGHT];
        this.renderFinishedSemaphores = new long[imageCount];
        this.inFlightFences = new long[MAX_FRAMES_IN_FLIGHT];
        create();
    }

    private void create() {
        try (MemoryStack stack = stackPush()) {
            VkSemaphoreCreateInfo semaphoreInfo = VkSemaphoreCreateInfo.calloc(stack)
                    .sType$Default();

            VkFenceCreateInfo fenceInfo = VkFenceCreateInfo.calloc(stack)
                    .sType$Default()
                    .flags(VK_FENCE_CREATE_SIGNALED_BIT);

            LongBuffer pHandle = stack.longs(0);

            for (int i = 0; i < MAX_FRAMES_IN_FLIGHT; i++) {
                if (vkCreateSemaphore(device, semaphoreInfo, null, pHandle) != VK_SUCCESS) {
                    throw new RuntimeException("Failed to create semaphore");
                }
                imageAvailableSemaphores[i] = pHandle.get(0);

                if (vkCreateFence(device, fenceInfo, null, pHandle) != VK_SUCCESS) {
                    throw new RuntimeException("Failed to create fence");
                }
                inFlightFences[i] = pHandle.get(0);
            }

            for (int i = 0; i < renderFinishedSemaphores.length; i++) {
                if (vkCreateSemaphore(device, semaphoreInfo, null, pHandle) != VK_SUCCESS) {
                    throw new RuntimeException("Failed to create semaphore");
                }
                renderFinishedSemaphores[i] = pHandle.get(0);
            }
        }
    }

    public long imageAvailableSemaphore(int frame) { return imageAvailableSemaphores[frame]; }
    public long renderFinishedSemaphore(int imageIndex) { return renderFinishedSemaphores[imageIndex]; }
    public long inFlightFence(int frame) { return inFlightFences[frame]; }

    @Override
    public void dispose() {
        for (int i = 0; i < MAX_FRAMES_IN_FLIGHT; i++) {
            vkDestroySemaphore(device, imageAvailableSemaphores[i], null);
            vkDestroyFence(device, inFlightFences[i], null);
        }
        for (long sem : renderFinishedSemaphores) {
            vkDestroySemaphore(device, sem, null);
        }
    }
}

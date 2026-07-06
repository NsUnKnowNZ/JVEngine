package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.LongBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.VK10.*;

public final class DepthBuffer implements Disposable {

    private final VkDevice device;
    private long image;
    private long memory;
    private long imageView;
    private final int format;

    public DepthBuffer(VkDevice device, VkPhysicalDevice physical,
                       CommandBuffers cmdBuffers, VkQueue queue,
                       int width, int height) {
        this.device = device;
        this.format = findDepthFormat(physical);
        createImage(physical, width, height);
        createImageView();
        transitionLayout(cmdBuffers, queue);
    }

    public static int findDepthFormat(VkPhysicalDevice physical) {
        int[] candidates = {
                VK_FORMAT_D32_SFLOAT,
                VK_FORMAT_D32_SFLOAT_S8_UINT,
                VK_FORMAT_D24_UNORM_S8_UINT
        };
        try (MemoryStack stack = stackPush()) {
            VkFormatProperties props = VkFormatProperties.calloc(stack);
            for (int fmt : candidates) {
                vkGetPhysicalDeviceFormatProperties(physical, fmt, props);
                if ((props.optimalTilingFeatures() & VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT) != 0) {
                    return fmt;
                }
            }
        }
        throw new RuntimeException("No supported depth format found");
    }

    private void createImage(VkPhysicalDevice physical, int width, int height) {
        try (MemoryStack stack = stackPush()) {
            VkImageCreateInfo imageInfo = VkImageCreateInfo.calloc(stack)
                    .sType$Default()
                    .imageType(VK_IMAGE_TYPE_2D)
                    .format(format)
                    .mipLevels(1)
                    .arrayLayers(1)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK_IMAGE_TILING_OPTIMAL)
                    .usage(VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT)
                    .sharingMode(VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED);
            imageInfo.extent()
                    .width(width)
                    .height(height)
                    .depth(1);

            LongBuffer pImage = stack.longs(0);
            if (vkCreateImage(device, imageInfo, null, pImage) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create depth image");
            }
            image = pImage.get(0);

            VkMemoryRequirements memReqs = VkMemoryRequirements.calloc(stack);
            vkGetImageMemoryRequirements(device, image, memReqs);

            VkMemoryAllocateInfo allocInfo = VkMemoryAllocateInfo.calloc(stack)
                    .sType$Default()
                    .allocationSize(memReqs.size())
                    .memoryTypeIndex(VulkanBuffer.findMemoryType(
                            physical, memReqs.memoryTypeBits(), VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT));

            LongBuffer pMemory = stack.longs(0);
            if (vkAllocateMemory(device, allocInfo, null, pMemory) != VK_SUCCESS) {
                throw new RuntimeException("Failed to allocate depth image memory");
            }
            memory = pMemory.get(0);

            vkBindImageMemory(device, image, memory, 0);
        }
    }

    private void createImageView() {
        try (MemoryStack stack = stackPush()) {
            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType$Default()
                    .image(image)
                    .viewType(VK_IMAGE_VIEW_TYPE_2D)
                    .format(format);
            viewInfo.subresourceRange()
                    .aspectMask(VK_IMAGE_ASPECT_DEPTH_BIT)
                    .baseMipLevel(0)
                    .levelCount(1)
                    .baseArrayLayer(0)
                    .layerCount(1);

            LongBuffer pView = stack.longs(0);
            if (vkCreateImageView(device, viewInfo, null, pView) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create depth image view");
            }
            imageView = pView.get(0);
        }
    }

    private void transitionLayout(CommandBuffers cmdBuffers, VkQueue queue) {
        VkCommandBuffer cmd = cmdBuffers.beginSingleTime();
        try (MemoryStack stack = stackPush()) {
            int aspectMask = VK_IMAGE_ASPECT_DEPTH_BIT;
            if (format == VK_FORMAT_D32_SFLOAT_S8_UINT || format == VK_FORMAT_D24_UNORM_S8_UINT) {
                aspectMask |= VK_IMAGE_ASPECT_STENCIL_BIT;
            }

            VkImageMemoryBarrier.Buffer barrier = VkImageMemoryBarrier.calloc(1, stack)
                    .sType$Default()
                    .oldLayout(VK_IMAGE_LAYOUT_UNDEFINED)
                    .newLayout(VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
                    .srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .image(image)
                    .srcAccessMask(0)
                    .dstAccessMask(VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT | VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT);
            barrier.subresourceRange()
                    .aspectMask(aspectMask)
                    .baseMipLevel(0)
                    .levelCount(1)
                    .baseArrayLayer(0)
                    .layerCount(1);

            vkCmdPipelineBarrier(cmd,
                    VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,
                    VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT,
                    0, null, null, barrier);
        }
        cmdBuffers.endSingleTime(cmd, queue);
    }

    public long imageView() { return imageView; }
    public int format() { return format; }

    @Override
    public void dispose() {
        if (imageView != VK_NULL_HANDLE) {
            vkDestroyImageView(device, imageView, null);
        }
        if (image != VK_NULL_HANDLE) {
            vkDestroyImage(device, image, null);
        }
        if (memory != VK_NULL_HANDLE) {
            vkFreeMemory(device, memory, null);
        }
    }
}

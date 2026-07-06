package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;

import static org.lwjgl.stb.STBImage.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.vulkan.VK10.*;

public final class Texture implements Disposable {

    private static final Logger LOG = Logger.create(Texture.class);

    private final VkDevice device;
    private long image;
    private long imageMemory;
    private long imageView;
    private long sampler;
    private int mipLevels = 1;

    private Texture(VkDevice device) {
        this.device = device;
    }

    static int calculateMipLevels(int width, int height) {
        return (int) (Math.floor(Math.log(Math.max(width, height)) / Math.log(2)) + 1);
    }

    public static Texture createFromFile(VkDevice device, VkPhysicalDevice physical,
                                         CommandBuffers cmdBuffers, VkQueue queue,
                                         String filePath) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);
            IntBuffer pChannels = stack.mallocInt(1);

            ByteBuffer pixels = stbi_load(filePath, pWidth, pHeight, pChannels, STBI_rgb_alpha);
            if (pixels == null) {
                throw new RuntimeException("Failed to load texture: " + stbi_failure_reason());
            }

            int width = pWidth.get(0);
            int height = pHeight.get(0);
            LOG.info("Loaded texture: {}x{} from {}", width, height, filePath);

            Texture tex = createFromPixels(device, physical, cmdBuffers, queue, pixels, width, height);
            stbi_image_free(pixels);
            return tex;
        }
    }

    public static Texture createWhite(VkDevice device, VkPhysicalDevice physical,
                                      CommandBuffers cmdBuffers, VkQueue queue) {
        ByteBuffer pixel = memAlloc(4);
        pixel.put((byte) 0xFF).put((byte) 0xFF).put((byte) 0xFF).put((byte) 0xFF);
        pixel.flip();

        Texture tex = createFromPixels(device, physical, cmdBuffers, queue, pixel, 1, 1);
        memFree(pixel);
        return tex;
    }

    public static Texture createCheckerboard(VkDevice device, VkPhysicalDevice physical,
                                             CommandBuffers cmdBuffers, VkQueue queue) {
        int size = 64;
        int cellSize = 8;
        ByteBuffer pixels = memAlloc(size * size * 4);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean white = ((x / cellSize) + (y / cellSize)) % 2 == 0;
                byte c = white ? (byte) 0xFF : (byte) 0x99;
                pixels.put(c).put(c).put(c).put((byte) 0xFF);
            }
        }
        pixels.flip();

        Texture tex = createFromPixels(device, physical, cmdBuffers, queue, pixels, size, size);
        memFree(pixels);
        return tex;
    }

    public static Texture createFromPixels(VkDevice device, VkPhysicalDevice physical,
                                            CommandBuffers cmdBuffers, VkQueue queue,
                                            ByteBuffer pixels, int width, int height) {
        Texture tex = new Texture(device);
        tex.mipLevels = calculateMipLevels(width, height);
        long imageSize = (long) width * height * 4;

        VulkanBuffer staging = VulkanBuffer.create(device, physical, imageSize,
                VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);

        ByteBuffer mapped = staging.map();
        mapped.put(pixels);
        pixels.rewind();
        staging.unmap();

        tex.createImage(physical, width, height);
        tex.transitionLayout(cmdBuffers, queue, VK_IMAGE_LAYOUT_UNDEFINED,
                VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 0, tex.mipLevels);
        tex.copyBufferToImage(cmdBuffers, queue, staging.handle(), width, height);

        staging.dispose();

        tex.generateMipmaps(cmdBuffers, queue, physical, width, height);

        tex.createImageView();
        tex.createSampler(physical);
        return tex;
    }

    private void createImage(VkPhysicalDevice physical, int width, int height) {
        try (MemoryStack stack = stackPush()) {
            VkImageCreateInfo imageInfo = VkImageCreateInfo.calloc(stack)
                    .sType$Default()
                    .imageType(VK_IMAGE_TYPE_2D)
                    .format(VK_FORMAT_R8G8B8A8_SRGB)
                    .mipLevels(mipLevels)
                    .arrayLayers(1)
                    .samples(VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK_IMAGE_TILING_OPTIMAL)
                    .usage(VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_SAMPLED_BIT)
                    .sharingMode(VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK_IMAGE_LAYOUT_UNDEFINED);
            imageInfo.extent().width(width).height(height).depth(1);

            LongBuffer pImage = stack.longs(0);
            if (vkCreateImage(device, imageInfo, null, pImage) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create texture image");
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
                throw new RuntimeException("Failed to allocate texture image memory");
            }
            imageMemory = pMemory.get(0);

            vkBindImageMemory(device, image, imageMemory, 0);
        }
    }

    private void transitionLayout(CommandBuffers cmdBuffers, VkQueue queue,
                                   int oldLayout, int newLayout,
                                   int baseMipLevel, int levelCount) {
        VkCommandBuffer cmd = cmdBuffers.beginSingleTime();
        try (MemoryStack stack = stackPush()) {
            int srcAccess, dstAccess, srcStage, dstStage;

            if (oldLayout == VK_IMAGE_LAYOUT_UNDEFINED && newLayout == VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL) {
                srcAccess = 0;
                dstAccess = VK_ACCESS_TRANSFER_WRITE_BIT;
                srcStage = VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT;
                dstStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
            } else if (oldLayout == VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL && newLayout == VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL) {
                srcAccess = VK_ACCESS_TRANSFER_WRITE_BIT;
                dstAccess = VK_ACCESS_SHADER_READ_BIT;
                srcStage = VK_PIPELINE_STAGE_TRANSFER_BIT;
                dstStage = VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT;
            } else {
                throw new RuntimeException("Unsupported layout transition: " + oldLayout + " -> " + newLayout);
            }

            VkImageMemoryBarrier.Buffer barrier = VkImageMemoryBarrier.calloc(1, stack)
                    .sType$Default()
                    .oldLayout(oldLayout)
                    .newLayout(newLayout)
                    .srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .image(image)
                    .srcAccessMask(srcAccess)
                    .dstAccessMask(dstAccess);
            barrier.subresourceRange()
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                    .baseMipLevel(baseMipLevel)
                    .levelCount(levelCount)
                    .baseArrayLayer(0)
                    .layerCount(1);

            vkCmdPipelineBarrier(cmd, srcStage, dstStage, 0, null, null, barrier);
        }
        cmdBuffers.endSingleTime(cmd, queue);
    }

    private void generateMipmaps(CommandBuffers cmdBuffers, VkQueue queue,
                                  VkPhysicalDevice physical, int width, int height) {
        if (mipLevels <= 1) {
            transitionLayout(cmdBuffers, queue, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                    VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1);
            return;
        }

        try (MemoryStack stack = stackPush()) {
            VkFormatProperties formatProps = VkFormatProperties.calloc(stack);
            vkGetPhysicalDeviceFormatProperties(physical, VK_FORMAT_R8G8B8A8_SRGB, formatProps);
            if ((formatProps.optimalTilingFeatures() & VK_FORMAT_FEATURE_SAMPLED_IMAGE_FILTER_LINEAR_BIT) == 0) {
                transitionLayout(cmdBuffers, queue, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                        VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, mipLevels);
                mipLevels = 1;
                return;
            }
        }

        VkCommandBuffer cmd = cmdBuffers.beginSingleTime();
        try (MemoryStack stack = stackPush()) {
            VkImageMemoryBarrier.Buffer barrier = VkImageMemoryBarrier.calloc(1, stack)
                    .sType$Default()
                    .srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                    .image(image);
            barrier.subresourceRange()
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                    .levelCount(1)
                    .baseArrayLayer(0)
                    .layerCount(1);

            int mipW = width, mipH = height;

            for (int i = 1; i < mipLevels; i++) {
                barrier.subresourceRange().baseMipLevel(i - 1);
                barrier.oldLayout(VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                        .newLayout(VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
                        .srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT)
                        .dstAccessMask(VK_ACCESS_TRANSFER_READ_BIT);

                vkCmdPipelineBarrier(cmd,
                        VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
                        0, null, null, barrier);

                int nextW = Math.max(1, mipW / 2);
                int nextH = Math.max(1, mipH / 2);

                VkImageBlit.Buffer blit = VkImageBlit.calloc(1, stack);
                blit.srcOffsets(0).set(0, 0, 0);
                blit.srcOffsets(1).set(mipW, mipH, 1);
                blit.srcSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(i - 1)
                        .baseArrayLayer(0)
                        .layerCount(1);
                blit.dstOffsets(0).set(0, 0, 0);
                blit.dstOffsets(1).set(nextW, nextH, 1);
                blit.dstSubresource()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .mipLevel(i)
                        .baseArrayLayer(0)
                        .layerCount(1);

                vkCmdBlitImage(cmd,
                        image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                        image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                        blit, VK_FILTER_LINEAR);

                barrier.oldLayout(VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
                        .newLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
                        .srcAccessMask(VK_ACCESS_TRANSFER_READ_BIT)
                        .dstAccessMask(VK_ACCESS_SHADER_READ_BIT);

                vkCmdPipelineBarrier(cmd,
                        VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT,
                        0, null, null, barrier);

                mipW = nextW;
                mipH = nextH;
            }

            barrier.subresourceRange().baseMipLevel(mipLevels - 1);
            barrier.oldLayout(VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                    .newLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
                    .srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT)
                    .dstAccessMask(VK_ACCESS_SHADER_READ_BIT);

            vkCmdPipelineBarrier(cmd,
                    VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT,
                    0, null, null, barrier);
        }
        cmdBuffers.endSingleTime(cmd, queue);
    }

    private void copyBufferToImage(CommandBuffers cmdBuffers, VkQueue queue,
                                   long buffer, int width, int height) {
        VkCommandBuffer cmd = cmdBuffers.beginSingleTime();
        try (MemoryStack stack = stackPush()) {
            VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack)
                    .bufferOffset(0)
                    .bufferRowLength(0)
                    .bufferImageHeight(0);
            region.imageSubresource()
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                    .mipLevel(0)
                    .baseArrayLayer(0)
                    .layerCount(1);
            region.imageOffset().set(0, 0, 0);
            region.imageExtent().set(width, height, 1);

            vkCmdCopyBufferToImage(cmd, buffer, image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region);
        }
        cmdBuffers.endSingleTime(cmd, queue);
    }

    private void createImageView() {
        try (MemoryStack stack = stackPush()) {
            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType$Default()
                    .image(image)
                    .viewType(VK_IMAGE_VIEW_TYPE_2D)
                    .format(VK_FORMAT_R8G8B8A8_SRGB);
            viewInfo.subresourceRange()
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                    .baseMipLevel(0)
                    .levelCount(mipLevels)
                    .baseArrayLayer(0)
                    .layerCount(1);

            LongBuffer pView = stack.longs(0);
            if (vkCreateImageView(device, viewInfo, null, pView) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create texture image view");
            }
            imageView = pView.get(0);
        }
    }

    private void createSampler(VkPhysicalDevice physical) {
        try (MemoryStack stack = stackPush()) {
            VkPhysicalDeviceProperties props = VkPhysicalDeviceProperties.calloc(stack);
            vkGetPhysicalDeviceProperties(physical, props);
            float maxAniso = Math.min(props.limits().maxSamplerAnisotropy(), 16.0f);

            VkSamplerCreateInfo samplerInfo = VkSamplerCreateInfo.calloc(stack)
                    .sType$Default()
                    .magFilter(VK_FILTER_LINEAR)
                    .minFilter(VK_FILTER_LINEAR)
                    .addressModeU(VK_SAMPLER_ADDRESS_MODE_REPEAT)
                    .addressModeV(VK_SAMPLER_ADDRESS_MODE_REPEAT)
                    .addressModeW(VK_SAMPLER_ADDRESS_MODE_REPEAT)
                    .anisotropyEnable(mipLevels > 1)
                    .maxAnisotropy(maxAniso)
                    .borderColor(VK_BORDER_COLOR_INT_OPAQUE_BLACK)
                    .unnormalizedCoordinates(false)
                    .compareEnable(false)
                    .compareOp(VK_COMPARE_OP_ALWAYS)
                    .mipmapMode(VK_SAMPLER_MIPMAP_MODE_LINEAR)
                    .mipLodBias(0.0f)
                    .minLod(0.0f)
                    .maxLod((float) mipLevels);

            LongBuffer pSampler = stack.longs(0);
            if (vkCreateSampler(device, samplerInfo, null, pSampler) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create texture sampler");
            }
            sampler = pSampler.get(0);
        }
    }

    public long imageView() { return imageView; }
    public long sampler() { return sampler; }

    @Override
    public void dispose() {
        if (sampler != VK_NULL_HANDLE) {
            vkDestroySampler(device, sampler, null);
        }
        if (imageView != VK_NULL_HANDLE) {
            vkDestroyImageView(device, imageView, null);
        }
        if (image != VK_NULL_HANDLE) {
            vkDestroyImage(device, image, null);
        }
        if (imageMemory != VK_NULL_HANDLE) {
            vkFreeMemory(device, imageMemory, null);
        }
    }
}

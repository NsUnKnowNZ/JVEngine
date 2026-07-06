package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.IntBuffer;
import java.nio.LongBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRSurface.*;
import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;

public final class Swapchain implements Disposable {

    private static final Logger LOG = Logger.create(Swapchain.class);

    private long swapchain = VK_NULL_HANDLE;
    private long[] imageViews;
    private int imageFormat;
    private int width;
    private int height;
    private int imageCount;

    private final VkDevice device;
    private final VkPhysicalDevice physicalDevice;
    private final long surface;
    private final Window window;
    private final int graphicsFamily;
    private final int presentFamily;

    public Swapchain(VulkanDevice vulkanDevice, long surface, Window window) {
        this.device = vulkanDevice.logical();
        this.physicalDevice = vulkanDevice.physical();
        this.surface = surface;
        this.window = window;
        this.graphicsFamily = vulkanDevice.graphicsQueueFamily();
        this.presentFamily = vulkanDevice.presentQueueFamily();
        create();
    }

    void create() {
        try (MemoryStack stack = stackPush()) {
            VkSurfaceCapabilitiesKHR capabilities = VkSurfaceCapabilitiesKHR.calloc(stack);
            vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physicalDevice, surface, capabilities);

            VkSurfaceFormatKHR surfaceFormat = chooseSurfaceFormat(stack);
            int presentMode = choosePresentMode(stack);
            chooseExtent(capabilities);

            int minImages = capabilities.minImageCount() + 1;
            if (capabilities.maxImageCount() > 0 && minImages > capabilities.maxImageCount()) {
                minImages = capabilities.maxImageCount();
            }

            VkSwapchainCreateInfoKHR createInfo = VkSwapchainCreateInfoKHR.calloc(stack)
                    .sType$Default()
                    .surface(surface)
                    .minImageCount(minImages)
                    .imageFormat(surfaceFormat.format())
                    .imageColorSpace(surfaceFormat.colorSpace())
                    .imageArrayLayers(1)
                    .imageUsage(VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT)
                    .preTransform(capabilities.currentTransform())
                    .compositeAlpha(VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR)
                    .presentMode(presentMode)
                    .clipped(true)
                    .oldSwapchain(swapchain);

            createInfo.imageExtent().set(width, height);

            if (graphicsFamily != presentFamily) {
                createInfo.imageSharingMode(VK_SHARING_MODE_CONCURRENT)
                        .pQueueFamilyIndices(stack.ints(graphicsFamily, presentFamily));
            } else {
                createInfo.imageSharingMode(VK_SHARING_MODE_EXCLUSIVE);
            }

            imageFormat = surfaceFormat.format();

            LongBuffer pSwapchain = stack.longs(0);
            if (vkCreateSwapchainKHR(device, createInfo, null, pSwapchain) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create swapchain");
            }

            long oldSwapchain = swapchain;
            swapchain = pSwapchain.get(0);
            if (oldSwapchain != VK_NULL_HANDLE) {
                vkDestroySwapchainKHR(device, oldSwapchain, null);
            }

            IntBuffer pCount = stack.ints(0);
            vkGetSwapchainImagesKHR(device, swapchain, pCount, null);
            imageCount = pCount.get(0);
            LongBuffer pImages = stack.mallocLong(imageCount);
            vkGetSwapchainImagesKHR(device, swapchain, pCount, pImages);

            imageViews = new long[imageCount];
            for (int i = 0; i < imageCount; i++) {
                VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                        .sType$Default()
                        .image(pImages.get(i))
                        .viewType(VK_IMAGE_VIEW_TYPE_2D)
                        .format(imageFormat);
                viewInfo.components()
                        .r(VK_COMPONENT_SWIZZLE_IDENTITY)
                        .g(VK_COMPONENT_SWIZZLE_IDENTITY)
                        .b(VK_COMPONENT_SWIZZLE_IDENTITY)
                        .a(VK_COMPONENT_SWIZZLE_IDENTITY);
                viewInfo.subresourceRange()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .baseMipLevel(0)
                        .levelCount(1)
                        .baseArrayLayer(0)
                        .layerCount(1);

                LongBuffer pView = stack.longs(0);
                if (vkCreateImageView(device, viewInfo, null, pView) != VK_SUCCESS) {
                    throw new RuntimeException("Failed to create image view");
                }
                imageViews[i] = pView.get(0);
            }

            LOG.info("Swapchain created ({}x{}, {} images)", width, height, imageCount);
        }
    }

    private VkSurfaceFormatKHR chooseSurfaceFormat(MemoryStack stack) {
        IntBuffer formatCount = stack.ints(0);
        vkGetPhysicalDeviceSurfaceFormatsKHR(physicalDevice, surface, formatCount, null);
        VkSurfaceFormatKHR.Buffer formats = VkSurfaceFormatKHR.calloc(formatCount.get(0), stack);
        vkGetPhysicalDeviceSurfaceFormatsKHR(physicalDevice, surface, formatCount, formats);

        for (int i = 0; i < formats.capacity(); i++) {
            VkSurfaceFormatKHR fmt = formats.get(i);
            if (fmt.format() == VK_FORMAT_B8G8R8A8_SRGB &&
                    fmt.colorSpace() == VK_COLOR_SPACE_SRGB_NONLINEAR_KHR) {
                return fmt;
            }
        }
        return formats.get(0);
    }

    private int choosePresentMode(MemoryStack stack) {
        IntBuffer modeCount = stack.ints(0);
        vkGetPhysicalDeviceSurfacePresentModesKHR(physicalDevice, surface, modeCount, null);
        IntBuffer modes = stack.mallocInt(modeCount.get(0));
        vkGetPhysicalDeviceSurfacePresentModesKHR(physicalDevice, surface, modeCount, modes);

        for (int i = 0; i < modes.capacity(); i++) {
            if (modes.get(i) == VK_PRESENT_MODE_MAILBOX_KHR) {
                return VK_PRESENT_MODE_MAILBOX_KHR;
            }
        }
        return VK_PRESENT_MODE_FIFO_KHR;
    }

    private void chooseExtent(VkSurfaceCapabilitiesKHR capabilities) {
        if (capabilities.currentExtent().width() != 0xFFFFFFFF) {
            width = capabilities.currentExtent().width();
            height = capabilities.currentExtent().height();
        } else {
            width = Math.clamp(window.width(),
                    capabilities.minImageExtent().width(),
                    capabilities.maxImageExtent().width());
            height = Math.clamp(window.height(),
                    capabilities.minImageExtent().height(),
                    capabilities.maxImageExtent().height());
        }
    }

    void destroyImageViews() {
        if (imageViews != null) {
            for (long view : imageViews) {
                vkDestroyImageView(device, view, null);
            }
        }
    }

    public long handle() { return swapchain; }
    public long imageView(int index) { return imageViews[index]; }
    public int imageFormat() { return imageFormat; }
    public int width() { return width; }
    public int height() { return height; }
    public int imageCount() { return imageCount; }

    @Override
    public void dispose() {
        destroyImageViews();
        vkDestroySwapchainKHR(device, swapchain, null);
    }
}

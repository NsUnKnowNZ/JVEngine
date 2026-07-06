package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.IntBuffer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRSurface.vkGetPhysicalDeviceSurfaceSupportKHR;
import static org.lwjgl.vulkan.KHRSwapchain.VK_KHR_SWAPCHAIN_EXTENSION_NAME;
import static org.lwjgl.vulkan.VK10.*;

public final class VulkanDevice implements Disposable {

    private static final Logger LOG = Logger.create(VulkanDevice.class);

    private VkPhysicalDevice physicalDevice;
    private VkDevice device;
    private VkQueue graphicsQueue;
    private VkQueue presentQueue;
    private int graphicsQueueFamily = -1;
    private int presentQueueFamily = -1;

    public VulkanDevice(VulkanInstance instance, long surface) {
        pickPhysicalDevice(instance, surface);
        createLogicalDevice();
    }

    private void pickPhysicalDevice(VulkanInstance instance, long surface) {
        try (MemoryStack stack = stackPush()) {
            IntBuffer deviceCount = stack.ints(0);
            vkEnumeratePhysicalDevices(instance.handle(), deviceCount, null);

            if (deviceCount.get(0) == 0) {
                throw new RuntimeException("No Vulkan-capable GPU found");
            }

            PointerBuffer devices = stack.mallocPointer(deviceCount.get(0));
            vkEnumeratePhysicalDevices(instance.handle(), deviceCount, devices);

            for (int i = 0; i < deviceCount.get(0); i++) {
                VkPhysicalDevice candidate = new VkPhysicalDevice(devices.get(i), instance.handle());
                if (isDeviceSuitable(candidate, surface, stack)) {
                    physicalDevice = candidate;
                    findQueueFamilies(physicalDevice, surface, stack);

                    VkPhysicalDeviceProperties props = VkPhysicalDeviceProperties.calloc(stack);
                    vkGetPhysicalDeviceProperties(physicalDevice, props);
                    LOG.info("Selected GPU: {}", props.deviceNameString());
                    return;
                }
            }

            throw new RuntimeException("No suitable GPU found");
        }
    }

    private boolean isDeviceSuitable(VkPhysicalDevice device, long surface, MemoryStack stack) {
        boolean hasGraphics = false;
        boolean hasPresent = false;

        IntBuffer queueFamilyCount = stack.ints(0);
        vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, null);
        VkQueueFamilyProperties.Buffer queueFamilies =
                VkQueueFamilyProperties.calloc(queueFamilyCount.get(0), stack);
        vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, queueFamilies);

        IntBuffer presentSupport = stack.ints(0);
        for (int i = 0; i < queueFamilyCount.get(0); i++) {
            if ((queueFamilies.get(i).queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0) {
                hasGraphics = true;
            }
            vkGetPhysicalDeviceSurfaceSupportKHR(device, i, surface, presentSupport);
            if (presentSupport.get(0) == VK_TRUE) {
                hasPresent = true;
            }
            if (hasGraphics && hasPresent) {
                break;
            }
        }

        if (!hasGraphics || !hasPresent) {
            return false;
        }

        IntBuffer extensionCount = stack.ints(0);
        vkEnumerateDeviceExtensionProperties(device, (String) null, extensionCount, null);
        VkExtensionProperties.Buffer extensions =
                VkExtensionProperties.calloc(extensionCount.get(0), stack);
        vkEnumerateDeviceExtensionProperties(device, (String) null, extensionCount, extensions);

        for (int i = 0; i < extensionCount.get(0); i++) {
            if (VK_KHR_SWAPCHAIN_EXTENSION_NAME.equals(extensions.get(i).extensionNameString())) {
                return true;
            }
        }
        return false;
    }

    private void findQueueFamilies(VkPhysicalDevice device, long surface, MemoryStack stack) {
        IntBuffer queueFamilyCount = stack.ints(0);
        vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, null);
        VkQueueFamilyProperties.Buffer queueFamilies =
                VkQueueFamilyProperties.calloc(queueFamilyCount.get(0), stack);
        vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, queueFamilies);

        IntBuffer presentSupport = stack.ints(0);
        for (int i = 0; i < queueFamilyCount.get(0); i++) {
            if (graphicsQueueFamily < 0 &&
                    (queueFamilies.get(i).queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0) {
                graphicsQueueFamily = i;
            }
            vkGetPhysicalDeviceSurfaceSupportKHR(device, i, surface, presentSupport);
            if (presentQueueFamily < 0 && presentSupport.get(0) == VK_TRUE) {
                presentQueueFamily = i;
            }
            if (graphicsQueueFamily >= 0 && presentQueueFamily >= 0) {
                break;
            }
        }
    }

    private void createLogicalDevice() {
        try (MemoryStack stack = stackPush()) {
            int[] uniqueFamilies = graphicsQueueFamily == presentQueueFamily
                    ? new int[]{graphicsQueueFamily}
                    : new int[]{graphicsQueueFamily, presentQueueFamily};

            VkDeviceQueueCreateInfo.Buffer queueCreateInfos =
                    VkDeviceQueueCreateInfo.calloc(uniqueFamilies.length, stack);

            for (int i = 0; i < uniqueFamilies.length; i++) {
                queueCreateInfos.get(i)
                        .sType$Default()
                        .queueFamilyIndex(uniqueFamilies[i])
                        .pQueuePriorities(stack.floats(1.0f));
            }

            VkPhysicalDeviceFeatures features = VkPhysicalDeviceFeatures.calloc(stack)
                    .samplerAnisotropy(true);

            VkDeviceCreateInfo createInfo = VkDeviceCreateInfo.calloc(stack)
                    .sType$Default()
                    .pQueueCreateInfos(queueCreateInfos)
                    .pEnabledFeatures(features)
                    .ppEnabledExtensionNames(stack.pointers(
                            stack.UTF8(VK_KHR_SWAPCHAIN_EXTENSION_NAME)));

            PointerBuffer pDevice = stack.mallocPointer(1);
            if (vkCreateDevice(physicalDevice, createInfo, null, pDevice) != VK_SUCCESS) {
                throw new RuntimeException("Failed to create logical device");
            }

            device = new VkDevice(pDevice.get(0), physicalDevice, createInfo);

            PointerBuffer pQueue = stack.mallocPointer(1);
            vkGetDeviceQueue(device, graphicsQueueFamily, 0, pQueue);
            graphicsQueue = new VkQueue(pQueue.get(0), device);

            vkGetDeviceQueue(device, presentQueueFamily, 0, pQueue);
            presentQueue = new VkQueue(pQueue.get(0), device);

            LOG.info("Logical device created (graphics={}, present={})",
                    graphicsQueueFamily, presentQueueFamily);
        }
    }

    public VkPhysicalDevice physical() { return physicalDevice; }
    public VkDevice logical() { return device; }
    public VkQueue graphicsQueue() { return graphicsQueue; }
    public VkQueue presentQueue() { return presentQueue; }
    public int graphicsQueueFamily() { return graphicsQueueFamily; }
    public int presentQueueFamily() { return presentQueueFamily; }

    @Override
    public void dispose() {
        vkDestroyDevice(device, null);
        LOG.info("Logical device destroyed");
    }
}

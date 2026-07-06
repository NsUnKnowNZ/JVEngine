package com.jvengine.renderer.vulkan;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.IntBuffer;
import java.nio.LongBuffer;

import static org.lwjgl.glfw.GLFWVulkan.glfwGetRequiredInstanceExtensions;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.EXTDebugUtils.*;
import static org.lwjgl.vulkan.VK10.*;

public final class VulkanInstance implements Disposable {

    private static final Logger LOG = Logger.create(VulkanInstance.class);
    private static final String VALIDATION_LAYER = "VK_LAYER_KHRONOS_validation";

    private final VkInstance instance;
    private final boolean debug;
    private long debugMessenger = VK_NULL_HANDLE;
    private VkDebugUtilsMessengerCallbackEXT debugCallback;

    public VulkanInstance(boolean debug) {
        this.debug = debug;
        this.instance = createInstance();
        if (debug) {
            setupDebugMessenger();
        }
    }

    private VkInstance createInstance() {
        try (MemoryStack stack = stackPush()) {
            VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                    .sType$Default()
                    .pApplicationName(stack.UTF8("JVEngine"))
                    .applicationVersion(VK_MAKE_VERSION(0, 1, 0))
                    .pEngineName(stack.UTF8("JVEngine"))
                    .engineVersion(VK_MAKE_VERSION(0, 1, 0))
                    .apiVersion(VK_API_VERSION_1_0);

            PointerBuffer glfwExtensions = glfwGetRequiredInstanceExtensions();
            if (glfwExtensions == null) {
                throw new RuntimeException("Failed to get required GLFW Vulkan extensions");
            }

            PointerBuffer extensions;
            PointerBuffer layers = null;

            if (debug && checkValidationLayerSupport(stack)) {
                extensions = stack.mallocPointer(glfwExtensions.capacity() + 1);
                extensions.put(glfwExtensions);
                extensions.put(stack.UTF8(VK_EXT_DEBUG_UTILS_EXTENSION_NAME));
                extensions.flip();
                layers = stack.pointers(stack.UTF8(VALIDATION_LAYER));
                LOG.info("Vulkan validation layers enabled");
            } else {
                extensions = glfwExtensions;
                if (debug) {
                    LOG.warn("Validation layers requested but not available");
                }
            }

            VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                    .sType$Default()
                    .pApplicationInfo(appInfo)
                    .ppEnabledExtensionNames(extensions)
                    .ppEnabledLayerNames(layers);

            PointerBuffer pInstance = stack.mallocPointer(1);
            int result = vkCreateInstance(createInfo, null, pInstance);
            if (result != VK_SUCCESS) {
                throw new RuntimeException("Failed to create Vulkan instance: " + result);
            }

            VkInstance inst = new VkInstance(pInstance.get(0), createInfo);
            LOG.info("Vulkan instance created");
            return inst;
        }
    }

    private boolean checkValidationLayerSupport(MemoryStack stack) {
        IntBuffer layerCount = stack.ints(0);
        vkEnumerateInstanceLayerProperties(layerCount, null);

        VkLayerProperties.Buffer layers = VkLayerProperties.calloc(layerCount.get(0), stack);
        vkEnumerateInstanceLayerProperties(layerCount, layers);

        for (int i = 0; i < layers.capacity(); i++) {
            if (VALIDATION_LAYER.equals(layers.get(i).layerNameString())) {
                return true;
            }
        }
        return false;
    }

    private void setupDebugMessenger() {
        try (MemoryStack stack = stackPush()) {
            debugCallback = VkDebugUtilsMessengerCallbackEXT.create(
                    (severity, types, pCallbackData, pUserData) -> {
                        VkDebugUtilsMessengerCallbackDataEXT data =
                                VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData);
                        if ((severity & VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT) != 0) {
                            LOG.error("Vulkan: {}", data.pMessageString());
                        } else {
                            LOG.warn("Vulkan: {}", data.pMessageString());
                        }
                        return VK_FALSE;
                    });

            VkDebugUtilsMessengerCreateInfoEXT createInfo = VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
                    .sType$Default()
                    .messageSeverity(
                            VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT |
                                    VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT)
                    .messageType(
                            VK_DEBUG_UTILS_MESSAGE_TYPE_GENERAL_BIT_EXT |
                                    VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT |
                                    VK_DEBUG_UTILS_MESSAGE_TYPE_PERFORMANCE_BIT_EXT)
                    .pfnUserCallback(debugCallback);

            LongBuffer pMessenger = stack.longs(0);
            if (vkCreateDebugUtilsMessengerEXT(instance, createInfo, null, pMessenger) == VK_SUCCESS) {
                debugMessenger = pMessenger.get(0);
                LOG.info("Debug messenger created");
            } else {
                LOG.warn("Failed to create debug messenger");
            }
        }
    }

    public VkInstance handle() {
        return instance;
    }

    @Override
    public void dispose() {
        if (debugMessenger != VK_NULL_HANDLE) {
            vkDestroyDebugUtilsMessengerEXT(instance, debugMessenger, null);
        }
        if (debugCallback != null) {
            debugCallback.free();
        }
        vkDestroyInstance(instance, null);
        LOG.info("Vulkan instance destroyed");
    }
}

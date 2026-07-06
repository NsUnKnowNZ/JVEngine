package com.jvengine.core.plugin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.jvengine.core.Logger;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.serialization.ComponentAdapter;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

public final class PluginManager {

    private static final Logger LOG = Logger.create(PluginManager.class);
    private static final String DESCRIPTOR_PATH = "plugin.json";
    private static final Gson GSON = new Gson();

    private final Path pluginsDir;
    private final List<LoadedPlugin> plugins = new ArrayList<>();
    private boolean enabled;

    public record LoadedPlugin(
            PluginDescriptor descriptor,
            EnginePlugin plugin,
            PluginContext context,
            ClassLoader classLoader
    ) {}

    public PluginManager(Path pluginsDir) {
        this.pluginsDir = pluginsDir;
    }

    public void discoverAndLoad() {
        if (!Files.isDirectory(pluginsDir)) return;

        List<Path> jarFiles = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(pluginsDir, "*.jar")) {
            for (Path jar : ds) {
                jarFiles.add(jar);
            }
        } catch (IOException e) {
            LOG.warn("Failed to scan plugins directory: {}", e.getMessage());
            return;
        }

        if (jarFiles.isEmpty()) return;

        LOG.info("Found {} plugin JAR(s) in {}", jarFiles.size(), pluginsDir);

        for (Path jarPath : jarFiles) {
            try {
                LoadedPlugin loaded = loadPlugin(jarPath);
                if (loaded != null) {
                    plugins.add(loaded);
                    LOG.info("Loaded plugin: {} v{} ({})",
                            loaded.descriptor.name(),
                            loaded.descriptor.version(),
                            loaded.descriptor.id());
                }
            } catch (Exception e) {
                LOG.error("Failed to load plugin {}: {}", jarPath.getFileName(), e.getMessage());
            }
        }
    }

    private LoadedPlugin loadPlugin(Path jarPath) throws Exception {
        PluginDescriptor descriptor;
        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            ZipEntry entry = jarFile.getEntry(DESCRIPTOR_PATH);
            if (entry == null) {
                LOG.warn("No {} found in {}", DESCRIPTOR_PATH, jarPath.getFileName());
                return null;
            }

            try (InputStream is = jarFile.getInputStream(entry);
                 InputStreamReader reader = new InputStreamReader(is)) {
                JsonObject json = GSON.fromJson(reader, JsonObject.class);
                descriptor = new PluginDescriptor(
                        getString(json, "id"),
                        getString(json, "name"),
                        getStringOr(json, "version", "1.0.0"),
                        getStringOr(json, "author", ""),
                        getStringOr(json, "description", ""),
                        getString(json, "mainClass"),
                        getStringOr(json, "type", "runtime")
                );
            }
        }

        if (descriptor.id() == null || descriptor.mainClass() == null) {
            LOG.warn("Plugin {} missing required fields (id, mainClass)", jarPath.getFileName());
            return null;
        }

        URLClassLoader classLoader = new URLClassLoader(
                new URL[]{jarPath.toUri().toURL()},
                getClass().getClassLoader()
        );

        Class<?> mainClass = classLoader.loadClass(descriptor.mainClass());
        if (!EnginePlugin.class.isAssignableFrom(mainClass)) {
            LOG.warn("Plugin {} main class does not implement EnginePlugin", descriptor.id());
            return null;
        }

        EnginePlugin plugin = (EnginePlugin) mainClass.getDeclaredConstructor().newInstance();

        Path dataDir = pluginsDir.resolve(descriptor.id());
        Files.createDirectories(dataDir);

        PluginContext context = new PluginContext(descriptor, dataDir);
        plugin.onLoad(context);

        return new LoadedPlugin(descriptor, plugin, context, classLoader);
    }

    public void enableAll() {
        if (enabled) return;
        enabled = true;
        for (LoadedPlugin lp : plugins) {
            try {
                lp.plugin.onEnable();
            } catch (Exception e) {
                LOG.error("Failed to enable plugin {}: {}", lp.descriptor.id(), e.getMessage());
            }
        }
    }

    public void disableAll() {
        if (!enabled) return;
        enabled = false;
        for (int i = plugins.size() - 1; i >= 0; i--) {
            LoadedPlugin lp = plugins.get(i);
            try {
                lp.plugin.onDisable();
            } catch (Exception e) {
                LOG.error("Failed to disable plugin {}: {}", lp.descriptor.id(), e.getMessage());
            }
            if (lp.classLoader instanceof URLClassLoader ucl) {
                try {
                    ucl.close();
                } catch (IOException e) {
                    LOG.warn("Failed to close class loader for plugin {}: {}",
                            lp.descriptor.id(), e.getMessage());
                }
            }
        }
    }

    public List<GameSystem> allSystems() {
        List<GameSystem> result = new ArrayList<>();
        for (LoadedPlugin lp : plugins) {
            result.addAll(lp.context.systems());
        }
        return result;
    }

    public List<ComponentAdapter<?>> allAdapters() {
        List<ComponentAdapter<?>> result = new ArrayList<>();
        for (LoadedPlugin lp : plugins) {
            result.addAll(lp.context.adapters());
        }
        return result;
    }

    public List<AssetImporter> allImporters() {
        List<AssetImporter> result = new ArrayList<>();
        for (LoadedPlugin lp : plugins) {
            result.addAll(lp.context.importers());
        }
        return result;
    }

    public List<LoadedPlugin> allPlugins() {
        return Collections.unmodifiableList(plugins);
    }

    public int pluginCount() { return plugins.size(); }

    private static String getString(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsString() : null;
    }

    private static String getStringOr(JsonObject json, String key, String fallback) {
        return json.has(key) ? json.get(key).getAsString() : fallback;
    }
}

package com.jvengine.core.plugin;

import com.jvengine.core.Logger;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.serialization.ComponentAdapter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PluginContext {

    private final PluginDescriptor descriptor;
    private final Logger logger;
    private final Path dataDir;
    private final List<GameSystem> systems = new ArrayList<>();
    private final List<ComponentAdapter<?>> adapters = new ArrayList<>();
    private final List<AssetImporter> importers = new ArrayList<>();

    public PluginContext(PluginDescriptor descriptor, Path dataDir) {
        this.descriptor = descriptor;
        this.logger = Logger.create("[Plugin:" + descriptor.id() + "]");
        this.dataDir = dataDir;
    }

    public void registerSystem(GameSystem system) { systems.add(system); }
    public void registerAdapter(ComponentAdapter<?> adapter) { adapters.add(adapter); }
    public void registerImporter(AssetImporter importer) { importers.add(importer); }

    public PluginDescriptor descriptor() { return descriptor; }
    public Logger logger() { return logger; }
    public Path dataDir() { return dataDir; }

    public List<GameSystem> systems() { return systems; }
    public List<ComponentAdapter<?>> adapters() { return adapters; }
    public List<AssetImporter> importers() { return importers; }
}

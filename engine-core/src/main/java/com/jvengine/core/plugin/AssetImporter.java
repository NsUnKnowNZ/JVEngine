package com.jvengine.core.plugin;

import java.nio.file.Path;

public interface AssetImporter {

    String[] supportedExtensions();

    String assetType();

    boolean importAsset(Path sourceFile, Path targetDir);
}

package com.jvengine.editor.plugin;

import com.jvengine.core.plugin.EnginePlugin;

public interface EditorPlugin extends EnginePlugin {

    default void onEditorLoad(EditorPluginContext context) {}
}

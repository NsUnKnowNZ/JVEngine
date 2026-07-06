plugins {
    application
}

val javafxVersion = libs.versions.javafx.get()
val javafxPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch")
    when {
        os.contains("windows") -> "win"
        os.contains("linux") -> "linux"
        os.contains("mac") || os.contains("darwin") -> {
            if (arch == "aarch64") "mac-aarch64" else "mac"
        }
        else -> error("Unsupported OS for JavaFX: $os")
    }
}

application {
    mainClass.set("com.jvengine.editor.EditorMain")
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

dependencies {
    implementation(project(":engine-core"))
    implementation(project(":engine-renderer-vulkan"))
    implementation(project(":engine-runtime"))

    implementation("org.openjfx:javafx-base:$javafxVersion:$javafxPlatform")
    implementation("org.openjfx:javafx-controls:$javafxVersion:$javafxPlatform")
    implementation("org.openjfx:javafx-graphics:$javafxVersion:$javafxPlatform")

    runtimeOnly(libs.slf4j.simple)
}

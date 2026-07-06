extra["lwjglNatives"] = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch")
    when {
        os.contains("windows") -> "natives-windows"
        os.contains("linux") -> "natives-linux"
        os.contains("mac") || os.contains("darwin") -> {
            if (arch == "aarch64") "natives-macos-arm64" else "natives-macos"
        }
        else -> error("Unsupported operating system: $os")
    }
}

subprojects {
    apply(plugin = "java-library")

    configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    repositories {
        mavenCentral()
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}

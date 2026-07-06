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

tasks.register("qualityGate") {
    group = "verification"
    description = "Runs the full release quality gate: clean build + all tests"
    dependsOn(":engine-core:test")
    dependsOn(subprojects.map { it.tasks.named("build") })
    dependsOn(":examples-example-plugin:jar")
    dependsOn(":engine-editor:distZip")
    dependsOn(":engine-launcher:distZip")
    doLast {
        println()
        println("============================================")
        println(" Quality Gate: PASS")
        println("============================================")
        println(" All modules built. All tests passed.")
        println(" Distribution ZIPs created.")
        println()
        println(" Next: run manual smoke tests.")
        println(" See docs/RELEASE_QUALITY_GATE.md Section 3.")
        println()
        println(" Quick smoke commands:")
        println("   gradlew :engine-launcher:run")
        println("   gradlew :engine-launcher:run --args=\"2d\"")
        println("   gradlew :engine-editor:run")
        println("============================================")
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

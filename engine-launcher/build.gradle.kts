plugins {
    application
}

application {
    mainClass = "com.jvengine.launcher.Main"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

dependencies {
    implementation(project(":engine-core"))
    implementation(project(":engine-renderer-vulkan"))
    implementation(project(":engine-runtime"))
    runtimeOnly(libs.slf4j.simple)
}

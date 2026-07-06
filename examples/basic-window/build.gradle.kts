plugins {
    application
}

application {
    mainClass = "com.jvengine.examples.basicwindow.BasicWindowApp"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

dependencies {
    implementation(project(":engine-core"))
    implementation(project(":engine-renderer-vulkan"))
    runtimeOnly(libs.slf4j.simple)
}

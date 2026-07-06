plugins {
    `java-library`
}

val lwjglNatives = rootProject.extra["lwjglNatives"] as String
val lwjglVersion = libs.versions.lwjgl.get()

dependencies {
    api(project(":engine-core"))

    implementation(platform(libs.lwjgl.bom))
    implementation(libs.lwjgl.vulkan)
    implementation(libs.lwjgl.stb)
    implementation(libs.lwjgl.shaderc)

    runtimeOnly("org.lwjgl:lwjgl-stb:$lwjglVersion:$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-shaderc:$lwjglVersion:$lwjglNatives")
}

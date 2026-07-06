plugins {
    `java-library`
}

val lwjglNatives = rootProject.extra["lwjglNatives"] as String
val lwjglVersion = libs.versions.lwjgl.get()

dependencies {
    api(platform(libs.lwjgl.bom))
    api(libs.lwjgl)
    api(libs.lwjgl.glfw)
    api(libs.lwjgl.openal)
    api(libs.joml)
    api(libs.slf4j.api)
    api(libs.gson)

    runtimeOnly("org.lwjgl:lwjgl:$lwjglVersion:$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-glfw:$lwjglVersion:$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-openal:$lwjglVersion:$lwjglNatives")
}

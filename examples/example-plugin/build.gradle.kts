plugins {
    `java-library`
}

dependencies {
    compileOnly(project(":engine-core"))
}

tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

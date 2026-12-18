plugins {
    java
}

group = "io.biomesense"
version = "1.0.0"
description = "Intent-aware, anti-fatigue sensory biome presence plugin for Paper 26.4.1 (Java 25)"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    mavenCentral()
}

dependencies {
    // Paper 26.4.1 API (Minecraft 26.4.1 "Deep Freeze" hotfix)
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.74-alpha")

    // Unit testing for the perception & anti-fatigue engine
    testImplementation("io.papermc.paper:paper-api:26.4.1.build.74-alpha")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.processResources {
    filteringCharset = "UTF-8"
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("paper-plugin.yml") {
        expand(props)
    }
}

tasks.test {
    useJUnitPlatform()
}

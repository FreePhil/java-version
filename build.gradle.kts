plugins {
    java
    id("org.springframework.boot") version "4.0.5"
}

group = "lab"
version = "1.0.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

repositories { mavenCentral() }

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Only the lessons need preview syntax and the incubating Vector API.
val lessonFlags = listOf("--enable-preview", "--add-modules=jdk.incubator.vector")
tasks.compileTestJava {
    options.compilerArgs.addAll(lessonFlags)
}
tasks.test {
    useJUnitPlatform()
    jvmArgs(lessonFlags)
    testLogging { events("passed", "failed", "skipped") }
}

// Re-run historical examples when a JDK becomes available.
tasks.test {
    for (version in listOf(17, 20, 21)) {
        val key = "JAVA${version}_HOME"
        inputs.property(key, providers.environmentVariable(key).orElse(""))
    }
}

plugins {
    kotlin("jvm") version "2.1.10"
    application
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven(url = "https://jitpack.io")
}

dependencies {
    // Telegram Bot API
    implementation("com.github.kotlin-telegram-bot:kotlin-telegram-bot:6.1.0")

    // HTTP-клиент для запросов к DeepSeek
    implementation("io.ktor:ktor-client-core:2.3.7")
    implementation("io.ktor:ktor-client-cio:2.3.7")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.7")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.7")

    // JSON-сериализация
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Логирование (опционально, но полезно)
    implementation("io.github.oshai:kotlin-logging-jvm:5.1.0")
    implementation("ch.qos.logback:logback-classic:1.5.13")

    // Kotlin coroutines для async операций
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
}


tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "org.example.MainKt"
}

tasks.withType<AbstractCopyTask>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
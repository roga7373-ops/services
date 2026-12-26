plugins {
    java
    `maven-publish`
    id("org.springframework.boot") version "3.5.11-SNAPSHOT"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.mda.lesson"
version = "2.0.0-SNAPSHOT"
description = "Demo project for Spring Boot"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://repo.spring.io/snapshot")
        isAllowInsecureProtocol = true
    }
}

dependencies {

    implementation("org.springframework.boot:spring-boot-starter-validation")
    compileOnly("org.springframework.boot:spring-boot-starter-web")
    compileOnly("org.springframework.boot:spring-boot-starter-webflux")
    compileOnly("io.github.openfeign:feign-core:13.9.3")

    // HELPERS
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    // TEST
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")


}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.jar {
    enabled = true
    archiveClassifier.set("")
}

tasks.bootJar {
    enabled = false
}

// ========== Чтение .env файла ==========

fun readEnvFile(): Map<String, String> {
    val env = mutableMapOf<String, String>()
    val envFile = File(".env")

    if (envFile.exists()) {
        println("📁 Найден .env файл: ${envFile.absolutePath}")
        envFile.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .forEach { line ->
                val parts = line.split("=", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val value = parts[1].trim()
                    env[key] = value
                }
            }
    } else {
        println("⚠️  .env файл не найден в ${File(".").absolutePath}")
    }
    return env
}

val envVars = readEnvFile()

// ========== Получение кредов ==========
fun getCredential(key: String): String? {
    // Приоритет 1: Переменные окружения (разные варианты имен)
    val envVariants = listOf(
        key,
        key.uppercase(),
        key.lowercase(),
        key.replace("_", ""),
        key.replace("NEXUS_", "MAVEN_")
    )

    for (variant in envVariants) {
        System.getenv(variant)?.let {
            println("✅ Найдена переменная окружения: $variant")
            return it
        }
    }

    // Приоритет 2: .env файл
    envVars[key]?.let {
        println("✅ Найдена в .env файле: $key")
        return it
    }

    // Приоритет 3: Параметры Gradle
    val gradleProp = project.findProperty(key.lowercase()) as String?
    gradleProp?.let {
        println("✅ Найдена в параметрах Gradle: $key")
        return it
    }

    println("❌ Не найдено: $key")
    return null
}

publishing {

    repositories {
        maven {
            // URL вашего Maven репозитория
            url = uri("http://localhost:8081/repository/maven-snapshots/")
            credentials {
                username = getCredential("NEXUS_USERNAME") ?: run {
                    println("⚠️  Use default username: 'admin'")
                    "admin"
                }

                password = getCredential("NEXUS_PASSWORD") ?: run {
                    println("⚠️  Use default password")
                    "admin9"
                }
            }
            isAllowInsecureProtocol = true
        }
    }

    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifactId = "request-logging-module"
            versionMapping {
                usage("java-api") {
                    fromResolutionOf("runtimeClasspath")
                }
                usage("java-runtime") {
                    fromResolutionResult()
                }
            }
            pom {
                name.set("Exception Handler Starter")
                description.set("Spring Boot Starter for global exception handling")
                url.set("http://localhost:8081/repository/maven-snapshots/")
            }
        }
    }
}

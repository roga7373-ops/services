
plugins {
    java
    `maven-publish`
    id("java-library")
    id("org.springframework.boot") version "3.5.11-SNAPSHOT"
    id("io.spring.dependency-management") version "1.1.7"
}

val versions = mapOf(


    "springCloudStarterOpenfeign" to "4.1.1",
    "springCloudVersion" to "2025.0.0"

)


group = "com.mda.lesson"
version = "4.0.3-SNAPSHOT"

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

dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:${versions["springCloudVersion"]}")
    }
}

dependencies {

    // 🔐 основа
    api("org.springframework.boot:spring-boot-starter-security")
    api("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.cloud:spring-cloud-starter-openfeign")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    //implementation("com.fasterxml.jackson.core:jackson-annotations")

    // ⚙️ автоконфигурация
    compileOnly("org.springframework.boot:spring-boot-starter-web")
    compileOnly("org.springframework.boot:spring-boot-starter-webflux")
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    compileOnly("io.github.openfeign:feign-core:13.9.3")
    compileOnly("org.springframework.cloud:spring-cloud-starter-openfeign")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

    // 🧠 (опционально) кеш для jwks
    implementation("com.github.ben-manes.caffeine:caffeine")

    // lombok (если используешь)
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}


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
            artifactId = "token-provider-module"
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
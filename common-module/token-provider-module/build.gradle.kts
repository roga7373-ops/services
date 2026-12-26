plugins {
    `java-library`
    `maven-publish`
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.mda.lesson"
version = "5.0.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
    withSourcesJar()
    withJavadocJar()
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:3.5.11")
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.0.0")
    }
}

dependencies {
    api("org.springframework.security:spring-security-config")
    api("org.springframework.security:spring-security-web")
    api("org.springframework.security:spring-security-oauth2-resource-server")
    api("org.springframework.security:spring-security-oauth2-jose")

    compileOnly("org.springframework.boot:spring-boot-autoconfigure")
    compileOnly("org.springframework.boot:spring-boot-starter-web")
    compileOnly("org.springframework.boot:spring-boot-starter-webflux")
    compileOnly("org.springframework.boot:spring-boot-starter-aop")
    compileOnly("org.springframework.cloud:spring-cloud-starter-openfeign")
    compileOnly("com.fasterxml.jackson.core:jackson-annotations")
    compileOnly("com.fasterxml.jackson.core:jackson-databind")
    compileOnly("io.micrometer:micrometer-core")

    implementation("com.github.ben-manes.caffeine:caffeine")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-web")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
    testImplementation("org.springframework.boot:spring-boot-starter-aop")
    testImplementation("org.springframework.cloud:spring-cloud-starter-openfeign")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("io.projectreactor:reactor-test")
    testImplementation("io.micrometer:micrometer-core")
    testImplementation("org.wiremock:wiremock-standalone:3.9.1")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}

val nexusUrl = providers.gradleProperty("nexusUrl").orElse("http://localhost:8081/repository/maven-snapshots").get()
val nexusUsername = providers.environmentVariable("NEXUS_USERNAME").orNull
    ?: providers.gradleProperty("nexusUsername").orNull
    ?: "admin"
val nexusPassword = providers.environmentVariable("NEXUS_PASSWORD").orNull
    ?: providers.gradleProperty("nexusPassword").orNull
    ?: "admin"

publishing {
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
                name.set("Token Provider Module")
                description.set("Shared Spring Boot starter for JWT validation and technical service tokens")
                url.set("https://github.com/roga7373-ops/services")
                scm {
                    connection.set("scm:git:git://github.com/roga7373-ops/services.git")
                    developerConnection.set("scm:git:ssh://github.com/roga7373-ops/services.git")
                    url.set("https://github.com/roga7373-ops/services")
                }
                licenses {
                    license {
                        name.set("Proprietary")
                        url.set("https://github.com/roga7373-ops/services")
                    }
                }
            }
        }
    }
    repositories {
        maven {
            name = "nexus"
            url = uri(nexusUrl)
            if (nexusUrl.startsWith("http://")) {
                isAllowInsecureProtocol = true
            }
            if (!nexusUsername.isNullOrBlank() && !nexusPassword.isNullOrBlank()) {
                credentials {
                    username = nexusUsername
                    password = nexusPassword
                }
            }
        }
    }
}

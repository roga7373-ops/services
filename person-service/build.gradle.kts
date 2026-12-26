import org.openapitools.generator.gradle.plugin.tasks.GenerateTask
import org.gradle.api.publish.maven.MavenPublication

val versions = mapOf(
	"mapstructVersion" to "1.5.5.Final",
	"springdocOpenapiStarterWebmvcUiVersion" to "2.5.0",
	"javaxAnnotationApiVersion" to "1.3.2",
	"javaxValidationApiVersion" to "2.0.0.Final",
	"comGoogleCodeFindbugs" to "3.0.2",
	"springCloudStarterOpenfeign" to "4.1.1",
	"javaxServletApiVersion" to "2.5",
	"logbackClassicVersion" to "1.5.18",
	"comGoogleCodeFindbugs" to "3.0.2",
	"hibernateEnversVersion" to "6.4.4.Final",
	"testContainersVersion" to "1.19.3",
	"junitJupiterVersion" to "5.10.0",
	"feignMicrometerVersion" to "13.6",
	"springCloudVersion" to "2025.0.0",
    "opentelemetryIntrumentationBom" to "2.15.0",
	"errorModule" to "1.0.7",
	"loggingModule" to "2.0.0",
	"tokenProviderModule" to "5.0.0"
)

plugins {
	idea
	java
	id("org.springframework.boot") version "3.5.11"
	id("io.spring.dependency-management") version "1.1.7"
	id("maven-publish")
	id("org.openapi.generator") version "7.13.0"
}

group = "com.mda.lesson"
version = "1.0.0-SNAPSHOT"
description = "person-service to study "

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}



val nexusUrl = providers.gradleProperty("nexusUrl").orNull
	?: System.getenv("NEXUS_URL")
	?: "http://localhost:8081/repository/maven-snapshots"
val nexusUser = System.getenv("NEXUS_USERNAME")
	?: providers.gradleProperty("nexusUsername").orNull
	?: "admin"
val nexusPassword = System.getenv("NEXUS_PASSWORD")
	?: providers.gradleProperty("nexusPassword").orNull
	?: "admin"

repositories {
	mavenCentral()

	maven {
		url = uri("https://repo.spring.io/snapshot")
	}

	maven {
		url = uri(nexusUrl)
		if (nexusUrl.startsWith("http://")) {
			isAllowInsecureProtocol = true
		}
		if (!nexusUser.isNullOrBlank() && !nexusPassword.isNullOrBlank()) {
			credentials {
				username = nexusUser
				password = nexusPassword
			}
		}
		mavenContent {
			snapshotsOnly()
		}
	}
}

publishing {
	publications {
		create<MavenPublication>("mavenJava") {
			from(components["java"])
			artifactId = "person-service"
		}
	}
	repositories {
		maven {
			name = "nexus"
			url = uri(nexusUrl)
			if (nexusUrl.startsWith("http://")) {
				isAllowInsecureProtocol = true
			}
			if (!nexusUser.isNullOrBlank() && !nexusPassword.isNullOrBlank()) {
				credentials {
					username = nexusUser
					password = nexusPassword
				}
			}
		}
	}
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:${versions["springCloudVersion"]}")
		mavenBom("io.opentelemetry.instrumentation:opentelemetry-instrumentation-bom:${versions["opentelemetryIntrumentationBom"]}")
	}
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-logging")
	implementation("org.springframework.boot:spring-boot-starter-aop")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${versions["springdocOpenapiStarterWebmvcUiVersion"]}")
	implementation("org.springframework.cloud:spring-cloud-starter-openfeign:${versions["springCloudStarterOpenfeign"]}")

	// CUSTOM LIBS
	implementation("com.mda.lesson:request-logging-module:${versions["loggingModule"]}-SNAPSHOT"){
		isChanging = true
	}
	implementation("com.mda.lesson:error-module:${versions["errorModule"]}-SNAPSHOT") {
		isChanging = true
	}
	implementation("com.mda.lesson:token-provider-module:${versions["tokenProviderModule"]}-SNAPSHOT")

	// OBSERVABILITY
	implementation("io.micrometer:micrometer-registry-prometheus")
	implementation("io.github.openfeign:feign-micrometer:${versions["feignMicrometerVersion"]}")
	implementation("io.opentelemetry:opentelemetry-exporter-otlp")
	implementation("io.micrometer:micrometer-observation")
	implementation("io.micrometer:micrometer-tracing")
	implementation("io.micrometer:micrometer-tracing-bridge-otel")
	runtimeOnly("io.micrometer:micrometer-registry-prometheus")
	//implementation("io.opentelemetry.instrumentation:opentelemetry-spring-boot-starter")
	//implementation("ch.qos.logback:logback-classic:${versions["logbackClassicVersion"]}")

	// PERSISTENCE
	implementation("org.hibernate.orm:hibernate-envers:${versions["hibernateEnversVersion"]}")
	implementation("org.postgresql:postgresql")
	implementation("org.flywaydb:flyway-database-postgresql")

	// HELPERS
	compileOnly("org.projectlombok:lombok")
	compileOnly("org.mapstruct:mapstruct:${versions["mapstructVersion"]}")
	compileOnly("com.google.code.findbugs:jsr305:${versions["comGoogleCodeFindbugs"]}")
	annotationProcessor("org.projectlombok:lombok")
	annotationProcessor("org.mapstruct:mapstruct-processor:${versions["mapstructVersion"]}")
	annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")
	implementation("javax.validation:validation-api:${versions["javaxValidationApiVersion"]}")
	implementation("javax.annotation:javax.annotation-api:${versions["javaxAnnotationApiVersion"]}")

	// TEST
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")
	testImplementation("org.junit.jupiter:junit-jupiter:${versions["junitJupiterVersion"]}")
	//testImplementation("org.testcontainers:testcontainers:${versions["testContainersVersion"]}")
	testImplementation("org.testcontainers:postgresql:${versions["testContainersVersion"]}")
	testImplementation("org.testcontainers:junit-jupiter:${versions["testContainersVersion"]}")



}


tasks.withType<Test> {
	useJUnitPlatform()
}

fun defineJavaPackageName(name: String): String {
	val beforeDash = name.substringBefore('-')
	val match = Regex("^[a-z]+").find(beforeDash)
	return match?.value ?: beforeDash.lowercase()
}

val openApiDir = file("$rootDir/open-api")
val foundSpecifications = openApiDir.listFiles { f -> f.extension in listOf("yaml", "yml") } ?: emptyArray()
logger.lifecycle("Found ${foundSpecifications.size} specifications: " + foundSpecifications.joinToString { it.name })

val outRoot = layout.buildDirectory.dir("generated")

val generateTasks = foundSpecifications.map { specFile ->
	val name = specFile.nameWithoutExtension
	val taskName = "generate" + name
		.split(Regex("[^A-Za-z0-9]"))
		.filter { it.isNotBlank() }
		.joinToString("") { it.replaceFirstChar(Char::uppercase) }

	val packageName = defineJavaPackageName(specFile.nameWithoutExtension)

	val basePackage = "com.mda.lesson.${packageName}"

	tasks.register<GenerateTask>(taskName) {
		// именно "spring": только этот генератор умеет library=spring-cloud (Feign-клиенты)
		generatorName.set("spring")
		inputSpec.set(specFile.absolutePath)
		// важно: String, один общий outDir
		outputDir.set(outRoot.get().asFile.absolutePath)

		configOptions.set(
			mapOf(
				// spring-cloud генерирует Feign-клиенты (XxxApiClient) и интерфейсы API (XxxApi)
				"library" to "spring-cloud",
				"skipDefaultInterface" to "true",
				"dateLibrary" to "java8",
				"useSpringBoot3" to "true",
				"useJakartaEe" to "true",

				// 🔥 ВКЛЮЧАЕМ ВАЛИДАЦИЮ
				"useBeanValidation" to "true",

				// 🔥 required + minLength реально работают
				"openApiNullable" to "false",

				"useFeignClientUrl" to "true",
				"useTags" to "true",

				"apiPackage" to "${basePackage}.api",
				"modelPackage" to "${basePackage}.dto",
				"configPackage" to "${basePackage}.config"
			)
		)

		doFirst {
			logger.lifecycle("$taskName: starting generation from ${specFile.name}")
		}
	}
}

val generateAllOpenApi = tasks.register("generateAllOpenApi") {
	dependsOn(generateTasks)
	doLast { logger.lifecycle("generateAllOpenApi: all specifications have been generated") }
}

configure<SourceSetContainer> {
	named(SourceSet.MAIN_SOURCE_SET_NAME) {
		java.srcDir(outRoot.map { it.dir("src/main/java") })
	}
}

tasks.named("compileJava") {
	dependsOn(generateAllOpenApi)
}

idea {
	module {
		val genDir = outRoot.map { it.dir("src/main/java").asFile }.get()
		generatedSourceDirs = generatedSourceDirs + setOf(genDir)
		sourceDirs = sourceDirs + setOf(genDir)
	}
}
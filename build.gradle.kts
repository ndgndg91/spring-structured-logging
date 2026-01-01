import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import java.util.Properties

plugins {
    val kotlinVersion = "1.9.25"
    val springBootVersion = "3.4.13"
    val springDependencyManagementVersion = "1.1.7"

    kotlin("jvm") version kotlinVersion apply false
    kotlin("plugin.spring") version kotlinVersion apply false
    id("org.springframework.boot") version springBootVersion apply false
    id("io.spring.dependency-management") version springDependencyManagementVersion apply false
    `java-library`
    `maven-publish`
}

// Load local.properties for sensitive credentials
val localProperties = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        localPropsFile.inputStream().use { load(it) }
    }
}

val projectGroup: String by project

// 버전 결정 로직
val projectVersion = System.getenv("VERSION")
    ?: project.findProperty("projectVersion")?.toString()
    ?: "1.0.0-SNAPSHOT"

// 빌드 시작 시 버전 로깅
gradle.taskGraph.whenReady {
    logger.lifecycle("📦 Building version: $projectVersion")
}

allprojects {
    group = projectGroup
    version = projectVersion

    repositories {
        mavenCentral()
        maven {
            name = "GitHubPackages"
            url = uri("https://github.coinfra.net/_registry/maven/spring/spring-structured-logging")
            credentials {
                username = System.getenv("GITHUB_USER_NAME") ?: localProperties.getProperty("gpr.user")
                        ?: project.findProperty("gpr.user")?.toString()
                password = System.getenv("GITHUB_TOKEN") ?: localProperties.getProperty("gpr.key")
                        ?: project.findProperty("gpr.key")?.toString()
            }
        }
    }
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    }

    tasks.withType<KotlinCompile> {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
            freeCompilerArgs.addAll(
                "-Xjsr305=strict",
                "-opt-in=kotlin.RequiresOptIn"
            )
        }
    }

    dependencies {
        val implementation by configurations
        val testImplementation by configurations
        val testRuntimeOnly by configurations

        // Kotlin
        implementation("org.jetbrains.kotlin:kotlin-reflect")
        implementation("org.jetbrains.kotlin:kotlin-stdlib")
        implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

        // Test
        testImplementation("org.springframework.boot:spring-boot-starter-test") {
            exclude(group = "org.junit.vintage", module = "junit-vintage-engine")
        }
        testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    }

    tasks {
        withType<Test> {
            useJUnitPlatform()
        }

        named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
            enabled = false
        }

        named<Jar>("jar") {
            enabled = true
            archiveClassifier.set("")
        }
    }

    publishing {
        publications {
            create<MavenPublication>("maven") {
                from(components["java"])

                pom {
                    name.set(project.name)
                    description.set(findProperty("description") as String? ?: "Spring Structured Logging Library")
                    url.set("https://github.coinfra.net/spring/spring-structured-logging")

                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }

                    developers {
                        developer {
                            id.set("spring")
                            name.set("Spring Development Team")
                            email.set("dev@spring.co.kr")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.coinfra.net/spring/spring-structured-logging.git")
                        developerConnection.set("scm:git:ssh://github.coinfra.net/spring/spring-structured-logging.git")
                        url.set("https://github.coinfra.net/spring/spring-structured-logging")
                    }
                }
            }
        }

        repositories {
            maven {
                name = "GitHubPackages"
                url = uri("https://github.coinfra.net/_registry/maven/spring/spring-structured-logging")
                credentials {
                    username = System.getenv("GITHUB_USER_NAME") ?: localProperties.getProperty("gpr.user")
                            ?: project.findProperty("gpr.user")?.toString()
                    password = System.getenv("GITHUB_TOKEN") ?: localProperties.getProperty("gpr.key")
                            ?: project.findProperty("gpr.key")?.toString()
                }
            }
        }
    }
}

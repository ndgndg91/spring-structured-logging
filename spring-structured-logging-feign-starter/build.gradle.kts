val springCloudVersion: String by project

dependencies {
    api(project(":spring-structured-logging-feign"))

    api("org.springframework.boot:spring-boot-starter-web")
    api("org.springframework.boot:spring-boot-autoconfigure")
    api("org.springframework.cloud:spring-cloud-starter-openfeign")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:$springCloudVersion")
    }
}

description = "Spring Structured Logging Feign Starter - Auto-configuration for OpenFeign Logging"

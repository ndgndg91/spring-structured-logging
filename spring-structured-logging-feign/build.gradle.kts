val springCloudVersion: String by project

dependencies {
    // Core 모듈 의존
    api(project(":spring-structured-logging-core"))

    // Spring Cloud OpenFeign (feign-core, feign-slf4j 포함)
    api("org.springframework.cloud:spring-cloud-starter-openfeign")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:$springCloudVersion")
    }
}

description = "Spring Structured Logging Feign - OpenFeign Client Logging Support"

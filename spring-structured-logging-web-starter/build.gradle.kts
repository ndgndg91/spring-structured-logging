dependencies {
    // Web 모듈 (Filter, Masker 등 실제 구현체)
    api(project(":spring-structured-logging-web"))

    // Spring Boot Starter Web (HttpMethod, FilterRegistrationBean 등)
    api("org.springframework.boot:spring-boot-starter-web")

    // Spring Boot Auto-configuration
    api("org.springframework.boot:spring-boot-autoconfigure")

    // Configuration Properties
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
}

description = "Spring Structured Logging Web Starter - Auto-configuration for Web Logging"

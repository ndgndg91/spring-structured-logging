dependencies {
    // Core 모듈
    api(project(":spring-structured-logging-core"))

    // Spring Web MVC (Servlet 기반)
    compileOnly("org.springframework.boot:spring-boot-starter-web")

    // Servlet API
    compileOnly("jakarta.servlet:jakarta.servlet-api")

    // JSON 처리 (마스킹용)
    compileOnly("com.fasterxml.jackson.core:jackson-databind")
}

description = "Spring Structured Logging Web - Access Logging Filter and Sensitive Data Masker"

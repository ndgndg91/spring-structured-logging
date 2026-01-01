dependencies {
    // Core Spring Boot (spring-boot-starter-logging 포함)
    api("org.springframework.boot:spring-boot-starter")

    // Spring Web (HttpHeaders 등 HTTP 관련 클래스)
    compileOnly("org.springframework:spring-web")

    // Test dependencies
    testImplementation("org.springframework:spring-web")
    testImplementation("ch.qos.logback:logback-classic")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
}

description = "Spring Structured Logging Core - Spring Boot 3.4+ Structured Logging Support"

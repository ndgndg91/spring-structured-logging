dependencies {
    api(project(":spring-structured-logging-restclient"))

    api("org.springframework.boot:spring-boot-starter-web")
    api("org.springframework.boot:spring-boot-autoconfigure")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
}

description = "Spring Structured Logging RestClient Starter - Auto-configuration for RestClient Logging"

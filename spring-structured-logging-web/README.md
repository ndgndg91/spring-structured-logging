# Spring Structured Logging - Web Module

Spring Boot 3.4+ 기반 웹 애플리케이션을 위한 구조화된 로깅 필터와 민감정보 마스킹 구현체 모듈입니다.

## 개요

이 모듈은 **실제 구현체만 제공**하며, Spring Boot Auto-configuration은 포함하지 않습니다.

- `AccessLoggingFilter`: HTTP 요청/응답 로깅 필터
- `SensitiveDataMasker`: JSON 민감정보 마스킹 처리기

## 사용 방법

### 방법 1: Auto-configuration 사용 (권장)

Auto-configuration이 필요하면 **web-starter 모듈**을 사용하세요:

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-web-starter:1.0.0")
}
```

→ 자동 설정이 적용되어 별도 Bean 등록 없이 사용 가능합니다.

### 방법 2: 수동 구성

직접 Bean을 등록하여 사용하려면 **web 모듈만** 사용하세요:

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-web:1.0.0")
}
```

## 수동 구성 예시

Filter와 Masker를 직접 Bean으로 등록합니다:

```kotlin
@Configuration
class LoggingConfig {

    @Bean
    fun sensitiveDataMasker(): SensitiveDataMasker {
        return SensitiveDataMasker(
            sensitiveFields = SensitiveDataMasker.DEFAULT_SENSITIVE_FIELDS + setOf("customField"),
            maskPattern = "***MASKED***"
        )
    }

    @Bean
    fun accessLoggingFilter(masker: SensitiveDataMasker): FilterRegistrationBean<AccessLoggingFilter> {
        val filter = AccessLoggingFilter(
            excludedPaths = listOf("/actuator/**", "/internal/**"),
            excludedMethods = setOf(HttpMethod.OPTIONS),
            sensitiveDataMasker = masker
        )

        return FilterRegistrationBean<AccessLoggingFilter>().apply {
            setFilter(filter)
            addUrlPatterns("/*")
            order = Ordered.HIGHEST_PRECEDENCE
            setAsyncSupported(true)
        }
    }
}
```

## 주요 클래스

### AccessLoggingFilter

HTTP 요청/응답을 로깅하는 Servlet Filter입니다.

**생성자 파라미터:**
- `excludedPaths: List<String>` - 로깅 제외 경로 (Ant 패턴)
- `excludedMethods: Set<HttpMethod>` - 로깅 제외 HTTP 메서드
- `sensitiveDataMasker: SensitiveDataMasker` - 민감정보 마스킹 처리기

### SensitiveDataMasker

JSON 요청 본문에서 민감정보를 마스킹 처리합니다.

**생성자 파라미터:**
- `sensitiveFields: Set<String>` - 마스킹할 필드명 (대소문자 무시)
- `maskPattern: String` - 마스킹 패턴 (기본: "***MASKED***")

**주요 메서드:**
- `maskJson(json: String?): String?` - JSON 문자열에서 민감정보 마스킹
- `maskQueryParams(queryParams: Map<String, List<String>>): Map<String, List<String>>` - 쿼리 파라미터 마스킹

## Auto-configuration 사용

설정 파일 기반 구성과 자동 설정이 필요하다면 `spring-structured-logging-web-starter` 모듈을 사용하세요.

자세한 내용은 [web-starter README](../spring-structured-logging-web-starter/README.md)를 참조하세요.

## 기본 마스킹 필드

`SensitiveDataMasker.DEFAULT_SENSITIVE_FIELDS`에 정의된 기본 민감정보 필드:

**인증 관련**: password, pwd, passwd, secret, token, accessToken, refreshToken, apiKey, authorization
**개인정보**: ssn, residentNumber, phoneNumber, email, address, birthDate
**금융정보**: cardNumber, accountNumber, cvv, cvc, pin
**암호화폐**: privateKey, mnemonic, seed, walletAddress

## Virtual Thread 지원

이 모듈은 **MDC를 사용하지 않습니다**. AccessLog 객체를 직접 사용하여 로깅하므로 JDK 21+ Virtual Thread 환경에서도 안전합니다.

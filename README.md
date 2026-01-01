# Spring Structured Logging

Spring Boot 3.4+ 기반 구조화된 로깅 라이브러리

## 📋 개요

코인원 사내 애플리케이션을 위한 구조화된 로깅 솔루션입니다.

**주요 특징:**
- ✅ Spring Boot 3.4+ Structured Logging 지원
- ✅ Virtual Thread 안전 (MDC 미사용)
- ✅ 모듈식 설계 (필요한 모듈만 선택)
- ✅ GitHub Packages 배포
- ✅ JDK 21, Kotlin 1.9.25
- ✅ 스택트레이스 자동 제한 (depth: 30줄, length: 4096자)

## 🏗️ 모듈 구조

```
spring-structured-logging/
├── core/                  ← 핵심 로깅 데이터 구조
├── web/                   ← Access Logging Filter + Masker 구현체
├── web-starter/           ← Web Auto-configuration (권장)
├── restclient/            ← RestClient 로깅 인터셉터
├── restclient-starter/    ← RestClient Auto-configuration (권장)
├── feign/                 ← Feign 로깅 클라이언트
└── feign-starter/         ← Feign Auto-configuration (권장)
```

### 모듈별 역할

| 모듈                     | 역할                                                                                | 사용 시나리오                       |
|------------------------|-----------------------------------------------------------------------------------|-------------------------------|
| **core**               | 로그 데이터 구조 (`AccessLog`, `RequestLog`, `ResponseLog`), 마스킹 (`SensitiveDataMasker`) | 직접 로그 객체만 사용                  |
| **web**                | `AccessLoggingFilter` 구현체                                                         | 수동 Bean 구성                    |
| **web-starter**        | Web Auto-configuration                                                            | application.yml 기반 자동 구성 (권장) |
| **restclient**         | RestClient 로깅 인터셉터                                                                | Spring RestClient 사용 시        |
| **restclient-starter** | RestClient Auto-configuration                                                     | RestClient 자동 구성 (권장)         |
| **feign**              | Feign 로깅 클라이언트                                                                    | OpenFeign 사용 시                |
| **feign-starter**      | Feign Auto-configuration                                                          | Feign 자동 구성 (권장)              |

## 🚀 빠른 시작

### 1. GitHub Packages 설정

인증 정보를 다음 중 하나의 방법으로 설정하세요 (우선순위 순):

#### 방법 1: 환경변수 (권장)
```bash
export GITHUB_USER_NAME=your-github-username
export GITHUB_TOKEN=your-personal-access-token
```

#### 방법 2: local.properties (프로젝트 루트)
```properties
# local.properties (Git에 커밋하지 마세요!)
gpr.user=your-github-username
gpr.key=your-personal-access-token
```

#### 방법 3: gradle.properties (홈 디렉토리 또는 프로젝트)
```properties
# ~/.gradle/gradle.properties 또는 프로젝트 gradle.properties
gpr.user=your-github-username
gpr.key=your-personal-access-token
```

> **Personal Access Token 권한**: `read:packages`
> **우선순위**: 환경변수 → local.properties → gradle.properties

### 2. 의존성 추가

**build.gradle.kts:**
```kotlin
repositories {
    mavenCentral()
    maven {
        name = "GitHubPackages"
        url = uri("https://github.coinfra.net/_registry/maven/spring/spring-structured-logging")
        credentials {
            // 우선순위: 환경변수 → local.properties → gradle.properties
            username = System.getenv("GITHUB_USER_NAME")
                ?: localProperties.getProperty("gpr.user")
                ?: project.findProperty("gpr.user")?.toString()
            password = System.getenv("GITHUB_TOKEN")
                ?: localProperties.getProperty("gpr.key")
                ?: project.findProperty("gpr.key")?.toString()
        }
    }
}

// local.properties 로드 (선택사항)
val localProperties = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        localPropsFile.inputStream().use { load(it) }
    }
}

dependencies {
    // Auto-configuration 사용 (권장)
    implementation("kr.co.ndgdng91:spring-structured-logging-web-starter:1.0.0-SNAPSHOT")
}
```

### 3. 설정 (application.yml)

```yaml
ndgdng91:
  logging:
    web:
      # 로깅 제외 경로
      excluded-paths:
        - /actuator/**
        - /internal/**

      # 로깅 제외 HTTP 메서드
      excluded-methods:
        - OPTIONS

      # 민감정보 마스킹
      masking:
        enabled: true                # 전체 마스킹 활성화
        request-body: true           # Request Body 마스킹
        request-params: true         # Query Parameter 마스킹
        response-body: true          # Response Body 마스킹
        mask-pattern: "***MASKED***"
        sensitive-fields:
          - password
          - token
          - apiKey
          - email
          - customApiKey
```

끝! 🎉 별도 코드 작성 없이 자동으로 Access Logging이 작동합니다.

## 📦 사용 시나리오별 가이드

### 시나리오 1: Auto-configuration (권장)

**의존성:**
```kotlin
implementation("kr.co.ndgdng91:spring-structured-logging-web-starter:1.0.0-SNAPSHOT")
```

**특징:**
- ✅ `application.yml`로 설정
- ✅ Bean 자동 등록
- ✅ 가장 간편

**문서:** [web-starter README](./spring-structured-logging-web-starter/README.md)

---

### 시나리오 2: 수동 Bean 구성

**의존성:**
```kotlin
implementation("kr.co.ndgdng91:spring-structured-logging-web:1.0.0-SNAPSHOT")
```

**코드:**
```kotlin
@Configuration
class LoggingConfig {
    @Bean
    fun accessLoggingFilter(masker: SensitiveDataMasker): FilterRegistrationBean<AccessLoggingFilter> {
        val filter = AccessLoggingFilter(
            excludedPaths = listOf("/actuator/**"),
            excludedMethods = setOf(HttpMethod.OPTIONS),
            sensitiveDataMasker = masker
        )

        return FilterRegistrationBean<AccessLoggingFilter>().apply {
            setFilter(filter)
            addUrlPatterns("/*")
            order = Ordered.HIGHEST_PRECEDENCE
        }
    }
}
```

**특징:**
- ✅ 세밀한 제어 가능
- ✅ 동적 설정 구현 가능

**문서:** [web README](./spring-structured-logging-web/README.md)

---

### 시나리오 3: 로그 객체만 사용

**의존성:**
```kotlin
implementation("kr.co.ndgdng91:spring-structured-logging-core:1.0.0-SNAPSHOT")
```

**코드:**
```kotlin
val requestLog = RequestLog(
    url = "/api/users",
    method = "POST",
    ip = "127.0.0.1",
    headers = HttpHeaders(),
    body = """{"username":"test"}"""
)

val responseLog = ResponseLog(
    statusCode = "200",
    headers = HttpHeaders(),
    body = """{"id":123}"""
)

val accessLog = AccessLog.ok(requestLog, responseLog)
log.info("{}", accessLog)
```

**특징:**
- ✅ 최소 의존성
- ✅ 직접 로깅 제어

## 🔒 민감정보 마스킹

### 마스킹 필드 설정

마스킹할 필드는 **application.yml에서 명시적으로 지정**해야 합니다:

```yaml
ndgdng91:
  logging:
    web:
      masking:
        sensitive-fields:
          - password
          - token
          - apiKey
          - email
          - phoneNumber
```

**권장 필드 예시:**
- **인증**: password, token, secret, apiKey, authorization, accessToken, refreshToken
- **개인정보**: ssn, phoneNumber, email, address, birthDate, residentNumber
- **금융**: cardNumber, accountNumber, cvv, pin, bankAccount
- **암호화폐**: privateKey, mnemonic, seed, walletAddress

### 마스킹 동작

**요청 JSON:**
```json
{
  "username": "test@spring.co.kr",
  "password": "secret123",
  "accountNumber": "123-456-789"
}
```

**로그 출력:**
```json
{
  "username": "test@spring.co.kr",
  "password": "***MASKED***",
  "accountNumber": "***MASKED***"
}
```

## 🔧 버전 호환성

| 항목              | 버전      | 비고                                 |
|-----------------|---------|------------------------------------|
| **Java**        | 21+     | AWS Corretto 21, Virtual Thread 지원 |
| **Kotlin**      | 1.9.25  |                                    |
| **Spring Boot** | 3.4.13+ | 3.5.x도 호환                          |
| **Gradle**      | 8.11.1  | Wrapper 포함                         |

### Spring Boot 버전 지원

- ✅ **3.4.13**: 빌드 기준 버전, 완전 지원
- ✅ **3.5.x**: 하위 호환성으로 동작 확인
- ⏳ **4.x**: http-exchange 모듈 추가 예정

## 🧵 Virtual Thread 지원

이 라이브러리는 **MDC(Mapped Diagnostic Context)를 사용하지 않습니다**.

- ✅ `AccessLog` 객체를 직접 로깅
- ✅ ThreadLocal 문제 없음
- ✅ JDK 21+ Virtual Thread 환경에서 안전

**Virtual Thread 활성화:**
```yaml
spring:
  threads:
    virtual:
      enabled: true
```

## 🗺️ 로드맵

### v1.0.0 (현재)
- ✅ core: 핵심 로깅 데이터 구조 + 민감정보 마스킹
- ✅ web: Access Logging Filter
- ✅ web-starter: Web Auto-configuration
- ✅ restclient: RestClient 로깅 인터셉터
- ✅ restclient-starter: RestClient Auto-configuration
- ✅ feign: Feign 로깅 클라이언트
- ✅ feign-starter: Feign Auto-configuration
- ✅ Virtual Thread 지원 (MDC 미사용)
- ✅ 3가지 영역 마스킹 (Request Body, Query Params, Response Body)

### 향후 계획
- 💡 피드백 및 이슈 기반으로 개선 예정
- 💡 Spring Boot 4.x 호환성 검토 (릴리즈 후)

## 📖 상세 문서

- [Web Starter README](./spring-structured-logging-web-starter/README.md) - Web Auto-configuration 가이드
- [RestClient Starter README](./spring-structured-logging-restclient-starter/README.md) - RestClient 가이드
- [Feign Starter README](./spring-structured-logging-feign-starter/README.md) - Feign 가이드
- [Web Module README](./spring-structured-logging-web/README.md) - 수동 구성 가이드
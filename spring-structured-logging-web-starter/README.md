# Spring Structured Logging - Web Starter

Spring Boot 3.4+ 웹 애플리케이션을 위한 구조화된 로깅 Auto-configuration Starter 모듈입니다.

## 개요

이 모듈은 `spring-structured-logging-web` 모듈의 **Auto-configuration을 제공**합니다.

- Spring Boot Auto-configuration 포함
- application.yml 기반 설정 지원
- 별도 Bean 등록 없이 자동 구성

## 의존성 추가

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-web-starter:1.0.0")
}
```

## 기본 사용법

### 1. 의존성만 추가하면 자동 구성

별도 설정 없이 의존성만 추가하면 자동으로 Access Logging이 작동합니다.

**기본 동작:**
- 모든 HTTP 요청/응답 로깅
- 기본 제외 경로: `/actuator/health/**`, `/actuator/prometheus/**`, `/swagger-ui/**` 등
- 민감정보 마스킹 활성화

### 2. 설정 커스터마이징

`application.yml` 또는 `application.properties`에서 설정을 변경할 수 있습니다.

```yaml
ndgdng91:
  logging:
    web:
      # 로깅 제외 URI 패턴 (Ant 패턴 지원)
      excluded-paths:
        - /actuator/health/**
        - /actuator/prometheus/**
        - /swagger-ui/**
        - /v3/api-docs/**
        - /favicon.ico
        - /internal/**  # 추가 제외 경로

      # 로깅 제외 HTTP 메서드
      excluded-methods:
        - OPTIONS
        - HEAD

      # 민감정보 마스킹 설정
      masking:
        # 마스킹 활성화 여부 (기본: true)
        enabled: true

        # 마스킹 패턴 (기본: ***MASKED***)
        mask-pattern: "***REDACTED***"

        # Request Body 마스킹 (기본: true)
        request-body: true

        # Query Parameter 마스킹 (기본: true)
        request-params: true

        # Response Body 마스킹 (기본: true)
        response-body: true

        # 추가 마스킹 필드 (기본 필드 외 추가)
        sensitive-fields:
          - internalApiKey
          - customSecret
          - userPin
```

## 민감정보 마스킹

### 마스킹 필드 설정

⚠️ **중요**: 마스킹할 필드는 **application.yml에서 명시적으로 지정**해야 합니다.

기본적으로 마스킹되는 필드는 없으며, 사용자가 직접 설정해야 합니다:

```yaml
ndgdng91:
  logging:
    web:
      masking:
        enabled: true
        sensitive-fields:
          - password
          - token
          - apiKey
          - email
          - phoneNumber
          # ... 추가 필드
```

### 권장 마스킹 필드

다음 필드들을 마스킹하는 것을 권장합니다:

**인증 관련**
- password, pwd, passwd
- secret, token
- accessToken, refreshToken
- apiKey, authorization

**개인정보**
- ssn, residentNumber, residentRegistrationNumber
- idNumber, phoneNumber, phone, mobile
- email, address
- birthDate, birthday

**금융정보**
- cardNumber, accountNumber, bankAccount
- cvv, cvc, pin

**암호화폐**
- privateKey, mnemonic, seed
- walletAddress

### 마스킹 적용 범위

민감정보 마스킹은 세 가지 영역에 적용됩니다:

#### 1. Request Body (`request-body: true`)
- JSON 형식의 요청 본문
- 민감 필드만 선택적으로 마스킹
- Content-Type이 JSON인 경우에만 적용

**예시:**
```shell
// 원본 요청
POST /api/users
{
  "username": "test@example.com",
  "password": "secret123"
}

// 로그 출력
{
  "username": "test@example.com",
  "password": "***MASKED***"
}
```

#### 2. Query Parameters (`request-params: true`)
- URL의 쿼리 파라미터
- 민감 필드만 선택적으로 마스킹
- URL 로그에 마스킹된 값이 기록됨

**예시:**
```
// 원본 요청
GET /api/users?email=test@test.com&password=secret&token=abc123

// 로그 출력
url: "/api/users?email=***MASKED***&password=***MASKED***&token=***MASKED***"
```

#### 3. Response Body (`response-body: true`)
- JSON 형식의 응답 본문
- 민감 필드만 선택적으로 마스킹
- Content-Type이 JSON인 경우에만 적용

**예시:**
원본 응답
```json
{
  "id": 123,
  "username": "test",
  "token": "jwt-token-12345"
}
```
로그 출력
```json
{
  "id": 123,
  "username": "test",
  "token": "***MASKED***"
}
```

### 마스킹 예시

**요청 JSON**
```json
{
  "username": "user@example.com",
  "password": "mySecretPassword123",
  "accountNumber": "123-456-789"
}
```

**로그 출력**
```json
{
  "username": "user@example.com",
  "password": "***MASKED***",
  "accountNumber": "***MASKED***"
}
```

### 마스킹 비활성화

```yaml
ndgdng91:
  logging:
    web:
      masking:
        enabled: false
```

## 로그 형식

### 정상 요청

```
INFO  AccessLoggingFilter - AccessLog(
  errorMessage=null,
  request=RequestLog(
    url=/api/users,
    method=POST,
    ip=127.0.0.1,
    headers={Content-Type=[application/json], ...},
    body={"username":"test","password":"***MASKED***"}
  ),
  response=ResponseLog(
    statusCode=200,
    headers={Content-Type=[application/json]},
    body={"id":123,"username":"test"}
  )
)
```

### 에러 요청

```
ERROR AccessLoggingFilter - AccessLog(
  errorMessage=User not found,
  request=RequestLog(...),
  response=ResponseLog(statusCode=404, ...)
)
```

## 고급 설정

### 커스텀 SensitiveDataMasker Bean

더 복잡한 마스킹 로직이 필요하다면 직접 Bean을 등록할 수 있습니다:

```kotlin
@Configuration
class CustomMaskingConfig {

    @Bean
    fun sensitiveDataMasker(): SensitiveDataMasker {
        return SensitiveDataMasker(
            sensitiveFields = setOf(
                "customField1",
                "customField2"
            ) + SensitiveDataMasker.DEFAULT_SENSITIVE_FIELDS,
            maskPattern = "[REDACTED]"
        )
    }
}
```

### 커스텀 AccessLoggingFilter Bean

필터를 완전히 커스터마이징하려면:

```kotlin
@Configuration
class CustomFilterConfig {

    @Bean
    fun accessLoggingFilter(
        sensitiveDataMasker: SensitiveDataMasker
    ): AccessLoggingFilter {
        return AccessLoggingFilter(
            excludedPaths = listOf("/custom/**"),
            excludedMethods = setOf(HttpMethod.GET, HttpMethod.OPTIONS),
            sensitiveDataMasker = sensitiveDataMasker
        )
    }
}
```

## 성능 고려사항

- **Request/Response Body Caching**: ContentCachingRequestWrapper/ResponseWrapper 사용으로 약간의 메모리 오버헤드 발생
- **JSON 파싱**: 마스킹을 위해 Jackson으로 JSON 파싱 수행
- **경로 제외**: 자주 호출되는 헬스체크 엔드포인트는 `excluded-paths`에 추가 권장

## Virtual Thread 지원

이 모듈은 **MDC(Mapped Diagnostic Context)를 사용하지 않습니다**. 대신 AccessLog 객체를 직접 사용하여 로깅하므로 JDK 21+ Virtual Thread 환경에서도 안전하게 작동합니다.

## 문제 해결

### 로그가 기록되지 않음

1. `excluded-paths` 설정 확인
2. `excluded-methods` 설정 확인
3. 로그 레벨이 INFO 이상인지 확인

### JSON 마스킹이 작동하지 않음

1. 요청 Content-Type이 JSON인지 확인
2. `masking.enabled=true` 설정 확인
3. 필드명이 대소문자 무시하고 일치하는지 확인

### 성능 이슈

1. 자주 호출되는 경로를 `excluded-paths`에 추가
2. GET 요청을 `excluded-methods`에 추가 고려
3. `masking.enabled=false`로 마스킹 비활성화 고려

## 수동 구성 방법

Auto-configuration 없이 직접 Bean을 등록하여 사용하려면 `spring-structured-logging-web` 모듈을 사용하세요.

자세한 내용은 [web README](../spring-structured-logging-web/README.md)를 참조하세요.
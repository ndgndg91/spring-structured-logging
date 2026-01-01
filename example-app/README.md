# Spring Structured Logging 예제 애플리케이션

이 프로젝트는 `spring-structured-logging` 라이브러리를 사용하는 간단한 Spring Boot 애플리케이션입니다.

## 프로젝트 구조

```
example-app/
├── build.gradle.kts
├── settings.gradle.kts
├── src/
│   └── main/
│       ├── kotlin/
│       │   └── kr/co/spring/example/
│       │       ├── ExampleApplication.kt
│       │       ├── controller/
│       │       │   ├── UserController.kt
│       │       │   ├── CommentController.kt
│       │       │   └── PostController.kt
│       │       ├── service/
│       │       │   ├── UserService.kt
│       │       │   ├── CommentService.kt
│       │       │   └── PostService.kt
│       │       ├── client/
│       │       │   ├── UserFeignClient.kt      # JSONPlaceholder Users API
│       │       │   ├── CommentFeignClient.kt   # JSONPlaceholder Comments API (Feign)
│       │       │   └── PostClient.kt           # JSONPlaceholder Posts API (RestClient)
│       │       └── dto/
│       │           ├── UserRequest.kt
│       │           ├── UserResponse.kt
│       │           ├── CommentRequest.kt
│       │           ├── CommentResponse.kt
│       │           ├── PostRequest.kt
│       │           └── PostResponse.kt
│       └── resources/
│           └── application.yml
├── test-api.sh         # 전체 통합 테스트
├── test-web.sh         # Web Filter 로깅 테스트
├── test-restclient.sh  # RestClient 로깅 테스트
├── test-feign.sh       # Feign 로깅 테스트
├── test-examples.md    # 테스트 예제 문서
└── README.md
```

## 실행 방법

### 1. 애플리케이션 실행

```bash
./gradlew bootRun
```

### 2. API 테스트

#### 테스트 스크립트 실행
```bash
# 전체 통합 테스트 (Web, RestClient, Feign 모두)
./test-api.sh

# 개별 테스트
./test-web.sh         # Web Filter 로깅만
./test-restclient.sh  # RestClient 로깅만
./test-feign.sh       # Feign 로깅만 (여러 FeignClient 검증 포함)
```

#### 수동 API 테스트

##### 사용자 생성 (POST /api/v1/users/local)

```bash
curl -X POST http://localhost:8080/api/v1/users/local \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@spring.co.kr",
    "password": "secret123",
    "phoneNumber": "010-1234-5678"
  }'
```

**로그 출력 예시:**
```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "http-nio-8080-exec-1",
  "logger": "kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter",
  "url": "/api/v1/users",
  "method": "POST",
  "status_code": "200",
  "request_body": "{\"username\":\"testuser\",\"email\":\"test@spring.co.kr\",\"password\":\"***MASKED***\",\"phoneNumber\":\"***MASKED***\"}",
  "response_body": "{\"id\":1,\"username\":\"testuser\",\"email\":\"test@spring.co.kr\",\"message\":\"User created successfully\"}"
}
```

**주목할 점:**
- `password`와 `phoneNumber` 필드가 자동으로 `***MASKED***`로 마스킹됩니다.
- Virtual Thread가 활성화되어 있어 고성능 처리가 가능합니다.

##### 사용자 조회 - 외부 API (GET /api/v1/users/{id})

이 API는 **UserFeignClient**를 사용하여 JSONPlaceholder API에서 실제 사용자 데이터를 가져옵니다.

```bash
curl http://localhost:8080/api/v1/users/1
```

**주목할 점:**
- **Web Filter 로그**: Controller 진입점 로깅
- **Feign Client 로그**: 외부 API 호출 로깅 (`kr.co.ndgdng91.logging.feign.client.LoggingFeignClient`)
- JSONPlaceholder API의 실제 데이터 반환

##### 로그인 (POST /api/v1/users/login)

```bash
curl -X POST http://localhost:8080/api/v1/users/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "secret123"
  }'
```

**로그 출력 예시:**
```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "tomcat-handler-0",
  "logger": "kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter",
  "url": "/api/v1/users/login",
  "method": "POST",
  "status_code": "200",
  "request_body": "{\"username\":\"testuser\",\"password\":\"***MASKED***\"}",
  "response_body": "{\"token\":\"***MASKED***\",\"message\":\"Login successful\"}"
}
```

**주목할 점:**
- 요청의 `password`와 응답의 `token`이 모두 자동으로 마스킹됩니다.
- Virtual Thread 사용으로 `thread_name`이 `tomcat-handler-*` 형식

#### FeignClient 로깅 테스트

##### Comments API (CommentFeignClient)
```bash
# 단일 조회
curl http://localhost:8080/api/v1/comments/1

# 목록 조회 (최대 10개)
curl http://localhost:8080/api/v1/comments
```

##### Users API (UserFeignClient)
```bash
# 단일 조회
curl http://localhost:8080/api/v1/users/1

# 목록 조회 (최대 5개)
curl http://localhost:8080/api/v1/users
```

**주목할 점:**
- CommentFeignClient와 UserFeignClient 모두 동일한 `LoggingFeignClient` 사용
- 모든 FeignClient가 `@Primary` Client 빈 하나를 공유
- 로그의 `logger` 필드: `kr.co.ndgdng91.logging.feign.client.LoggingFeignClient`

#### RestClient 로깅 테스트

##### Posts API (PostClient)
```bash
# POST 요청
curl -X POST http://localhost:8080/api/v1/posts \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Test Post",
    "body": "Test content",
    "userId": 1,
    "apiKey": "secret-key-123"
  }'

# 단일 조회
curl http://localhost:8080/api/v1/posts/1

# 목록 조회 (최대 10개)
curl http://localhost:8080/api/v1/posts
```

**주목할 점:**
- RestClient 로그: `kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor`
- `apiKey` 필드 자동 마스킹

## 주요 기능

### 1. Auto-configuration
`application.yml` 설정만으로 자동으로 구조화된 로깅이 적용됩니다.

### 2. 민감정보 자동 마스킹
- **기본 마스킹 필드 (40+개)**: password, token, secret, apiKey, ssn, phoneNumber, email, cardNumber, privateKey 등
- **추가 필드 설정 가능**: `ndgdng91.logging.web.masking.sensitive-fields`로 추가 필드 지정

### 3. Virtual Thread 지원
MDC를 사용하지 않기 때문에 JDK 21+ Virtual Thread 환경에서 안전하게 작동합니다.

### 4. 경로/메서드 제외
특정 URI 패턴이나 HTTP 메서드를 로깅에서 제외할 수 있습니다.

### 5. 스택트레이스 제한
예외 발생 시 스택트레이스가 자동으로 제한됩니다 (깊이: 30줄, 길이: 4096자).

## 설정 커스터마이징

### application.yml 예시

```yaml
ndgdng91:
  logging:
    web:
      excluded-paths:
        - /actuator/**
        - /internal/**
      excluded-methods:
        - OPTIONS
        - HEAD
      masking:
        enabled: true
        mask-pattern: "***MASKED***"
        sensitive-fields:
          - customApiKey
          - internalToken
```

## 라이브러리 버전

- **Spring Structured Logging**: 1.0.0-SNAPSHOT
- **Spring Boot**: 3.4.13
- **Kotlin**: 1.9.25
- **JDK**: 21 (AWS Corretto)

## 참고 문서

- [메인 프로젝트 README](../README.md)
- [Web Starter 문서](../spring-structured-logging-web-starter/README.md)

# Spring Structured Logging - Feign Starter

Spring Cloud OpenFeign에 구조화된 로깅을 자동으로 적용하는 Starter입니다.

## 특징

- ✅ **자동 적용**: Starter 의존성만 추가하면 모든 Feign Client에 로깅 자동 적용
- 🔒 **민감정보 마스킹**: 40+ 기본 필드 자동 마스킹 (password, token, apiKey 등)
- 📊 **구조화된 JSON 로그**: Elasticsearch, CloudWatch 등으로 쉽게 파싱 가능
- 🎯 **세 가지 마스킹 영역**: Request Body, Query Parameters, Response Body 모두 지원
- ⚙️ **설정 가능**: application.yml로 세부 동작 커스터마이징

## 설치

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-feign-starter:1.0.0-SNAPSHOT")
}
```

### Gradle (Groovy)

```gradle
dependencies {
    implementation 'kr.co.ndgdng91:spring-structured-logging-feign-starter:1.0.0-SNAPSHOT'
}
```

### Maven

```xml
<dependency>
    <groupId>kr.co.ndgdng91</groupId>
    <artifactId>spring-structured-logging-feign-starter</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## 🚀 사용법

### 1. 의존성 추가

Starter 의존성만 추가하면 자동으로 모든 Feign Client에 로깅이 적용됩니다:

```kotlin
dependencies {
    implementation("org.springframework.cloud:spring-cloud-starter-openfeign")
    implementation("kr.co.ndgdng91:spring-structured-logging-feign-starter:1.0.0-SNAPSHOT")
}
```

### 2. Feign Client 정의

일반적인 방법으로 Feign Client를 정의하세요:

```kotlin
@FeignClient(name = "userClient", url = "https://api.example.com")
interface UserClient {

    @GetMapping("/users/{id}")
    fun getUser(@PathVariable id: Long): UserResponse

    @PostMapping("/users")
    fun createUser(@RequestBody request: CreateUserRequest): UserResponse
}
```

### 3. 자동 로깅 적용

별도 설정 없이 모든 Feign 요청/응답이 자동으로 로깅됩니다!

```kotlin
@Service
class UserService(
    private val userClient: UserClient
) {
    fun getUser(id: Long): UserResponse {
        // 이 호출이 자동으로 로깅됩니다
        return userClient.getUser(id)
    }
}
```

## 📋 로그 포맷

### 성공 요청 로그 예시

```json
{
  "level": "INFO",
  "timestamp": 1704067200000,
  "thread_name": "virtual-thread-1",
  "logger": "kr.co.ndgdng91.logging.feign.client.LoggingFeignClient",
  "message": "[FeignClient] duration=245ms",
  "error_message": "",
  "url": "https://api.example.com/users?email=***MASKED***",
  "method": "POST",
  "ip": "",
  "body": "{\"username\":\"john\",\"password\":\"***MASKED***\"}",
  "status_code": "200",
  "response": "{\"id\":1,\"username\":\"john\",\"token\":\"***MASKED***\"}"
}
```

### 에러 요청 로그 예시

```json
{
  "level": "ERROR",
  "timestamp": 1704067201000,
  "thread_name": "virtual-thread-2",
  "logger": "kr.co.ndgdng91.logging.feign.client.LoggingFeignClient",
  "message": "[FeignClient] duration=103ms",
  "error_message": "FeignException: 404 Not Found",
  "url": "https://api.example.com/users/999",
  "method": "GET",
  "status_code": "404"
}
```

## 🔒 민감정보 마스킹

### 마스킹 적용 범위

민감정보 마스킹은 세 가지 영역에 적용됩니다:

#### 1. Request Body (`request-body: true`)
- JSON 형식의 요청 본문
- 민감 필드만 선택적으로 마스킹

**예시:**
```kotlin
@PostMapping("/auth/login")
fun login(@RequestBody request: LoginRequest): TokenResponse
```
```shell
// 요청 본문
{
  "username": "user@example.com",
  "password": "secret123",
  "apiKey": "abc-def-ghi"
}

// 로그 출력
{
  "username": "user@example.com",
  "password": "***MASKED***",
  "apiKey": "***MASKED***"
}
```

#### 2. Query Parameters (`request-params: true`)
- URL의 쿼리 파라미터
- 민감 필드만 선택적으로 마스킹

**예시:**
```kotlin
@GetMapping("/users")
fun searchUsers(
    @RequestParam email: String,
    @RequestParam token: String
): List<UserResponse>
```
```shell
// 원본 요청
GET https://api.example.com/users?email=test@test.com&token=secret123

// 로그 출력
url: "https://api.example.com/users?email=***MASKED***&token=***MASKED***"
```

#### 3. Response Body (`response-body: true`)
- JSON 형식의 응답 본문
- 민감 필드만 선택적으로 마스킹

**예시:**
```kotlin
@GetMapping("/auth/me")
fun getCurrentUser(): UserResponse
```
```shell
// 응답 본문
{
  "id": 123,
  "username": "john",
  "accessToken": "jwt-token-12345",
  "refreshToken": "refresh-token-67890"
}

// 로그 출력
{
  "id": 123,
  "username": "john",
  "accessToken": "***MASKED***",
  "refreshToken": "***MASKED***"
}
```

### 마스킹 필드 설정

⚠️ **중요**: 마스킹할 필드는 **application.yml에서 명시적으로 지정**해야 합니다.

기본적으로 마스킹되는 필드는 없으며, 사용자가 직접 설정해야 합니다:

```yaml
ndgdng91:
  logging:
    feign:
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

## ⚙️ 설정

### 전체 설정 예시

```yaml
ndgdng91:
  logging:
    feign:
      # Feign 로깅 활성화 여부 (기본: true)
      enabled: true

      # 민감정보 마스킹 설정
      masking:
        # 마스킹 활성화 여부 (기본: true)
        enabled: true

        # Request Body 마스킹 (기본: true)
        request-body: true

        # Query Parameter 마스킹 (기본: true)
        request-params: true

        # Response Body 마스킹 (기본: true)
        response-body: true

        # 마스킹 패턴 (기본: "***MASKED***")
        mask-pattern: "***MASKED***"

        # 추가 민감정보 필드 (기본 필드 외 추가)
        sensitive-fields:
          - customSecretField
          - internalApiKey
          - companyToken
```

### 마스킹 비활성화

특정 마스킹 영역만 비활성화할 수 있습니다:

```yaml
ndgdng91:
  logging:
    feign:
      masking:
        enabled: true
        request-body: true
        request-params: false  # Query Parameter 마스킹 비활성화
        response-body: true
```

전체 마스킹을 비활성화하려면:

```yaml
ndgdng91:
  logging:
    feign:
      masking:
        enabled: false
```

### 로깅 완전 비활성화

Feign 로깅을 완전히 비활성화하려면:

```yaml
ndgdng91:
  logging:
    feign:
      enabled: false
```

## 🎯 고급 사용법

### 커스텀 SensitiveDataMasker

더 복잡한 마스킹 로직이 필요하다면 직접 Bean을 등록할 수 있습니다:

```kotlin
@Configuration
class CustomFeignMaskingConfig {

    @Bean("feignSensitiveDataMasker")
    fun customFeignSensitiveDataMasker(): SensitiveDataMasker {
        return SensitiveDataMasker(
            sensitiveFields = setOf(
                "customField1",
                "customField2",
                "internalSecret"
            ),
            maskPattern = "[REDACTED]",
            maskRequestBody = true,
            maskRequestParams = true,
            maskResponseBody = true
        )
    }
}
```

### 커스텀 Feign Client

특정 Feign Client만 다르게 설정하고 싶다면:

```kotlin
@Configuration
class CustomFeignClientConfig {

    @Bean
    @Qualifier("customFeignClient")
    fun customFeignClient(
        feignSensitiveDataMasker: SensitiveDataMasker
    ): Client {
        val httpsClient = Client.Default(
            createCustomSSLSocketFactory(),
            createCustomHostnameVerifier()
        )
        return LoggingFeignClient(httpsClient, feignSensitiveDataMasker)
    }
}
```

## 🧪 테스트

### 통합 테스트 예시

```kotlin
@SpringBootTest
@EnableFeignClients
class FeignLoggingIntegrationTest {

    @Autowired
    private lateinit var userClient: UserClient

    @Test
    fun `Feign should log HTTP requests with masking`() {
        // Given
        val request = CreateUserRequest(
            username = "test@example.com",
            password = "secret123",
            apiKey = "my-api-key"
        )

        // When
        val response = userClient.createUser(request)

        // Then
        // 로그가 다음과 같이 출력됨:
        // body: {"username":"test@example.com","password":"***MASKED***","apiKey":"***MASKED***"}
        assertThat(response).isNotNull
    }
}
```

## 🔧 트러블슈팅

### 로그가 출력되지 않는 경우

1. **Feign 의존성 확인**: `spring-cloud-starter-openfeign` 의존성이 있는지 확인
   ```kotlin
   dependencies {
       implementation("org.springframework.cloud:spring-cloud-starter-openfeign")
   }
   ```

2. **@EnableFeignClients 확인**: 메인 클래스에 어노테이션이 있는지 확인
   ```kotlin
   @SpringBootApplication
   @EnableFeignClients
   class Application
   ```

3. **설정 확인**: `ndgdng91.logging.feign.enabled=false`로 설정되지 않았는지 확인

### 마스킹이 작동하지 않는 경우

1. **필드명 확인**: 대소문자 구분 없이 매칭되는지 확인
   - `password`, `Password`, `PASSWORD` 모두 마스킹됨

2. **JSON 형식 확인**: Content-Type이 JSON인지 확인

3. **추가 필드 설정**: 기본 필드 외 추가 필드는 `sensitive-fields`에 명시

### Feign Client가 동작하지 않는 경우

1. **Spring Cloud 버전 확인**: Spring Boot 3.x와 호환되는 Spring Cloud 버전 사용
   ```kotlin
   dependencyManagement {
       imports {
           mavenBom("org.springframework.cloud:spring-cloud-dependencies:2023.0.0")
       }
   }
   ```

2. **Feign Client 스캔**: `@EnableFeignClients` 패키지 경로 확인

## 📊 성능 고려사항

- **응답 버퍼링**: Feign 응답을 버퍼링하므로 약간의 메모리 오버헤드 발생
- **JSON 파싱**: 마스킹을 위해 Jackson으로 JSON 파싱 수행
- **비동기 호출**: Virtual Thread 환경에서 안전하게 작동 (MDC 미사용)

## 🧵 Virtual Thread 지원

이 모듈은 **MDC(Mapped Diagnostic Context)를 사용하지 않습니다**. 대신 AccessLog 객체를 직접 사용하여 로깅하므로 JDK 21+ Virtual Thread 환경에서도 안전하게 작동합니다.

**Virtual Thread 활성화:**
```yaml
spring:
  threads:
    virtual:
      enabled: true
```

## 📚 관련 문서

- [Web Filter Starter](../spring-structured-logging-web-starter/README.md)
- [RestClient Starter](../spring-structured-logging-restclient-starter/README.md)
- [Feign Module](../spring-structured-logging-feign/README.md)
- [Main README](../README.md)

## 🤝 기여

버그 리포트나 기능 제안은 이슈 트래커를 통해 제출해 주세요.

---

**문의**: Backend Team

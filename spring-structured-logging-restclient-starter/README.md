# Spring Structured Logging - RestClient Starter

Spring Boot 3.x의 RestClient에 구조화된 로깅을 자동으로 적용하는 Starter입니다.

## 특징

- ✅ **자동 적용**: Starter 의존성만 추가하면 모든 RestClient에 로깅 자동 적용
- 🔒 **민감정보 마스킹**: 40+ 기본 필드 자동 마스킹 (password, token, apiKey 등)
- 📊 **구조화된 JSON 로그**: Elasticsearch, CloudWatch 등으로 쉽게 파싱 가능
- 🛡️ **자동 검증**: RestClient 빈 생성 시 로깅 인터셉터 포함 여부 자동 검증
- ⚙️ **설정 가능**: application.yml로 세부 동작 커스터마이징

## 설치

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-restclient-starter:1.0.0-SNAPSHOT")
}
```

### Gradle (Groovy)

```gradle
dependencies {
    implementation 'kr.co.ndgdng91:spring-structured-logging-restclient-starter:1.0.0-SNAPSHOT'
}
```

### Maven

```xml
<dependency>
    <groupId>kr.co.ndgdng91</groupId>
    <artifactId>spring-structured-logging-restclient-starter</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## ⚠️ 중요: RestClient 빈 생성 시 주의사항

RestClient 빈을 생성할 때 **반드시 `RestClient.Builder`를 파라미터로 주입**받아야 합니다.

### ✅ 올바른 방법 (Builder 주입)

```kotlin
@Configuration
class RestClientConfig {

    @Bean
    fun restClient(builder: RestClient.Builder): RestClient {  // ← Builder 주입 필수!
        return builder
            .baseUrl("https://api.example.com")
            .build()
    }
}
```

### ❌ 잘못된 방법 (로깅 적용 안됨)

```kotlin
@Configuration
class RestClientConfig {

    @Bean
    fun restClient(): RestClient {  // ← Builder 주입 없음
        return RestClient.builder()  // ❌ 새 Builder 인스턴스 생성
            .baseUrl("https://api.example.com")
            .build()
        // ⚠️ RestClientLoggingInterceptor가 적용되지 않습니다!
    }
}
```

### 🔍 이유

Spring Boot의 `RestClientCustomizer`는 **Spring이 관리하는 `RestClient.Builder` 빈에만 적용**됩니다.

- `RestClient.builder()`를 직접 호출하면 새로운 Builder 인스턴스가 생성됩니다
- 새로운 인스턴스에는 Spring의 Customizer가 적용되지 않습니다
- 결과적으로 `RestClientLoggingInterceptor`가 누락됩니다

## 🛡️ 자동 검증 기능

이 Starter는 애플리케이션 시작 시 자동으로 RestClient 빈을 검증합니다:

### 기본 동작 (경고 모드)

RestClientLoggingInterceptor가 누락된 경우 **경고 로그**를 출력합니다:

```
⚠️  RestClient bean 'myRestClient' does not have RestClientLoggingInterceptor!

This means HTTP requests from this RestClient will NOT be logged.

✅ Correct way (inject RestClient.Builder):
@Bean
fun myRestClient(builder: RestClient.Builder): RestClient {
    return builder
        .baseUrl("https://api.example.com")
        .build()
}

❌ Wrong way (direct instantiation):
@Bean
fun myRestClient(): RestClient {
    return RestClient.builder()  // ← Interceptor NOT applied!
        .baseUrl("https://api.example.com")
        .build()
}
```

### Strict 모드 (예외 발생)

애플리케이션 시작을 차단하려면 strict 모드를 활성화하세요:

```yaml
ndgdng91:
  logging:
    restclient:
      validation:
        enabled: true
        strict: true  # ← 인터셉터 누락 시 예외 발생
```

### 검증 비활성화

검증을 완전히 비활성화할 수도 있습니다 (권장하지 않음):

```yaml
ndgdng91:
  logging:
    restclient:
      validation:
        enabled: false
```

## 📋 로그 포맷

### 요청 로그 예시

```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "http-nio-8080-exec-1",
  "logger": "kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor",
  "message": "RestClient Request",
  "url": "https://api.example.com/users",
  "method": "POST",
  "body": "{\"username\":\"john\",\"password\":\"***MASKED***\"}"
}
```

### 응답 로그 예시

```json
{
  "level": "INFO",
  "timestamp": 1234567891,
  "thread_name": "http-nio-8080-exec-1",
  "logger": "kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor",
  "message": "RestClient Response",
  "url": "https://api.example.com/users",
  "method": "POST",
  "status_code": "200",
  "body": "{\"id\":1,\"username\":\"john\",\"token\":\"***MASKED***\"}"
}
```

## ⚙️ 설정

### 전체 설정 예시

```yaml
ndgdng91:
  logging:
    restclient:
      # RestClient 로깅 활성화 여부 (기본: true)
      enabled: true

      # 민감정보 마스킹 설정
      masking:
        # 마스킹 활성화 여부 (기본: true)
        enabled: true

        # 마스킹 패턴 (기본: "***MASKED***")
        mask-pattern: "***MASKED***"

        # 추가 민감정보 필드 (기본 40+ 필드에 추가)
        sensitive-fields:
          - customSecretField
          - internalApiKey

      # RestClient 빈 검증 설정
      validation:
        # 검증 활성화 여부 (기본: true)
        enabled: true

        # Strict 모드 (기본: false)
        # true: 인터셉터 누락 시 예외 발생
        # false: 경고 로그만 출력
        strict: false
```

### 마스킹 필드 설정

⚠️ **중요**: 마스킹할 필드는 **application.yml에서 명시적으로 지정**해야 합니다.

기본적으로 마스킹되는 필드는 없으며, 사용자가 직접 설정해야 합니다:

```yaml
ndgdng91:
  logging:
    restclient:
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

**인증**: password, token, secret, apiKey, authorization, accessToken, refreshToken
**개인정보**: ssn, phoneNumber, email, address, birthDate
**금융**: cardNumber, accountNumber, cvv, pin, bankAccount
**암호화폐**: privateKey, mnemonic, seed, walletAddress

## 🧪 테스트 가이드

### 1. ArchUnit 테스트 추가 (권장)

빌드 타임에 RestClient 빈 생성 규칙을 검증하세요:

```kotlin
// build.gradle.kts
dependencies {
    testImplementation("com.tngtech.archunit:archunit-junit5:1.2.1")
}
```

```kotlin
@AnalyzeClasses(
    packages = ["com.example"],
    importOptions = [ImportOption.DoNotIncludeTests::class]
)
class RestClientArchitectureTest {

    @ArchTest
    val `RestClient bean must inject RestClient_Builder parameter` =
        methods()
            .that().areAnnotatedWith(Bean::class.java)
            .and().haveRawReturnType(RestClient::class.java)
            .should().haveRawParameterTypes(RestClient.Builder::class.java)
            .because("RestClient beans MUST inject RestClient.Builder to apply logging")
}
```

이 테스트는 개발자가 실수로 Builder 주입 없이 RestClient 빈을 생성하는 것을 방지합니다.

### 2. 통합 테스트

```kotlin
@SpringBootTest
class RestClientLoggingIntegrationTest {

    @Autowired
    private lateinit var restClient: RestClient

    @Test
    fun `RestClient should have RestClientLoggingInterceptor`() {
        // Reflection으로 검증
        val defaultRestClientClass = Class.forName("org.springframework.web.client.DefaultRestClient")
        val interceptorsField = defaultRestClientClass.getDeclaredField("interceptors")
        interceptorsField.isAccessible = true

        val interceptors = interceptorsField.get(restClient) as List<*>

        assertThat(interceptors)
            .anyMatch { it is RestClientLoggingInterceptor }
    }
}
```

## 🔧 트러블슈팅

### 로그가 출력되지 않는 경우

1. **Builder 주입 확인**: RestClient 빈 생성 시 `RestClient.Builder` 파라미터를 주입받았는지 확인
   ```kotlin
   // ✅ 올바름
   fun restClient(builder: RestClient.Builder): RestClient

   // ❌ 잘못됨
   fun restClient(): RestClient
   ```

2. **애플리케이션 로그 확인**: 시작 시 경고 메시지가 있는지 확인
   ```
   ⚠️  RestClient bean 'xxx' does not have RestClientLoggingInterceptor!
   ```

3. **설정 확인**: `ndgdng91.logging.restclient.enabled=false`로 설정되지 않았는지 확인

### 특정 RestClient만 로깅에서 제외하고 싶은 경우

개별 RestClient 빈에서 Builder를 직접 생성하세요 (권장하지 않음):

```kotlin
@Bean
fun specialRestClient(): RestClient {
    // 이 RestClient는 로깅되지 않습니다
    return RestClient.builder()
        .baseUrl("https://special-api.com")
        .build()
}
```

하지만 일관성을 위해 **모든 RestClient에 로깅을 적용하는 것을 강력히 권장**합니다.

## 📚 관련 문서

- [Web Filter Starter](../spring-structured-logging-web-starter/README.md)

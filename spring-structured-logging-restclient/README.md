# Spring Structured Logging RestClient

Spring Boot 3.x RestClient용 구조화된 로깅 인터셉터입니다.

## 특징

- ✅ RestClient 요청/응답 자동 로깅
- ✅ 구조화된 JSON 로그 포맷
- ✅ 민감정보 자동 마스킹 (요청 body)
- ✅ 요청 실행 시간 측정
- ✅ 예외 상황 처리

## 사용 방법

### 1. 의존성 추가 (Auto-configuration 사용 - 권장)

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-restclient-starter:1.0.0-SNAPSHOT")
}
```

### 2. 설정 (application.yml)

```yaml
ndgdng91:
  logging:
    restclient:
      enabled: true  # 기본값: true
      masking:
        enabled: true
        mask-pattern: "***MASKED***"
        sensitive-fields:
          - customApiKey
```

### 3. RestClient 사용

Auto-configuration이 활성화되어 있으면, 모든 RestClient가 자동으로 로깅됩니다:

```kotlin
@Configuration
class RestClientConfig {
    @Bean
    fun restClient(builder: RestClient.Builder): RestClient {
        return builder
            .baseUrl("https://api.example.com")
            .build()
        // 로깅 인터셉터가 자동으로 추가됨
    }
}
```

### 4. 로그 출력 예시

```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "http-nio-8080-exec-1",
  "logger": "kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor",
  "message": "[RestClient] duration=123ms ...",
  "url": "https://api.example.com/users",
  "method": "POST",
  "body": "{\"username\":\"test\",\"password\":\"***MASKED***\"}",
  "status_code": "200",
  "response": "{\"id\":1,\"username\":\"test\"}"
}
```

## 수동 설정

Auto-configuration을 사용하지 않고 수동으로 설정하려면:

```kotlin
dependencies {
    implementation("kr.co.ndgdng91:spring-structured-logging-restclient:1.0.0-SNAPSHOT")
}
```

```kotlin
@Configuration
class RestClientConfig {
    @Bean
    fun restClient(): RestClient {
        val masker = SensitiveDataMasker()
        val interceptor = RestClientLoggingInterceptor(masker)

        return RestClient.builder()
            .baseUrl("https://api.example.com")
            .requestInterceptor(interceptor)
            .build()
    }
}
```

## 주요 클래스

### RestClientLoggingInterceptor

RestClient의 `ClientHttpRequestInterceptor`를 구현하여 요청/응답을 로깅합니다.

**특징:**
- 요청 body 민감정보 마스킹
- 응답 body 버퍼링 (스트림 재사용 가능)
- 요청 실행 시간 측정
- 예외 상황 처리

### RestClientLoggingCustomizer

Spring Boot의 `RestClientCustomizer`를 구현하여 모든 RestClient에 로깅 인터셉터를 자동 추가합니다.

## 참고

- [메인 README](../README.md)
- [Web Module](../spring-structured-logging-web/README.md)

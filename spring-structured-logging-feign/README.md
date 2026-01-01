# Feign Client 아키텍처: @Primary가 모든 FeignClient에 적용되는 이유

## 🤔 문제 상황

MSA 환경에서 여러 개의 `@FeignClient`를 사용할 때, 다음과 같은 의문이 생길 수 있습니다:

```kotlin
@Bean
@Primary
fun feignClient(feignSensitiveDataMasker: SensitiveDataMasker): Client {
    val defaultClient = Client.Default(null, null)
    return LoggingFeignClient(defaultClient, feignSensitiveDataMasker)
}
```

**"@Primary Client 빈 하나만 등록했는데, 여러 개의 FeignClient가 모두 이 빈을 사용할까?"**

## ✅ 답변: 네, 모든 FeignClient가 동일한 Client 빈을 공유합니다

### 이유

Spring Cloud OpenFeign의 아키텍처에서 **`Client`는 모든 FeignClient가 공유하는 저수준 HTTP 실행 엔진**이기 때문입니다.

## 📐 Spring Cloud OpenFeign 아키텍처

```
[Application Layer]
├── CommentFeignClient (@FeignClient)  ─┐
├── UserFeignClient (@FeignClient)     ├─→ [모두 동일한 Client 사용]
├── OrderFeignClient (@FeignClient)    ─┘
                                         │
                                         ↓
                               [@Primary LoggingFeignClient]
                                         │
                                         ↓
                                 [Client.Default]
                                         │
                                         ↓
                                 [실제 HTTP 요청 실행]
```

### 계층별 역할

| 계층                     | 역할                  | 인스턴스 수                           |
|------------------------|---------------------|----------------------------------|
| **@FeignClient 인터페이스** | 각 외부 서비스의 API 정의    | N개 (서비스 수만큼)                     |
| **Feign.Builder**      | FeignClient 인스턴스 생성 | N개 (각 @FeignClient마다)            |
| **Client**             | 실제 HTTP 요청 실행       | **1개 (ApplicationContext에 싱글톤)** |

## 🔍 내부 동작 원리

### 1. FeignClient 등록 과정

```kotlin
// 1. CommentFeignClient 인터페이스 정의
@FeignClient(name = "commentClient", url = "https://api1.com")
interface CommentFeignClient {
    @GetMapping("/comments/{id}")
    fun findComment(@PathVariable id: Int): CommentResponse
}

// 2. UserFeignClient 인터페이스 정의
@FeignClient(name = "userClient", url = "https://api2.com")
interface UserFeignClient {
    @GetMapping("/users/{id}")
    fun findUser(@PathVariable id: Int): UserResponse
}
```

### 2. Spring Boot 시작 시

```
1. FeignAutoConfiguration 실행
   └─> FeignClientFactoryBean 등록 (각 @FeignClient마다)

2. ApplicationContext에 Client 빈 조회
   └─> @Primary가 붙은 LoggingFeignClient 발견

3. 각 FeignClientFactoryBean이 프록시 생성
   ├─> CommentFeignClient 프록시 생성
   │   └─> Feign.Builder.client(LoggingFeignClient) 설정
   └─> UserFeignClient 프록시 생성
       └─> Feign.Builder.client(LoggingFeignClient) 설정
```

### 3. 런타임 호출 흐름

```
1. commentService.findComment(1) 호출
   ↓
2. CommentFeignClient 프록시의 메서드 호출
   ↓
3. Feign.Builder가 Request 객체 생성
   ↓
4. LoggingFeignClient.execute(request) 호출  ← [로깅 발생]
   ↓
5. Client.Default.execute(request) 호출
   ↓
6. 실제 HTTP 요청 실행

---

1. userService.findUser(1) 호출
   ↓
2. UserFeignClient 프록시의 메서드 호출
   ↓
3. Feign.Builder가 Request 객체 생성
   ↓
4. LoggingFeignClient.execute(request) 호출  ← [로깅 발생, 동일 인스턴스]
   ↓
5. Client.Default.execute(request) 호출
   ↓
6. 실제 HTTP 요청 실행
```

## 🧪 실제 검증 결과

### 테스트 시나리오

1. **CommentFeignClient**: `https://jsonplaceholder.typicode.com/comments/1` 호출
2. **UserFeignClient**: `https://jsonplaceholder.typicode.com/users/1` 호출

### 로그 결과

CommentFeignClient 호출 로그
```json
{
  "level": "INFO",
  "logger": "kr.co.ndgdng91.logging.feign.client.LoggingFeignClient",
  "url": "https://jsonplaceholder.typicode.com/comments/1",
  "method": "GET",
  "status_code": "200"
}
```
UserFeignClient 호출 로그
```json
{
  "level": "INFO",
  "logger": "kr.co.ndgdng91.logging.feign.client.LoggingFeignClient",
  "url": "https://jsonplaceholder.typicode.com/users/1",
  "method": "GET",
  "status_code": "200"
}
```

**결과**: 두 FeignClient 모두 `LoggingFeignClient`를 통해 로깅됨 ✅

## 📚 핵심 개념 정리

### Client의 역할

`Client`는 Feign의 **HTTP 실행 엔진**입니다:

```kotlin
interface Client {
    fun execute(request: Request, options: Request.Options): Response
}
```

- 모든 HTTP 요청은 반드시 `Client.execute()` 메서드를 통과
- FeignClient 인터페이스의 개수와 무관하게 하나의 Client 인스턴스가 모든 요청 처리
- ApplicationContext에서 싱글톤으로 관리

### @Primary의 의미

```kotlin
@Bean
@Primary  // ← Client 타입 빈이 여러 개일 때 우선 선택
fun feignClient(/*...*/): Client {
    return LoggingFeignClient(/*...*/)
}
```

- `Client` 타입 빈이 여러 개 등록되어 있을 때 어떤 것을 사용할지 명시
- 현재는 LoggingFeignClient 하나만 있으므로 `@Primary` 없어도 동작
- 하지만 명시적으로 우선순위를 표현하기 위해 사용 권장

## 🎯 설계 장점

### 1. 중앙 집중식 로깅

```kotlin
// 하나의 LoggingFeignClient가 모든 HTTP 호출을 처리
@Bean
@Primary
fun feignClient(feignSensitiveDataMasker: SensitiveDataMasker): Client {
    return LoggingFeignClient(defaultClient, feignSensitiveDataMasker)
}
```

- 모든 FeignClient의 로깅 로직을 한 곳에서 관리
- 로깅 정책 변경 시 LoggingFeignClient만 수정하면 됨
- 민감정보 마스킹 정책도 중앙에서 통합 관리

### 2. 투명한 적용

```kotlin
// 개발자는 일반 FeignClient처럼 사용
@FeignClient(name = "orderClient", url = "...")
interface OrderFeignClient {
    @PostMapping("/orders")
    fun createOrder(@RequestBody request: OrderRequest): OrderResponse
}

// 자동으로 LoggingFeignClient를 통해 로깅됨
orderClient.createOrder(request)
```

- FeignClient 인터페이스에 어떤 어노테이션이나 설정도 필요 없음
- starter 의존성만 추가하면 자동으로 로깅 적용
- 기존 코드 수정 불필요

### 3. 확장성

```kotlin
// 추가 기능을 체인으로 연결 가능
@Bean
@Primary
fun feignClient(
    feignSensitiveDataMasker: SensitiveDataMasker,
    metricCollector: MetricCollector
): Client {
    val defaultClient = Client.Default(null, null)
    val loggingClient = LoggingFeignClient(defaultClient, feignSensitiveDataMasker)
    return MetricCollectingClient(loggingClient, metricCollector)  // 메트릭 수집 추가
}
```

## ⚠️ 주의사항

### FeignClient별 커스텀 Client 설정 시

만약 특정 FeignClient에 개별 Client를 설정하면, 해당 FeignClient는 LoggingFeignClient를 사용하지 않습니다:

```kotlin
@Configuration
class CustomFeignConfig {
    @Bean
    fun customClient(): Client {
        return Client.Default(null, null)  // LoggingFeignClient를 거치지 않음
    }
}

@FeignClient(
    name = "specialClient",
    url = "...",
    configuration = [CustomFeignConfig::class]  // ← 개별 Client 사용
)
interface SpecialFeignClient {
    // 이 FeignClient의 요청은 LoggingFeignClient를 거치지 않음
}
```

**해결 방법**: 개별 설정에서도 LoggingFeignClient를 사용하도록 수정

```kotlin
@Configuration
class CustomFeignConfig(
    private val feignSensitiveDataMasker: SensitiveDataMasker
) {
    @Bean
    fun customClient(): Client {
        val defaultClient = Client.Default(null, null)
        return LoggingFeignClient(defaultClient, feignSensitiveDataMasker)
    }
}
```

## 📝 결론

**"@Primary Client 빈 하나면 모든 FeignClient에 로깅이 적용되는가?"**

→ **예, 적용됩니다.**

이유:
1. `Client`는 Feign의 저수준 HTTP 실행 엔진
2. 모든 `@FeignClient` 인터페이스가 동일한 `Client` 빈을 공유
3. ApplicationContext에서 싱글톤으로 관리되는 하나의 Client 인스턴스
4. `@Primary`가 붙은 LoggingFeignClient가 모든 HTTP 요청 처리

따라서 MSA 환경에서 10개, 100개의 FeignClient를 사용해도 모든 HTTP 요청이 LoggingFeignClient를 통과하여 로깅됩니다.

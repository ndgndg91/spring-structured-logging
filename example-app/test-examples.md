# API 테스트 예제

## 실행 방법

### 1. 전체 테스트 실행
```bash
./test-api.sh
```

### 2. 개별 테스트 실행
아래 curl 명령어를 직접 실행하거나 복사해서 사용하세요.

---

## Web Filter 로깅 테스트

### 1. 사용자 생성 (민감정보 마스킹)

**요청:**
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

**예상 응답:**
```json
{
  "id": "1",
  "username": "testuser",
  "email": "test@spring.co.kr",
  "message": "User created successfully"
}
```

**로그 확인 사항:**
- `password`: `***MASKED***`
- `email`: `***MASKED***`
- `phoneNumber`: `***MASKED***`

---

### 2. 사용자 조회 (UserFeignClient - 외부 API)

**요청:**
```bash
curl http://localhost:8080/api/v1/users/1
```

**예상 응답:**
```json
{
  "id": 1,
  "name": "Leanne Graham",
  "username": "Bret",
  "email": "Sincere@april.biz",
  "address": {
    "street": "Kulas Light",
    "suite": "Apt. 556",
    "city": "Gwenborough",
    "zipcode": "92998-3874",
    "geo": {
      "lat": "-37.3159",
      "lng": "81.1496"
    }
  },
  "phone": "1-770-736-8031 x56442",
  "website": "hildegard.org",
  "company": {
    "name": "Romaguera-Crona",
    "catchPhrase": "Multi-layered client-server neural-net",
    "bs": "harness real-time e-markets"
  }
}
```

**로그 확인 사항:**
- **Web Filter 로그**: Controller 진입점
- **Feign 로그**: UserFeignClient → JSONPlaceholder API 호출 (`logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient'`)

---

### 3. 로그인 (token 마스킹)

**요청:**
```bash
curl -X POST http://localhost:8080/api/v1/users/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "secret123"
  }'
```

**예상 응답:**
```json
{
  "token": "jwt-token-12345",
  "message": "Login successful"
}
```

**로그 확인 사항:**
- 요청 body의 `password`: `***MASKED***`

---

## RestClient 로깅 테스트

### 4. 외부 API POST 호출 (민감정보 마스킹)

**요청:**
```bash
curl -X POST http://localhost:8080/api/v1/posts \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Test Post",
    "body": "This is a test post",
    "userId": 1,
    "apiKey": "secret-api-key-12345"
  }'
```

**예상 응답:**
```json
{
  "id": 101,
  "title": "Test Post",
  "body": "This is a test post",
  "userId": 1
}
```

**로그 확인 사항:**
- **Web Filter 로그**: Controller 진입점 로깅
  - URL: `/api/v1/posts`
  - `apiKey`: `***MASKED***`

- **RestClient 로그**: 외부 API 호출 로깅
  - URL: `https://jsonplaceholder.typicode.com/posts`
  - `apiKey`: `***MASKED***`
  - 응답 status: `201`

---

### 5. 외부 API GET 호출 (단일 항목)

**요청:**
```bash
curl http://localhost:8080/api/v1/posts/1
```

**예상 응답:**
```json
{
  "id": 1,
  "title": "sunt aut facere...",
  "body": "quia et suscipit...",
  "userId": 1
}
```

**로그 확인 사항:**
- **Web Filter 로그**: GET 요청
- **RestClient 로그**: 외부 API GET 호출

---

### 6. 외부 API GET 호출 (목록 조회)

**요청:**
```bash
curl http://localhost:8080/api/v1/posts
```

**예상 응답:**
```json
[
  {"id": 1, "title": "...", "body": "...", "userId": 1},
  {"id": 2, "title": "...", "body": "...", "userId": 1}
]
```

---

## Feign 로깅 테스트

### 7. 외부 API POST 호출 (Feign, 민감정보 마스킹)

**요청:**
```bash
curl -X POST http://localhost:8080/api/v1/comments \
  -H "Content-Type: application/json" \
  -d '{
    "postId": 1,
    "name": "Test Comment",
    "email": "test@example.com",
    "body": "This is a test comment via Feign",
    "apiKey": "secret-feign-key-12345"
  }'
```

**예상 응답:**
```json
{
  "id": 501,
  "postId": 1,
  "name": "Test Comment",
  "email": "test@example.com",
  "body": "This is a test comment via Feign"
}
```

**로그 확인 사항:**
- **Web Filter 로그**: Controller 진입점 로깅
  - URL: `/api/v1/comments`
  - `email`: `***MASKED***`
  - `apiKey`: `***MASKED***`

- **Feign 로그**: 외부 API 호출 로깅
  - Logger: `kr.co.ndgdng91.logging.feign.client.LoggingFeignClient`
  - URL: `https://jsonplaceholder.typicode.com/comments`
  - `email`: `***MASKED***`
  - `apiKey`: `***MASKED***`
  - 응답 status: `201`

---

### 8. 외부 API GET 호출 (Feign, 단일 항목)

**요청:**
```bash
curl http://localhost:8080/api/v1/comments/1
```

**예상 응답:**
```json
{
  "id": 1,
  "postId": 1,
  "name": "id labore ex et quam laborum",
  "email": "Eliseo@gardner.biz",
  "body": "laudantium enim quasi est quidem magnam..."
}
```

**로그 확인 사항:**
- **Web Filter 로그**: GET 요청
- **Feign 로그**: 외부 API GET 호출 (`logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient'`)

---

### 9. 외부 API GET 호출 (Feign, 목록 조회)

**요청:**
```bash
curl http://localhost:8080/api/v1/comments
```

**예상 응답:**
```json
[
  {"id": 1, "postId": 1, "name": "...", "email": "...", "body": "..."},
  {"id": 2, "postId": 1, "name": "...", "email": "...", "body": "..."}
]
```

---

## 로그 제외 테스트

### 10. 제외된 경로 (로깅 안됨)

**요청:**
```bash
curl http://localhost:8080/health
```

**예상 동작:**
- HTTP 404 (엔드포인트가 실제로 구현되지 않음)
- **로그 출력 없음** (excluded-paths에 포함됨)

---

## 로그 포맷 예시

### Web Filter 로그
```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "tomcat-handler-0",
  "logger": "kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter",
  "error_message": "",
  "url": "/api/v1/users",
  "method": "POST",
  "ip": "0:0:0:0:0:0:0:1",
  "body": "{\"username\":\"testuser\",\"password\":\"***MASKED***\"}",
  "status_code": "200"
}
```

### RestClient 로그
```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "tomcat-handler-0",
  "logger": "kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor",
  "error_message": "",
  "url": "https://jsonplaceholder.typicode.com/posts",
  "method": "POST",
  "ip": "",
  "body": "{\"title\":\"Test Post\",\"apiKey\":\"***MASKED***\"}",
  "status_code": "201"
}
```

### Feign 로그
```json
{
  "level": "INFO",
  "timestamp": 1234567890,
  "thread_name": "tomcat-handler-0",
  "logger": "kr.co.ndgdng91.logging.feign.client.LoggingFeignClient",
  "error_message": "",
  "url": "https://jsonplaceholder.typicode.com/comments",
  "method": "POST",
  "ip": "",
  "body": "{\"name\":\"Test Comment\",\"email\":\"***MASKED***\",\"apiKey\":\"***MASKED***\"}",
  "status_code": "201"
}
```

---

## 설정 변경 테스트

### 마스킹 비활성화
`application.yml` 수정:
```yaml
ndgdng91:
  logging:
    web:
      masking:
        enabled: false  # 마스킹 비활성화
    restclient:
      masking:
        enabled: false  # 마스킹 비활성화
    feign:
      masking:
        enabled: false  # 마스킹 비활성화
```

애플리케이션 재시작 후 동일한 curl 명령어 실행하면 민감정보가 마스킹되지 않고 그대로 출력됩니다.

---

## 참고 사항

- **Virtual Thread**: JDK 21의 Virtual Thread가 활성화되어 있어 `thread_name`이 `tomcat-handler-*` 형식으로 표시됩니다.
- **JSON 로그**: 모든 로그가 구조화된 JSON 포맷으로 출력되어 Elasticsearch, CloudWatch 등으로 쉽게 파싱 가능합니다.
- **민감정보 필드**: 기본 40+ 필드가 자동으로 마스킹되며, 추가 필드는 `application.yml`에서 설정 가능합니다.

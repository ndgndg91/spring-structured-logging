#!/bin/bash

# Spring Structured Logging Example App - API Test Script
# 이 스크립트는 Web Filter 및 RestClient 로깅을 테스트합니다.

BASE_URL="http://localhost:8080"

echo "=================================="
echo "Spring Structured Logging Test"
echo "=================================="
echo ""

# 색상 정의
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 1. User API 테스트 (Web Filter 로깅)
echo -e "${BLUE}[Test 1] User Creation (Web Filter Logging)${NC}"
echo "POST /api/v1/users/local - 민감정보(password, email, phoneNumber) 마스킹 확인"
echo ""
curl -X POST ${BASE_URL}/api/v1/users/local \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@spring.co.kr",
    "password": "secret123",
    "phoneNumber": "010-1234-5678"
  }'
echo -e "\n"
sleep 2

# 2. User 조회 (UserFeignClient - 외부 API)
echo -e "${GREEN}[Test 2] User Retrieval (UserFeignClient)${NC}"
echo "GET /api/v1/users/1 - UserFeignClient 외부 API 호출"
echo ""
curl ${BASE_URL}/api/v1/users/1
echo -e "\n"
sleep 2

# 3. Login (token 마스킹 확인)
echo -e "${BLUE}[Test 3] User Login (token masking)${NC}"
echo "POST /api/v1/users/login - password, token 마스킹 확인"
echo ""
curl -X POST ${BASE_URL}/api/v1/users/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "secret123"
  }'
echo -e "\n"
sleep 2

# 4. RestClient POST (외부 API 호출 + 민감정보 마스킹)
echo -e "${GREEN}[Test 4] RestClient POST (External API + Masking)${NC}"
echo "POST /api/v1/posts - RestClient 로깅 + apiKey 마스킹 확인"
echo ""
curl -X POST ${BASE_URL}/api/v1/posts \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Test Post from Script",
    "body": "This is a test post with sensitive data",
    "userId": 1,
    "apiKey": "secret-api-key-12345"
  }'
echo -e "\n"
sleep 2

# 5. RestClient GET
echo -e "${GREEN}[Test 5] RestClient GET (External API)${NC}"
echo "GET /api/v1/posts/1 - RestClient 로깅 확인"
echo ""
curl ${BASE_URL}/api/v1/posts/1
echo -e "\n"
sleep 2

# 6. RestClient GET All (처음 10개)
echo -e "${GREEN}[Test 6] RestClient GET All (External API)${NC}"
echo "GET /api/v1/posts - 외부 API에서 모든 posts 조회 (최대 10개)"
echo ""
curl ${BASE_URL}/api/v1/posts
echo -e "\n"
sleep 2

# 7. Feign POST (외부 API 호출 + 민감정보 마스킹)
echo -e "${GREEN}[Test 7] Feign POST (External API + Masking)${NC}"
echo "POST /api/v1/comments - Feign 로깅 + email, apiKey 마스킹 확인"
echo ""
curl -X POST ${BASE_URL}/api/v1/comments \
  -H "Content-Type: application/json" \
  -d '{
    "postId": 1,
    "name": "Test Comment from Script",
    "email": "test@example.com",
    "body": "This is a test comment with sensitive data",
    "apiKey": "secret-feign-key-12345"
  }'
echo -e "\n"
sleep 2

# 8. Feign GET
echo -e "${GREEN}[Test 8] Feign GET (External API)${NC}"
echo "GET /api/v1/comments/1 - Feign 로깅 확인"
echo ""
curl ${BASE_URL}/api/v1/comments/1
echo -e "\n"
sleep 2

# 9. Feign GET All (처음 10개)
echo -e "${GREEN}[Test 9] Feign GET All (External API)${NC}"
echo "GET /api/v1/comments - 외부 API에서 모든 comments 조회 (최대 10개)"
echo ""
curl ${BASE_URL}/api/v1/comments
echo -e "\n"
sleep 2

# 10. 제외된 경로 테스트 (로깅되지 않음)
echo -e "${YELLOW}[Test 10] Excluded Path (No Logging)${NC}"
echo "GET /health - 로깅 제외된 경로 (로그 출력 안됨)"
echo ""
curl ${BASE_URL}/health || echo "404 Not Found (expected)"
echo -e "\n"

echo "=================================="
echo "All tests completed!"
echo "=================================="
echo ""
echo -e "${YELLOW}로그 확인 방법:${NC}"
echo "1. 애플리케이션 콘솔에서 JSON 로그 확인"
echo "2. Web Filter 로그: logger='kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter'"
echo "3. RestClient 로그: logger='kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor'"
echo "4. Feign 로그: logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient'"
echo "5. 민감정보 마스킹: '***MASKED***' 확인"
echo ""
echo -e "${YELLOW}여러 FeignClient 검증:${NC}"
echo "→ CommentFeignClient, UserFeignClient 모두 LoggingFeignClient 사용"
echo "→ 모든 FeignClient가 @Primary Client 빈 하나를 공유함을 확인"
echo ""

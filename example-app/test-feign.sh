#!/bin/bash

# Spring Structured Logging Example App - Feign Test Script
# 이 스크립트는 Feign 로깅을 테스트합니다.

BASE_URL="http://localhost:8080"

echo "=================================="
echo "Feign Logging Test"
echo "=================================="
echo ""

# 색상 정의
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 1. Feign POST (외부 API 호출 + 민감정보 마스킹)
echo -e "${GREEN}[Test 1] CommentFeignClient - POST${NC}"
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

# 2. Feign GET - CommentFeignClient
echo -e "${GREEN}[Test 2] CommentFeignClient - GET${NC}"
echo "GET /api/v1/comments/1 - CommentFeignClient 로깅 확인"
echo ""
curl ${BASE_URL}/api/v1/comments/1
echo -e "\n"
sleep 2

# 3. Feign GET All - CommentFeignClient
echo -e "${GREEN}[Test 3] CommentFeignClient - GET All${NC}"
echo "GET /api/v1/comments - 외부 API에서 모든 comments 조회 (최대 10개)"
echo ""
curl ${BASE_URL}/api/v1/comments
echo -e "\n"
sleep 2

echo ""
echo "=================================="
echo -e "${YELLOW}Multiple FeignClient Test${NC}"
echo "여러 FeignClient가 동일한 LoggingFeignClient를 사용하는지 검증"
echo "=================================="
echo ""

# 4. UserFeignClient - GET
echo -e "${BLUE}[Test 4] UserFeignClient - GET${NC}"
echo "GET /api/v1/users/1 - UserFeignClient 로깅 확인"
echo "└─> 로그에서 logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient' 확인"
echo ""
curl ${BASE_URL}/api/v1/users/1
echo -e "\n"
sleep 2

# 5. UserFeignClient - GET All
echo -e "${BLUE}[Test 5] UserFeignClient - GET All${NC}"
echo "GET /api/v1/users - UserFeignClient 로깅 확인"
echo "└─> 로그에서 logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient' 확인"
echo ""
curl ${BASE_URL}/api/v1/users
echo -e "\n"
sleep 2

# 6. CommentFeignClient 재호출
echo -e "${BLUE}[Test 6] CommentFeignClient - GET (재호출)${NC}"
echo "GET /api/v1/comments/2 - CommentFeignClient 재호출"
echo "└─> CommentFeignClient와 UserFeignClient가 동일한 LoggingFeignClient 사용 확인"
echo ""
curl ${BASE_URL}/api/v1/comments/2
echo -e "\n"

echo "=================================="
echo "All Feign tests completed!"
echo "=================================="
echo ""
echo -e "${YELLOW}로그 검증 방법:${NC}"
echo "1. 애플리케이션 콘솔에서 JSON 로그 확인"
echo "2. Web Filter 로그: logger='kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter'"
echo "3. Feign 로그: logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient'"
echo ""
echo -e "${YELLOW}동일한 Client 사용 확인:${NC}"
echo "→ CommentFeignClient와 UserFeignClient 모두 logger='LoggingFeignClient'로 로깅됨"
echo "→ 모든 FeignClient가 @Primary Client 빈 하나를 공유함을 확인"
echo ""
echo -e "${YELLOW}추가 확인 사항:${NC}"
echo "4. 민감정보 마스킹: email, apiKey 필드가 '***MASKED***'로 표시되는지 확인"
echo "5. 응답 시간: duration 필드로 각 요청의 실행 시간 확인"
echo "6. HTTP 메서드: method='GET' 또는 'POST' 확인"
echo "7. URL: url 필드에서 실제 호출된 외부 API 확인"
echo ""

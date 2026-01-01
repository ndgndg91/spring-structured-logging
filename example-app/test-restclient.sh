#!/bin/bash

# Spring Structured Logging Example App - RestClient Test Script
# 이 스크립트는 RestClient 로깅을 테스트합니다.

BASE_URL="http://localhost:8080"

echo "=================================="
echo "RestClient Logging Test"
echo "=================================="
echo ""

# 색상 정의
GREEN='\033[0;32m'
NC='\033[0m' # No Color

# 1. RestClient POST (외부 API 호출 + 민감정보 마스킹)
echo -e "${GREEN}[Test 1] RestClient POST (External API + Masking)${NC}"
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

# 2. RestClient GET
echo -e "${GREEN}[Test 2] RestClient GET (External API)${NC}"
echo "GET /api/v1/posts/1 - RestClient 로깅 확인"
echo ""
curl ${BASE_URL}/api/v1/posts/1
echo -e "\n"
sleep 2

# 3. RestClient GET All (처음 10개)
echo -e "${GREEN}[Test 3] RestClient GET All (External API)${NC}"
echo "GET /api/v1/posts - 외부 API에서 모든 posts 조회 (최대 10개)"
echo ""
curl ${BASE_URL}/api/v1/posts
echo -e "\n"

echo "=================================="
echo "RestClient tests completed!"
echo "=================================="
echo ""
echo "로그 확인 방법:"
echo "1. 애플리케이션 콘솔에서 JSON 로그 확인"
echo "2. Web Filter 로그: logger='kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter' (Controller 진입)"
echo "3. RestClient 로그: logger='kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor' (외부 API 호출)"
echo "4. 민감정보 마스킹: '***MASKED***' 확인"
echo ""

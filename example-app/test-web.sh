#!/bin/bash

# Spring Structured Logging Example App - Web Filter Test Script
# 이 스크립트는 Web Filter 로깅을 테스트합니다.

BASE_URL="http://localhost:8080"

echo "=================================="
echo "Web Filter Logging Test"
echo "=================================="
echo ""

# 색상 정의
BLUE='\033[0;34m'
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
echo -e "${BLUE}[Test 2] User Retrieval (UserFeignClient)${NC}"
echo "GET /api/v1/users/1 - UserFeignClient를 통한 외부 API 호출"
echo "└─> Web Filter와 Feign 로그 모두 확인 가능"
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

echo "=================================="
echo "Web Filter tests completed!"
echo "=================================="
echo ""
echo "로그 확인 방법:"
echo "1. 애플리케이션 콘솔에서 JSON 로그 확인"
echo "2. Web Filter 로그: logger='kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter'"
echo "3. Feign 로그 (Test 2): logger='kr.co.ndgdng91.logging.feign.client.LoggingFeignClient'"
echo "4. 민감정보 마스킹: '***MASKED***' 확인"
echo ""

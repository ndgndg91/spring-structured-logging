package kr.co.ndgdng91.example.service

import kr.co.ndgdng91.example.client.UserFeignClient
import kr.co.ndgdng91.example.dto.UserResponse
import org.springframework.stereotype.Service

/**
 * User 서비스
 *
 * 외부 API를 호출하여 사용자 정보를 가져옵니다.
 * UserFeignClient를 사용하며, 모든 HTTP 요청/응답은 자동으로 로깅됩니다.
 */
@Service
class UserService(
    private val userFeignClient: UserFeignClient
) {

    /**
     * 특정 사용자 조회
     */
    fun findUser(id: Int): UserResponse {
        return userFeignClient.findUser(id)
    }

    /**
     * 모든 사용자 조회
     */
    fun findAllUsers(): List<UserResponse> {
        return userFeignClient.findAllUsers()
    }
}
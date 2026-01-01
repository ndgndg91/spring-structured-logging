package kr.co.ndgdng91.example.controller

import kr.co.ndgdng91.example.dto.UserRequest
import kr.co.ndgdng91.example.dto.UserResponse
import kr.co.ndgdng91.example.service.UserService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userService: UserService
) {

    /**
     * 로컬 사용자 생성 (마스킹 테스트용)
     */
    @PostMapping("/local")
    fun createUser(@RequestBody request: UserRequest): Map<String, String> {
        // 민감정보(password)는 자동으로 마스킹됨
        return mapOf(
            "id" to "1",
            "username" to request.username,
            "email" to request.email,
            "message" to "User created successfully"
        )
    }

    /**
     * 외부 API에서 특정 사용자 조회 (UserFeignClient 사용)
     *
     * UserFeignClient를 통해 JSONPlaceholder API를 호출합니다.
     * LoggingFeignClient가 자동으로 로깅합니다.
     */
    @GetMapping("/{id}")
    fun findUser(@PathVariable id: Int, @RequestParam(required = false) queryTest: String? = null): UserResponse {
        return userService.findUser(id)
    }

    /**
     * 외부 API에서 모든 사용자 조회 (UserFeignClient 사용, 최대 5개)
     */
    @GetMapping
    fun findAllUsers(): List<UserResponse> {
        return userService.findAllUsers().take(5)
    }

    /**
     * 로그인 (마스킹 테스트용)
     */
    @PostMapping("/login")
    fun login(@RequestBody request: Map<String, String>): Map<String, String> {
        // password와 token은 자동으로 마스킹됨
        return mapOf(
            "token" to "jwt-token-12345",
            "message" to "Login successful"
        )
    }
}

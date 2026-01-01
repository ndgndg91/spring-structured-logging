package kr.co.ndgdng91.example.client

import kr.co.ndgdng91.example.dto.UserResponse
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable

/**
 * JSONPlaceholder User API용 Feign Client
 *
 * 여러 FeignClient가 모두 동일한 LoggingFeignClient를 사용하는지 검증하기 위한 클라이언트
 */
@FeignClient(
    name = "userClient",
    url = "https://jsonplaceholder.typicode.com"
)
interface UserFeignClient {

    /**
     * 사용자 조회
     */
    @GetMapping("/users/{id}")
    fun findUser(@PathVariable id: Int): UserResponse

    /**
     * 모든 사용자 조회
     */
    @GetMapping("/users")
    fun findAllUsers(): List<UserResponse>
}
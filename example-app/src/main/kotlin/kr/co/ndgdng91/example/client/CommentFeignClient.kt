package kr.co.ndgdng91.example.client

import kr.co.ndgdng91.example.dto.CommentRequest
import kr.co.ndgdng91.example.dto.CommentResponse
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody

/**
 * JSONPlaceholder API용 Feign Client
 *
 * FeignLoggingInterceptor가 자동으로 적용되어 모든 요청/응답이 로깅됩니다.
 */
@FeignClient(
    name = "commentClient",
    url = "https://jsonplaceholder.typicode.com"
)
interface CommentFeignClient {

    /**
     * 댓글 생성
     */
    @PostMapping("/comments")
    fun createComment(@RequestBody request: CommentRequest): CommentResponse

    /**
     * 댓글 조회
     */
    @GetMapping("/comments/{id}")
    fun findComment(@PathVariable id: Int): CommentResponse

    /**
     * 모든 댓글 조회
     */
    @GetMapping("/comments")
    fun findAllComments(): List<CommentResponse>
}

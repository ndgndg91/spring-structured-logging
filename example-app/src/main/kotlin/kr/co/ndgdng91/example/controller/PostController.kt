package kr.co.ndgdng91.example.controller

import kr.co.ndgdng91.example.dto.PostRequest
import kr.co.ndgdng91.example.dto.PostResponse
import kr.co.ndgdng91.example.service.PostService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/posts")
class PostController(
    private val postService: PostService
) {

    /**
     * 외부 API를 통해 POST 생성
     *
     * RestClient 호출이 자동으로 로깅됩니다:
     * - 요청 URL, 메서드, body (민감정보 마스킹)
     * - 응답 상태코드, body
     * - 요청 실행 시간
     */
    @PostMapping
    fun createPost(@RequestBody request: PostRequest): PostResponse {
        return postService.createPost(request)
    }

    /**
     * 외부 API에서 특정 POST 조회
     */
    @GetMapping("/{id}")
    fun findPost(@PathVariable id: Int): PostResponse {
        return postService.findPost(id)
    }

    /**
     * 외부 API에서 모든 POST 조회 (최대 10개)
     */
    @GetMapping
    fun findAllPosts(): List<PostResponse> {
        return postService.findAllPosts().take(10)
    }
}

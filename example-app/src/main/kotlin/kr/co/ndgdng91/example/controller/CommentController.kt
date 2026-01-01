package kr.co.ndgdng91.example.controller

import kr.co.ndgdng91.example.dto.CommentRequest
import kr.co.ndgdng91.example.dto.CommentResponse
import kr.co.ndgdng91.example.service.CommentService
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/comments")
class CommentController(
    private val commentService: CommentService
) {

    /**
     * 외부 API를 통해 Comment 생성 (Feign 사용)
     *
     * FeignLoggingInterceptor가 자동으로 로깅합니다:
     * - 요청 URL, 메서드, body (민감정보 마스킹)
     * - 응답 상태코드, body
     * - 요청 실행 시간
     */
    @PostMapping
    fun createComment(@RequestBody request: CommentRequest): CommentResponse {
        return commentService.createComment(request)
    }

    /**
     * 외부 API에서 특정 Comment 조회 (Feign 사용)
     */
    @GetMapping("/{id}")
    fun findComment(@PathVariable id: Int): CommentResponse {
        return commentService.findComment(id)
    }

    /**
     * 외부 API에서 모든 Comment 조회 (Feign 사용, 최대 10개)
     */
    @GetMapping
    fun findAllComments(): List<CommentResponse> {
        return commentService.findAllComments().take(10)
    }
}

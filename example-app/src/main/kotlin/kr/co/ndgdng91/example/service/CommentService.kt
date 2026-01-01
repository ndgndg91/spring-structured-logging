package kr.co.ndgdng91.example.service

import kr.co.ndgdng91.example.client.CommentFeignClient
import kr.co.ndgdng91.example.dto.CommentRequest
import kr.co.ndgdng91.example.dto.CommentResponse
import org.springframework.stereotype.Service

@Service
class CommentService(
    private val commentFeignClient: CommentFeignClient
) {

    /**
     * 외부 API로 Comment 생성 - Feign 로깅 자동 적용
     */
    fun createComment(request: CommentRequest): CommentResponse {
        return commentFeignClient.createComment(request)
    }

    /**
     * 외부 API에서 Comment 조회 - Feign 로깅 자동 적용
     */
    fun findComment(id: Int): CommentResponse {
        return commentFeignClient.findComment(id)
    }

    /**
     * 모든 Comment 조회
     */
    fun findAllComments(): List<CommentResponse> {
        return commentFeignClient.findAllComments()
    }
}

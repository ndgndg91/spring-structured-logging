package kr.co.ndgdng91.example.service

import kr.co.ndgdng91.example.dto.PostRequest
import kr.co.ndgdng91.example.dto.PostResponse
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
class PostService(
    private val restClient: RestClient
) {

    /**
     * 외부 API로 POST 요청 - RestClient 로깅 자동 적용
     */
    fun createPost(request: PostRequest): PostResponse {
        return restClient.post()
            .uri("/posts")
            .body(request)
            .retrieve()
            .body(PostResponse::class.java)
            ?: throw RuntimeException("Failed to create post")
    }

    /**
     * 외부 API에서 POST 조회 - RestClient 로깅 자동 적용
     */
    fun findPost(id: Int): PostResponse {
        return restClient.get()
            .uri("/posts/{id}", id)
            .retrieve()
            .body(PostResponse::class.java)
            ?: throw RuntimeException("Post not found: $id")
    }

    /**
     * 모든 POST 조회
     */
    fun findAllPosts(): List<PostResponse> {
        return restClient.get()
            .uri("/posts")
            .retrieve()
            .body(Array<PostResponse>::class.java)
            ?.toList()
            ?: emptyList()
    }
}

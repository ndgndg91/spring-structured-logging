package kr.co.ndgdng91.example.dto

data class CommentRequest(
    val postId: Int,
    val name: String,
    val email: String,
    val body: String,
    val apiKey: String? = null  // 민감정보 테스트용
)

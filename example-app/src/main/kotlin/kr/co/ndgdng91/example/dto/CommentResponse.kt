package kr.co.ndgdng91.example.dto

data class CommentResponse(
    val id: Int? = null,
    val postId: Int,
    val name: String,
    val email: String,
    val body: String
)

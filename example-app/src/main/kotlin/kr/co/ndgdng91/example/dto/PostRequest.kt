package kr.co.ndgdng91.example.dto

data class PostRequest(
    val title: String,
    val body: String,
    val userId: Int,
    val apiKey: String? = null  // 민감정보 - 자동 마스킹됨
)

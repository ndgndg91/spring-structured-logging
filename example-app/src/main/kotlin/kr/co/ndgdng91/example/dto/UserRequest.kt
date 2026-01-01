package kr.co.ndgdng91.example.dto

data class UserRequest(
    val username: String,
    val email: String,
    val password: String,  // 민감정보 - 자동 마스킹됨
    val phoneNumber: String?  // 개인정보 - 자동 마스킹됨
)

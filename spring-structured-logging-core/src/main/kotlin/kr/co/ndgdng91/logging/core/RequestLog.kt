package kr.co.ndgdng91.logging.core

import org.springframework.http.HttpHeaders


data class RequestLog(
    val headers: HttpHeaders,
    val url: String,
    val method: String,
    val ip: String?,  // RestClient 등 클라이언트 로깅 시 불필요
    val body: String?
)
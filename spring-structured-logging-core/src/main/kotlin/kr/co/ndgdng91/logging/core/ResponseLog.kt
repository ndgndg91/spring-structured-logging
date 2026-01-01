package kr.co.ndgdng91.logging.core

import org.springframework.http.HttpHeaders

data class ResponseLog(
    val headers: HttpHeaders,
    val statusCode: String,
    val body: String?
)
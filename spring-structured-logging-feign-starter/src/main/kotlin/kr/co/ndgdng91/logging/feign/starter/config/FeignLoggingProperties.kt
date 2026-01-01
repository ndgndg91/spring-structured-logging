package kr.co.ndgdng91.logging.feign.starter.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Feign 로깅 설정 프로퍼티
 */
@ConfigurationProperties(prefix = "ndgdng91.logging.feign")
data class FeignLoggingProperties(
    /**
     * Feign 로깅 활성화 여부 (기본: true)
     */
    val enabled: Boolean = true,

    /**
     * 민감정보 마스킹 설정
     */
    val masking: MaskingProperties = MaskingProperties()
)

/**
 * 민감정보 마스킹 설정
 */
data class MaskingProperties(
    /**
     * 마스킹 활성화 여부 (전체 마스킹 ON/OFF, 기본: true)
     */
    val enabled: Boolean = true,

    /**
     * Request Body 마스킹 여부
     */
    val requestBody: Boolean = true,

    /**
     * Request Query Parameter 마스킹 여부
     */
    val requestParams: Boolean = true,

    /**
     * Response Body 마스킹 여부
     */
    val responseBody: Boolean = true,

    /**
     * 마스킹 처리할 필드명 (대소문자 무시)
     * 명시적으로 지정한 필드만 마스킹됩니다.
     * 예: password, email, phoneNumber, token, apiKey 등
     */
    val sensitiveFields: Set<String> = emptySet(),

    /**
     * 마스킹 패턴 (기본: "***MASKED***")
     */
    val maskPattern: String = "***MASKED***"
)

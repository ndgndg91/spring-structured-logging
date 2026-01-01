package kr.co.ndgdng91.logging.core.masking

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.slf4j.LoggerFactory

/**
 * 민감정보 마스킹 처리기
 *
 * JSON 요청 본문, 응답 본문, 쿼리 파라미터에서 민감정보를 마스킹 처리합니다.
 */
class SensitiveDataMasker(
    val sensitiveFields: Set<String> = emptySet(),
    private val maskPattern: String = DEFAULT_MASK_PATTERN,
    val maskRequestBody: Boolean = true,
    val maskRequestParams: Boolean = true,
    val maskResponseBody: Boolean = true
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val objectMapper = jacksonObjectMapper()

    /**
     * JSON 문자열에서 민감정보 필드를 마스킹 처리
     */
    fun maskJson(json: String?): String? {
        if (json.isNullOrBlank()) return json

        return try {
            val rootNode = objectMapper.readTree(json)
            maskNode(rootNode)
            objectMapper.writeValueAsString(rootNode)
        } catch (e: Exception) {
            if (logger.isDebugEnabled) logger.debug(e.message, e)
            // JSON 파싱 실패 시 원본 반환 (로깅 자체가 실패하면 안됨)
            json
        }
    }

    /**
     * 쿼리 파라미터 문자열에서 민감정보를 마스킹 처리
     *
     * @param queryString 쿼리 문자열 (예: "key1=value1&key2=value2")
     * @return 마스킹된 쿼리 문자열
     */
    fun maskQueryString(queryString: String?): String? {
        if (queryString.isNullOrBlank()) return queryString

        return try {
            queryString.split("&")
                .joinToString("&") { param ->
                    val parts = param.split("=", limit = 2)
                    if (parts.size == 2) {
                        val key = parts[0]
                        if (isSensitiveField(key)) {
                            "$key=$maskPattern"
                        } else {
                            param
                        }
                    } else {
                        param
                    }
                }
        } catch (e: Exception) {
            if (logger.isDebugEnabled) logger.debug("Failed to mask query string: {}", e.message, e)
            queryString
        }
    }

    /**
     * JsonNode를 재귀적으로 순회하며 민감정보 필드 마스킹
     */
    private fun maskNode(node: JsonNode) {
        if (node.isObject) {
            val objectNode = node as ObjectNode
            val fieldNames = objectNode.fieldNames().asSequence().toList()

            fieldNames.forEach { fieldName ->
                if (isSensitiveField(fieldName)) {
                    objectNode.put(fieldName, maskPattern)
                } else {
                    val childNode = objectNode.get(fieldName)
                    if (childNode.isObject || childNode.isArray) {
                        maskNode(childNode)
                    }
                }
            }
        } else if (node.isArray) {
            node.forEach { childNode ->
                maskNode(childNode)
            }
        }
    }

    /**
     * 필드명이 민감정보인지 확인 (대소문자 무시)
     */
    private fun isSensitiveField(fieldName: String): Boolean {
        return sensitiveFields.any { it.equals(fieldName, ignoreCase = true) }
    }

    companion object {
        const val DEFAULT_MASK_PATTERN = "***MASKED***"
    }
}

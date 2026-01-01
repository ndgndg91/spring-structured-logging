package kr.co.ndgdng91.logging.feign.client

import feign.Client
import feign.Request
import feign.Response
import kr.co.ndgdng91.logging.core.AccessLog
import kr.co.ndgdng91.logging.core.RequestLog
import kr.co.ndgdng91.logging.core.ResponseLog
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * Feign Client Wrapper for Structured Logging
 *
 * Feign의 Client를 wrapping하여 모든 HTTP 요청/응답을 구조화된 형태로 로깅합니다.
 */
class LoggingFeignClient(
    private val delegate: Client,
    private val sensitiveDataMasker: SensitiveDataMasker = SensitiveDataMasker()
) : Client {

    private val log = LoggerFactory.getLogger(LoggingFeignClient::class.java)

    init {
        log.info(
            "LoggingFeignClient initialized - delegate={}, masking: [requestBody={}, requestParams={}, responseBody={}, sensitiveFields={}]",
            delegate.javaClass.simpleName,
            sensitiveDataMasker.maskRequestBody,
            sensitiveDataMasker.maskRequestParams,
            sensitiveDataMasker.maskResponseBody,
            sensitiveDataMasker.sensitiveFields
        )
    }

    override fun execute(request: Request, options: Request.Options): Response {
        val startTime = System.currentTimeMillis()

        val requestLog = createRequestLog(request)
        var responseLog: ResponseLog? = null
        var errorMessage: String? = null

        return try {
            val response = delegate.execute(request, options)

            // Response body를 읽고 다시 쓸 수 있도록 버퍼링
            val bodyData = response.body()?.asInputStream()?.readAllBytes() ?: byteArrayOf()
            val bufferedResponse = Response.builder()
                .status(response.status())
                .reason(response.reason())
                .headers(response.headers())
                .request(response.request())
                .body(bodyData)
                .build()

            responseLog = createResponseLog(bufferedResponse, bodyData)
            bufferedResponse
        } catch (e: IOException) {
            errorMessage = "${e.javaClass.simpleName}: ${e.message}"
            throw e
        } finally {
            val duration = System.currentTimeMillis() - startTime
            logAccessLog(requestLog, responseLog, errorMessage, duration)
        }
    }

    private fun createRequestLog(request: Request): RequestLog {
        val bodyString = if (request.body() != null && request.body().isNotEmpty()) {
            String(request.body(), request.charset() ?: StandardCharsets.UTF_8)
        } else {
            null
        }

        val headers = HttpHeaders()
        request.headers().forEach { (key, values) ->
            headers.addAll(key, values.toList())
        }

        // URL의 Query Parameter 마스킹 처리
        val url = request.url()
        val maskedUrl = if (url.contains("?") && sensitiveDataMasker.maskRequestParams) {
            val parts = url.split("?", limit = 2)
            val baseUrl = parts[0]
            val queryString = parts.getOrNull(1)
            if (queryString != null) {
                val maskedQuery = sensitiveDataMasker.maskQueryString(queryString)
                "$baseUrl?$maskedQuery"
            } else {
                url
            }
        } else {
            url
        }

        // Request Body 마스킹 처리
        val maskedBody = if (sensitiveDataMasker.maskRequestBody) {
            sensitiveDataMasker.maskJson(bodyString)
        } else {
            bodyString
        }

        return RequestLog(
            url = maskedUrl,
            method = request.httpMethod().name,
            ip = null,
            headers = headers,
            body = maskedBody
        )
    }

    private fun createResponseLog(response: Response, bodyData: ByteArray): ResponseLog {
        val bodyString = if (bodyData.isNotEmpty()) {
            String(bodyData, response.charset() ?: StandardCharsets.UTF_8)
        } else {
            null
        }

        val headers = HttpHeaders()
        response.headers().forEach { (key, values) ->
            headers.addAll(key, values.toList())
        }

        // Response Body 마스킹 처리
        val maskedBody = if (sensitiveDataMasker.maskResponseBody) {
            sensitiveDataMasker.maskJson(bodyString)
        } else {
            bodyString
        }

        return ResponseLog(
            statusCode = response.status().toString(),
            headers = headers,
            body = maskedBody
        )
    }

    private fun logAccessLog(
        requestLog: RequestLog,
        responseLog: ResponseLog?,
        errorMessage: String?,
        duration: Long
    ) {
        val accessLog = if (errorMessage != null) {
            AccessLog.error(errorMessage, requestLog, responseLog ?: createErrorResponseLog())
        } else {
            AccessLog.ok(requestLog, responseLog ?: createErrorResponseLog())
        }

        log.info("[FeignClient] duration={}ms {}", duration, accessLog)
    }

    private fun createErrorResponseLog(): ResponseLog {
        return ResponseLog(
            statusCode = "0",
            headers = HttpHeaders(),
            body = null
        )
    }
}

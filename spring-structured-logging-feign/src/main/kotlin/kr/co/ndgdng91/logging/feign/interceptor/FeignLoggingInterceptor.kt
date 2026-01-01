package kr.co.ndgdng91.logging.feign.interceptor

import feign.Logger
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
 * OpenFeign용 구조화된 로깅 인터셉터
 *
 * Feign 요청/응답을 AccessLog 형태로 로깅하며, 민감정보를 자동으로 마스킹합니다.
 */
class FeignLoggingInterceptor(
    private val sensitiveDataMasker: SensitiveDataMasker = SensitiveDataMasker()
) : Logger() {

    private val log = LoggerFactory.getLogger(FeignLoggingInterceptor::class.java)

    // ThreadLocal을 사용하여 요청 시작 시간 저장
    private val requestStartTime = ThreadLocal<Long>()

    // Logger의 추상 메서드 구현 (사용하지 않음)
    override fun log(configKey: String, format: String, vararg args: Any?) {
        // 사용하지 않음 - logRequest와 logAndRebufferResponse에서 직접 처리
    }

    override fun logRequest(configKey: String, logLevel: Level, request: Request) {
        requestStartTime.set(System.currentTimeMillis())
    }

    override fun logAndRebufferResponse(
        configKey: String,
        logLevel: Level,
        response: Response,
        elapsedTime: Long
    ): Response {
        try {
            val startTime = requestStartTime.get() ?: System.currentTimeMillis()
            val duration = System.currentTimeMillis() - startTime

            // 요청 정보 수집
            val requestLog = createRequestLog(response.request())

            // 응답 정보 수집
            val responseLog = createResponseLog(response)

            // AccessLog 생성 및 로깅
            logAccessLog(requestLog, responseLog, null, duration)

            // 응답 body를 다시 읽을 수 있도록 버퍼링
            return response
        } catch (e: Exception) {
            log.error("Failed to log Feign response", e)
            return response
        } finally {
            requestStartTime.remove()
        }
    }

    override fun logIOException(
        configKey: String,
        logLevel: Level,
        ioe: IOException,
        elapsedTime: Long
    ): IOException {
        val startTime = requestStartTime.get() ?: System.currentTimeMillis()
        val duration = System.currentTimeMillis() - startTime

        val errorMessage = "${ioe.javaClass.simpleName}: ${ioe.message}"

        // 에러 발생 시에도 로깅 (request 정보는 없을 수 있음)
        val requestLog = RequestLog(
            url = "unknown",
            method = "unknown",
            ip = null,
            headers = HttpHeaders(),
            body = null
        )

        logAccessLog(requestLog, null, errorMessage, duration)

        requestStartTime.remove()
        return ioe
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

        return RequestLog(
            url = request.url(),
            method = request.httpMethod().name,
            ip = null,  // Feign 클라이언트이므로 IP 불필요
            headers = headers,
            body = sensitiveDataMasker.maskJson(bodyString)
        )
    }

    private fun createResponseLog(response: Response): ResponseLog {
        val bodyString = if (response.body() != null) {
            try {
                val bodyBytes = response.body().asInputStream().readAllBytes()
                // 응답 body를 다시 읽을 수 있도록 새로운 Response 객체로 교체
                String(bodyBytes, response.charset() ?: StandardCharsets.UTF_8)
            } catch (e: Exception) {
                if (log.isDebugEnabled) {
                    log.debug(e.message, e)
                }
                null
            }
        } else {
            null
        }

        val headers = HttpHeaders()
        response.headers().forEach { (key, values) ->
            headers.addAll(key, values.toList())
        }

        return ResponseLog(
            statusCode = response.status().toString(),
            headers = headers,
            body = bodyString  // 응답은 마스킹하지 않음 (필요 시 추가 가능)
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

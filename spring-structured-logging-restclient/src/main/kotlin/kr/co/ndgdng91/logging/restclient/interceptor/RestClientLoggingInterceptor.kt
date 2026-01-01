package kr.co.ndgdng91.logging.restclient.interceptor

import kr.co.ndgdng91.logging.core.AccessLog
import kr.co.ndgdng91.logging.core.RequestLog
import kr.co.ndgdng91.logging.core.ResponseLog
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpRequest
import org.springframework.http.HttpStatusCode
import org.springframework.http.client.ClientHttpRequestExecution
import org.springframework.http.client.ClientHttpRequestInterceptor
import org.springframework.http.client.ClientHttpResponse
import java.nio.charset.StandardCharsets

/**
 * RestClient용 구조화된 로깅 인터셉터
 *
 * HTTP 요청/응답을 AccessLog 형태로 로깅하며, 민감정보를 자동으로 마스킹합니다.
 */
class RestClientLoggingInterceptor(
    private val sensitiveDataMasker: SensitiveDataMasker = SensitiveDataMasker()
) : ClientHttpRequestInterceptor {

    private val log = LoggerFactory.getLogger(RestClientLoggingInterceptor::class.java)

    init {
        log.info(
            "RestClientLoggingInterceptor initialized - masking: [requestBody={}, requestParams={}, responseBody={}, sensitiveFields={}]",
            sensitiveDataMasker.maskRequestBody,
            sensitiveDataMasker.maskRequestParams,
            sensitiveDataMasker.maskResponseBody,
            sensitiveDataMasker.sensitiveFields
        )
    }

    override fun intercept(
        request: HttpRequest,
        body: ByteArray,
        execution: ClientHttpRequestExecution
    ): ClientHttpResponse {
        val startTime = System.currentTimeMillis()

        // 요청 정보 수집
        val requestLog = createRequestLog(request, body)

        var response: ClientHttpResponse?
        var responseLog: ResponseLog? = null
        var errorMessage: String? = null

        try {
            // 실제 요청 실행
            response = execution.execute(request, body)

            // 응답 정보 수집 (응답 body를 읽으면 스트림이 소진되므로 버퍼링 필요)
            val bufferedResponse = BufferedClientHttpResponse(response)
            responseLog = createResponseLog(bufferedResponse)

            return bufferedResponse
        } catch (e: Exception) {
            errorMessage = "${e.javaClass.simpleName}: ${e.message}"
            throw e
        } finally {
            val duration = System.currentTimeMillis() - startTime
            logAccessLog(requestLog, responseLog, errorMessage, duration)
        }
    }

    private fun createRequestLog(request: HttpRequest, body: ByteArray): RequestLog {
        val bodyString = if (body.isNotEmpty()) {
            String(body, StandardCharsets.UTF_8)
        } else {
            null
        }

        // URL의 Query Parameter 마스킹 처리
        val uri = request.uri
        val maskedUrl = if (uri.query != null && sensitiveDataMasker.maskRequestParams) {
            val maskedQuery = sensitiveDataMasker.maskQueryString(uri.query)
            "${uri.scheme}://${uri.authority}${uri.path}?$maskedQuery"
        } else {
            request.uri.toString()
        }

        // Request Body 마스킹 처리
        val maskedBody = if (sensitiveDataMasker.maskRequestBody) {
            sensitiveDataMasker.maskJson(bodyString)
        } else {
            bodyString
        }

        return RequestLog(
            url = maskedUrl,
            method = request.method.name(),
            ip = null,  // RestClient는 클라이언트이므로 IP 불필요
            headers = request.headers,
            body = maskedBody
        )
    }

    private fun createResponseLog(response: BufferedClientHttpResponse): ResponseLog {
        val bodyString = response.getBodyAsString()

        // Response Body 마스킹 처리
        val maskedBody = if (sensitiveDataMasker.maskResponseBody) {
            sensitiveDataMasker.maskJson(bodyString)
        } else {
            bodyString
        }

        return ResponseLog(
            statusCode = response.statusCode.value().toString(),
            headers = response.headers,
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

        log.info("[RestClient] duration={}ms {}", duration, accessLog)
    }

    private fun createErrorResponseLog(): ResponseLog {
        return ResponseLog(
            statusCode = "0",
            headers = HttpHeaders(),
            body = null
        )
    }

    /**
     * ClientHttpResponse는 InputStream을 한 번만 읽을 수 있으므로,
     * 로깅을 위해 응답 body를 버퍼링하는 래퍼 클래스
     */
    private class BufferedClientHttpResponse(
        private val delegate: ClientHttpResponse
    ) : ClientHttpResponse {

        private val bufferedBody: ByteArray by lazy {
            delegate.body.use { it.readAllBytes() }
        }

        fun getBodyAsString(): String {
            return if (bufferedBody.isNotEmpty()) {
                String(bufferedBody, StandardCharsets.UTF_8)
            } else {
                ""
            }
        }

        override fun getStatusCode(): HttpStatusCode = delegate.statusCode

        override fun getStatusText(): String = delegate.statusText

        override fun getHeaders(): HttpHeaders = delegate.headers

        override fun getBody() = bufferedBody.inputStream()

        override fun close() = delegate.close()
    }
}

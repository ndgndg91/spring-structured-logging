package kr.co.ndgdng91.logging.web.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import kr.co.ndgdng91.logging.core.AccessLog
import kr.co.ndgdng91.logging.core.RequestLog
import kr.co.ndgdng91.logging.core.ResponseLog
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.util.AntPathMatcher
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingRequestWrapper
import org.springframework.web.util.ContentCachingResponseWrapper

/**
 * Access Logging Filter
 *
 * 요청/응답을 구조화된 로그로 기록
 * MDC를 사용하지 않고 로그 객체로 직접 기록 (Virtual Thread 안전)
 *
 * 순서는 Auto-configuration에서 관리
 */
class AccessLoggingFilter(
    private val excludedPaths: List<String> = DEFAULT_EXCLUDED_PATHS,
    private val excludedMethods: Set<HttpMethod> = DEFAULT_EXCLUDED_METHODS,
    private val sensitiveDataMasker: SensitiveDataMasker = SensitiveDataMasker()
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(javaClass)
    private val pathMatcher = AntPathMatcher()

    init {
        log.info(
            "AccessLoggingFilter initialized - masking: [requestBody={}, requestParams={}, responseBody={}, sensitiveFields={}]",
            sensitiveDataMasker.maskRequestBody,
            sensitiveDataMasker.maskRequestParams,
            sensitiveDataMasker.maskResponseBody,
            sensitiveDataMasker.sensitiveFields
        )
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        if (shouldNotLog(request)) {
            filterChain.doFilter(request, response)
            return
        }

        val requestWrapper = ContentCachingRequestWrapper(request)
        val responseWrapper = ContentCachingResponseWrapper(response)

        var accessLog: AccessLog
        try {
            filterChain.doFilter(requestWrapper, responseWrapper)

            val requestLog = RequestLog(
                url = getRequestUrl(request),
                method = requestWrapper.method,
                ip = getClientIp(requestWrapper),
                headers = HttpHeaders(requestHeaderMap(requestWrapper)),
                body = getRequestBody(requestWrapper)
            )

            val responseLog = ResponseLog(
                statusCode = responseWrapper.status.toString(),
                headers = HttpHeaders(responseHeaderMap(responseWrapper)),
                body = getResponseBody(responseWrapper)
            )

            accessLog = AccessLog.ok(requestLog, responseLog)
            log.info("{}", accessLog)

        } catch (e: Exception) {
            val requestLog = RequestLog(
                url = getRequestUrl(request),
                method = requestWrapper.method,
                ip = getClientIp(requestWrapper),
                headers = HttpHeaders(requestHeaderMap(requestWrapper)),
                body = getRequestBody(requestWrapper)
            )

            val responseLog = ResponseLog(
                statusCode = responseWrapper.status.toString(),
                headers = HttpHeaders(responseHeaderMap(responseWrapper)),
                body = getResponseBody(responseWrapper)
            )

            accessLog = AccessLog.error(e.message, requestLog, responseLog)
            log.error("{}", accessLog)
            throw e // 예외를 상위 레이어로 전파

        } finally {
            responseWrapper.copyBodyToResponse() // 응답 본문 전달
        }
    }

    /**
     * 로깅 제외 여부 확인 (경로 + HTTP 메서드)
     */
    private fun shouldNotLog(request: HttpServletRequest): Boolean {
        // HTTP 메서드 체크
        val method = HttpMethod.valueOf(request.method)
        if (excludedMethods.contains(method)) {
            return true
        }

        // 경로 패턴 체크
        return excludedPaths.any { pattern ->
            pathMatcher.match(pattern, request.requestURI)
        }
    }

    /**
     * 클라이언트 IP 추출 (프록시 고려)
     */
    private fun getClientIp(request: HttpServletRequest): String {
        val headers = listOf(
            "X-Forwarded-For",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "REMOTE_ADDR"
        )

        for (header in headers) {
            val ip = request.getHeader(header)
            if (!ip.isNullOrBlank() && ip != "unknown") {
                // X-Forwarded-For는 쉼표로 구분된 여러 IP가 올 수 있음
                return ip.split(",").firstOrNull()?.trim() ?: ip
            }
        }

        return request.remoteAddr
    }

    /**
     * Request Headers를 MultiValueMap으로 변환
     */
    private fun requestHeaderMap(request: ContentCachingRequestWrapper): LinkedMultiValueMap<String, String> {
        val headersMap = LinkedMultiValueMap<String, String>()
        val headerNames = request.headerNames
        while (headerNames.hasMoreElements()) {
            val headerName = headerNames.nextElement()
            val headerValues = request.getHeaders(headerName).toList()
            headersMap[headerName] = headerValues
        }
        return headersMap
    }

    /**
     * Response Headers를 MultiValueMap으로 변환
     */
    private fun responseHeaderMap(response: ContentCachingResponseWrapper): LinkedMultiValueMap<String, String> {
        val responseHeadersMap = LinkedMultiValueMap<String, String>()
        val responseHeaderNames = response.headerNames
        for (headerName in responseHeaderNames) {
            val headerValues = response.getHeaders(headerName).toList()
            responseHeadersMap[headerName] = headerValues
        }
        return responseHeadersMap
    }

    /**
     * Request URL 생성 (Query Parameter 포함, 마스킹 적용)
     */
    private fun getRequestUrl(request: HttpServletRequest): String {
        val baseUrl = request.requestURI
        val queryString = request.queryString

        return if (queryString.isNullOrBlank()) {
            baseUrl
        } else {
            val maskedQueryString = if (sensitiveDataMasker.maskRequestParams) {
                sensitiveDataMasker.maskQueryString(queryString)
            } else {
                queryString
            }
            "$baseUrl?$maskedQueryString"
        }
    }

    /**
     * Request Body 추출 및 마스킹 처리
     */
    private fun getRequestBody(request: ContentCachingRequestWrapper): String? {
        val body = request.contentAsByteArray.takeIf { it.isNotEmpty() }
            ?.let { String(it, Charsets.UTF_8) }

        return if (sensitiveDataMasker.maskRequestBody) {
            sensitiveDataMasker.maskJson(body)
        } else {
            body
        }
    }

    /**
     * Response Body 추출 및 마스킹 처리
     */
    private fun getResponseBody(response: ContentCachingResponseWrapper): String? {
        val body = response.contentAsByteArray.takeIf { it.isNotEmpty() }
            ?.let { String(it, Charsets.UTF_8) }

        return if (sensitiveDataMasker.maskResponseBody) {
            sensitiveDataMasker.maskJson(body)
        } else {
            body
        }
    }

    companion object {
        /**
         * 기본 로깅 제외 경로
         */
        val DEFAULT_EXCLUDED_PATHS = listOf(
            "/actuator/health/**",
            "/actuator/prometheus/**",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/favicon.ico"
        )

        /**
         * 기본 로깅 제외 HTTP 메서드
         */
        val DEFAULT_EXCLUDED_METHODS = setOf<HttpMethod>()
    }
}

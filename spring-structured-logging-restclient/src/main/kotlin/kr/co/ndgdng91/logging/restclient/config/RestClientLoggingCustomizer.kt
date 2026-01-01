package kr.co.ndgdng91.logging.restclient.config

import kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.springframework.boot.web.client.RestClientCustomizer
import org.springframework.web.client.RestClient

/**
 * RestClient 빌더에 로깅 인터셉터를 자동으로 추가하는 커스터마이저
 */
class RestClientLoggingCustomizer(
    private val sensitiveDataMasker: SensitiveDataMasker = SensitiveDataMasker()
) : RestClientCustomizer {

    override fun customize(restClientBuilder: RestClient.Builder) {
        restClientBuilder.requestInterceptor(RestClientLoggingInterceptor(sensitiveDataMasker))
    }
}

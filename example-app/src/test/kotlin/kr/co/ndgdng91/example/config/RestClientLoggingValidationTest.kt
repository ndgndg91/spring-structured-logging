package kr.co.ndgdng91.example.config

import kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.web.client.RestClient

/**
 * RestClient 로깅 설정 검증 테스트
 *
 * RestClient 빈이 RestClientLoggingInterceptor를 포함하는지 런타임에 검증합니다.
 */
@SpringBootTest
class RestClientLoggingValidationTest {

    @Autowired
    private lateinit var restClient: RestClient

    @Test
    @DisplayName("RestClient는 RestClientLoggingInterceptor를 포함해야 함")
    fun `RestClient should have RestClientLoggingInterceptor`() {
        // Given: Reflection으로 RestClient의 interceptors 필드 접근
        val defaultRestClientClass = Class.forName("org.springframework.web.client.DefaultRestClient")
        val interceptorsField = defaultRestClientClass.getDeclaredField("interceptors")
        interceptorsField.isAccessible = true

        @Suppress("UNCHECKED_CAST")
        val interceptors = interceptorsField.get(restClient) as List<*>

        // When & Then: RestClientLoggingInterceptor가 포함되어 있는지 확인
        val hasLoggingInterceptor = interceptors.any { it is RestClientLoggingInterceptor }

        assert(hasLoggingInterceptor) { "RestClient must have RestClientLoggingInterceptor" }

        // 성공 메시지 출력
        println("\n" + "=".repeat(60))
        println("✅ RestClient 설정 검증 성공!")
        println("   RestClientLoggingInterceptor가 정상적으로 적용되었습니다.")
        println("   모든 RestClient HTTP 요청이 로깅됩니다.")
        println("=".repeat(60) + "\n")
    }
}

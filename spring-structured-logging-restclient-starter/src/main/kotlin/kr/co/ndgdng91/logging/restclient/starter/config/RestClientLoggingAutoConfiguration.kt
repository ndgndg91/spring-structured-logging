package kr.co.ndgdng91.logging.restclient.starter.config

import kr.co.ndgdng91.logging.restclient.config.RestClientLoggingCustomizer
import kr.co.ndgdng91.logging.restclient.starter.validation.RestClientLoggingValidator
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.web.client.RestClient

/**
 * RestClient 로깅 자동 구성
 *
 * Spring Boot 3.x의 RestClient에 구조화된 로깅을 자동으로 적용합니다.
 */
@AutoConfiguration
@ConditionalOnClass(RestClient::class)
@ConditionalOnProperty(
    prefix = "ndgdng91.logging.restclient",
    name = ["enabled"],
    havingValue = "true",
    matchIfMissing = true
)
@EnableConfigurationProperties(RestClientLoggingProperties::class)
class RestClientLoggingAutoConfiguration {

    private val logger = LoggerFactory.getLogger(RestClientLoggingAutoConfiguration::class.java)

    init {
        logger.info("RestClientLoggingAutoConfiguration initialized")
    }

    @Bean(name = ["restClientSensitiveDataMasker"])
    @ConditionalOnMissingBean(name = ["restClientSensitiveDataMasker"])
    fun restClientSensitiveDataMasker(properties: RestClientLoggingProperties): SensitiveDataMasker {
        val maskingProps = properties.masking

        logger.info(
            "RestClientLoggingProperties loaded - enabled: {}, masking.enabled: {}, validation.enabled: {}",
            properties.enabled,
            maskingProps.enabled,
            properties.validation.enabled
        )

        return if (maskingProps.enabled) {
            logger.info(
                "RestClient SensitiveDataMasker configured - maskRequestBody: {}, maskRequestParams: {}, maskResponseBody: {}, sensitiveFields: {}, maskPattern: {}",
                maskingProps.requestBody,
                maskingProps.requestParams,
                maskingProps.responseBody,
                maskingProps.sensitiveFields,
                maskingProps.maskPattern,
            )
            SensitiveDataMasker(
                sensitiveFields = maskingProps.sensitiveFields,
                maskPattern = maskingProps.maskPattern,
                maskRequestBody = maskingProps.requestBody,
                maskRequestParams = maskingProps.requestParams,
                maskResponseBody = maskingProps.responseBody
            )
        } else {
            logger.info("RestClient SensitiveDataMasker disabled - no masking will be applied")
            // 마스킹 비활성화 시 빈 필드 세트로 생성 (마스킹 없음)
            SensitiveDataMasker(
                sensitiveFields = emptySet(),
                maskRequestBody = false,
                maskRequestParams = false,
                maskResponseBody = false
            )
        }
    }

    @Bean
    @ConditionalOnMissingBean
    fun restClientLoggingCustomizer(
        restClientSensitiveDataMasker: SensitiveDataMasker
    ): RestClientLoggingCustomizer {
        return RestClientLoggingCustomizer(restClientSensitiveDataMasker)
    }

    /**
     * RestClient 빈 검증을 위한 ApplicationListener
     *
     * RestClient 빈이 RestClientLoggingInterceptor를 포함하는지 검증합니다.
     * ApplicationReadyEvent를 사용하여 모든 빈 초기화가 완료된 후 검증하므로,
     * 순환 참조 문제를 피할 수 있습니다.
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "ndgdng91.logging.restclient.validation",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = true  // 기본값: 활성화
    )
    @ConditionalOnMissingBean
    fun restClientLoggingValidator(
        applicationContext: ApplicationContext,
        properties: RestClientLoggingProperties
    ): RestClientLoggingValidator {
        return RestClientLoggingValidator(applicationContext, properties)
    }
}

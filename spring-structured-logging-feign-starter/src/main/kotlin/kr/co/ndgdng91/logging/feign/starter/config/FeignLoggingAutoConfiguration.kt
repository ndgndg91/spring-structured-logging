package kr.co.ndgdng91.logging.feign.starter.config

import feign.Client
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import kr.co.ndgdng91.logging.feign.client.LoggingFeignClient
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

/**
 * Feign 로깅 자동 구성
 *
 * Spring Cloud OpenFeign에 구조화된 로깅을 자동으로 적용합니다.
 * Feign Client를 wrapping하여 모든 HTTP 요청/응답을 로깅합니다.
 */
@AutoConfiguration
@ConditionalOnClass(FeignClient::class, Client::class)
@ConditionalOnProperty(
    prefix = "ndgdng91.logging.feign",
    name = ["enabled"],
    havingValue = "true",
    matchIfMissing = true
)
@EnableConfigurationProperties(FeignLoggingProperties::class)
class FeignLoggingAutoConfiguration {
    private val logger = LoggerFactory.getLogger(FeignLoggingAutoConfiguration::class.java)

    init {
        logger.info("FeignLoggingAutoConfiguration initialized")
    }

    @Bean(name = ["feignSensitiveDataMasker"])
    @ConditionalOnMissingBean(name = ["feignSensitiveDataMasker"])
    fun feignSensitiveDataMasker(properties: FeignLoggingProperties): SensitiveDataMasker {
        val maskingProps = properties.masking

        logger.info(
            "FeignLoggingProperties loaded - enabled: {}, masking.enabled: {}",
            properties.enabled,
            maskingProps.enabled
        )

        return if (maskingProps.enabled) {
            logger.info(
                "Feign SensitiveDataMasker configured - maskRequestBody: {}, maskRequestParams: {}, maskResponseBody: {}, sensitiveFields: {}, maskPattern: {}",
                maskingProps.requestBody,
                maskingProps.requestParams,
                maskingProps.responseBody,
                maskingProps.sensitiveFields,
                maskingProps.maskPattern
            )
            SensitiveDataMasker(
                sensitiveFields = maskingProps.sensitiveFields,
                maskPattern = maskingProps.maskPattern,
                maskRequestBody = maskingProps.requestBody,
                maskRequestParams = maskingProps.requestParams,
                maskResponseBody = maskingProps.responseBody
            )
        } else {
            logger.info("Feign SensitiveDataMasker disabled - no masking will be applied")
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
    @Primary
    fun feignClient(feignSensitiveDataMasker: SensitiveDataMasker): Client {
        // Feign의 기본 Client를 wrapping
        val defaultClient = Client.Default(null, null)
        return LoggingFeignClient(defaultClient, feignSensitiveDataMasker)
    }
}

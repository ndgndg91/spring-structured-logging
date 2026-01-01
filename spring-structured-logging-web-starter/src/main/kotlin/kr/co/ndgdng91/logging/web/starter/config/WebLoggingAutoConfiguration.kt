package kr.co.ndgdng91.logging.web.starter.config

import kr.co.ndgdng91.logging.web.filter.AccessLoggingFilter
import kr.co.ndgdng91.logging.core.masking.SensitiveDataMasker
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.core.Ordered

/**
 * Web Logging Auto-configuration
 *
 * Servlet 기반 애플리케이션에서 자동으로 AccessLoggingFilter를 등록
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(WebLoggingProperties::class)
class WebLoggingAutoConfiguration {

    private val logger = LoggerFactory.getLogger(WebLoggingAutoConfiguration::class.java)
    init {
        logger.info("WebLoggingAutoConfiguration initialized")
    }

    @Bean(name = ["webSensitiveDataMasker"])
    @ConditionalOnMissingBean(name = ["webSensitiveDataMasker"])
    fun webSensitiveDataMasker(properties: WebLoggingProperties): SensitiveDataMasker {
        val maskingProps = properties.masking

        logger.info(
            "WebLoggingProperties loaded - masking.enabled: {}, excludedPaths: {}, excludedMethods: {}",
            maskingProps.enabled,
            properties.excludedPaths,
            properties.excludedMethods
        )

        return if (maskingProps.enabled) {
            logger.info(
                "Web SensitiveDataMasker configured - maskRequestBody: {}, maskRequestParams: {}, maskResponseBody: {}, sensitiveFields: {}, maskPattern: {},",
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
            logger.info("Web SensitiveDataMasker disabled - no masking will be applied")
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
    fun accessLoggingFilter(
        properties: WebLoggingProperties,
        webSensitiveDataMasker: SensitiveDataMasker
    ): AccessLoggingFilter {
        return AccessLoggingFilter(
            excludedPaths = properties.excludedPaths,
            excludedMethods = properties.excludedMethods,
            sensitiveDataMasker = webSensitiveDataMasker
        )
    }

    @Bean
    fun accessLoggingFilterRegistration(accessLoggingFilter: AccessLoggingFilter): FilterRegistrationBean<AccessLoggingFilter> {
        return FilterRegistrationBean<AccessLoggingFilter>().apply {
            filter = accessLoggingFilter
            addUrlPatterns("/*")
            order = Ordered.HIGHEST_PRECEDENCE
            isAsyncSupported = true
        }
    }
}

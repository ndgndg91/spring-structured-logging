package kr.co.ndgdng91.logging.restclient.starter.validation

import kr.co.ndgdng91.logging.restclient.interceptor.RestClientLoggingInterceptor
import kr.co.ndgdng91.logging.restclient.starter.config.RestClientLoggingProperties
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.getBeansOfType
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationContext
import org.springframework.context.ApplicationListener
import org.springframework.web.client.RestClient
import java.lang.reflect.Field

/**
 * RestClient 빈이 RestClientLoggingInterceptor를 포함하는지 검증하는 ApplicationListener
 *
 * RestClient 빈 생성 시 반드시 RestClient.Builder를 주입받아야 RestClientLoggingInterceptor가 적용됩니다.
 * 이 Validator는 애플리케이션 시작 완료 후 RestClient 빈을 검증하여 로깅 인터셉터 누락을 방지합니다.
 *
 * ApplicationReadyEvent를 사용하여 모든 빈 초기화가 완료된 후 검증하므로,
 * BeanPostProcessor에서 발생하는 순환 참조 문제를 피할 수 있습니다.
 *
 * ## 올바른 사용법
 * ```kotlin
 * @Bean
 * fun restClient(builder: RestClient.Builder): RestClient {
 *     return builder.baseUrl("https://api.example.com").build()
 * }
 * ```
 *
 * ## 잘못된 사용법 (검증 실패)
 * ```kotlin
 * @Bean
 * fun restClient(): RestClient {
 *     return RestClient.builder().baseUrl("https://api.example.com").build()
 * }
 * ```
 *
 * ## 설정
 * - `ndgdng91.logging.restclient.validation.enabled`: 검증 활성화 여부 (기본값: true)
 * - `ndgdng91.logging.restclient.validation.strict`: strict 모드 (기본값: false, true면 예외 발생)
 */
class RestClientLoggingValidator(
    private val applicationContext: ApplicationContext,
    private val properties: RestClientLoggingProperties
) : ApplicationListener<ApplicationReadyEvent> {

    private val logger = LoggerFactory.getLogger(RestClientLoggingValidator::class.java)
    private val strictMode: Boolean = properties.validation.strict

    init {
        logger.info("RestClientLoggingValidator initialized - validation.enabled: ${properties.validation.enabled}, strict: ${properties.validation.strict}")
    }

    override fun onApplicationEvent(event: ApplicationReadyEvent) {
        logger.info("Validating RestClient beans for RestClientLoggingInterceptor...")

        val restClients = applicationContext.getBeansOfType<RestClient>()

        if (restClients.isEmpty()) {
            logger.debug("No RestClient beans found - skipping validation")
            return
        }

        restClients.forEach { (beanName, restClient) ->
            validateRestClient(beanName, restClient)
        }

        logger.info("RestClient validation completed. Checked ${restClients.size} bean(s)")
    }

    private fun validateRestClient(beanName: String, restClient: RestClient) {
        val hasLoggingInterceptor = checkLoggingInterceptor(restClient)

        if (!hasLoggingInterceptor) {
            val errorMessage = """

                ⚠️  RestClient bean '$beanName' does not have RestClientLoggingInterceptor!

                This means HTTP requests from this RestClient will NOT be logged.

                ✅ Correct way (inject RestClient.Builder):
                @Bean
                fun $beanName(builder: RestClient.Builder): RestClient {
                    return builder
                        .baseUrl("https://api.example.com")
                        .build()
                }

                ❌ Wrong way (direct instantiation):
                @Bean
                fun $beanName(): RestClient {
                    return RestClient.builder()  // ← Interceptor NOT applied!
                        .baseUrl("https://api.example.com")
                        .build()
                }

                To disable this validation, set: ndgdng91.logging.restclient.validation.enabled=false

            """.trimIndent()

            if (strictMode) {
                throw IllegalStateException(errorMessage)
            } else {
                logger.warn(errorMessage)
            }
        } else {
            logger.debug("RestClient bean '$beanName' has RestClientLoggingInterceptor - OK")
        }
    }

    /**
     * RestClient가 RestClientLoggingInterceptor를 포함하는지 확인
     */
    private fun checkLoggingInterceptor(restClient: RestClient): Boolean {
        return try {
            // RestClient의 실제 구현체는 DefaultRestClient
            val defaultRestClientClass = Class.forName("org.springframework.web.client.DefaultRestClient")
            if (!defaultRestClientClass.isInstance(restClient)) {
                logger.warn("RestClient is not an instance of DefaultRestClient")
                return false
            }

            // Reflection으로 interceptors 필드 접근
            val interceptorsField: Field = defaultRestClientClass.getDeclaredField("interceptors")
            interceptorsField.isAccessible = true

            @Suppress("UNCHECKED_CAST")
            val interceptors = interceptorsField.get(restClient) as? List<*> ?: emptyList<Any>()

            // RestClientLoggingInterceptor 포함 여부 확인
            interceptors.any { it is RestClientLoggingInterceptor }
        } catch (e: NoSuchFieldException) {
            logger.error("Failed to access 'interceptors' field in RestClient. Spring version might be incompatible.", e)
            false
        } catch (e: ClassNotFoundException) {
            logger.error("DefaultRestClient class not found. Spring version might be incompatible.", e)
            false
        } catch (e: Exception) {
            logger.error("Failed to validate RestClient interceptors", e)
            false
        }
    }
}

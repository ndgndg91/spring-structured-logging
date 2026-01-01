package kr.co.ndgdng91.example.architecture

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods
import org.springframework.context.annotation.Bean
import org.springframework.web.client.RestClient

/**
 * RestClient 아키텍처 규칙 테스트
 *
 * RestClient 빈 생성 시 반드시 RestClient.Builder를 파라미터로 주입받아야 합니다.
 * 이 규칙은 RestClientLoggingInterceptor가 모든 RestClient 빈에 적용되도록 보장합니다.
 */
@AnalyzeClasses(
    packages = ["kr.co.ndgdng91.example"],
    importOptions = [ImportOption.DoNotIncludeTests::class]
)
class RestClientArchitectureTest {

    /**
     * RestClient 빈은 반드시 RestClient.Builder를 파라미터로 주입받아야 함
     *
     * ✅ 올바른 예:
     * ```kotlin
     * @Bean
     * fun restClient(builder: RestClient.Builder): RestClient {
     *     return builder.baseUrl("...").build()
     * }
     * ```
     *
     * ❌ 잘못된 예 (이 테스트가 실패함):
     * ```kotlin
     * @Bean
     * fun restClient(): RestClient {
     *     return RestClient.builder().baseUrl("...").build()
     * }
     * ```
     */
    @ArchTest
    @Suppress( "NonAsciiCharacters")
    fun `RestClient 빈은 반드시 Builder를 파라미터로 주입받아야 함`(importedClasses: JavaClasses) {
        val rule = methods()
            .that().areAnnotatedWith(Bean::class.java)
            .and().haveRawReturnType(RestClient::class.java)
            .should().haveRawParameterTypes(RestClient.Builder::class.java)
            .because(
                """
                |
                |RestClient 빈은 반드시 RestClient.Builder를 파라미터로 주입받아야 RestClientLoggingInterceptor가 적용됩니다.
                |
                |✅ 올바른 방법:
                |@Bean
                |fun restClient(builder: RestClient.Builder): RestClient {
                |    return builder.baseUrl("https://api.example.com").build()
                |}
                |
                |❌ 잘못된 방법:
                |@Bean
                |fun restClient(): RestClient {
                |    return RestClient.builder().baseUrl("https://api.example.com").build()
                |}
                |
                |이유: Spring Boot의 RestClientCustomizer는 Spring이 관리하는 Builder 빈에만 적용됩니다.
                |RestClient.builder()를 직접 호출하면 Customizer가 적용되지 않은 새 인스턴스가 생성됩니다.
                |
                """.trimMargin()
            )

        // 규칙 실행
        rule.check(importedClasses)

        // 성공 메시지 출력
        println("\n" + "=".repeat(70))
        println("✅ ArchUnit 검증 성공: RestClient 빈 생성 규칙 준수")
        println("   모든 RestClient 빈이 Builder를 파라미터로 주입받고 있습니다.")
        println("   RestClientLoggingInterceptor가 정상적으로 적용됩니다.")
        println("=".repeat(70) + "\n")
    }
}

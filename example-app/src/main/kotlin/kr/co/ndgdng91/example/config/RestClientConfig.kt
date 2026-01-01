package kr.co.ndgdng91.example.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
class RestClientConfig {

    @Bean
    fun restClient(builder: RestClient.Builder): RestClient {
        return builder
            .baseUrl("https://jsonplaceholder.typicode.com")
            .build()
        // RestClientLoggingInterceptor가 자동으로 추가됨 (starter에 의해)
    }
}

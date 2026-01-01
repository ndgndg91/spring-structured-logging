package kr.co.ndgdng91.logging.core

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.spi.IThrowableProxy
import ch.qos.logback.classic.spi.StackTraceElementProxy
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.kotlin.mock

@DisplayName("SpringStructuredLogFormatter 테스트")
class SpringStructuredLogFormatterTest {

    private val objectMapper = jacksonObjectMapper()

    @Test
    @DisplayName("기본 로그 메시지를 JSON으로 포맷팅한다")
    fun should_format_basic_log_message() {
        // given
        val formatter = SpringStructuredLogFormatter()
        val event = createMockEvent(
            level = Level.INFO,
            message = "Test log message",
            throwable = null
        )

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        assertThat(json.get("level").asText()).isEqualTo("INFO")
        assertThat(json.get("message").asText()).isEqualTo("Test log message")
        assertThat(json.get("logger").asText()).isEqualTo("com.example.TestLogger")
        assertThat(json.get("thread_name").asText()).isEqualTo("main")
    }

    @Test
    @DisplayName("예외 정보를 포함한 로그를 포맷팅한다")
    fun should_format_log_with_exception() {
        // given
        val formatter = SpringStructuredLogFormatter()
        val stackTrace = createStackTrace(5)
        val event = createMockEventWithException(
            message = "Error occurred",
            exceptionClass = "java.lang.RuntimeException",
            exceptionMessage = "Test exception",
            stackTrace = stackTrace
        )

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        assertThat(json.get("throwable_class_name").asText()).isEqualTo("java.lang.RuntimeException")
        assertThat(json.get("throwable_message").asText()).isEqualTo("Test exception")
        assertThat(json.get("throwable_stack_trace").asText()).contains("com.example.Service.method0")
    }

    @Test
    @DisplayName("스택트레이스 깊이 제한을 적용한다")
    fun should_limit_stack_trace_depth() {
        // given
        val maxDepth = 3
        val formatter = SpringStructuredLogFormatter(maxStackTraceDepth = maxDepth)
        val stackTrace = createStackTrace(10) // 10줄 생성
        val event = createMockEventWithException(
            message = "Error",
            exceptionClass = "java.lang.Exception",
            exceptionMessage = "Test",
            stackTrace = stackTrace
        )

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        val stackTraceText = json.get("throwable_stack_trace").asText()
        val lines = stackTraceText.lines().filter { it.isNotBlank() }

        assertThat(lines.size).isLessThanOrEqualTo(maxDepth)
        assertThat(stackTraceText).contains("method0")
        assertThat(stackTraceText).contains("method1")
        assertThat(stackTraceText).contains("method2")
        assertThat(stackTraceText).doesNotContain("method9") // 깊이 초과
    }

    @Test
    @DisplayName("스택트레이스 길이 제한을 적용한다")
    fun should_limit_stack_trace_length() {
        // given
        val maxLength = 100
        val formatter = SpringStructuredLogFormatter(
            maxStackTraceDepth = 50,
            maxStackTraceLength = maxLength
        )
        val stackTrace = createStackTrace(20) // 긴 스택트레이스
        val event = createMockEventWithException(
            message = "Error",
            exceptionClass = "java.lang.Exception",
            exceptionMessage = "Test",
            stackTrace = stackTrace
        )

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        val stackTraceText = json.get("throwable_stack_trace").asText()

        assertThat(stackTraceText.length).isLessThanOrEqualTo(maxLength + 50) // truncated 메시지 여유
        assertThat(stackTraceText).contains("truncated")
    }

    @Test
    @DisplayName("AccessLog 객체를 포맷팅한다")
    fun should_format_access_log() {
        // given
        val formatter = SpringStructuredLogFormatter()
        val accessLog = AccessLog.ok(
            request = RequestLog(
                url = "/api/test",
                method = "GET",
                ip = "127.0.0.1",
                headers = org.springframework.http.HttpHeaders(),
                body = null
            ),
            response = ResponseLog(
                statusCode = "200",
                headers = org.springframework.http.HttpHeaders(),
                body = """{"result":"ok"}"""
            )
        )
        val event = createMockEventWithArgument(accessLog)

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        assertThat(json.get("url").asText()).isEqualTo("/api/test")
        assertThat(json.get("method").asText()).isEqualTo("GET")
        assertThat(json.get("status_code").asText()).isEqualTo("200")
    }

    @Test
    @DisplayName("기본값으로 30줄 깊이 제한이 적용된다")
    fun should_use_default_depth_limit() {
        // given
        val formatter = SpringStructuredLogFormatter()
        val stackTrace = createStackTrace(100) // 100줄 생성
        val event = createMockEventWithException(
            message = "Error",
            exceptionClass = "java.lang.Exception",
            exceptionMessage = "Test",
            stackTrace = stackTrace
        )

        // when
        val result = formatter.format(event)

        // then
        val json = objectMapper.readTree(result)
        val stackTraceText = json.get("throwable_stack_trace").asText()
        val lines = stackTraceText.lines().filter { it.isNotBlank() && !it.contains("truncated") }

        assertThat(lines.size).isLessThanOrEqualTo(SpringStructuredLogFormatter.DEFAULT_MAX_STACK_TRACE_DEPTH)
    }

    // Helper methods
    private fun createMockEvent(
        level: Level,
        message: String,
        throwable: IThrowableProxy?
    ): ILoggingEvent {
        val event = mock<ILoggingEvent>()
        given(event.level).willReturn(level)
        given(event.formattedMessage).willReturn(message)
        given(event.loggerName).willReturn("com.example.TestLogger")
        given(event.threadName).willReturn("main")
        given(event.timeStamp).willReturn(System.currentTimeMillis())
        given(event.throwableProxy).willReturn(throwable)
        given(event.argumentArray).willReturn(null)
        return event
    }

    private fun createMockEventWithException(
        message: String,
        exceptionClass: String,
        exceptionMessage: String,
        stackTrace: Array<StackTraceElementProxy>
    ): ILoggingEvent {
        val throwableProxy = mock<IThrowableProxy>()
        given(throwableProxy.className).willReturn(exceptionClass)
        given(throwableProxy.message).willReturn(exceptionMessage)
        given(throwableProxy.stackTraceElementProxyArray).willReturn(stackTrace)

        return createMockEvent(
            level = Level.ERROR,
            message = message,
            throwable = throwableProxy
        )
    }

    private fun createMockEventWithArgument(arg: Any): ILoggingEvent {
        val event = mock<ILoggingEvent>()
        given(event.level).willReturn(Level.INFO)
        given(event.formattedMessage).willReturn("")
        given(event.loggerName).willReturn("com.example.TestLogger")
        given(event.threadName).willReturn("main")
        given(event.timeStamp).willReturn(System.currentTimeMillis())
        given(event.throwableProxy).willReturn(null)
        given(event.argumentArray).willReturn(arrayOf(arg))
        return event
    }

    private fun createStackTrace(depth: Int): Array<StackTraceElementProxy> {
        return Array(depth) { index ->
            val element = StackTraceElement(
                "com.example.Service",
                "method$index",
                "Service.kt",
                index + 10
            )
            val proxy = mock<StackTraceElementProxy>()
            given(proxy.stackTraceElement).willReturn(element)
            proxy
        }
    }
}

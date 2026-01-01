package kr.co.ndgdng91.logging.core

import ch.qos.logback.classic.spi.ILoggingEvent
import com.fasterxml.jackson.core.json.JsonWriteFeature
import com.fasterxml.jackson.databind.json.JsonMapper
import org.springframework.boot.logging.structured.StructuredLogFormatter
import java.util.function.Function


class SpringStructuredLogFormatter(
    private val maxStackTraceDepth: Int = DEFAULT_MAX_STACK_TRACE_DEPTH,
    private val maxStackTraceLength: Int = DEFAULT_MAX_STACK_TRACE_LENGTH
) : StructuredLogFormatter<ILoggingEvent> {

    companion object {
        /**
         * 스택트레이스 최대 깊이 (기본: 30줄)
         * 업계 표준: logstash-logback-encoder 기준 30줄
         */
        const val DEFAULT_MAX_STACK_TRACE_DEPTH = 30

        /**
         * 스택트레이스 최대 길이 (기본: 4096자)
         * 업계 표준: Elasticsearch 단일 필드 권장 크기 2048~4096자
         */
        const val DEFAULT_MAX_STACK_TRACE_LENGTH = 4096

        private val objectMapper = JsonMapper.builder()
            .configure(JsonWriteFeature.ESCAPE_NON_ASCII, false)
            .build()

        var extractor: Function<ILoggingEvent, Map<String, Any?>> = Function { event ->
            try {
                if (event.argumentArray != null && event.argumentArray.any { arg -> arg is AccessLog }) {
                    val accessLog = event.argumentArray.first { it is AccessLog } as AccessLog
                    accessLog.toMap()
                } else {
                    val mutableMap = mutableMapOf<String, Any?>()
                    mutableMap["message"] = event.formattedMessage
                    mutableMap
                }
            } catch (e: Exception) {
                e.printStackTrace()
                mapOf("message" to event.formattedMessage)
            }
        }
    }

    /**
     * 스택트레이스를 깊이와 길이 제한과 함께 포맷팅
     */
    private fun formatStackTrace(event: ILoggingEvent): String {
        val stackTraceElements = event.throwableProxy?.stackTraceElementProxyArray ?: return ""

        // 1. 깊이 제한 적용
        val limitedByDepth = stackTraceElements
            .take(maxStackTraceDepth)
            .map { it.stackTraceElement.toString() }

        val stackTraceText = limitedByDepth.joinToString("\n")

        // 2. 길이 제한 적용
        return if (stackTraceText.length > maxStackTraceLength) {
            val truncatedMessage = "\n... (truncated ${stackTraceText.length - maxStackTraceLength} characters)"
            stackTraceText.substring(0, maxStackTraceLength) + truncatedMessage
        } else {
            stackTraceText
        }
    }

    private fun createLogMap(event: ILoggingEvent): Map<String, Any?> {
        val baseMap = mutableMapOf<String, Any?>(
            "level" to event.level.levelStr,
            "timestamp" to event.timeStamp,
            "thread_name" to event.threadName,
            "logger" to event.loggerName,
        )

        // Throwable 정보 추가
        if (event.throwableProxy != null) {
            baseMap["throwable_class_name"] = event.throwableProxy.className
            baseMap["throwable_message"] = event.throwableProxy.message
            baseMap["throwable_stack_trace"] = formatStackTrace(event)
        }

        return baseMap + extractor.apply(event)
    }

    override fun format(event: ILoggingEvent): String {
        val logMap = createLogMap(event)
        return objectMapper.writeValueAsString(logMap) + "\n"
    }
}
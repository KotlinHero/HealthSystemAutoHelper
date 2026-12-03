package tech.kotlinhero.autohelper.core.logging

import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLogTest {

    @Test
    fun `日志文件位于用户目录下并按日期命名`() {
        val home = File("C:/Users/tester")
        val date = LocalDate.of(2026, 12, 3)
        assertEquals(
            File(home, ".healthsystemautohelper/2026-12-03.log"),
            appLogFileIn(home, date),
        )
    }

    @Test
    fun `活动日志按日期命名并写入文件`() {
        val directory = tempDirectory()
        val context = LoggerContext()
        try {
            configureLogback(context, directory)
            // 应用 logger 放开到 INFO；root 只保留 WARN，避免依赖库刷屏
            context.getLogger("AutoHelper").info("按日期命名测试")
            context.stop()
            val file = File(directory, "${LocalDate.now()}.log")
            assertTrue(file.exists(), "活动日志应使用日期编号：${file.name}")
            assertTrue(file.readText().contains("按日期命名测试"))
        } finally {
            context.stop()
            directory.deleteRecursively()
        }
    }

    @Test
    fun `应用日志记录 INFO，依赖库只记录 WARN 及以上`() {
        val directory = tempDirectory()
        val context = LoggerContext()
        val appender = ListAppender<ILoggingEvent>().apply {
            this.context = context
            start()
        }
        try {
            configureLogback(context, directory)
            context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME).addAppender(appender)
            context.getLogger("AutoHelper").info("应用信息")
            context.getLogger("thirdparty").info("第三方信息")
            context.getLogger("thirdparty").warn("第三方警告")

            val messages = appender.list.map { "${it.level}:${it.formattedMessage}" }
            assertTrue(messages.contains("INFO:应用信息"))
            assertTrue(messages.none { it.endsWith("第三方信息") })
            assertTrue(messages.contains("WARN:第三方警告"))
        } finally {
            context.stop()
            directory.deleteRecursively()
        }
    }

    @Test
    fun `日志目录不可用时退回控制台 Appender`() {
        val directory = tempDirectory()
        val blocked = File(directory, "not-a-directory").apply { writeText("x") }
        val context = LoggerContext()
        try {
            configureLogback(context, blocked)
            val appenders = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)
                .iteratorForAppenders()
                .asSequence()
                .map { it.name }
                .toList()
            assertEquals(listOf("CONSOLE"), appenders)
        } finally {
            context.stop()
            directory.deleteRecursively()
        }
    }

    private fun tempDirectory(): File =
        File(System.getProperty("java.io.tmpdir"), "autohelper-log-${UUID.randomUUID()}").apply { mkdirs() }
}

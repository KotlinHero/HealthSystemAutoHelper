package tech.kotlinhero.autohelper.core.logging

import ch.qos.logback.classic.LoggerContext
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
        val directory = File(System.getProperty("java.io.tmpdir"), "autohelper-log-${UUID.randomUUID()}")
        directory.mkdirs()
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
}

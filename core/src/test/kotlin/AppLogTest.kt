package tech.kotlinhero.autohelper.core.logging

import java.io.File
import java.util.UUID
import java.util.logging.Logger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLogTest {

    @Test
    fun `日志文件位于用户目录下的隐藏目录`() {
        val home = File("C:/Users/tester")
        assertEquals(File(home, ".healthsystemautohelper/AuthHelper.log"), appLogFileIn(home))
    }

    @Test
    fun `超过大小阈值后轮转且主文件名不变`() {
        val directory = File(System.getProperty("java.io.tmpdir"), "autohelper-log-${UUID.randomUUID()}")
        directory.mkdirs()
        val logFile = File(directory, "AuthHelper.log")
        try {
            val handler = RotatingFileHandler(logFile, maxBytes = 120, maxHistoryFiles = 1)
            try {
                val logger = Logger.getAnonymousLogger().apply {
                    useParentHandlers = false
                    addHandler(handler)
                }
                repeat(3) { index -> logger.info("第 $index 条 " + "x".repeat(100)) }
            } finally {
                handler.close()
            }
            assertTrue(logFile.exists(), "主日志文件应始终存在")
            assertTrue(File("${logFile.absolutePath}.1").exists(), "超过阈值后应生成 .1 历史文件")
            assertTrue(!File("${logFile.absolutePath}.2").exists(), "历史文件数量应由 maxHistoryFiles 控制")
        } finally {
            directory.deleteRecursively()
        }
    }
}

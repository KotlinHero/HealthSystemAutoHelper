package tech.kotlinhero.autohelper.core.task

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import tech.kotlinhero.autohelper.core.TaskProgress
import tech.kotlinhero.autohelper.core.logging.AppLogger
import kotlin.test.Test
import kotlin.test.assertEquals

class RecordFailureTest {

    @Test
    fun `单条失败同时写界面日志和文件日志`() = runBlocking {
        val appLogger = RecordingAppLogger()
        val progress = flow {
            emitRecordFailure(
                taskDescription = "导入签约服务",
                position = 3,
                label = "张三-123",
                throwable = IllegalStateException("档案不存在"),
                appLogger = appLogger,
            )
        }.toList()

        val line = progress.single() as TaskProgress.Log
        assertEquals("导入失败：张三-123（IllegalStateException: 档案不存在）", line.value)
        assertEquals(1, appLogger.warnings.size)
        assertEquals("导入签约服务 · 第3条 张三-123", appLogger.warnings.single().first)
        assertEquals("档案不存在", appLogger.warnings.single().second?.message)
    }

    private class RecordingAppLogger : AppLogger {
        val warnings = mutableListOf<Pair<String, Throwable?>>()

        override fun info(message: String) = Unit

        override fun warn(message: String, throwable: Throwable?) {
            warnings += message to throwable
        }

        override fun error(message: String, throwable: Throwable?) = Unit
    }
}

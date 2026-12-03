package tech.kotlinhero.autohelper

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import java.util.logging.Level
import tech.kotlinhero.autohelper.core.logging.appLogFile
import tech.kotlinhero.autohelper.core.logging.logger

fun main() {
    // 每次启动写一条，既能确认日志文件可写，也方便反馈问题时对齐时间点
    logger.info("应用启动：版本 ${AppInfo.version}，日志文件：${appLogFile().absolutePath}")
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        logger.log(Level.SEVERE, "线程 ${thread.name} 未捕获异常", throwable)
        throwable.printStackTrace()
    }

    application {
        // 设计稿按 1280×800 出图：两列任务板在这里刚好 8 个任务同屏
        val windowState = rememberWindowState(width = 1280.dp, height = 800.dp)
        Window(
            onCloseRequest = ::exitApplication,
            title = "卫生信息系统自动助手",
            state = windowState,
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(960, 640)
            }
            App()
        }
    }
}

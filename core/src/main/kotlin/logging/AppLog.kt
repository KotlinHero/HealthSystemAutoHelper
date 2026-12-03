package tech.kotlinhero.autohelper.core.logging

import java.io.File
import java.util.logging.ConsoleHandler
import java.util.logging.FileHandler
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import java.util.logging.SimpleFormatter

/**
 * 全局运行日志：写入用户主目录下的 `.healthsystemautohelper/AuthHelper.log`，
 * 超过 1 MB 自动轮转为 `.1` / `.2`，文件名始终保持不变。
 *
 * 日志组件本身不允许失败：目录建不出来或文件被占用时退回控制台，
 * 不能让「写日志」成为新的未捕获异常来源。
 */
val logger: Logger by lazy {
    Logger.getLogger("AutoHelper").apply {
        useParentHandlers = false
        level = Level.ALL
        addHandler(openLogHandler(appLogFile()))
    }
}

/** 固定日志文件：`<用户目录>/.healthsystemautohelper/AuthHelper.log` */
fun appLogFile(): File = appLogFileIn(File(System.getProperty("user.home")))

/** 路径解析单独抽出来便于单元测试：不读 user.home，只按传入的主目录拼路径 */
internal fun appLogFileIn(home: File): File = File(home, LOG_DIR_NAME).resolve(LOG_FILE_NAME)

internal const val LOG_DIR_NAME = ".healthsystemautohelper"
internal const val LOG_FILE_NAME = "AuthHelper.log"

/** 打开日志所在目录，不存在时创建；目录不可用时返回 null */
fun ensureLogDirectory(): File? {
    val directory = appLogFile().parentFile ?: return null
    return if (directory.isDirectory || directory.mkdirs()) directory else null
}

/**
 * 记录任务中单条数据的处理失败。
 *
 * 这类异常会被任务捕获后继续处理下一行，属于运行期错误而不是未捕获异常，
 * 因此必须主动落盘，并保留堆栈供反馈问题时排查。
 */
fun logTaskFailure(taskDescription: String, rowLabel: String, throwable: Throwable) {
    logger.log(Level.WARNING, "$taskDescription · $rowLabel", throwable)
}

private fun openLogHandler(file: File): Handler {
    file.parentFile?.mkdirs()
    return runCatching { RotatingFileHandler(file) }
        .getOrElse {
            // 无法打开文件时至少保留控制台输出，避免日志初始化把程序带崩
            ConsoleHandler().apply {
                level = Level.ALL
                formatter = SimpleFormatter()
            }
        }
}

private const val LOG_MAX_BYTES = 1_000_000L
private const val LOG_HISTORY_FILES = 2

/**
 * 按大小轮转的日志 Handler。
 *
 * java.util.logging.FileHandler 的多文件轮转会把文件名变成 `*.log.0`、`*.log.1`，
 * 且只在写入过程中判断大小；这里用固定文件名 + 手动重命名，保证始终是 AuthHelper.log。
 */
internal class RotatingFileHandler(
    private val file: File,
    private val maxBytes: Long = LOG_MAX_BYTES,
    private val maxHistoryFiles: Int = LOG_HISTORY_FILES,
) : Handler() {

    private var delegate: FileHandler = openLogFile()

    @Synchronized
    override fun publish(record: LogRecord) {
        if (file.length() > maxBytes) {
            rotate()
        }
        delegate.publish(record)
    }

    @Synchronized
    override fun flush() {
        delegate.flush()
    }

    @Synchronized
    override fun close() {
        delegate.close()
    }

    private fun openLogFile(): FileHandler {
        file.parentFile?.mkdirs()
        return FileHandler(file.absolutePath, true).apply {
            formatter = SimpleFormatter()
        }
    }

    private fun rotate() {
        delegate.close()
        for (index in maxHistoryFiles downTo 2) {
            val older = File("${file.absolutePath}.${index - 1}")
            val oldest = File("${file.absolutePath}.$index")
            if (oldest.exists()) {
                oldest.delete()
            }
            if (older.exists()) {
                older.renameTo(oldest)
            }
        }
        val previous = File("${file.absolutePath}.1")
        if (previous.exists()) {
            previous.delete()
        }
        if (file.exists() && !file.renameTo(previous)) {
            file.delete()
        }
        delegate = openLogFile()
    }
}


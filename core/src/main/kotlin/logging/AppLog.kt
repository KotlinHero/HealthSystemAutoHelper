package tech.kotlinhero.autohelper.core.logging

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.encoder.PatternLayoutEncoder
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.util.LogbackMDCAdapter
import ch.qos.logback.core.ConsoleAppender
import ch.qos.logback.core.rolling.RollingFileAppender
import ch.qos.logback.core.rolling.TimeBasedRollingPolicy
import ch.qos.logback.core.util.FileSize
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.slf4j.Logger as Slf4jLogger
import org.slf4j.LoggerFactory

/**
 * 应用日志门面。
 *
 * 底层用 SLF4J + Logback：按天滚动、按天数保留由 Logback 负责，
 * 这里只保留业务代码需要的 info/warn/error，避免日志实现泄漏到上层。
 */
interface AppLogger {
    fun info(message: String)

    fun warn(message: String, throwable: Throwable? = null)

    fun error(message: String, throwable: Throwable? = null)
}

private class Slf4jAppLogger(private val delegate: Slf4jLogger) : AppLogger {
    override fun info(message: String) = delegate.info(message)

    override fun warn(message: String, throwable: Throwable?) {
        if (throwable == null) delegate.warn(message) else delegate.warn(message, throwable)
    }

    override fun error(message: String, throwable: Throwable?) {
        if (throwable == null) delegate.error(message) else delegate.error(message, throwable)
    }
}

/** 全局日志。首次使用时完成 Logback 配置，之后直接复用。 */
val logger: AppLogger by lazy {
    runCatching {
        configureLogback(LoggerFactory.getILoggerFactory() as? LoggerContext, appLogDirectory())
    }.onFailure {
        // 日志初始化失败不能影响主流程，退回 SLF4J 默认行为（通常是控制台）
        System.err.println("日志初始化失败：${it.message}")
        it.printStackTrace()
    }
    Slf4jAppLogger(LoggerFactory.getLogger(LOGGER_NAME))
}

/** 日志目录：`<用户目录>/.healthsystemautohelper` */
fun appLogDirectory(): File = appLogDirectoryIn(File(System.getProperty("user.home")))

internal fun appLogDirectoryIn(home: File): File = File(home, LOG_DIR_NAME)

/** 今天的日志文件：`yyyy-MM-dd.log`，用于设置页展示 */
fun appLogFile(): File = appLogFileIn(File(System.getProperty("user.home")))

internal fun appLogFileIn(home: File, date: LocalDate = LocalDate.now()): File =
    File(appLogDirectoryIn(home), "${date.format(DATE_FORMAT)}.log")

/** 打开日志目录，不存在时创建；目录不可用时返回 null */
fun ensureLogDirectory(): File? = ensureDirectory(appLogDirectory())

/**
 * 记录任务中单条数据的处理失败。
 *
 * 这类异常会被任务捕获后继续处理下一行，属于运行期错误而不是未捕获异常，
 * 因此必须主动落盘，并保留堆栈供反馈问题时排查。
 */
fun logTaskFailure(
    taskDescription: String,
    rowLabel: String,
    throwable: Throwable,
    appLogger: AppLogger = logger,
) {
    appLogger.warn("$taskDescription · $rowLabel", throwable)
}

/**
 * 配置 Logback：按天滚动的文件 Appender + 控制台兜底。
 *
 * 不设置 RollingFileAppender.file，Logback 会根据 fileNamePattern 在每天滚动时
 * 重新计算活动文件名，因此正在写的文件就是 `yyyy-MM-dd.log`。
 */
internal fun configureLogback(context: LoggerContext?, logDirectory: File) {
    if (context == null) return
    ensureDirectory(logDirectory)

    if (!context.isStarted) context.start()
    // 独立构造的 LoggerContext 默认没有 MDC 适配器，缺失时写文件会抛 NPE
    if (context.mdcAdapter == null) {
        context.mdcAdapter = LogbackMDCAdapter()
    }

    val root = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)
    // 只接管 root 的 Appender：重复初始化（如热重载）时不会叠加多个文件写入
    root.detachAndStopAllAppenders()
    // 依赖库的 INFO 不进日志文件；AutoHelper 自己的日志单独放开到 INFO
    root.level = Level.WARN
    context.getLogger(LOGGER_NAME).level = Level.INFO

    val fileAppender = rollingFileAppender(context, logDirectory)
    if (fileAppender.isStarted) {
        root.addAppender(fileAppender)
    } else {
        root.addAppender(consoleAppender(context))
    }
}

private fun rollingFileAppender(context: LoggerContext, logDirectory: File): RollingFileAppender<ILoggingEvent> {
    val appender = RollingFileAppender<ILoggingEvent>()
    appender.context = context
    appender.name = "FILE"
    appender.encoder = patternEncoder(context)

    val policy = TimeBasedRollingPolicy<ILoggingEvent>()
    policy.context = context
    policy.setParent(appender)
    policy.fileNamePattern = File(logDirectory, "%d{yyyy-MM-dd}.log").absolutePath
    policy.maxHistory = LOG_MAX_HISTORY_DAYS
    policy.setTotalSizeCap(FileSize.valueOf(LOG_TOTAL_SIZE_CAP))
    // 桌面程序通常每天启动一次，启动时顺手清掉超过保留期的旧文件
    policy.isCleanHistoryOnStart = true
    policy.start()
    appender.rollingPolicy = policy
    appender.start()
    return appender
}

private fun consoleAppender(context: LoggerContext): ConsoleAppender<ILoggingEvent> {
    val appender = ConsoleAppender<ILoggingEvent>()
    appender.context = context
    appender.name = "CONSOLE"
    appender.encoder = patternEncoder(context)
    appender.start()
    return appender
}

private fun patternEncoder(context: LoggerContext): PatternLayoutEncoder {
    val encoder = PatternLayoutEncoder()
    encoder.context = context
    encoder.pattern = LOG_PATTERN
    encoder.charset = Charsets.UTF_8
    encoder.start()
    return encoder
}

private fun ensureDirectory(directory: File): File? =
    if (directory.isDirectory || directory.mkdirs()) directory else null

private const val LOGGER_NAME = "AutoHelper"
private const val LOG_DIR_NAME = ".healthsystemautohelper"
private const val LOG_PATTERN = "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n"
private const val LOG_MAX_HISTORY_DAYS = 30
private const val LOG_TOTAL_SIZE_CAP = "100MB"

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

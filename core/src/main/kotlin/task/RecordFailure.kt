package tech.kotlinhero.autohelper.core.task

import kotlinx.coroutines.flow.FlowCollector
import tech.kotlinhero.autohelper.core.TaskProgress
import tech.kotlinhero.autohelper.core.emitLog
import tech.kotlinhero.autohelper.core.logging.AppLogger
import tech.kotlinhero.autohelper.core.logging.logTaskFailure
import tech.kotlinhero.autohelper.core.logging.logger

/**
 * 单条记录失败时的统一出口：界面日志与文件日志一次完成。
 *
 * 各导入任务的 catch 都走这里，避免以后新增任务只 emitLog、忘记写文件。
 */
suspend fun FlowCollector<TaskProgress>.emitRecordFailure(
    taskDescription: String,
    position: Int,
    label: String,
    throwable: Throwable,
    appLogger: AppLogger = logger,
) {
    logTaskFailure(taskDescription, "第${position}条 $label", throwable, appLogger)
    emitLog("导入失败：$label（${throwable.javaClass.simpleName}: ${throwable.message}）")
}

package tech.kotlinhero.autohelper.core.extension

/**
 * 执行 [block]，并忽略其中抛出的异常。
 *
 * 用于“尽力而为”的交互（例如可选按钮点击、打开系统文件夹），失败时不应中断主流程。
 */
inline fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (_: Exception) {
    }
}

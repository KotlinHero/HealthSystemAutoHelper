package tech.kotlinhero.autohelper.core.business.task

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.openqa.selenium.WebDriver
import tech.kotlinhero.autohelper.core.*
import tech.kotlinhero.autohelper.core.business.loginHealthSystem
import tech.kotlinhero.autohelper.core.excel.toContractRecord
import tech.kotlinhero.autohelper.core.extension.flowOnDefault
import tech.kotlinhero.autohelper.core.task.emitRecordFailure
import tech.kotlinhero.autohelper.excel.readExcel
import tech.kotlinhero.autohelper.webdriver.*
import kotlin.time.Duration.Companion.milliseconds

class ContractSaveTask(
    private val params: ImportTaskParam
) : ProgressTask {

    override val taskDescription: String = "档案保存"

    override fun execute(): Flow<TaskProgress> = flowOnDefault {
        params.buildWebDriver().use {
            readExcel(params.excelPath) {
                val sheet = getSheetAt(0)
                val headRowCount = 1
                val rows = sheet.drop(headRowCount).toList().selectRows(params.onlyRows)
                emitTotalCount(rows.size)
                emitLog("正在登录系统准备导入")
                prepareImport()
                rows.forEachIndexed { rowIndex, row ->
                    val record = row.toContractRecord()
                    val currentDataIdentifier = "${record.name}-${record.id}"
                    emitLog("开始导入：$currentDataIdentifier")
                    try {
                        saveRecord(record)
                        emitLog("导入成功：$currentDataIdentifier")
                        emitProgressUpdate(rowIndex + 1)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emitRecordFailure(taskDescription, rowIndex + 1, currentDataIdentifier, e)
                        emitProgressUpdate(rowIndex + 1)
                        prepareImport()
                    }
                }
            }
        }
    }

    private suspend fun WebDriver.saveRecord(record: tech.kotlinhero.autohelper.core.excel.ContractRecord) {
        prepareImport()
        searchContractRecord(record.id)
        delay(500.milliseconds)
        xpath("//button[text()='保存(F1)']").click()
        delay(500.milliseconds)
        xpath("//button[text()='确定']").click()
        delay(500.milliseconds)
        id("CLOSE").click()
    }

    private suspend fun WebDriver.prepareImport() {
        loginHealthSystem(params.username, params.password)
        gotoContractRecordListPage()
    }
}

// ---------------------------------------------------------------------------
// 旧链路（旧系统入口）：「档案保存」仍在使用，待新入口验证后一并迁移
// ---------------------------------------------------------------------------

/** 旧列表入口：登录后从「健康档案」模块进入签约记录列表。 */
private fun WebDriver.gotoContractRecordListPage() {
    id("HR").click()
    id("WL_module_B08").click()
    allByCss("img.x-form-trigger.x-form-arrow-trigger").getOrNull(0)?.click()
    css("html > body > div:nth-of-type(8) > div > div:nth-of-type(7)").click()
}

/** 旧列表检索：在列表页的身份证检索框查人并双击结果。 */
private fun WebDriver.searchContractRecord(recordId: String) {
    name("idCard").clearSendKeys(recordId)
    css("button.x-btn-text.query").click()
    doubleClick {
        css("table[class='x-grid3-row-table']")
    }
}

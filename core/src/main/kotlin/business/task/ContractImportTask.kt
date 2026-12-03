package tech.kotlinhero.autohelper.core.business.task

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.openqa.selenium.WebDriver
import tech.kotlinhero.autohelper.core.*
import tech.kotlinhero.autohelper.core.business.contract.*
import tech.kotlinhero.autohelper.core.business.loginHealthSystem
import tech.kotlinhero.autohelper.core.excel.ContractRecord
import tech.kotlinhero.autohelper.core.excel.toContractRecord
import tech.kotlinhero.autohelper.core.extension.flowOnDefault
import tech.kotlinhero.autohelper.core.task.emitRecordFailure
import tech.kotlinhero.autohelper.excel.readExcel
import tech.kotlinhero.autohelper.webdriver.*

class ContractImportTask(
    private val params: ImportTaskParam
) : ProgressTask {

    override val taskDescription: String = "导入签约服务"

    override fun execute(): Flow<TaskProgress> = flowOnDefault {
        params.buildWebDriver().use {
            readExcel(params.excelPath) {
                // 空身份证查询会命中列表第一人，先过滤；补录行号按过滤后的有效名单计
                val records = getSheetAt(0)
                    .drop(1)
                    .map { it.toContractRecord() }
                    .filter { it.id.isNotBlank() }
                    .selectRows(params.onlyRows)
                emitTotalCount(records.size)
                emitLog("共 ${records.size} 条签约名单")
                emitLog("正在登录系统准备导入")
                prepareImport()
                records.forEachIndexed { index, record ->
                    val identifier = record.recordDescription
                    emitLog("开始导入：$identifier")
                    try {
                        importContractRecord(record) { message -> emitLog(message) }
                        emitLog("导入成功：$identifier")
                        emitProgressUpdate(index + 1)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emitRecordFailure(taskDescription, index + 1, identifier, e)
                        emitProgressUpdate(index + 1)
                        prepareImport()
                    }
                }
            }
        }
    }

    /**
     * 一条记录的完整链路：
     * 列表「签约(F1)」-> 弹窗输身份证 -> 确定 -> 档案页 -> 面板「签约(F1)」发起新签约
     * -> 按人群分类勾家庭包 -> 覆盖签约日期 -> 保存 -> 确认 -> 关闭档案页
     */
    private suspend fun WebDriver.importContractRecord(
        record: ContractRecord,
        log: suspend (String) -> Unit,
    ) {
        openSignPersonDialog()
        searchPersonByIdCard(record.id, log)
        confirmPersonDialog()
        waitForSignPanel()

        // 点面板「签约(F1)」发起新签约；人群分类由系统按档案自动带出
        val systemCrowds = parsePeopleFlag(startNewSign())
        val excelCrowds = record.crowds.map { it.systemLabel }
        if (systemCrowds.toSet() != excelCrowds.toSet()) {
            log(
                "提示：名单人群与系统带出不一致，名单=[${excelCrowds.joinToString("、")}]，" +
                    "系统=[${systemCrowds.joinToString("、")}]，按系统带出勾选服务包"
            )
        }

        // 人群分类一个都没带出时，先补勾「一般人群」
        if (systemCrowds.isEmpty()) {
            log("提示：系统未带出人群分类，先补勾「一般人群」")
            selectCrowd("一般人群")
            Thread.sleep(500)
        }

        val packages = resolveFamilyPackages(systemCrowds)
        for (suffix in packages) {
            if (!checkFamilyPackage(suffix)) {
                log("提示：页面上未找到服务包「$FAMILY_PACKAGE_PREFIX$suffix」")
            }
        }
        log("已勾选服务包：${packages.joinToString("、")}（${packageFooterText()}）")

        setSignDate(record.signDate)
        saveSignAndClose()
    }

    private suspend fun WebDriver.prepareImport() {
        loginHealthSystem(params.username, params.password)
        gotoContractSignRecordList()
    }
}

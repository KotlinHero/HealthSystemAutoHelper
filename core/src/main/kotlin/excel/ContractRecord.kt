package tech.kotlinhero.autohelper.core.excel

import org.apache.poi.ss.usermodel.Row
import tech.kotlinhero.autohelper.core.business.contract.ContractCrowd
import tech.kotlinhero.autohelper.core.task.HealthRecordDescription
import tech.kotlinhero.autohelper.core.task.SimpleRecordDescription
import tech.kotlinhero.autohelper.excel.get
import java.time.LocalDate

/**
 * （新）签约名单样表：管辖机构 / 姓名 / 身份证号码 / 签约时间 + 12 个人群标记列。
 */
data class ContractRecord(
    val agency: String,
    val name: String,
    val id: String,
    val signDate: String,
    val crowds: List<ContractCrowd>,
) : HealthRecordDescription by SimpleRecordDescription(id, name)

private val EXCEL_DATE_SERIAL = Regex("^\\d{5}(\\.0+)?$")

fun Row.toContractRecord(): ContractRecord = ContractRecord(
    agency = this[1].trim(),
    name = this[2].trim(),
    id = this[3].trim(),
    signDate = this[4].toSignDate(),
    crowds = ContractCrowd.entries.filter { this[it.excelColumn].trim() == it.excelLabel },
)

/**
 * 签约时间列：日期格式单元格已经返回 yyyy-MM-dd；纯数字则是 Excel 日期序列号（如 46209）。
 */
private fun String.toSignDate(): String {
    val raw = trim()
    if (!EXCEL_DATE_SERIAL.matches(raw)) return raw
    val days = raw.substringBefore('.').toLong()
    return LocalDate.of(1899, 12, 30).plusDays(days).toString()
}

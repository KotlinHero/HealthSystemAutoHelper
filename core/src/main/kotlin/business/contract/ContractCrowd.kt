package tech.kotlinhero.autohelper.core.business.contract

/**
 * 新签约名单（（新）签约名单样表.xlsx）里的人群标记列。
 *
 * - [excelColumn] 是 Excel 里的 1-based 列号，单元格内容等于 [excelLabel] 时才认为命中；
 * - [systemLabel] 是系统「人群分类」下拉里的文案，用于与系统带出值做校验。
 */
enum class ContractCrowd(
    val excelColumn: Int,
    val excelLabel: String,
    val systemLabel: String,
) {
    Elder(5, "老年人", "老年人"),
    Pregnant(6, "孕产妇", "孕产妇"),
    Child(7, "0-6岁儿童", "0-6岁儿童"),
    Hypertension(8, "高血压", "高血压"),
    Diabetes(9, "糖尿病", "糖尿病"),
    Copd(10, "慢阻肺", "慢阻肺患者"),
    Tuberculosis(11, "肺结核", "结核病"),
    Mental(12, "精障", "精障"),
    FamilyPlanning(13, "计生特扶", "计生特殊"),
    Disabled(14, "残疾人", "残疾人"),
    Poverty(15, "建档立卡", "建档立卡"),
    General(16, "一般人群", "一般人群"),
}

/** 系统里「(家庭包)」的包名前缀。只勾这一套，不勾「(个人包)」。 */
const val FAMILY_PACKAGE_PREFIX = "基本公共卫生服务包(家庭包)-"

/** 一般人群对应的家庭包（没有任何人群分类时的兜底）。 */
const val GENERAL_PACKAGE_SUFFIX = "基本服务内容（一般人群）"

/**
 * 系统「人群分类」文案 -> 需要勾选的「(家庭包)」名称后缀。
 *
 * 注意文案差异：下拉里叫「慢阻肺患者」「结核病」「精障」，
 * 包名里分别是「35岁及以上慢阻肺患者」「肺结核患者」「严重精神障碍患者」。
 */
val PACKAGE_SUFFIX_BY_CROWD: Map<String, String> = mapOf(
    "一般人群" to GENERAL_PACKAGE_SUFFIX,
    "老年人" to "65岁及以上老年人",
    "0-6岁儿童" to "0-6岁儿童",
    "孕产妇" to "孕产妇",
    "高血压" to "35岁及以上高血压患者",
    "糖尿病" to "35岁及以上糖尿病患者",
    "慢阻肺患者" to "35岁及以上慢阻肺患者",
    "结核病" to "肺结核患者",
    "精障" to "严重精神障碍患者",
)

/** 把系统带出的人群分类（如 "老年人, 高血压"）拆成文案列表。 */
fun parsePeopleFlag(value: String): List<String> =
    value.split(',', '，')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "请选择" }

/** 按系统带出的人群分类，算出要勾选的家庭包后缀（按勾选顺序去重）。 */
fun resolveFamilyPackages(crowds: List<String>): List<String> {
    val mapped = crowds.mapNotNull { PACKAGE_SUFFIX_BY_CROWD[it] }.distinct()
    return mapped.ifEmpty { listOf(GENERAL_PACKAGE_SUFFIX) }
}

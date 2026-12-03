package tech.kotlinhero.autohelper.core.business.contract

import org.openqa.selenium.By
import org.openqa.selenium.JavascriptExecutor
import org.openqa.selenium.Keys
import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement
import tech.kotlinhero.autohelper.webdriver.*
import java.time.Duration

private const val TOP_TAB_TEXT = "家医签约"
private const val SIGN_RECORD_MENU_ID = "WL_module_SCM01"
private const val SIGN_BUTTON = "签约(F1)"
private const val SAVE_BUTTON = "保存(F1)"
private val DEFAULT_TIMEOUT: Duration = Duration.ofSeconds(15)

// ---------------------------------------------------------------------------
// 新签约链路：家医签约 › 签约服务记录 › 签约(F1) › 身份证 › 确定 › 档案页 › 签约(F1)
// ---------------------------------------------------------------------------

/** 顶部切到「家医签约」，再点左侧「签约管理 › 签约服务记录」。 */
fun WebDriver.gotoContractSignRecordList() {
    clickElement(waitForElement(By.xpath("//*[@id='_topTab']//a[contains(normalize-space(.), '$TOP_TAB_TEXT')]")))
    clickElement(waitForElement(By.id(SIGN_RECORD_MENU_ID)))
    waitForElement(By.xpath("//button[normalize-space(.)='$SIGN_BUTTON']"))
}

/** 点列表页工具条上的「签约(F1)」，弹出「个人基本信息查询」。 */
fun WebDriver.openSignPersonDialog() {
    clickButtonByText(SIGN_BUTTON)
}

/** 在弹窗里输身份证号并失焦，等系统按身份证把人员信息带出来。 */
suspend fun WebDriver.searchPersonByIdCard(idCard: String, log: suspend (String) -> Unit) {
    val field = waitForElement(By.name("idCard"))
    val before = personInfoSnapshot()
    clickElement(field)
    field.clear()
    field.sendKeys(idCard)
    field.sendKeys(Keys.TAB)
    if (!waitForPersonInfoRefresh(before, Duration.ofSeconds(20))) {
        log("提示：未检测到人员信息刷新（身份证 $idCard），继续执行")
    }
}

/** 点弹窗「确定」，进入该居民的个人健康档案 › 签约服务。 */
fun WebDriver.confirmPersonDialog() {
    clickButtonByText("确定")
}

/** 等档案页的签约服务面板就绪。 */
fun WebDriver.waitForSignPanel() {
    waitForElement(By.name("peopleFlag"))
    waitForElement(By.id("CLOSE"))
}

/**
 * 点档案页「个人签约列表」面板上的「签约(F1)」，发起一次新签约。
 * 返回系统自动带出的「人群分类」（如 `老年人, 高血压`；没带出时返回空串）。
 */
fun WebDriver.startNewSign(): String {
    clickButtonByText(SIGN_BUTTON)
    val ready = waitUntil(Duration.ofSeconds(20)) {
        findElements(By.name("scDate")).any {
            val value = it.getAttribute("value").orEmpty()
            value.isNotBlank() && value != "请选择日期"
        }
    }
    check(ready) { "点「签约(F1)」后新签约表单没有出现" }
    return peopleFlagValue()
}

/** 读当前表单的人群分类文案。 */
fun WebDriver.peopleFlagValue(): String = runCatching {
    findElements(By.name("peopleFlag")).firstOrNull { it.isDisplayed }?.getAttribute("value").orEmpty()
}.getOrDefault("")

/** 在人群分类多选下拉里勾一个分类（人群分类为空时补「一般人群」用）。 */
fun WebDriver.selectCrowd(label: String) {
    val combo = waitForElement(By.name("peopleFlag"))
    clickElement(combo)
    val item = waitForElement(
        By.xpath("//div[contains(@class,'x-combo-list-item') and normalize-space(.)='$label']"),
        Duration.ofSeconds(10)
    )
    clickElement(item)
    runCatching { combo.sendKeys(Keys.ESCAPE) }
}

/**
 * 勾选「基本公共卫生服务包(家庭包)-<suffix>」分组头复选框。
 * 勾分组头等于把该包的服务项整包全选；返回 false 表示页面上没有这个包。
 */
fun WebDriver.checkFamilyPackage(suffix: String): Boolean {
    val by = By.xpath(
        "//div[contains(@class,'x-grid-group-hd') and contains(normalize-space(.), '" +
            "$FAMILY_PACKAGE_PREFIX$suffix')]//input[@type='checkbox']"
    )
    val ready = waitUntil(Duration.ofSeconds(10)) { findElements(by).any { it.isDisplayed } }
    if (!ready) return false
    val checkbox = findElements(by).first { it.isDisplayed }
    if (!checkbox.isSelected) clickElement(checkbox)
    return true
}

/** 读服务包表格页脚：`共选择 N 个服务包 M 个组套 K 项…`。 */
fun WebDriver.packageFooterText(): String = runCatching {
    findElements(By.xpath("//*[contains(text(),'共选择')]"))
        .lastOrNull { it.isDisplayed }
        ?.text
        ?.trim()
        .orEmpty()
}.getOrDefault("")

/** 用 Excel 的签约时间覆盖系统自动填的签约日期。 */
fun WebDriver.setSignDate(date: String) {
    val field = waitForElement(By.name("scDate"))
    clickElement(field)
    field.clear()
    field.sendKeys(date)
    field.sendKeys(Keys.TAB)
}

/** 保存 → 确认弹窗 → 关闭档案页（沿用原有链路：保存后点「是」，再点 CLOSE）。 */
fun WebDriver.saveSignAndClose() {
    clickButtonByText(SAVE_BUTTON)
    val confirmed = runCatching { clickButtonByText("是", Duration.ofSeconds(8)) }.isSuccess ||
        runCatching { clickButtonByText("确定", Duration.ofSeconds(3)) }.isSuccess
    Thread.sleep(if (confirmed) 1200 else 500)
    clickElement(waitForElement(By.id("CLOSE")))
}

// ---------------------------------------------------------------------------
// 定位与点击小工具（ExtJS 3：按钮文本挂在 <button> 上，自动 id 不能依赖）
// ---------------------------------------------------------------------------

/** 轮询等待可见元素，返回最后一个（ExtJS 新窗口会追加到 body 末尾）。 */
private fun WebDriver.waitForElement(by: By, timeout: Duration = DEFAULT_TIMEOUT): WebElement {
    val deadline = System.currentTimeMillis() + timeout.toMillis()
    while (System.currentTimeMillis() < deadline) {
        val element = findElements(by).lastOrNull { it.isDisplayed }
        if (element != null) return element
        Thread.sleep(200)
    }
    error("等待元素超时：$by")
}

/** 轮询等待某个条件成立。 */
private fun WebDriver.waitUntil(timeout: Duration, condition: () -> Boolean): Boolean {
    val deadline = System.currentTimeMillis() + timeout.toMillis()
    while (System.currentTimeMillis() < deadline) {
        if (runCatching(condition).getOrDefault(false)) return true
        Thread.sleep(200)
    }
    return false
}

/** 按文本点击最后一个可见按钮（档案页打开后，列表页同名按钮仍留在 DOM 里）。 */
fun WebDriver.clickButtonByText(text: String, timeout: Duration = DEFAULT_TIMEOUT) {
    val deadline = System.currentTimeMillis() + timeout.toMillis()
    while (System.currentTimeMillis() < deadline) {
        val button = findElements(By.xpath("//button[normalize-space(.)='$text']"))
            .lastOrNull { it.isDisplayed }
        if (button != null) {
            clickElement(button)
            return
        }
        Thread.sleep(200)
    }
    error("未找到按钮：$text")
}

/** 普通点击失败（被遮罩挡住）时退化为 JS 点击。 */
private fun WebDriver.clickElement(element: WebElement) {
    runCatching { element.click() }.onFailure {
        (this as JavascriptExecutor).executeScript("arguments[0].click();", element)
    }
}

/** 人员信息快照，用来判断身份证查询有没有真的刷新（弹窗可能被复用）。 */
private fun WebDriver.personInfoSnapshot(): String = listOf("personName", "birthday")
    .joinToString("|") { name ->
        runCatching { findElements(By.name(name)).firstOrNull()?.getAttribute("value").orEmpty() }
            .getOrDefault("")
    }

/** 等人员信息刷新且稳定（连续 3 次取值一致）。 */
private fun WebDriver.waitForPersonInfoRefresh(before: String, timeout: Duration): Boolean {
    val deadline = System.currentTimeMillis() + timeout.toMillis()
    var last = ""
    var stable = 0
    while (System.currentTimeMillis() < deadline) {
        val current = personInfoSnapshot()
        val filled = current.substringBefore('|').isNotBlank()
        if (filled && current != before) {
            stable = if (current == last) stable + 1 else 0
            if (stable >= 3) return true
            last = current
        }
        Thread.sleep(200)
    }
    return false
}

// ---------------------------------------------------------------------------
// 旧链路（旧系统入口）：仅 ContractSaveTask「档案保存」还在用，待确认后一并处理
// ---------------------------------------------------------------------------

@Deprecated("旧系统入口，新链路请用 gotoContractSignRecordList")
fun WebDriver.gotoContractRecordListPage() {
    id("HR").click()
    id("WL_module_B08").click()
    allByCss("img.x-form-trigger.x-form-arrow-trigger").getOrNull(0)?.click()
    css("html > body > div:nth-of-type(8) > div > div:nth-of-type(7)").click()
}

@Deprecated("旧系统检索方式，新链路通过「个人基本信息查询」弹窗查人")
fun WebDriver.searchContractRecord(recordId: String) {
    name("idCard").clearSendKeys(recordId)
    css("button.x-btn-text.query").click()
    doubleClick {
        css("table[class='x-grid3-row-table']")
    }
}
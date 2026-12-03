package tech.kotlinhero.autohelper.core.business.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContractCrowdTest {

    @Test
    fun `空值和请选择不参与人群分类`() {
        assertEquals(emptyList(), parsePeopleFlag(""))
        assertEquals(emptyList(), parsePeopleFlag("请选择"))
        assertEquals(emptyList(), parsePeopleFlag(" , ，"))
    }

    @Test
    fun `中英文逗号都能拆分并去掉空白`() {
        assertEquals(listOf("老年人", "高血压"), parsePeopleFlag("老年人, 高血压"))
        assertEquals(listOf("老年人", "糖尿病"), parsePeopleFlag(" 老年人，糖尿病 "))
    }

    @Test
    fun `按人群分类映射家庭包并按勾选顺序去重`() {
        assertEquals(
            listOf("65岁及以上老年人", "35岁及以上高血压患者"),
            resolveFamilyPackages(listOf("老年人", "高血压", "老年人")),
        )
    }

    @Test
    fun `没有对应家庭包的人群回落到一般人群`() {
        assertEquals(listOf(GENERAL_PACKAGE_SUFFIX), resolveFamilyPackages(emptyList()))
        assertEquals(listOf(GENERAL_PACKAGE_SUFFIX), resolveFamilyPackages(listOf("计生特殊")))
        assertEquals(listOf(GENERAL_PACKAGE_SUFFIX), resolveFamilyPackages(listOf("未知人群")))
    }

    @Test
    fun `家庭包映射的人群文案都来自枚举`() {
        val enumLabels = ContractCrowd.entries.map { it.systemLabel }.toSet()
        assertTrue(PACKAGE_SUFFIX_BY_CROWD.keys.all { it in enumLabels })
    }
}

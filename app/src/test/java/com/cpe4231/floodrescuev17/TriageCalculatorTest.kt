package com.cpe4231.floodrescuev17

import com.cpe4231.floodrescuev17.data.model.VictimPerson
import com.cpe4231.floodrescuev17.domain.TriageCalculator
import com.cpe4231.floodrescuev17.domain.TriagePriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ทดสอบการจัดลำดับความเร่งด่วน (รันได้บน JVM: คลิกขวาไฟล์ → Run 'TriageCalculatorTest')
 */
class TriageCalculatorTest {

    private val healthyAdult = VictimPerson(fullName = "ผู้ใหญ่", age = 30)

    @Test
    fun bedriddenPerson_isCritical() {
        val result = TriageCalculator.evaluate(listOf(healthyAdult.copy(bedridden = true)))
        assertEquals(TriagePriority.CRITICAL, result.priority)
    }

    @Test
    fun healthyAdult_withoutWater_isNormal() {
        val result = TriageCalculator.evaluate(listOf(healthyAdult), waterLevelCm = 0)
        assertEquals(TriagePriority.NORMAL, result.priority)
        assertEquals(5, result.score)
    }

    @Test
    fun waistDeepWater_raisesHealthyAdultToMedium_andNeedsBoat() {
        val result = TriageCalculator.evaluate(listOf(healthyAdult), waterLevelCm = 100)
        assertEquals(TriagePriority.MEDIUM, result.priority)
        assertTrue(result.recommendedEquipment.any { it.startsWith("เรือท้องแบน") })
    }

    @Test
    fun deepWater_raisesHealthyAdultToHigh() {
        val result = TriageCalculator.evaluate(listOf(healthyAdult), waterLevelCm = 160)
        assertEquals(TriagePriority.HIGH, result.priority)
        assertEquals(5 + 80, result.score)
    }

    @Test
    fun waterNeverLowersPeoplePriority() {
        val result = TriageCalculator.evaluate(
            listOf(healthyAdult.copy(cannotSelfHelp = true)),
            waterLevelCm = 160
        )
        assertEquals(TriagePriority.CRITICAL, result.priority)
    }

    @Test
    fun waterScore_isCappedAt300cm() {
        val at300 = TriageCalculator.evaluate(listOf(healthyAdult), waterLevelCm = 300)
        val at900 = TriageCalculator.evaluate(listOf(healthyAdult), waterLevelCm = 900)
        assertEquals(at300.score, at900.score)
    }
}

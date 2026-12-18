package ir.behpay.ui.screens.growth

import ir.behpay.core.growth.ChildGrowthEvaluation
import ir.behpay.core.growth.ChildGrowthStandard
import ir.behpay.core.growth.ChildGrowthStatus
import ir.behpay.core.model.Gender
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GrowthEvaluationTest {

    @Test
    fun testBmiCalculationAccurate() {
        // Height: 180cm, Weight: 75kg -> BMI = 75 / (1.8^2) = 75 / 3.24 = 23.148 -> 23.1
        val bmi = BmiCalculator.calculateBmi(75.0, 180.0)
        assertEquals(23.1, bmi)

        // Height: 165cm, Weight: 62kg -> BMI = 62 / (1.65^2) = 62 / 2.7225 = 22.77 -> 22.8
        val bmi2 = BmiCalculator.calculateBmi(62.0, 165.0)
        assertEquals(22.8, bmi2)
    }

    @Test
    fun testBmiCalculationEdgeZeroOrNegative() {
        assertEquals(0.0, BmiCalculator.calculateBmi(0.0, 170.0))
        assertEquals(0.0, BmiCalculator.calculateBmi(70.0, 0.0))
        assertEquals(0.0, BmiCalculator.calculateBmi(-10.0, 170.0))
        assertEquals(0.0, BmiCalculator.calculateBmi(70.0, -170.0))
    }

    @Test
    fun testBmiCategoryBoundaries() {
        // Underweight: < 18.5
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCalculator.getBmiCategory(16.0))
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCalculator.getBmiCategory(18.4))

        // Normal: 18.5 <= BMI < 25.0
        assertEquals(BmiCategory.NORMAL, BmiCalculator.getBmiCategory(18.5))
        assertEquals(BmiCategory.NORMAL, BmiCalculator.getBmiCategory(22.0))
        assertEquals(BmiCategory.NORMAL, BmiCalculator.getBmiCategory(24.9))

        // Overweight: 25.0 <= BMI < 30.0
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.getBmiCategory(25.0))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.getBmiCategory(27.5))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.getBmiCategory(29.9))

        // Obese: >= 30.0
        assertEquals(BmiCategory.OBESE, BmiCalculator.getBmiCategory(30.0))
        assertEquals(BmiCategory.OBESE, BmiCalculator.getBmiCategory(36.2))
    }

    @Test
    fun testIdealWeightRangeCalculation() {
        // Height: 170cm (1.7m, h^2 = 2.89)
        // Min: 18.5 * 2.89 = 53.465 -> 53.5 kg
        // Max: 24.9 * 2.89 = 71.961 -> 72.0 kg
        val (minKg, maxKg) = BmiCalculator.calculateIdealWeightRange(170.0)
        assertEquals(53.5, minKg)
        assertEquals(72.0, maxKg)

        // Invalid height
        val (zeroMin, zeroMax) = BmiCalculator.calculateIdealWeightRange(0.0)
        assertEquals(0.0, zeroMin)
        assertEquals(0.0, zeroMax)
    }

    @Test
    fun testCategoryLocalizationAndColors() {
        for (category in BmiCategory.entries) {
            assertTrue(category.titleFa().isNotBlank())
            assertTrue(category.titleEn().isNotBlank())
            assertTrue(category.recommendationFa().isNotBlank())
            assertTrue(category.recommendationEn().isNotBlank())
            assertTrue(category.colorHex() > 0)
        }
    }

    @Test
    fun testChildGrowthStandardAgeBasedWeights() {
        // At birth (0 months)
        val (boyMin0, boyMax0) = ChildGrowthStandard.getHealthyWeightRangeForAge(0.0, Gender.MALE)
        assertEquals(2.5, boyMin0)
        assertEquals(4.4, boyMax0)

        val (girlMin0, girlMax0) = ChildGrowthStandard.getHealthyWeightRangeForAge(0.0, Gender.FEMALE)
        assertEquals(2.4, girlMin0)
        assertEquals(4.2, girlMax0)

        // At 12 months (1 year)
        val (boyMin12, boyMax12) = ChildGrowthStandard.getHealthyWeightRangeForAge(12.0, Gender.MALE)
        assertEquals(7.7, boyMin12)
        assertEquals(12.0, boyMax12)

        // Age 12 months must have higher standard weight range than at birth
        assertTrue(boyMin12 > boyMin0)
        assertTrue(boyMax12 > boyMax0)
    }

    @Test
    fun testChildGrowthStandardAgeBasedHeightsAndHeadCircumference() {
        // Height at birth
        val (hMin0, hMax0) = ChildGrowthStandard.getHealthyHeightRangeForAge(0.0, Gender.MALE)
        assertEquals(46.1, hMin0)
        assertEquals(53.7, hMax0)

        // Height at 24 months
        val (hMin24, hMax24) = ChildGrowthStandard.getHealthyHeightRangeForAge(24.0, Gender.MALE)
        assertEquals(81.7, hMin24)
        assertEquals(93.9, hMax24)

        // Head circumference at birth
        val (hcMin0, hcMax0) = ChildGrowthStandard.getHealthyHeadCircumferenceRangeForAge(0.0, Gender.MALE)
        assertEquals(32.1, hcMin0)
        assertEquals(36.9, hcMax0)

        // Head circumference at 12 months
        val (hcMin12, hcMax12) = ChildGrowthStandard.getHealthyHeadCircumferenceRangeForAge(12.0, Gender.MALE)
        assertEquals(43.8, hcMin12)
        assertEquals(48.2, hcMax12)
    }

    @Test
    fun testAgeCalculationAndFormatting() {
        val birth = LocalDate(2023, 1, 1)
        val recordDate = LocalDate(2023, 7, 1) // ~6 months
        val months = ChildGrowthStandard.calculateAgeMonths(birth, recordDate)
        assertTrue(months in 5.8..6.2)

        val ageEn = ChildGrowthStandard.formatAge(birth, recordDate, isPersian = false)
        assertEquals("6 mos", ageEn)

        val ageFa = ChildGrowthStandard.formatAge(birth, recordDate, isPersian = true)
        assertTrue(ageFa.contains("ماهگی"))

        // At birth test (0 months)
        val birthAgeFa = ChildGrowthStandard.formatAge(birth, birth, isPersian = true)
        assertEquals("بدو تولد", birthAgeFa)
    }

    @Test
    fun testEvaluateForAgeBabyVersusOlderChild() {
        // Boy: weight 10.0kg, height 75cm at age 1 year (12 months)
        // For a 1-year-old baby, 10.0kg at 75cm is APPROPRIATE (normal infant growth)
        val babyEval = ChildGrowthStandard.evaluateForAge(
            weightKg = 10.0,
            heightCm = 75.0,
            ageMonths = 12.0,
            gender = Gender.MALE
        )
        assertEquals(ChildGrowthStatus.APPROPRIATE, babyEval.status)
        assertTrue(babyEval.idealWeightRange.first in 7.5..8.6)
        assertTrue(babyEval.idealWeightRange.second in 10.5..12.2)

        // For a 10-year-old boy (120 months) with height 138cm, weight 10.0kg is severely underweight (p3 is 23.3kg)
        val tenYearOldEval = ChildGrowthStandard.evaluateForAge(
            weightKg = 10.0,
            heightCm = 138.0,
            ageMonths = 120.0,
            gender = Gender.MALE
        )
        assertEquals(ChildGrowthStatus.UNDERWEIGHT_FOR_HEIGHT, tenYearOldEval.status)
        assertEquals(Pair(23.3, 45.0), tenYearOldEval.idealWeightRange)

        // But 32.0kg at 10 years (120 months) is APPROPRIATE
        val tenYearOldHealthyEval = ChildGrowthStandard.evaluateForAge(
            weightKg = 32.0,
            heightCm = 138.0,
            ageMonths = 120.0,
            gender = Gender.MALE
        )
        assertEquals(ChildGrowthStatus.APPROPRIATE, tenYearOldHealthyEval.status)
    }
}

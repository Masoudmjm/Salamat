package ir.behpay.core.growth

import ir.behpay.core.datetime.toPersianDigits
import ir.behpay.core.model.Gender
import kotlinx.datetime.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ChildGrowthStatus {
    UNDERWEIGHT_FOR_HEIGHT,
    APPROPRIATE,
    OVERWEIGHT_FOR_HEIGHT;

    fun titleFa(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "کم‌وزن نسبت به قد (زیر منحنی کارت رشد)"
        APPROPRIATE -> "تناسب قد و وزن مطلوب و مناسب"
        OVERWEIGHT_FOR_HEIGHT -> "وزن بالاتر از منحنی نسبت به قد"
    }

    fun titleEn(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "Underweight for Height (Below Growth Curve)"
        APPROPRIATE -> "Appropriate Weight-for-Height (Normal Growth)"
        OVERWEIGHT_FOR_HEIGHT -> "Above Standard Weight-for-Height"
    }

    fun shortLabelFa(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "کمبود وزن نسبت به قد"
        APPROPRIATE -> "تناسب قد و وزن مناسب"
        OVERWEIGHT_FOR_HEIGHT -> "بالاتر از منحنی قد"
    }

    fun shortLabelEn(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "Underweight for Height"
        APPROPRIATE -> "Appropriate Proportion"
        OVERWEIGHT_FOR_HEIGHT -> "Above Standard"
    }

    fun colorHex(): Long = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> 0xFF0288D1 // Light Blue
        APPROPRIATE -> 0xFF2E7D32            // Green (Green zone of vaccination card)
        OVERWEIGHT_FOR_HEIGHT -> 0xFFED6C02  // Orange
    }

    fun recommendationFa(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "نسبت وزن به قد کودک کمتر از محدوده استاندارد کارت پایش رشد است. بررسی الگوی تغذیه، شیردهی و مشورت با مراقب سلامت یا پزشک کودکان در مرکز بهداشت توصیه می‌شود."
        APPROPRIATE -> "نسبت قد و وزن کودک کاملاً متناسب و در محدوده سبز کارت پایش رشد وزارت بهداشت قرار دارد. تداوم تغذیه سالم، خواب منظم و مراجعات دوره‌ای واکسیناسیون توصیه می‌شود."
        OVERWEIGHT_FOR_HEIGHT -> "وزن کودک نسبت به قد او بالاتر از محدوده استاندارد کارت رشد است. پایش مستمر در نوبت‌های بعدی واکسیناسیون و مشورت با پزشک کودکان جهت تنظیم برنامه تغذیه پیشنهاد می‌شود."
    }

    fun recommendationEn(): String = when (this) {
        UNDERWEIGHT_FOR_HEIGHT -> "Weight-for-height is below the standard growth curve of the child health card. Nutritional review and pediatrician consultation are recommended."
        APPROPRIATE -> "Weight and height ratio is within the optimal green zone of the official child growth monitoring chart. Continue standard feeding and routine checkups."
        OVERWEIGHT_FOR_HEIGHT -> "Weight is above the standard growth curve for this height. Regular monitoring at vaccination visits and pediatrician consultation are recommended."
    }
}

data class ChildGrowthEvaluation(
    val status: ChildGrowthStatus,
    val percentileEstimate: Int,
    val idealWeightRange: Pair<Double, Double>,
    val medianWeightKg: Double
)

/**
 * Child growth monitoring standards based on the official Iranian Vaccination & Child Health Card
 * (کارت پایش رشد و واکسیناسیون کودک - وزارت بهداشت، درمان و آموزش پزشکی)
 * adhering to WHO Child Growth Standards for weight-for-length/height (birth to 6 years).
 */
object ChildGrowthStandard {

    private data class GrowthAnchor(
        val heightCm: Double,
        val p3: Double,
        val p50: Double,
        val p97: Double
    )

    private val BOYS_TABLE: List<GrowthAnchor> = listOf(
        GrowthAnchor(45.0, 2.0, 2.4, 3.0),
        GrowthAnchor(50.0, 2.9, 3.4, 4.0),
        GrowthAnchor(55.0, 4.0, 4.6, 5.4),
        GrowthAnchor(60.0, 5.2, 5.9, 6.8),
        GrowthAnchor(65.0, 6.4, 7.2, 8.2),
        GrowthAnchor(70.0, 7.5, 8.4, 9.6),
        GrowthAnchor(75.0, 8.5, 9.5, 10.8),
        GrowthAnchor(80.0, 9.5, 10.6, 12.1),
        GrowthAnchor(85.0, 10.5, 11.8, 13.5),
        GrowthAnchor(90.0, 11.6, 13.0, 14.9),
        GrowthAnchor(95.0, 12.7, 14.3, 16.5),
        GrowthAnchor(100.0, 13.9, 15.7, 18.2),
        GrowthAnchor(105.0, 15.1, 17.2, 20.0),
        GrowthAnchor(110.0, 16.4, 18.8, 22.0),
        GrowthAnchor(115.0, 17.8, 20.5, 24.2),
        GrowthAnchor(120.0, 19.3, 22.4, 26.6)
    )

    private val GIRLS_TABLE: List<GrowthAnchor> = listOf(
        GrowthAnchor(45.0, 2.0, 2.4, 2.9),
        GrowthAnchor(50.0, 2.8, 3.3, 3.8),
        GrowthAnchor(55.0, 3.8, 4.4, 5.1),
        GrowthAnchor(60.0, 4.9, 5.6, 6.4),
        GrowthAnchor(65.0, 6.0, 6.8, 7.8),
        GrowthAnchor(70.0, 7.1, 8.0, 9.2),
        GrowthAnchor(75.0, 8.1, 9.1, 10.4),
        GrowthAnchor(80.0, 9.1, 10.2, 11.7),
        GrowthAnchor(85.0, 10.1, 11.4, 13.1),
        GrowthAnchor(90.0, 11.2, 12.6, 14.6),
        GrowthAnchor(95.0, 12.3, 14.0, 16.2),
        GrowthAnchor(100.0, 13.5, 15.4, 18.0),
        GrowthAnchor(105.0, 14.8, 17.0, 19.9),
        GrowthAnchor(110.0, 16.2, 18.7, 22.0),
        GrowthAnchor(115.0, 17.7, 20.5, 24.4),
        GrowthAnchor(120.0, 19.3, 22.5, 26.9)
    )

    private fun interpolatePercentiles(heightCm: Double, gender: Gender): Triple<Double, Double, Double> {
        val table = if (gender == Gender.FEMALE) GIRLS_TABLE else BOYS_TABLE

        if (heightCm <= table.first().heightCm) {
            val first = table.first()
            val ratio = max(0.5, heightCm / first.heightCm)
            return Triple(first.p3 * ratio, first.p50 * ratio, first.p97 * ratio)
        }

        if (heightCm >= table.last().heightCm) {
            val last = table.last()
            val ratio = min(1.5, heightCm / last.heightCm)
            return Triple(last.p3 * ratio, last.p50 * ratio, last.p97 * ratio)
        }

        for (i in 0 until table.size - 1) {
            val a = table[i]
            val b = table[i + 1]
            if (heightCm in a.heightCm..b.heightCm) {
                val t = (heightCm - a.heightCm) / (b.heightCm - a.heightCm)
                val p3 = a.p3 + t * (b.p3 - a.p3)
                val p50 = a.p50 + t * (b.p50 - a.p50)
                val p97 = a.p97 + t * (b.p97 - a.p97)
                return Triple(p3, p50, p97)
            }
        }

        val last = table.last()
        return Triple(last.p3, last.p50, last.p97)
    }

    /**
     * Evaluates child weight-for-height proportionality according to the official growth card curves.
     */
    fun evaluateWeightForHeight(
        weightKg: Double,
        heightCm: Double,
        gender: Gender
    ): ChildGrowthEvaluation {
        if (weightKg <= 0.0 || heightCm <= 0.0) {
            return ChildGrowthEvaluation(
                status = ChildGrowthStatus.APPROPRIATE,
                percentileEstimate = 50,
                idealWeightRange = Pair(0.0, 0.0),
                medianWeightKg = 0.0
            )
        }

        val (p3, p50, p97) = interpolatePercentiles(heightCm, gender)

        val status = when {
            weightKg < p3 -> ChildGrowthStatus.UNDERWEIGHT_FOR_HEIGHT
            weightKg <= p97 -> ChildGrowthStatus.APPROPRIATE
            else -> ChildGrowthStatus.OVERWEIGHT_FOR_HEIGHT
        }

        val percentile = when {
            weightKg <= p3 -> max(1, ((weightKg / p3) * 3.0).roundToInt())
            weightKg <= p50 -> (3.0 + ((weightKg - p3) / (p50 - p3)) * 47.0).roundToInt()
            weightKg <= p97 -> (50.0 + ((weightKg - p50) / (p97 - p50)) * 47.0).roundToInt()
            else -> min(99, (97.0 + ((weightKg - p97) / (p97 * 0.15)) * 2.0).roundToInt())
        }

        val minKg = (p3 * 10.0).roundToInt() / 10.0
        val maxKg = (p97 * 10.0).roundToInt() / 10.0
        val medianKg = (p50 * 10.0).roundToInt() / 10.0

        return ChildGrowthEvaluation(
            status = status,
            percentileEstimate = percentile,
            idealWeightRange = Pair(minKg, maxKg),
            medianWeightKg = medianKg
        )
    }

    /**
     * Evaluates child growth proportionality according to WHO child growth standards.
     * For children up to 5 years (<= 60 months) with height within 45-120cm, uses standard weight-for-height.
     * Otherwise, evaluates weight against WHO weight-for-age standards (up to 10 years / 120 months).
     */
    fun evaluateForAge(
        weightKg: Double,
        heightCm: Double,
        ageMonths: Double,
        gender: Gender
    ): ChildGrowthEvaluation {
        if (weightKg <= 0.0) {
            return ChildGrowthEvaluation(
                status = ChildGrowthStatus.APPROPRIATE,
                percentileEstimate = 50,
                idealWeightRange = Pair(0.0, 0.0),
                medianWeightKg = 0.0
            )
        }

        // Weight-for-height is the pediatric gold standard for babies and toddlers <= 5 years with normal infant height
        if (heightCm in 45.0..120.0 && ageMonths <= 60.0) {
            return evaluateWeightForHeight(weightKg, heightCm, gender)
        }

        // Weight-for-age standard
        val table = if (gender == Gender.FEMALE) GIRLS_WEIGHT_FOR_AGE else BOYS_WEIGHT_FOR_AGE
        val (p3, p50, p97) = interpolateAgePercentiles(ageMonths, table)

        val status = when {
            weightKg < p3 -> ChildGrowthStatus.UNDERWEIGHT_FOR_HEIGHT
            weightKg <= p97 -> ChildGrowthStatus.APPROPRIATE
            else -> ChildGrowthStatus.OVERWEIGHT_FOR_HEIGHT
        }

        val percentile = when {
            weightKg <= p3 -> max(1, ((weightKg / p3) * 3.0).roundToInt())
            weightKg <= p50 -> (3.0 + ((weightKg - p3) / (p50 - p3)) * 47.0).roundToInt()
            weightKg <= p97 -> (50.0 + ((weightKg - p50) / (p97 - p50)) * 47.0).roundToInt()
            else -> min(99, (97.0 + ((weightKg - p97) / (p97 * 0.15)) * 2.0).roundToInt())
        }

        val minKg = (p3 * 10.0).roundToInt() / 10.0
        val maxKg = (p97 * 10.0).roundToInt() / 10.0
        val medianKg = (p50 * 10.0).roundToInt() / 10.0

        return ChildGrowthEvaluation(
            status = status,
            percentileEstimate = percentile,
            idealWeightRange = Pair(minKg, maxKg),
            medianWeightKg = medianKg
        )
    }

    /**
     * Healthy weight range (3rd to 97th percentile of the growth monitoring chart) for a child of given height.
     */
    fun getHealthyWeightRange(heightCm: Double, gender: Gender): Pair<Double, Double> {
        if (heightCm <= 0.0) return Pair(0.0, 0.0)
        val (p3, _, p97) = interpolatePercentiles(heightCm, gender)
        val minKg = (p3 * 10.0).roundToInt() / 10.0
        val maxKg = (p97 * 10.0).roundToInt() / 10.0
        return Pair(minKg, maxKg)
    }

    /**
     * Ideal median weight (50th percentile) on the growth chart.
     */
    fun getMedianWeight(heightCm: Double, gender: Gender): Double {
        if (heightCm <= 0.0) return 0.0
        val (_, p50, _) = interpolatePercentiles(heightCm, gender)
        return (p50 * 10.0).roundToInt() / 10.0
    }

    data class AgeGrowthAnchor(
        val ageMonths: Double,
        val p3: Double,
        val p50: Double,
        val p97: Double
    )

    // WHO Weight-for-Age Standards (kg)
    private val BOYS_WEIGHT_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 2.5, 3.3, 4.4),
        AgeGrowthAnchor(1.0, 3.4, 4.5, 5.8),
        AgeGrowthAnchor(2.0, 4.3, 5.6, 7.1),
        AgeGrowthAnchor(3.0, 5.0, 6.4, 8.0),
        AgeGrowthAnchor(4.0, 5.6, 7.0, 8.7),
        AgeGrowthAnchor(6.0, 6.4, 7.9, 9.8),
        AgeGrowthAnchor(9.0, 7.2, 8.9, 11.0),
        AgeGrowthAnchor(12.0, 7.7, 9.6, 12.0),
        AgeGrowthAnchor(18.0, 8.8, 10.9, 13.7),
        AgeGrowthAnchor(24.0, 9.7, 12.2, 15.3),
        AgeGrowthAnchor(36.0, 11.3, 14.3, 18.3),
        AgeGrowthAnchor(48.0, 12.7, 16.3, 21.2),
        AgeGrowthAnchor(60.0, 14.1, 18.3, 24.2),
        AgeGrowthAnchor(72.0, 15.9, 20.5, 27.1),
        AgeGrowthAnchor(84.0, 17.7, 22.9, 30.7),
        AgeGrowthAnchor(96.0, 19.5, 25.4, 34.7),
        AgeGrowthAnchor(108.0, 21.3, 28.1, 39.4),
        AgeGrowthAnchor(120.0, 23.3, 31.2, 45.0)
    )

    private val GIRLS_WEIGHT_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 2.4, 3.2, 4.2),
        AgeGrowthAnchor(1.0, 3.2, 4.2, 5.5),
        AgeGrowthAnchor(2.0, 3.9, 5.1, 6.6),
        AgeGrowthAnchor(3.0, 4.5, 5.8, 7.5),
        AgeGrowthAnchor(4.0, 5.0, 6.4, 8.2),
        AgeGrowthAnchor(6.0, 5.7, 7.3, 9.3),
        AgeGrowthAnchor(9.0, 6.5, 8.2, 10.5),
        AgeGrowthAnchor(12.0, 7.0, 8.9, 11.5),
        AgeGrowthAnchor(18.0, 8.1, 10.2, 13.2),
        AgeGrowthAnchor(24.0, 9.0, 11.5, 14.8),
        AgeGrowthAnchor(36.0, 10.8, 13.9, 18.1),
        AgeGrowthAnchor(48.0, 12.3, 16.1, 21.5),
        AgeGrowthAnchor(60.0, 13.7, 18.2, 24.9),
        AgeGrowthAnchor(72.0, 15.3, 20.2, 27.8),
        AgeGrowthAnchor(84.0, 16.8, 22.4, 31.4),
        AgeGrowthAnchor(96.0, 18.6, 25.0, 35.8),
        AgeGrowthAnchor(108.0, 20.8, 28.2, 41.1),
        AgeGrowthAnchor(120.0, 23.3, 31.9, 47.0)
    )

    // WHO Length/Height-for-Age Standards (cm)
    private val BOYS_HEIGHT_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 46.1, 49.9, 53.7),
        AgeGrowthAnchor(1.0, 50.8, 54.7, 58.6),
        AgeGrowthAnchor(2.0, 54.4, 58.4, 62.4),
        AgeGrowthAnchor(3.0, 57.3, 61.4, 65.5),
        AgeGrowthAnchor(4.0, 59.7, 63.9, 68.0),
        AgeGrowthAnchor(6.0, 63.6, 67.6, 71.6),
        AgeGrowthAnchor(9.0, 67.7, 72.0, 76.5),
        AgeGrowthAnchor(12.0, 71.0, 75.7, 80.5),
        AgeGrowthAnchor(18.0, 76.9, 82.3, 87.7),
        AgeGrowthAnchor(24.0, 81.7, 87.8, 93.9),
        AgeGrowthAnchor(36.0, 88.7, 96.1, 103.5),
        AgeGrowthAnchor(48.0, 94.9, 103.3, 111.7),
        AgeGrowthAnchor(60.0, 100.7, 110.0, 119.2),
        AgeGrowthAnchor(72.0, 106.5, 116.0, 126.0),
        AgeGrowthAnchor(84.0, 111.8, 121.7, 132.3),
        AgeGrowthAnchor(96.0, 116.8, 127.3, 138.4),
        AgeGrowthAnchor(108.0, 121.5, 132.6, 144.3),
        AgeGrowthAnchor(120.0, 126.0, 137.8, 150.2)
    )

    private val GIRLS_HEIGHT_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 45.4, 49.1, 52.9),
        AgeGrowthAnchor(1.0, 49.8, 53.7, 57.6),
        AgeGrowthAnchor(2.0, 53.2, 57.1, 61.1),
        AgeGrowthAnchor(3.0, 55.6, 59.8, 64.0),
        AgeGrowthAnchor(4.0, 57.8, 62.1, 66.4),
        AgeGrowthAnchor(6.0, 61.2, 65.7, 70.3),
        AgeGrowthAnchor(9.0, 65.3, 70.1, 75.0),
        AgeGrowthAnchor(12.0, 68.9, 74.0, 79.2),
        AgeGrowthAnchor(18.0, 74.9, 80.7, 86.5),
        AgeGrowthAnchor(24.0, 80.0, 86.4, 92.9),
        AgeGrowthAnchor(36.0, 87.4, 95.1, 102.7),
        AgeGrowthAnchor(48.0, 94.1, 102.7, 111.3),
        AgeGrowthAnchor(60.0, 99.9, 109.4, 118.9),
        AgeGrowthAnchor(72.0, 105.5, 115.5, 125.5),
        AgeGrowthAnchor(84.0, 110.8, 121.1, 131.7),
        AgeGrowthAnchor(96.0, 115.9, 126.6, 138.0),
        AgeGrowthAnchor(108.0, 120.9, 132.2, 144.5),
        AgeGrowthAnchor(120.0, 126.2, 138.3, 151.4)
    )

    // WHO Head Circumference-for-Age Standards (cm)
    private val BOYS_HEAD_CIRCUMFERENCE_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 32.1, 34.5, 36.9),
        AgeGrowthAnchor(1.0, 35.1, 37.3, 39.5),
        AgeGrowthAnchor(2.0, 37.0, 39.1, 41.3),
        AgeGrowthAnchor(3.0, 38.3, 40.5, 42.7),
        AgeGrowthAnchor(4.0, 39.4, 41.6, 43.8),
        AgeGrowthAnchor(6.0, 41.0, 43.3, 45.4),
        AgeGrowthAnchor(9.0, 42.6, 45.0, 47.0),
        AgeGrowthAnchor(12.0, 43.8, 46.0, 48.2),
        AgeGrowthAnchor(18.0, 45.1, 47.4, 49.5),
        AgeGrowthAnchor(24.0, 46.0, 48.3, 50.4),
        AgeGrowthAnchor(36.0, 47.0, 49.5, 51.6),
        AgeGrowthAnchor(48.0, 47.8, 50.3, 52.5),
        AgeGrowthAnchor(60.0, 48.4, 50.8, 53.2)
    )

    private val GIRLS_HEAD_CIRCUMFERENCE_FOR_AGE: List<AgeGrowthAnchor> = listOf(
        AgeGrowthAnchor(0.0, 31.7, 33.9, 36.1),
        AgeGrowthAnchor(1.0, 34.3, 36.5, 38.8),
        AgeGrowthAnchor(2.0, 36.0, 38.3, 40.5),
        AgeGrowthAnchor(3.0, 37.4, 39.5, 41.8),
        AgeGrowthAnchor(4.0, 38.4, 40.6, 42.8),
        AgeGrowthAnchor(6.0, 40.0, 42.2, 44.5),
        AgeGrowthAnchor(9.0, 41.5, 43.8, 46.1),
        AgeGrowthAnchor(12.0, 42.6, 44.9, 47.2),
        AgeGrowthAnchor(18.0, 43.9, 46.2, 48.5),
        AgeGrowthAnchor(24.0, 44.8, 47.2, 49.4),
        AgeGrowthAnchor(36.0, 46.0, 48.4, 50.7),
        AgeGrowthAnchor(48.0, 46.8, 49.3, 51.7),
        AgeGrowthAnchor(60.0, 47.4, 50.0, 52.4)
    )

    private fun interpolateAgePercentiles(
        ageMonths: Double,
        table: List<AgeGrowthAnchor>
    ): Triple<Double, Double, Double> {
        val safeAge = max(0.0, ageMonths)
        if (safeAge <= table.first().ageMonths) {
            val first = table.first()
            return Triple(first.p3, first.p50, first.p97)
        }
        if (safeAge >= table.last().ageMonths) {
            val last = table.last()
            return Triple(last.p3, last.p50, last.p97)
        }
        for (i in 0 until table.size - 1) {
            val a = table[i]
            val b = table[i + 1]
            if (safeAge in a.ageMonths..b.ageMonths) {
                val span = b.ageMonths - a.ageMonths
                val t = if (span > 0) (safeAge - a.ageMonths) / span else 0.0
                val p3 = a.p3 + t * (b.p3 - a.p3)
                val p50 = a.p50 + t * (b.p50 - a.p50)
                val p97 = a.p97 + t * (b.p97 - a.p97)
                return Triple(p3, p50, p97)
            }
        }
        val last = table.last()
        return Triple(last.p3, last.p50, last.p97)
    }

    /**
     * Healthy weight range (3rd to 97th percentile) tailored specifically for this age.
     */
    fun getHealthyWeightRangeForAge(ageMonths: Double, gender: Gender): Pair<Double, Double> {
        val table = if (gender == Gender.FEMALE) GIRLS_WEIGHT_FOR_AGE else BOYS_WEIGHT_FOR_AGE
        val (p3, _, p97) = interpolateAgePercentiles(ageMonths, table)
        return Pair((p3 * 10.0).roundToInt() / 10.0, (p97 * 10.0).roundToInt() / 10.0)
    }

    /**
     * Healthy height range (3rd to 97th percentile) tailored specifically for this age.
     */
    fun getHealthyHeightRangeForAge(ageMonths: Double, gender: Gender): Pair<Double, Double> {
        val table = if (gender == Gender.FEMALE) GIRLS_HEIGHT_FOR_AGE else BOYS_HEIGHT_FOR_AGE
        val (p3, _, p97) = interpolateAgePercentiles(ageMonths, table)
        return Pair((p3 * 10.0).roundToInt() / 10.0, (p97 * 10.0).roundToInt() / 10.0)
    }

    /**
     * Healthy head circumference range (3rd to 97th percentile) tailored specifically for this age.
     */
    fun getHealthyHeadCircumferenceRangeForAge(ageMonths: Double, gender: Gender): Pair<Double, Double> {
        val table = if (gender == Gender.FEMALE) GIRLS_HEAD_CIRCUMFERENCE_FOR_AGE else BOYS_HEAD_CIRCUMFERENCE_FOR_AGE
        val (p3, _, p97) = interpolateAgePercentiles(ageMonths, table)
        return Pair((p3 * 10.0).roundToInt() / 10.0, (p97 * 10.0).roundToInt() / 10.0)
    }

    fun calculateAgeMonths(birthDate: LocalDate, recordDate: LocalDate): Double {
        val days = (recordDate.toEpochDays() - birthDate.toEpochDays()).coerceAtLeast(0)
        return days / 30.4375
    }

    fun formatAge(birthDate: LocalDate, recordDate: LocalDate, isPersian: Boolean): String {
        val days = (recordDate.toEpochDays() - birthDate.toEpochDays()).coerceAtLeast(0)
        val months = (days / 30.4375).roundToInt()
        val years = months / 12
        val remMonths = months % 12
        return when {
            months == 0 -> if (isPersian) "بدو تولد" else "At birth"
            months < 12 -> if (isPersian) "${months.toString().toPersianDigits()} ماهگی" else "$months mos"
            remMonths == 0 -> if (isPersian) "${years.toString().toPersianDigits()} سالگی" else "$years yrs"
            else -> if (isPersian) {
                "${years.toString().toPersianDigits()} سال و ${remMonths.toString().toPersianDigits()} ماهگی"
            } else {
                "$years y $remMonths m"
            }
        }
    }
}

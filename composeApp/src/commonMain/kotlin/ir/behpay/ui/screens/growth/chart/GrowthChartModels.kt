package ir.behpay.ui.screens.growth.chart

import ir.behpay.core.datetime.toJalali
import ir.behpay.core.datetime.toPersianDigits
import ir.behpay.core.growth.ChildGrowthStandard
import ir.behpay.core.model.GrowthRecord
import ir.behpay.core.model.Profile
import ir.behpay.core.model.ProfileType
import ir.behpay.ui.screens.growth.BmiCalculator
import ir.behpay.ui.screens.growth.GrowthChartMetric
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

data class GrowthChartPoint(
    val date: LocalDate,
    val value: Float,
    val displayValue: String,
    val dateFormatted: String,
    val healthyRange: Pair<Float, Float>? = null,
    val ageText: String? = null,
    val isAppropriate: Boolean? = null
)

enum class TrendDirection {
    INCREASING,
    STABLE,
    DECREASING
}

data class GrowthDeltaSummary(
    val startValue: Float,
    val latestValue: Float,
    val delta: Float,
    val formattedDelta: String,
    val direction: TrendDirection,
    val durationText: String,
    val insightText: String
)

object GrowthChartDataHelper {

    /**
     * Extracts chronological chart points for the specified metric,
     * tailoring the standard healthy interval specifically for each age/point.
     */
    fun extractPoints(
        records: List<GrowthRecord>,
        metric: GrowthChartMetric,
        isPersian: Boolean,
        profile: Profile? = null
    ): List<GrowthChartPoint> {
        val chronological = records.sortedBy { it.date }
        val points = mutableListOf<GrowthChartPoint>()
        for (record in chronological) {
            val rawValue: Double? = when (metric) {
                GrowthChartMetric.WEIGHT -> record.weightKg
                GrowthChartMetric.HEIGHT -> record.heightCm
                GrowthChartMetric.HEAD_CIRCUMFERENCE -> record.headCircumferenceCm
                GrowthChartMetric.BMI -> record.bmi
            }

            if (rawValue != null && rawValue > 0) {
                val floatVal = (round1Decimal(rawValue)).toFloat()
                val jalali = record.date.toJalali()
                val dateStr = if (isPersian) {
                    jalali.formatNumeric(persianDigits = true)
                } else {
                    record.date.toString().replace("-", "/")
                }

                val unit = if (isPersian) metric.unitFa() else metric.unitEn()
                val displayVal = if (isPersian) {
                    "${floatVal.toString().toPersianDigits()} $unit".trim()
                } else {
                    "$floatVal $unit".trim()
                }

                val ageMonths = profile?.birthDate?.let {
                    ChildGrowthStandard.calculateAgeMonths(it, record.date)
                }
                val isChildAtPoint = if (ageMonths != null) {
                    ageMonths < 216.0 // Under 18 years at record date
                } else {
                    profile?.type == ProfileType.CHILD
                }

                val ageText = profile?.birthDate?.let {
                    ChildGrowthStandard.formatAge(it, record.date, isPersian)
                }

                val healthyRange: Pair<Float, Float>? = if (profile != null) {
                    if (isChildAtPoint) {
                        val safeAgeMonths = ageMonths ?: 0.0
                        when (metric) {
                            GrowthChartMetric.WEIGHT -> {
                                val range = ChildGrowthStandard.getHealthyWeightRangeForAge(safeAgeMonths, profile.gender)
                                Pair(range.first.toFloat(), range.second.toFloat())
                            }
                            GrowthChartMetric.HEIGHT -> {
                                val range = ChildGrowthStandard.getHealthyHeightRangeForAge(safeAgeMonths, profile.gender)
                                Pair(range.first.toFloat(), range.second.toFloat())
                            }
                            GrowthChartMetric.HEAD_CIRCUMFERENCE -> {
                                val range = ChildGrowthStandard.getHealthyHeadCircumferenceRangeForAge(safeAgeMonths, profile.gender)
                                Pair(range.first.toFloat(), range.second.toFloat())
                            }
                            GrowthChartMetric.BMI -> null
                        }
                    } else {
                        when (metric) {
                            GrowthChartMetric.WEIGHT -> {
                                if (record.heightCm > 0) {
                                    val range = BmiCalculator.calculateIdealWeightRange(record.heightCm)
                                    Pair(range.first.toFloat(), range.second.toFloat())
                                } else null
                            }
                            GrowthChartMetric.BMI -> Pair(18.5f, 24.9f)
                            else -> null
                        }
                    }
                } else null

                val isAppropriate = healthyRange?.let { (minH, maxH) ->
                    floatVal in minH..maxH
                }

                points.add(
                    GrowthChartPoint(
                        date = record.date,
                        value = floatVal,
                        displayValue = displayVal,
                        dateFormatted = dateStr,
                        healthyRange = healthyRange,
                        ageText = ageText,
                        isAppropriate = isAppropriate
                    )
                )
            }
        }
        return points
    }

    /**
     * Calculates growth delta and health insight from first to latest data point.
     */
    fun calculateDeltaSummary(
        points: List<GrowthChartPoint>,
        metric: GrowthChartMetric,
        isPersian: Boolean
    ): GrowthDeltaSummary? {
        if (points.size < 2) return null

        val first = points.first()
        val latest = points.last()
        val delta = round1Decimal((latest.value - first.value).toDouble()).toFloat()

        val direction = when {
            delta > 0.1f -> TrendDirection.INCREASING
            delta < -0.1f -> TrendDirection.DECREASING
            else -> TrendDirection.STABLE
        }

        val daysBetween = calculateDaysBetween(first.date, latest.date)
        val durationText = formatDuration(daysBetween, isPersian)

        val unit = if (isPersian) metric.unitFa() else metric.unitEn()
        val absDeltaStr = abs(delta).toString().let { if (isPersian) it.toPersianDigits() else it }
        val prefix = if (delta > 0) "+" else if (delta < 0) "-" else ""
        val formattedDelta = "$prefix$absDeltaStr $unit".trim()

        val insight = if (isPersian) {
            when (direction) {
                TrendDirection.INCREASING -> "رشد صعودی در $durationText ($formattedDelta)"
                TrendDirection.DECREASING -> "کاهش در $durationText ($formattedDelta)"
                TrendDirection.STABLE -> "وضعیت باثبات در $durationText"
            }
        } else {
            when (direction) {
                TrendDirection.INCREASING -> "Upward trend over $durationText ($formattedDelta)"
                TrendDirection.DECREASING -> "Downward change over $durationText ($formattedDelta)"
                TrendDirection.STABLE -> "Stable over $durationText"
            }
        }

        return GrowthDeltaSummary(
            startValue = first.value,
            latestValue = latest.value,
            delta = delta,
            formattedDelta = formattedDelta,
            direction = direction,
            durationText = durationText,
            insightText = insight
        )
    }

    /**
     * Checks if records contain valid head circumference data.
     */
    fun hasHeadCircumference(records: List<GrowthRecord>): Boolean {
        return records.any { it.headCircumferenceCm != null && it.headCircumferenceCm > 0 }
    }

    /**
     * Determines which metrics to display in the switcher.
     * BMI is designed for adults and excluded for child profiles.
     */
    fun getAvailableMetrics(records: List<GrowthRecord>, isChild: Boolean): List<GrowthChartMetric> {
        return if (isChild) {
            if (hasHeadCircumference(records)) {
                listOf(
                    GrowthChartMetric.WEIGHT,
                    GrowthChartMetric.HEIGHT,
                    GrowthChartMetric.HEAD_CIRCUMFERENCE
                )
            } else {
                listOf(
                    GrowthChartMetric.WEIGHT,
                    GrowthChartMetric.HEIGHT
                )
            }
        } else {
            listOf(
                GrowthChartMetric.WEIGHT,
                GrowthChartMetric.HEIGHT,
                GrowthChartMetric.BMI
            )
        }
    }

    private fun round1Decimal(value: Double): Double {
        return (value * 10.0).roundToInt() / 10.0
    }

    private fun calculateDaysBetween(from: LocalDate, to: LocalDate): Int {
        val days = (to.toEpochDays() - from.toEpochDays()).toInt()
        return maxOf(days, 1)
    }

    private fun formatDuration(days: Int, isPersian: Boolean): String {
        return when {
            days < 30 -> {
                val num = days.toString().let { if (isPersian) it.toPersianDigits() else it }
                if (isPersian) "$num روز" else "$days days"
            }
            days < 365 -> {
                val months = maxOf(1, days / 30)
                val num = months.toString().let { if (isPersian) it.toPersianDigits() else it }
                if (isPersian) "$num ماه" else "$months months"
            }
            else -> {
                val years = round1Decimal(days / 365.0)
                val num = years.toString().let { if (isPersian) it.toPersianDigits() else it }
                if (isPersian) "$num سال" else "$years years"
            }
        }
    }
}

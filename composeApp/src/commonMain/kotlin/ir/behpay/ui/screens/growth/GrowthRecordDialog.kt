package ir.behpay.ui.screens.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ir.behpay.core.datetime.JalaliDate
import ir.behpay.core.datetime.toLocalDate
import ir.behpay.core.datetime.todayJalaliDate
import ir.behpay.core.growth.ChildGrowthStandard
import ir.behpay.core.model.Gender
import ir.behpay.core.ui.theme.BehpayTheme
import ir.behpay.core.ui.theme.behpayTextFieldColors
import kotlinx.datetime.LocalDate

@Composable
fun GrowthRecordDialog(
    isPersian: Boolean,
    isChild: Boolean,
    gender: Gender = Gender.MALE,
    birthDate: LocalDate? = null,
    onDismiss: () -> Unit,
    onConfirm: (date: LocalDate, weightKg: Double, heightCm: Double, headCircumferenceCm: Double?, notes: String?) -> Unit
) {
    val initialJalali = todayJalaliDate()
    var yearStr by remember { mutableStateOf(initialJalali.year.toString()) }
    var monthStr by remember { mutableStateOf(initialJalali.month.toString()) }
    var dayStr by remember { mutableStateOf(initialJalali.day.toString()) }

    var weightStr by remember { mutableStateOf("") }
    var heightStr by remember { mutableStateOf("") }
    var headCircumferenceStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedWeight = weightStr.toDoubleOrNull()
    val parsedHeight = heightStr.toDoubleOrNull()
    val hasValidMeasurements = parsedWeight != null && parsedHeight != null && parsedWeight > 0 && parsedHeight > 0

    val enteredDate = runCatching {
        val y = yearStr.toIntOrNull()
        val m = monthStr.toIntOrNull()
        val d = dayStr.toIntOrNull()
        if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
            JalaliDate(y, m, d).toLocalDate()
        } else null
    }.getOrNull()

    val ageMonthsAtEnteredDate = if (birthDate != null && enteredDate != null) {
        ChildGrowthStandard.calculateAgeMonths(birthDate, enteredDate)
    } else null

    val isChildAtEnteredDate = if (ageMonthsAtEnteredDate != null) {
        ageMonthsAtEnteredDate < 216.0 // Under 18 years at the time of measurement
    } else {
        isChild
    }

    val liveChildEvaluation = if (isChildAtEnteredDate && hasValidMeasurements) {
        if (ageMonthsAtEnteredDate != null) {
            ChildGrowthStandard.evaluateForAge(parsedWeight, parsedHeight, ageMonthsAtEnteredDate, gender)
        } else {
            ChildGrowthStandard.evaluateWeightForHeight(parsedWeight, parsedHeight, gender)
        }
    } else null

    val liveBmi = if (!isChildAtEnteredDate && hasValidMeasurements) {
        BmiCalculator.calculateBmi(parsedWeight, parsedHeight)
    } else null
    val liveBmiCategory = liveBmi?.let { BmiCalculator.getBmiCategory(it) }

    val ageAtEnteredDateText = if (birthDate != null && enteredDate != null) {
        ChildGrowthStandard.formatAge(birthDate, enteredDate, isPersian)
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (isPersian) "ثبت اندازه‌گیری جدید" else "New Measurement",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isPersian) "تاریخ ثبت (خورشیدی):" else "Date (Solar Hijri):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )

                // Date Picker Fields (Year, Month, Day)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { yearStr = it },
                        label = { Text(if (isPersian) "سال" else "Year") },
                        modifier = Modifier.weight(1.3f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { monthStr = it },
                        label = { Text(if (isPersian) "ماه" else "Month") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { dayStr = it },
                        label = { Text(if (isPersian) "روز" else "Day") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                // Weight & Height
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = weightStr,
                        onValueChange = { weightStr = it },
                        label = { Text(if (isPersian) "وزن (کیلوگرم)" else "Weight (kg)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it },
                        label = { Text(if (isPersian) "قد (سانتی‌متر)" else "Height (cm)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                // Head Circumference for Children (infants and young children <= 5 years)
                if (isChildAtEnteredDate && (ageMonthsAtEnteredDate == null || ageMonthsAtEnteredDate <= 60.0)) {
                    OutlinedTextField(
                        value = headCircumferenceStr,
                        onValueChange = { headCircumferenceStr = it },
                        label = { Text(if (isPersian) "دور سر (سانتی‌متر — اختیاری)" else "Head Circ. (cm — optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = behpayTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                // Live Child Growth Evaluation Preview (Child)
                if (isChildAtEnteredDate && liveChildEvaluation != null) {
                    val statusColor = Color(liveChildEvaluation.status.colorHex())
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val titleText = if (ageAtEnteredDateText != null) {
                                    if (isPersian) "پایش رشد ($ageAtEnteredDateText)" else "Child Growth ($ageAtEnteredDateText)"
                                } else {
                                    if (isPersian) "پایش رشد (کارت واکسیناسیون)" else "Growth Card Status"
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                                Text(
                                    text = if (isPersian) liveChildEvaluation.status.shortLabelFa() else liveChildEvaluation.status.shortLabelEn(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isPersian)
                                    "محدوده وزن متناسب با این سن و قد: ${liveChildEvaluation.idealWeightRange.first} تا ${liveChildEvaluation.idealWeightRange.second} کیلوگرم"
                                else
                                    "Healthy standard weight: ${liveChildEvaluation.idealWeightRange.first} - ${liveChildEvaluation.idealWeightRange.second} kg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Live BMI Preview Card (Adult)
                if (!isChildAtEnteredDate && liveBmi != null && liveBmiCategory != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(liveBmiCategory.colorHex()).copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isPersian) "شاخص توده بدنی (BMI): $liveBmi" else "Calculated BMI: $liveBmi",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(liveBmiCategory.colorHex())
                            )
                            Text(
                                text = if (isPersian) liveBmiCategory.titleFa() else liveBmiCategory.titleEn(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(liveBmiCategory.colorHex())
                            )
                        }
                    }
                }

                // Optional Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isPersian) "یادداشت (اختیاری)" else "Notes (optional)") },
                    colors = behpayTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val y = yearStr.toIntOrNull()
                    val m = monthStr.toIntOrNull()
                    val d = dayStr.toIntOrNull()
                    if (y == null || m == null || d == null || m !in 1..12 || d !in 1..31) {
                        errorMessage = if (isPersian) "لطفاً تاریخ معتبر وارد نمایید." else "Invalid date format."
                        return@Button
                    }
                    val weight = weightStr.toDoubleOrNull()
                    if (weight == null || weight <= 0) {
                        errorMessage = if (isPersian) "لطفاً وزن معتبر وارد نمایید." else "Please enter a valid weight."
                        return@Button
                    }
                    val height = heightStr.toDoubleOrNull()
                    if (height == null || height <= 0) {
                        errorMessage = if (isPersian) "لطفاً قد معتبر وارد نمایید." else "Please enter a valid height."
                        return@Button
                    }
                    val headCirc = headCircumferenceStr.toDoubleOrNull()
                    val date = JalaliDate(y, m, d).toLocalDate()

                    onConfirm(date, weight, height, headCirc, notes.trim().ifEmpty { null })
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isPersian) "ثبت اندازه‌گیری" else "Save Measurement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "انصراف" else "Cancel")
            }
        }
    )
}

@Preview
@Composable
private fun GrowthRecordDialogPreview() {
    BehpayTheme(isRtl = true) {
        GrowthRecordDialog(
            isPersian = true,
            isChild = true,
            onDismiss = {},
            onConfirm = { _, _, _, _, _ -> }
        )
    }
}

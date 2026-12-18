package ir.behpay.ui.screens.member

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ir.behpay.core.datetime.toJalali
import ir.behpay.core.model.Gender
import ir.behpay.core.model.GrowthRecord
import ir.behpay.core.model.Profile
import ir.behpay.core.model.ProfileType
import ir.behpay.core.model.VaccineRecord
import ir.behpay.core.model.VaccineStatus
import ir.behpay.core.ui.theme.BehpayTheme
import ir.behpay.core.vaccine.IranVaccineSchedule
import ir.behpay.ui.components.ProfileAvatar
import ir.behpay.ui.screens.checkup.AddCheckupDialog
import ir.behpay.ui.screens.checkup.CheckupCardUiModel
import ir.behpay.ui.screens.checkup.CheckupFilter
import ir.behpay.ui.screens.checkup.CheckupRecordDialog
import ir.behpay.ui.screens.checkup.CheckupStatus
import ir.behpay.ui.screens.checkup.CheckupTrackerView
import ir.behpay.ui.screens.checkup.CheckupUiState
import ir.behpay.ui.screens.checkup.CheckupViewModel
import ir.behpay.ui.screens.growth.BmiCategory
import ir.behpay.ui.screens.growth.GrowthRecordDialog
import ir.behpay.ui.screens.growth.GrowthTrackerView
import ir.behpay.ui.screens.growth.GrowthUiState
import ir.behpay.ui.screens.growth.GrowthViewModel
import ir.behpay.ui.screens.vaccine.VaccineCardUiModel
import ir.behpay.ui.screens.vaccine.VaccineFilter
import ir.behpay.ui.screens.vaccine.VaccineRecordDialog
import ir.behpay.ui.screens.vaccine.VaccineTimelineView
import ir.behpay.ui.screens.vaccine.VaccineUiMapper
import ir.behpay.ui.screens.vaccine.VaccineUiState
import ir.behpay.ui.screens.vaccine.VaccineViewModel
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MemberDetailScreen(
    profileId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTabIndex: Int = 0,
    onNavigateToEditProfile: ((String) -> Unit)? = null,
    onDeleteProfile: ((String) -> Unit)? = null,
    vaccineViewModel: VaccineViewModel = koinViewModel(parameters = { parametersOf(profileId) }),
    growthViewModel: GrowthViewModel = koinViewModel(parameters = { parametersOf(profileId) }),
    checkupViewModel: CheckupViewModel = koinViewModel(parameters = { parametersOf(profileId) })
) {
    val vaccineState by vaccineViewModel.uiState.collectAsState()
    val growthState by growthViewModel.uiState.collectAsState()
    val checkupState by checkupViewModel.uiState.collectAsState()

    MemberDetailContent(
        vaccineState = vaccineState,
        growthState = growthState,
        checkupState = checkupState,
        isPersian = isPersian,
        initialTabIndex = initialTabIndex,
        onBack = onBack,
        onVaccineFilterChange = { vaccineViewModel.setFilter(it) },
        onVaccineClick = { vaccineViewModel.openDialog(it) },
        onDismissVaccineDialog = { vaccineViewModel.openDialog(null) },
        onConfirmAdministeredVaccine = { id, date, notes -> vaccineViewModel.markAdministered(id, date, notes) },
        onMarkVaccinePending = { id -> vaccineViewModel.markPending(id) },
        onOpenAddGrowthDialog = { growthViewModel.setAddDialogOpen(true) },
        onDismissGrowthDialog = { growthViewModel.setAddDialogOpen(false) },
        onConfirmAddGrowth = { date, weight, height, headCirc, notes ->
            growthViewModel.addRecord(date, weight, height, headCirc, notes)
        },
        onDeleteGrowthRecord = { id -> growthViewModel.deleteRecord(id) },
        onCheckupFilterChange = { checkupViewModel.setFilter(it) },
        onOpenCheckupRecordDialog = { checkupViewModel.openRecordCompletionDialog(it) },
        onDismissCheckupRecordDialog = { checkupViewModel.openRecordCompletionDialog(null) },
        onConfirmRecordCheckup = { id, completedDate, nextDueDate, notes ->
            checkupViewModel.recordCheckupCompleted(id, completedDate, nextDueDate, notes)
        },
        onOpenAddCheckupDialog = { checkupViewModel.setAddDialogOpen(true) },
        onDismissAddCheckupDialog = { checkupViewModel.setAddDialogOpen(false) },
        onConfirmAddCheckup = { title, interval, nextDue, notes ->
            checkupViewModel.addCheckup(title, interval, nextDue, notes)
        },
    onDeleteCheckup = { id -> checkupViewModel.deleteCheckup(id) },
    onNavigateToEditProfile = onNavigateToEditProfile,
    onDeleteProfile = onDeleteProfile,
    modifier = modifier
)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailContent(
    vaccineState: VaccineUiState,
    growthState: GrowthUiState,
    checkupState: CheckupUiState,
    isPersian: Boolean,
    onBack: () -> Unit,
    onVaccineFilterChange: (VaccineFilter) -> Unit,
    onVaccineClick: (VaccineCardUiModel) -> Unit,
    onDismissVaccineDialog: () -> Unit,
    onConfirmAdministeredVaccine: (String, LocalDate, String?) -> Unit,
    onMarkVaccinePending: (String) -> Unit,
    onOpenAddGrowthDialog: () -> Unit,
    onDismissGrowthDialog: () -> Unit,
    onConfirmAddGrowth: (LocalDate, Double, Double, Double?, String?) -> Unit,
    onDeleteGrowthRecord: (String) -> Unit,
    onCheckupFilterChange: (CheckupFilter) -> Unit,
    onOpenCheckupRecordDialog: (CheckupCardUiModel) -> Unit,
    onDismissCheckupRecordDialog: () -> Unit,
    onConfirmRecordCheckup: (String, LocalDate, LocalDate, String?) -> Unit,
    onOpenAddCheckupDialog: () -> Unit,
    onDismissAddCheckupDialog: () -> Unit,
    onConfirmAddCheckup: (String, Int, LocalDate, String?) -> Unit,
    onDeleteCheckup: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialTabIndex: Int = 0,
    onNavigateToEditProfile: ((String) -> Unit)? = null,
    onDeleteProfile: ((String) -> Unit)? = null
) {
    var selectedTabIndex by remember(initialTabIndex) { mutableStateOf(initialTabIndex) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val profile = vaccineState.profile ?: growthState.profile ?: checkupState.profile
    val isChild = profile?.type == ProfileType.CHILD

    if (showDeleteConfirmation && profile != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (isPersian) "حذف پرونده سلامت" else "Delete Health Record",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isPersian)
                        "آیا از حذف پرونده سلامت «${profile.name}» اطمینان دارید؟ تمام سوابق واکسیناسیون، پایش رشد و چک‌آپ‌های این عضو به صورت دائمی حذف خواهند شد."
                    else
                        "Are you sure you want to delete '${profile.name}'? All vaccination, growth, and checkup records for this member will be permanently deleted.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = profile.id
                        showDeleteConfirmation = false
                        onDeleteProfile?.invoke(id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = if (isPersian) "حذف پرونده" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(text = if (isPersian) "انصراف" else "Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = profile?.name ?: if (isPersian) "پرونده سلامت" else "Health Record",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isPersian) "بازگشت" else "Back"
                        )
                    }
                },
                actions = {
                    if (profile != null) {
                        IconButton(onClick = { onNavigateToEditProfile?.invoke(profile.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile"
                            )
                        }
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Profile",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (profile == null && (vaccineState.isLoading || growthState.isLoading || checkupState.isLoading)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Scaffold
        }

        if (profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPersian) "پرونده یافت نشد." else "Profile not found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Profile Hero Summary
            val avatarColorParsed = Color(profile.avatarColor)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = avatarColorParsed.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, avatarColorParsed.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        name = profile.name,
                        avatarColor = profile.avatarColor,
                        avatarPhoto = profile.avatarPhoto,
                        size = 54.dp
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val jalali = profile.birthDate.toJalali()
                        val birthText = if (isPersian)
                            "متولد: ${jalali.formatPersian()}"
                        else
                            "Born: ${profile.birthDate}"
                        val typeText = if (isChild) {
                            if (isPersian) "کودک" else "Child"
                        } else {
                            if (isPersian) "بزرگسال" else "Adult"
                        }
                        Text(
                            text = "$typeText • $birthText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Dynamic Tabs: Adapted by Profile Type (Child has 3 tabs, Adult has 2 tabs)
            val tabTitles = if (isChild) {
                listOf(
                    if (isPersian) "واکسیناسیون" else "Vaccines",
                    if (isPersian) "پایش رشد" else "Growth Tracker",
                    if (isPersian) "چک‌آپ و غربالگری" else "Checkups & Screening"
                )
            } else {
                listOf(
                    if (isPersian) "چک‌آپ و غربالگری" else "Checkups & Screening",
                    if (isPersian) "شاخص بدنی و وزن" else "Weight & BMI"
                )
            }

            val safeSelectedTab = selectedTabIndex.coerceIn(0, tabTitles.size - 1)

            TabRow(
                selectedTabIndex = safeSelectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = safeSelectedTab == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (safeSelectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isChild) {
                when (safeSelectedTab) {
                    0 -> VaccineTimelineView(
                        state = vaccineState,
                        isPersian = isPersian,
                        onFilterChange = onVaccineFilterChange,
                        onVaccineClick = onVaccineClick
                    )
                    1 -> GrowthTrackerView(
                        state = growthState,
                        isPersian = isPersian,
                        onOpenAddDialog = onOpenAddGrowthDialog,
                        onDeleteRecord = onDeleteGrowthRecord
                    )
                    2 -> CheckupTrackerView(
                        state = checkupState,
                        isPersian = isPersian,
                        onFilterChange = onCheckupFilterChange,
                        onOpenRecordDialog = onOpenCheckupRecordDialog,
                        onOpenAddDialog = onOpenAddCheckupDialog,
                        onDeleteCheckup = onDeleteCheckup
                    )
                }
            } else {
                when (safeSelectedTab) {
                    0 -> CheckupTrackerView(
                        state = checkupState,
                        isPersian = isPersian,
                        onFilterChange = onCheckupFilterChange,
                        onOpenRecordDialog = onOpenCheckupRecordDialog,
                        onOpenAddDialog = onOpenAddCheckupDialog,
                        onDeleteCheckup = onDeleteCheckup
                    )
                    1 -> GrowthTrackerView(
                        state = growthState,
                        isPersian = isPersian,
                        onOpenAddDialog = onOpenAddGrowthDialog,
                        onDeleteRecord = onDeleteGrowthRecord
                    )
                }
            }
        }

        // Active Dialog for Recording Vaccine Administration (Child)
        val dialogVaccine = vaccineState.activeDialogVaccine
        if (dialogVaccine != null) {
            VaccineRecordDialog(
                vaccine = dialogVaccine,
                isPersian = isPersian,
                onDismiss = onDismissVaccineDialog,
                onConfirmAdministered = onConfirmAdministeredVaccine,
                onMarkPending = onMarkVaccinePending
            )
        }

        // Active Dialog for Adding Growth Record
        if (growthState.isAddDialogOpen) {
            GrowthRecordDialog(
                isPersian = isPersian,
                isChild = isChild,
                gender = profile.gender,
                birthDate = profile.birthDate,
                onDismiss = onDismissGrowthDialog,
                onConfirm = onConfirmAddGrowth
            )
        }

        // Active Dialog for Recording Checkup Completion (Adult)
        val dialogCheckup = checkupState.activeDialogCheckup
        if (dialogCheckup != null) {
            CheckupRecordDialog(
                checkup = dialogCheckup,
                isPersian = isPersian,
                onDismiss = onDismissCheckupRecordDialog,
                onConfirm = onConfirmRecordCheckup
            )
        }

        // Active Dialog for Adding Custom Checkup (Adult)
        if (checkupState.isAddDialogOpen) {
            AddCheckupDialog(
                isPersian = isPersian,
                onDismiss = onDismissAddCheckupDialog,
                onConfirm = onConfirmAddCheckup
            )
        }
    }
}

@Preview
@Composable
private fun MemberDetailChildPreview() {
    val sampleChild = Profile(
        id = "c1",
        name = "آرتین رضایی",
        birthDate = LocalDate(2024, 1, 1),
        gender = Gender.MALE,
        type = ProfileType.CHILD,
        avatarColor = 0xFF0A686D.toInt(),
        createdAt = 0L
    )
    val records = IranVaccineSchedule.ALL_VACCINES.mapIndexed { index, def ->
        VaccineRecord(
            id = "vr_$index",
            profileId = "c1",
            vaccineCode = def.code,
            targetAgeMonths = def.targetAgeMonths,
            status = if (def.targetAgeMonths == 0) VaccineStatus.COMPLETED else VaccineStatus.UPCOMING,
            administeredDate = if (def.targetAgeMonths == 0) LocalDate(2024, 1, 1) else null,
            notes = null,
            createdAt = 0L
        )
    }
    val milestones = VaccineUiMapper.mapToMilestones(
        birthDate = sampleChild.birthDate,
        records = records,
        currentDate = LocalDate(2024, 4, 1)
    )
    val vaccineState = VaccineUiState(
        profile = sampleChild,
        milestones = milestones,
        completedCount = 3,
        totalCount = records.size,
        progress = 3f / records.size.toFloat(),
        selectedFilter = VaccineFilter.ALL,
        activeDialogVaccine = null,
        isLoading = false
    )
    val growthRecord = GrowthRecord(
        id = "gr_1",
        profileId = "c1",
        date = LocalDate(2024, 4, 1),
        weightKg = 6.4,
        heightCm = 62.0,
        headCircumferenceCm = 40.5,
        bmi = 16.6,
        notes = null,
        createdAt = 0L
    )
    val growthState = GrowthUiState(
        profile = sampleChild,
        records = listOf(growthRecord),
        latestRecord = growthRecord,
        bmiCategory = BmiCategory.NORMAL,
        idealWeightRange = Pair(7.1, 9.5),
        isAddDialogOpen = false,
        isLoading = false
    )

    BehpayTheme(isRtl = true) {
        MemberDetailContent(
            vaccineState = vaccineState,
            growthState = growthState,
            checkupState = CheckupUiState(isLoading = false),
            isPersian = true,
            onBack = {},
            onVaccineFilterChange = {},
            onVaccineClick = {},
            onDismissVaccineDialog = {},
            onConfirmAdministeredVaccine = { _, _, _ -> },
            onMarkVaccinePending = {},
            onOpenAddGrowthDialog = {},
            onDismissGrowthDialog = {},
            onConfirmAddGrowth = { _, _, _, _, _ -> },
            onDeleteGrowthRecord = {},
            onCheckupFilterChange = {},
            onOpenCheckupRecordDialog = {},
            onDismissCheckupRecordDialog = {},
            onConfirmRecordCheckup = { _, _, _, _ -> },
            onOpenAddCheckupDialog = {},
            onDismissAddCheckupDialog = {},
            onConfirmAddCheckup = { _, _, _, _ -> },
            onDeleteCheckup = {}
        )
    }
}

@Preview
@Composable
private fun MemberDetailAdultPreview() {
    val sampleAdult = Profile(
        id = "a1",
        name = "مریم حسینی",
        birthDate = LocalDate(1988, 5, 20),
        gender = Gender.FEMALE,
        type = ProfileType.ADULT,
        avatarColor = 0xFF8E24AA.toInt(),
        createdAt = 0L
    )
    val checkupList = listOf(
        CheckupCardUiModel(
            id = "c1",
            profileId = "a1",
            titleKey = "blood_pressure",
            title = "سنجش فشار خون",
            description = "غربالگری پرفشاری خون و ارزیابی سلامت قلب و عروق.",
            intervalMonths = 6,
            lastCompletedDate = LocalDate(2026, 3, 10),
            nextDueDate = LocalDate(2026, 9, 10),
            status = CheckupStatus.OVERDUE,
            daysUntilDue = -6,
            notes = "آخرین مقدار: ۱۱ روی ۷"
        ),
        CheckupCardUiModel(
            id = "c2",
            profileId = "a1",
            titleKey = "annual_blood_test",
            title = "آزمایش قند ناشتا و چربی خون",
            description = "غربالگری دیابت نوع ۲، کلسترول و تری‌گلیسرید (برنامه ملی ایراپن).",
            intervalMonths = 12,
            lastCompletedDate = null,
            nextDueDate = LocalDate(2026, 10, 20),
            status = CheckupStatus.DUE,
            daysUntilDue = 34,
            notes = null
        )
    )
    val checkupState = CheckupUiState(
        profile = sampleAdult,
        checkups = checkupList,
        filteredCheckups = checkupList,
        selectedFilter = CheckupFilter.ALL,
        dueCount = 1,
        overdueCount = 1,
        completedCount = 0,
        isLoading = false
    )
    val growthRecord = GrowthRecord(
        id = "gr_2",
        profileId = "a1",
        date = LocalDate(2026, 4, 1),
        weightKg = 62.0,
        heightCm = 165.0,
        headCircumferenceCm = null,
        bmi = 22.8,
        notes = null,
        createdAt = 0L
    )
    val growthState = GrowthUiState(
        profile = sampleAdult,
        records = listOf(growthRecord),
        latestRecord = growthRecord,
        bmiCategory = BmiCategory.NORMAL,
        idealWeightRange = Pair(50.4, 67.8),
        isAddDialogOpen = false,
        isLoading = false
    )

    BehpayTheme(isRtl = true) {
        MemberDetailContent(
            vaccineState = VaccineUiState(isLoading = false),
            growthState = growthState,
            checkupState = checkupState,
            isPersian = true,
            onBack = {},
            onVaccineFilterChange = {},
            onVaccineClick = {},
            onDismissVaccineDialog = {},
            onConfirmAdministeredVaccine = { _, _, _ -> },
            onMarkVaccinePending = {},
            onOpenAddGrowthDialog = {},
            onDismissGrowthDialog = {},
            onConfirmAddGrowth = { _, _, _, _, _ -> },
            onDeleteGrowthRecord = {},
            onCheckupFilterChange = {},
            onOpenCheckupRecordDialog = {},
            onDismissCheckupRecordDialog = {},
            onConfirmRecordCheckup = { _, _, _, _ -> },
            onOpenAddCheckupDialog = {},
            onDismissAddCheckupDialog = {},
            onConfirmAddCheckup = { _, _, _, _ -> },
            onDeleteCheckup = {}
        )
    }
}

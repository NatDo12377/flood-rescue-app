package com.cpe4231.floodrescuev17.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cpe4231.floodrescuev17.data.location.LocationProvider
import com.cpe4231.floodrescuev17.data.model.Gender
import com.cpe4231.floodrescuev17.data.model.RescueStatus
import com.cpe4231.floodrescuev17.data.model.genderEnum
import com.cpe4231.floodrescuev17.data.model.hasCoordinates
import com.cpe4231.floodrescuev17.data.model.statusEnum
import com.cpe4231.floodrescuev17.data.repository.EnrichedRescueCase
import com.cpe4231.floodrescuev17.domain.TriagePriority
import com.cpe4231.floodrescuev17.domain.WaterLevelPreset
import com.cpe4231.floodrescuev17.ui.theme.LifeJacket
import com.cpe4231.floodrescuev17.ui.theme.NavyDeep
import com.cpe4231.floodrescuev17.ui.theme.SafeGreen
import com.cpe4231.floodrescuev17.ui.theme.TealWave
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * รวมค่าคงที่ Test Tags ทั้งหมดสำหรับเขียน createComposeRule()
 */
object RescueTestTags {
    const val TAB_VICTIM_MODE = "tab_victim_mode"
    const val TAB_RESCUE_MODE = "tab_rescue_mode"
    const val CONNECTION_BADGE = "connection_badge"

    // Victim Form Tags
    const val INPUT_ADDRESS = "input_address"
    const val INPUT_PHONE = "input_phone"
    const val BTN_USE_GPS = "btn_use_gps"
    const val TEXT_GPS_STATUS = "text_gps_status"
    const val INPUT_LATITUDE = "input_latitude"
    const val INPUT_LONGITUDE = "input_longitude"
    const val INPUT_WATER_LEVEL = "input_water_level"
    const val INPUT_PERSON_NAME = "input_person_name"
    const val INPUT_PERSON_AGE = "input_person_age"
    const val INPUT_PERSON_DISEASE = "input_person_disease"
    const val CHECKBOX_BEDRIDDEN = "checkbox_bedridden"
    const val CHECKBOX_CANNOT_SELF_HELP = "checkbox_cannot_self_help"
    const val BTN_ADD_PERSON = "btn_add_person"
    const val BTN_SUBMIT_REQUEST = "btn_submit_request"
    const val TEXT_FORM_ERROR = "text_form_error"
    const val TEXT_SUBMIT_SUCCESS = "text_submit_success"

    // Rescue Dashboard Tags
    const val SUMMARY_TOTAL_VICTIMS = "summary_total_victims"
    const val SUMMARY_TOTAL_BEDRIDDEN = "summary_total_bedridden"
    const val FILTER_CHIP_CRITICAL = "filter_chip_critical"
    const val BTN_OPEN_ROUTE = "btn_open_route"
    const val TEXT_DASHBOARD_ERROR = "text_dashboard_error"
    const val CASE_LIST = "case_list"
    fun caseCardTag(caseId: String) = "case_card_$caseId"
    fun priorityBadgeTag(caseId: String) = "priority_badge_$caseId"
    fun callButtonTag(caseId: String) = "btn_call_$caseId"
    fun mapButtonTag(caseId: String) = "btn_map_$caseId"
}

/**
 * Stateful Composable เชื่อมต่อกับ RescueViewModel
 */
@Composable
fun FloodRescueAppScreen(
    viewModel: RescueViewModel
) {
    val currentMode by viewModel.currentMode.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()

    // หน้าต่างขอสิทธิ์ตำแหน่งของระบบ (แสดงเฉพาะครั้งแรกที่กดปุ่ม GPS)
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.onLocationPermissionResult(granted = grants.values.any { it })
    }

    FloodRescueMainContent(
        currentMode = currentMode,
        formState = formState,
        dashboardState = dashboardState,
        onSwitchMode = viewModel::switchMode,
        onUpdateLocation = viewModel::updateLocationInfo,
        onUseGps = {
            if (viewModel.hasLocationPermission()) {
                viewModel.fetchGpsLocation()
            } else {
                locationPermissionLauncher.launch(LocationProvider.LOCATION_PERMISSIONS)
            }
        },
        onUpdateWaterLevel = viewModel::updateWaterLevel,
        onUpdateDraftPerson = viewModel::updateDraftPerson,
        onAddPerson = viewModel::addPersonToDraftList,
        onRemovePerson = viewModel::removePersonFromDraftList,
        onSubmitRequest = viewModel::submitRescueRequest,
        onSelectPriorityFilter = viewModel::setPriorityFilter,
        onUpdateStatus = viewModel::updateCaseStatus,
        onDismissDashboardError = viewModel::dismissDashboardError
    )
}

/**
 * Stateless Main Content (สามารถเรียกทดสอบใน createComposeRule() ได้โดยตรง)
 */
@Composable
fun FloodRescueMainContent(
    currentMode: AppMode,
    formState: VictimFormUiState,
    dashboardState: RescueDashboardUiState,
    onSwitchMode: (AppMode) -> Unit,
    onUpdateLocation: (String?, String?, String?, String?) -> Unit,
    onUseGps: () -> Unit,
    onUpdateWaterLevel: (String) -> Unit,
    onUpdateDraftPerson: (String?, Gender?, String?, String?, Boolean?, Boolean?) -> Unit,
    onAddPerson: () -> Unit,
    onRemovePerson: (Long) -> Unit,
    onSubmitRequest: () -> Unit,
    onSelectPriorityFilter: (TriagePriority?) -> Unit,
    onUpdateStatus: (String, RescueStatus) -> Unit,
    onDismissDashboardError: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(NavyDeep, TealWave)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🌊 FloodRescue",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    ConnectionBadge(isOnline = dashboardState.isOnline)
                }
                Text(
                    text = "ระบบสารสนเทศช่วยเหลือผู้ประสบภัยน้ำท่วม",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                // แท็บแบบปุ่มแคปซูล
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModePill(
                        text = "🆘 ขอความช่วยเหลือ",
                        selected = currentMode == AppMode.VICTIM_FORM,
                        onClick = { onSwitchMode(AppMode.VICTIM_FORM) },
                        modifier = Modifier.weight(1f).testTag(RescueTestTags.TAB_VICTIM_MODE)
                    )
                    ModePill(
                        text = "🚤 ทีมกู้ภัย (${dashboardState.activeLocations})",
                        selected = currentMode == AppMode.RESCUE_DASHBOARD,
                        onClick = { onSwitchMode(AppMode.RESCUE_DASHBOARD) },
                        modifier = Modifier.weight(1f).testTag(RescueTestTags.TAB_RESCUE_MODE)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentMode) {
                AppMode.VICTIM_FORM -> VictimFormContent(
                    state = formState,
                    onUpdateLocation = onUpdateLocation,
                    onUseGps = onUseGps,
                    onUpdateWaterLevel = onUpdateWaterLevel,
                    onUpdateDraftPerson = onUpdateDraftPerson,
                    onAddPerson = onAddPerson,
                    onRemovePerson = onRemovePerson,
                    onSubmitRequest = onSubmitRequest
                )
                AppMode.RESCUE_DASHBOARD -> RescueDashboardContent(
                    state = dashboardState,
                    onSelectPriorityFilter = onSelectPriorityFilter,
                    onUpdateStatus = onUpdateStatus,
                    onDismissError = onDismissDashboardError
                )
            }
        }
    }
}

/**
 * โหมดที่ 1: หน้าจอฟอร์มสำหรับผู้ประสบภัยกรอกพิกัด ระดับน้ำ และรายชื่อสมาชิกในจุดเดียวกัน
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VictimFormContent(
    state: VictimFormUiState,
    onUpdateLocation: (String?, String?, String?, String?) -> Unit,
    onUseGps: () -> Unit,
    onUpdateWaterLevel: (String) -> Unit,
    onUpdateDraftPerson: (String?, Gender?, String?, String?, Boolean?, Boolean?) -> Unit,
    onAddPerson: () -> Unit,
    onRemovePerson: (Long) -> Unit,
    onSubmitRequest: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader("1", "ข้อมูลสถานที่และจุดพิกัดผู้ประสบภัย")

        OutlinedTextField(
            value = state.addressOrLandmark,
            onValueChange = { onUpdateLocation(it, null, null, null) },
            label = { Text("บ้านเลขที่ / ซอย / จุดสังเกตชัดเจน *") },
            modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.INPUT_ADDRESS)
        )
        OutlinedTextField(
            value = state.contactPhone,
            onValueChange = { onUpdateLocation(null, it, null, null) },
            label = { Text("เบอร์โทรศัพท์ติดต่อ *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.INPUT_PHONE)
        )

        // 17.1: ปุ่มอ่านพิกัดจริงจาก GPS
        Button(
            onClick = onUseGps,
            enabled = !state.isLocating,
            colors = ButtonDefaults.buttonColors(containerColor = TealWave),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag(RescueTestTags.BTN_USE_GPS)
        ) {
            if (state.isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("กำลังค้นหาตำแหน่ง...")
            } else {
                Text("📍 ใช้ตำแหน่งปัจจุบันของฉัน (GPS)")
            }
        }
        state.gpsStatusText?.let { status ->
            Text(
                text = status,
                color = when {
                    state.gpsStatusIsError -> MaterialTheme.colorScheme.error
                    state.locationFromGps -> SafeGreen
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag(RescueTestTags.TEXT_GPS_STATUS)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.latitudeText,
                onValueChange = { onUpdateLocation(null, null, it, null) },
                label = { Text("ละติจูด (Lat) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag(RescueTestTags.INPUT_LATITUDE)
            )
            OutlinedTextField(
                value = state.longitudeText,
                onValueChange = { onUpdateLocation(null, null, null, it) },
                label = { Text("ลองจิจูด (Lng) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag(RescueTestTags.INPUT_LONGITUDE)
            )
        }
        val previewLat = state.latitudeText.trim().toDoubleOrNull()
        val previewLng = state.longitudeText.trim().toDoubleOrNull()
        TextButton(
            onClick = {
                if (previewLat != null && previewLng != null) {
                    ExternalApps.showOnMap(context, previewLat, previewLng)
                }
            },
            enabled = previewLat != null && previewLng != null
        ) {
            Text("🗺️ ตรวจดูจุดนี้บน Google Maps")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // 17.1: ระดับน้ำ ณ จุดเกิดเหตุ
        SectionHeader("2", "ระดับน้ำ ณ จุดนี้ (ไม่ทราบตัวเลข ให้เลือกจากระดับร่างกาย)")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WaterLevelPreset.entries.forEach { preset ->
                FilterChip(
                    selected = state.waterLevelText == preset.cm.toString(),
                    onClick = { onUpdateWaterLevel(preset.cm.toString()) },
                    label = { Text("${preset.labelTh} ~${preset.cm} ซม.") }
                )
            }
        }
        OutlinedTextField(
            value = state.waterLevelText,
            onValueChange = onUpdateWaterLevel,
            label = { Text("ระดับน้ำโดยประมาณ (ซม.) — เว้นว่างได้ถ้าไม่ทราบ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.INPUT_WATER_LEVEL)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        SectionHeader("3", "เพิ่มรายชื่อผู้ประสบภัยในจุดนี้ (เพิ่มได้หลายคน)")

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.draftName,
                        onValueChange = { onUpdateDraftPerson(it, null, null, null, null, null) },
                        label = { Text("ชื่อ-นามสกุล / ชื่อเรียก *") },
                        modifier = Modifier.weight(1.5f).testTag(RescueTestTags.INPUT_PERSON_NAME)
                    )
                    OutlinedTextField(
                        value = state.draftAgeText,
                        onValueChange = { onUpdateDraftPerson(null, null, it, null, null, null) },
                        label = { Text("อายุ (ปี) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag(RescueTestTags.INPUT_PERSON_AGE)
                    )
                }

                // ตัวเลือกเพศด้วย FilterChip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("เพศ:", style = MaterialTheme.typography.bodyMedium)
                    Gender.entries.forEach { genderOption ->
                        FilterChip(
                            selected = state.draftGender == genderOption,
                            onClick = { onUpdateDraftPerson(null, genderOption, null, null, null, null) },
                            label = { Text(genderOption.labelTh) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.draftDisease,
                    onValueChange = { onUpdateDraftPerson(null, null, null, it, null, null) },
                    label = { Text("โรคประจำตัว / ปัญหาสุขภาพ / ยาที่ขาดไม่ได้ (ถ้ามี)") },
                    modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.INPUT_PERSON_DISEASE)
                )

                // Checkbox สถานะความเปราะบางสำคัญ
                FlowRow(verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.draftIsBedridden,
                            onCheckedChange = { onUpdateDraftPerson(null, null, null, null, it, null) },
                            modifier = Modifier.testTag(RescueTestTags.CHECKBOX_BEDRIDDEN)
                        )
                        Text("เป็นผู้ป่วยติดเตียง", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.draftCannotSelfHelp,
                            onCheckedChange = { onUpdateDraftPerson(null, null, null, null, null, it) },
                            modifier = Modifier.testTag(RescueTestTags.CHECKBOX_CANNOT_SELF_HELP)
                        )
                        Text("ช่วยเหลือตัวเองไม่ได้", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onAddPerson,
                    modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.BTN_ADD_PERSON)
                ) {
                    Text("+ เพิ่มรายชื่อคนนี้ลงในจุดเกิดเหตุ")
                }
            }
        }

        // แสดงรายชื่อผู้ประสบภัยที่เพิ่มไว้ในจุดนี้แล้ว
        if (state.addedVictims.isNotEmpty()) {
            Text(
                text = "รายชื่อผู้ประสบภัยในจุดนี้ (${state.addedVictims.size} คน):",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            state.addedVictims.forEachIndexed { index, item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${index + 1}. ${item.fullName} (เพศ${item.gender.labelTh}, อายุ ${item.age} ปี)",
                                fontWeight = FontWeight.Bold
                            )
                            val tags = buildList {
                                if (item.isBedridden) add("ผู้ป่วยติดเตียง")
                                if (item.cannotSelfHelp) add("ช่วยเหลือตัวเองไม่ได้")
                                if (item.chronicDisease.isNotBlank()) add("โรคประจำตัว: ${item.chronicDisease}")
                            }
                            if (tags.isNotEmpty()) {
                                Text(
                                    text = tags.joinToString(" • "),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        TextButton(onClick = { onRemovePerson(item.tempId) }) {
                            Text("ลบ")
                        }
                    }
                }
            }
        }

        // แสดงข้อความแจ้งเตือน Error หรือส่งสำเร็จ
        state.errorMessage?.let { msg ->
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag(RescueTestTags.TEXT_FORM_ERROR)
            )
        }
        state.successMessage?.let { msg ->
            Text(
                text = msg,
                color = SafeGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag(RescueTestTags.TEXT_SUBMIT_SUCCESS)
            )
        }

        Button(
            onClick = onSubmitRequest,
            enabled = !state.isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag(RescueTestTags.BTN_SUBMIT_REQUEST)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("กำลังส่งข้อมูล...")
            } else {
                Text("ส่งข้อมูลขอความช่วยเหลือ (${state.addedVictims.size} คน)")
            }
        }
    }
}

/**
 * โหมดที่ 2: หน้าจอศูนย์วางแผนกู้ภัยสำหรับทีมช่วยเหลือ (Triage & Resource Planning Dashboard)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RescueDashboardContent(
    state: RescueDashboardUiState,
    onSelectPriorityFilter: (TriagePriority?) -> Unit,
    onUpdateStatus: (String, RescueStatus) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. แผงสรุปสถิติ (นับเฉพาะเคสที่ยังไม่ได้ช่วยเหลือสำเร็จ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryStatCard(
                title = "ผู้ประสบภัยที่ยังรอ",
                value = "${state.activeVictimsCount} คน (${state.activeLocations} จุด)",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f).testTag(RescueTestTags.SUMMARY_TOTAL_VICTIMS)
            )
            SummaryStatCard(
                title = "ติดเตียง / ช่วยตัวเองไม่ได้",
                value = "${state.activeBedriddenCount} / ${state.activeCannotSelfHelpCount} คน",
                containerColor = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.weight(1f).testTag(RescueTestTags.SUMMARY_TOTAL_BEDRIDDEN)
            )
        }

        state.errorMessage?.let { message ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.TEXT_DASHBOARD_ERROR)
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError) { Text("ปิด") }
                }
            }
        }
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // 2. ตัวกรองระดับความเร่งด่วน (Triage Priority Filter Chips)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.selectedPriorityFilter == null,
                onClick = { onSelectPriorityFilter(null) },
                label = { Text("ทั้งหมด (${state.allCases.size})") }
            )
            TriagePriority.entries.forEach { priority ->
                FilterChip(
                    selected = state.selectedPriorityFilter == priority,
                    onClick = { onSelectPriorityFilter(priority) },
                    label = { Text(priority.labelTh) },
                    modifier = if (priority == TriagePriority.CRITICAL) {
                        Modifier.testTag(RescueTestTags.FILTER_CHIP_CRITICAL)
                    } else Modifier
                )
            }
        }

        // 3. 17.1: เปิดเส้นทางกู้ภัยใน Google Maps แวะทุกจุดที่ยังรอ เรียงจากเร่งด่วนที่สุด
        val routeCases = state.filteredCases
            .filter { it.rescueCase.statusEnum != RescueStatus.RESCUED && it.rescueCase.hasCoordinates }
            .take(ExternalApps.MAX_ROUTE_POINTS)
        Button(
            onClick = {
                ExternalApps.openRescueRoute(
                    context,
                    routeCases.map { it.rescueCase.latitude to it.rescueCase.longitude }
                )
            },
            enabled = routeCases.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = LifeJacket),
            modifier = Modifier.fillMaxWidth().testTag(RescueTestTags.BTN_OPEN_ROUTE)
        ) {
            Text("🗺️ เปิดเส้นทางกู้ภัยใน Google Maps (${routeCases.size} จุด เรียงตามความเร่งด่วน)")
        }

        if (!state.isLoading && state.filteredCases.isEmpty() && state.errorMessage == null) {
            Text(
                text = "ยังไม่มีคำร้องขอความช่วยเหลือในหมวดนี้",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 4. รายการจุดเกิดเหตุเรียงตามลำดับความเร่งด่วน (Triage Priority สูงสุดอยู่บนสุด)
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(RescueTestTags.CASE_LIST),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = state.filteredCases,
                key = { it.rescueCase.id }
            ) { rescueCase ->
                RescueCasePlanCard(
                    rescueCase = rescueCase,
                    onUpdateStatus = onUpdateStatus
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * การ์ดแสดงรายละเอียดแต่ละจุดเกิดเหตุ พร้อมผลการวิเคราะห์อุปกรณ์กู้ภัยที่ต้องเตรียม
 * 17.1: ปุ่มโทรหาผู้ประสบภัย / ดูจุดบนแผนที่ / นำทาง
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RescueCasePlanCard(
    rescueCase: EnrichedRescueCase,
    onUpdateStatus: (String, RescueStatus) -> Unit
) {
    val context = LocalContext.current
    val case = rescueCase.rescueCase
    val victims = case.victims
    val triage = rescueCase.triage
    val status = case.statusEnum

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(RescueTestTags.caseCardTag(case.id))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // แถบแสดงระดับความฉุกเฉิน (Triage Badge) และสถานะ
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            color = if (status == RescueStatus.RESCUED) Color.Gray else Color(triage.priority.colorHex),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag(RescueTestTags.priorityBadgeTag(case.id))
                ) {
                    Text(
                        text = "${triage.priority.labelTh} (คะแนน: ${triage.score})",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "สถานะ: ${status.labelTh}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            // ข้อมูลพิกัด เบอร์ติดต่อ และระดับน้ำ
            Text(
                text = "สถานที่: ${case.addressOrLandmark}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "โทร: ${case.contactPhone} • แจ้งเมื่อ ${formatReportedAt(case.reportedAt)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "พิกัด: %.5f, %.5f (%s)".format(
                    Locale.US,
                    case.latitude,
                    case.longitude,
                    if (case.locationFromGps) "จาก GPS" else "กรอกเอง"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "ระดับน้ำ: " + if (case.waterLevelCm > 0) "ประมาณ ${case.waterLevelCm} ซม." else "ไม่ระบุ",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (case.waterLevelCm >= 150) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )

            // ปุ่มติดต่อ / แผนที่ / นำทาง
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactActionButton(
                    text = "📞 โทร",
                    onClick = { ExternalApps.dial(context, case.contactPhone) },
                    modifier = Modifier.testTag(RescueTestTags.callButtonTag(case.id))
                )
                CompactActionButton(
                    text = "🗺️ แผนที่",
                    enabled = case.hasCoordinates,
                    onClick = { ExternalApps.showOnMap(context, case.latitude, case.longitude) },
                    modifier = Modifier.testTag(RescueTestTags.mapButtonTag(case.id))
                )
                CompactActionButton(
                    text = "🧭 นำทาง",
                    enabled = case.hasCoordinates,
                    onClick = { ExternalApps.navigateTo(context, case.latitude, case.longitude) }
                )
            }

            HorizontalDivider()

            // รายละเอียดผู้ประสบภัยแต่ละคนในจุดนี้
            Text(
                text = "ข้อมูลผู้ประสบภัยในจุดนี้ (${victims.size} คน):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            victims.forEach { person ->
                val conditions = buildList {
                    if (person.bedridden) add("ผู้ป่วยติดเตียง")
                    if (person.cannotSelfHelp) add("ช่วยเหลือตัวเองไม่ได้")
                    if (person.chronicDisease.isNotBlank()) add("โรค: ${person.chronicDisease}")
                }
                val conditionText = if (conditions.isEmpty()) "สุขภาพทั่วไปแข็งแรง" else conditions.joinToString(", ")
                Text(
                    text = "• ${person.fullName} (เพศ${person.genderEnum.labelTh}, ${person.age} ปี) -> $conditionText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (person.bedridden || person.cannotSelfHelp) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            // แผนการจัดเตรียมอุปกรณ์กู้ภัยที่ระบบวิเคราะห์ให้
            Text(
                text = "อุปกรณ์และทรัพยากรที่ทีมกู้ภัยต้องเตรียม:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                triage.recommendedEquipment.forEach { item ->
                    AssistChip(
                        onClick = {},
                        label = { Text(item) }
                    )
                }
            }

            // ปุ่มอัปเดตสถานะการปฏิบัติงานของทีมกู้ภัย (เครื่องอื่นเห็นทันที)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RescueStatus.entries.forEach { statusOption ->
                    FilterChip(
                        selected = status == statusOption,
                        onClick = { onUpdateStatus(case.id, statusOption) },
                        label = { Text(statusOption.labelTh) }
                    )
                }
            }
        }
    }
}

private fun formatReportedAt(millis: Long): String =
    if (millis <= 0L) "-" else SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(millis)) + " น."


// ===== ส่วนประกอบ UI ที่ใช้ซ้ำ =====

/** ปุ่มแคปซูลสำหรับสลับโหมด (ผู้ประสบภัย / ทีมกู้ภัย) */
@Composable
fun ModePill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(
                if (selected) Color.White else Color.Transparent,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = if (selected) NavyDeep else Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
    }
}

/** ป้ายบอกว่าเครื่องนี้เชื่อมต่อ Firebase อยู่หรือไม่ */
@Composable
fun ConnectionBadge(isOnline: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(RescueTestTags.CONNECTION_BADGE)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(if (isOnline) Color(0xFF69F0AE) else Color(0xFFFF8A80), CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isOnline) "ออนไลน์" else "ออฟไลน์",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** ปุ่มขนาดเล็กในการ์ดเคส */
@Composable
private fun CompactActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = modifier
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** หัวข้อแต่ละส่วนของฟอร์ม: ป้ายตัวเลขสีส้ม + ข้อความตัวหนา */
@Composable
fun SectionHeader(number: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .background(LifeJacket, RoundedCornerShape(10.dp))
        ) {
            Text(number, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NavyDeep
        )
    }
}

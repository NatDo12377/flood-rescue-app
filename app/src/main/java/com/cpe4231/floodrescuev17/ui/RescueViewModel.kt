package com.cpe4231.floodrescuev17.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cpe4231.floodrescuev17.data.location.GpsUnavailableException
import com.cpe4231.floodrescuev17.data.location.LocationProvider
import com.cpe4231.floodrescuev17.data.model.Gender
import com.cpe4231.floodrescuev17.data.model.RescueCase
import com.cpe4231.floodrescuev17.data.model.RescueStatus
import com.cpe4231.floodrescuev17.data.model.VictimPerson
import com.cpe4231.floodrescuev17.data.model.statusEnum
import com.cpe4231.floodrescuev17.data.repository.EnrichedRescueCase
import com.cpe4231.floodrescuev17.data.repository.RescueRepository
import com.cpe4231.floodrescuev17.data.repository.SubmitOutcome
import com.cpe4231.floodrescuev17.domain.TriagePriority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

enum class AppMode(val titleTh: String) {
    VICTIM_FORM("แจ้งขอความช่วยเหลือ (ผู้ประสบภัย)"),
    RESCUE_DASHBOARD("ศูนย์วางแผนกู้ภัย (ทีมช่วยเหลือ)")
}

/**
 * ข้อมูลผู้ประสบภัยแต่ละคนที่กำลังกรอกในฟอร์ม (ก่อนส่งขึ้น Firebase)
 */
@Immutable
data class DraftVictimItem(
    val tempId: Long = System.nanoTime(),
    val fullName: String,
    val gender: Gender,
    val age: Int,
    val chronicDisease: String,
    val isBedridden: Boolean,
    val cannotSelfHelp: Boolean
)

/**
 * State สำหรับฟอร์มฝั่งผู้ประสบภัย
 */
@Immutable
data class VictimFormUiState(
    val addressOrLandmark: String = "",
    val contactPhone: String = "",
    val latitudeText: String = "",
    val longitudeText: String = "",
    // GPS
    val locationFromGps: Boolean = false,
    val isLocating: Boolean = false,
    val gpsStatusText: String? = null,
    val gpsStatusIsError: Boolean = false,
    // ระดับน้ำ (ซม.) เว้นว่าง = ไม่ทราบ
    val waterLevelText: String = "",
    // ฟิลด์สำหรับเพิ่มรายชื่อผู้ประสบภัยรายบุคคล
    val draftName: String = "",
    val draftGender: Gender = Gender.MALE,
    val draftAgeText: String = "",
    val draftDisease: String = "",
    val draftIsBedridden: Boolean = false,
    val draftCannotSelfHelp: Boolean = false,
    // รายชื่อสมาชิกในจุดเดียวกันที่เพิ่มไว้ในรายการชั่วคราว
    val addedVictims: List<DraftVictimItem> = emptyList(),
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * State สรุปภาพรวมและรายการเคสสำหรับฝั่งทีมกู้ภัย
 * ตัวเลขสรุปนับเฉพาะเคสที่ยังไม่ได้ช่วยเหลือสำเร็จ (งานที่ยังต้องวางแผน)
 */
@Immutable
data class RescueDashboardUiState(
    val isLoading: Boolean = true,
    val isOnline: Boolean = false,
    val errorMessage: String? = null,
    val allCases: List<EnrichedRescueCase> = emptyList(),
    val filteredCases: List<EnrichedRescueCase> = emptyList(),
    val selectedPriorityFilter: TriagePriority? = null, // null = แสดงทั้งหมด
    val activeLocations: Int = 0,
    val activeVictimsCount: Int = 0,
    val activeBedriddenCount: Int = 0,
    val activeCannotSelfHelpCount: Int = 0,
    val criticalCasesCount: Int = 0
)

/** สถานะการโหลดรายการเคสจาก Firebase */
private sealed interface CasesLoad {
    data object Loading : CasesLoad
    data class Loaded(val cases: List<EnrichedRescueCase>) : CasesLoad
    data class Failed(val message: String) : CasesLoad
}

class RescueViewModel(
    private val repository: RescueRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _currentMode = MutableStateFlow(AppMode.VICTIM_FORM)
    val currentMode: StateFlow<AppMode> = _currentMode

    private val _formState = MutableStateFlow(VictimFormUiState())
    val formState: StateFlow<VictimFormUiState> = _formState

    private val _selectedPriorityFilter = MutableStateFlow<TriagePriority?>(null)
    private val _dashboardActionError = MutableStateFlow<String?>(null)

    private val casesLoad: Flow<CasesLoad> = repository.prioritizedRescueCases
        .map<List<EnrichedRescueCase>, CasesLoad> { CasesLoad.Loaded(it) }
        .onStart { emit(CasesLoad.Loading) }
        .catch { error -> emit(CasesLoad.Failed(error.toThaiFirebaseMessage())) }

    /**
     * รวมข้อมูล Real-time จาก Firebase + ตัวกรอง + สถานะการเชื่อมต่อ
     * และคำนวณสถิติภาพรวมสำหรับวางแผนกู้ภัยอัตโนมัติ
     */
    val dashboardState: StateFlow<RescueDashboardUiState> = combine(
        casesLoad,
        _selectedPriorityFilter,
        repository.isConnected,
        _dashboardActionError
    ) { load, filter, online, actionError ->
        val cases = (load as? CasesLoad.Loaded)?.cases.orEmpty()
        val active = cases.filter { it.rescueCase.statusEnum != RescueStatus.RESCUED }
        RescueDashboardUiState(
            isLoading = load is CasesLoad.Loading,
            isOnline = online,
            errorMessage = actionError ?: (load as? CasesLoad.Failed)?.message,
            allCases = cases,
            filteredCases = if (filter == null) cases else cases.filter { it.triage.priority == filter },
            selectedPriorityFilter = filter,
            activeLocations = active.size,
            activeVictimsCount = active.sumOf { it.triage.totalPeople },
            activeBedriddenCount = active.sumOf { it.triage.bedriddenCount },
            activeCannotSelfHelpCount = active.sumOf { it.triage.cannotSelfHelpCount },
            criticalCasesCount = active.count { it.triage.priority == TriagePriority.CRITICAL }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RescueDashboardUiState()
    )

    // --- Actions สำหรับสลับโหมด ---
    fun switchMode(mode: AppMode) {
        _currentMode.value = mode
    }

    // --- Actions สำหรับฟอร์มผู้ประสบภัย ---
    fun updateLocationInfo(
        address: String? = null,
        phone: String? = null,
        lat: String? = null,
        lng: String? = null
    ) {
        val coordinatesEditedByHand = lat != null || lng != null
        _formState.update { state ->
            state.copy(
                addressOrLandmark = address ?: state.addressOrLandmark,
                contactPhone = phone ?: state.contactPhone,
                latitudeText = lat ?: state.latitudeText,
                longitudeText = lng ?: state.longitudeText,
                // แก้พิกัดเองแล้ว ถือว่าไม่ใช่พิกัดจาก GPS อีกต่อไป
                locationFromGps = state.locationFromGps && !coordinatesEditedByHand,
                gpsStatusText = if (coordinatesEditedByHand) null else state.gpsStatusText,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasPermission()

    /** ผลจากหน้าต่างขอสิทธิ์ตำแหน่งของระบบ */
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            fetchGpsLocation()
        } else {
            _formState.update {
                it.copy(
                    gpsStatusText = "ไม่ได้รับอนุญาตให้ใช้ตำแหน่ง — กรอกละติจูด/ลองจิจูดเองได้",
                    gpsStatusIsError = true
                )
            }
        }
    }

    /** อ่านพิกัดจริงจาก GPS แล้วเติมลงช่องละติจูด/ลองจิจูด */
    fun fetchGpsLocation() {
        if (_formState.value.isLocating) return
        _formState.update {
            it.copy(
                isLocating = true,
                gpsStatusText = "กำลังค้นหาตำแหน่งจาก GPS...",
                gpsStatusIsError = false,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            try {
                val fix = locationProvider.currentFix()
                _formState.update {
                    it.copy(
                        latitudeText = String.format(Locale.US, "%.6f", fix.latitude),
                        longitudeText = String.format(Locale.US, "%.6f", fix.longitude),
                        locationFromGps = true,
                        gpsStatusText = "ได้ตำแหน่งจาก GPS แล้ว (คลาดเคลื่อนประมาณ ±${fix.accuracyMeters.roundToInt()} ม.)",
                        gpsStatusIsError = false
                    )
                }
            } catch (e: GpsUnavailableException) {
                _formState.update { it.copy(gpsStatusText = e.message, gpsStatusIsError = true) }
            } finally {
                _formState.update { it.copy(isLocating = false) }
            }
        }
    }

    /** รับเฉพาะตัวเลข (ซม.) */
    fun updateWaterLevel(text: String) {
        _formState.update {
            it.copy(
                waterLevelText = text.filter(Char::isDigit).take(4),
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun updateDraftPerson(
        name: String? = null,
        gender: Gender? = null,
        ageText: String? = null,
        disease: String? = null,
        isBedridden: Boolean? = null,
        cannotSelfHelp: Boolean? = null
    ) {
        _formState.update { state ->
            state.copy(
                draftName = name ?: state.draftName,
                draftGender = gender ?: state.draftGender,
                draftAgeText = ageText ?: state.draftAgeText,
                draftDisease = disease ?: state.draftDisease,
                draftIsBedridden = isBedridden ?: state.draftIsBedridden,
                draftCannotSelfHelp = cannotSelfHelp ?: state.draftCannotSelfHelp,
                errorMessage = null
            )
        }
    }

    fun addPersonToDraftList() {
        val current = _formState.value
        val age = current.draftAgeText.trim().toIntOrNull()
        if (current.draftName.isBlank()) {
            _formState.update { it.copy(errorMessage = "กรุณาระบุชื่อหรือชื่อเรียกของผู้ประสบภัย") }
            return
        }
        if (age == null || age < 0 || age > 120) {
            _formState.update { it.copy(errorMessage = "กรุณาระบุอายุเป็นตัวเลขที่ถูกต้อง (0-120 ปี)") }
            return
        }

        val newPerson = DraftVictimItem(
            fullName = current.draftName.trim(),
            gender = current.draftGender,
            age = age,
            chronicDisease = current.draftDisease.trim(),
            isBedridden = current.draftIsBedridden,
            cannotSelfHelp = current.draftCannotSelfHelp
        )

        _formState.update { state ->
            state.copy(
                addedVictims = state.addedVictims + newPerson,
                // ล้างค่าช่องกรอกรายบุคคลเพื่อพร้อมเพิ่มคนถัดไปทันที
                draftName = "",
                draftAgeText = "",
                draftDisease = "",
                draftIsBedridden = false,
                draftCannotSelfHelp = false,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun removePersonFromDraftList(tempId: Long) {
        _formState.update { state ->
            state.copy(addedVictims = state.addedVictims.filterNot { it.tempId == tempId })
        }
    }

    fun submitRescueRequest() {
        val current = _formState.value
        if (current.isSubmitting) return

        val latitude = current.latitudeText.trim().toDoubleOrNull()
        val longitude = current.longitudeText.trim().toDoubleOrNull()
        val waterLevel = current.waterLevelText.trim().ifEmpty { "0" }.toIntOrNull()

        val error = when {
            current.addressOrLandmark.isBlank() || current.contactPhone.isBlank() ->
                "กรุณากรอกที่อยู่/จุดสังเกต และเบอร์โทรศัพท์ติดต่อ"
            current.contactPhone.count(Char::isDigit) < 9 ->
                "เบอร์โทรศัพท์ต้องมีอย่างน้อย 9 หลัก"
            latitude == null || longitude == null ->
                "กรุณากดปุ่ม GPS หรือกรอกละติจูด/ลองจิจูดให้ครบ"
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0 || (latitude == 0.0 && longitude == 0.0) ->
                "พิกัดไม่ถูกต้อง (ละติจูด -90 ถึง 90, ลองจิจูด -180 ถึง 180)"
            waterLevel == null || waterLevel > 1000 ->
                "ระดับน้ำต้องเป็นตัวเลข 0-1000 ซม."
            current.addedVictims.isEmpty() ->
                "กรุณากดเพิ่มรายชื่อผู้ประสบภัยอย่างน้อย 1 คนในจุดนี้"
            else -> null
        }
        if (error != null) {
            _formState.update { it.copy(errorMessage = error, successMessage = null) }
            return
        }

        val rescueCase = RescueCase(
            addressOrLandmark = current.addressOrLandmark.trim(),
            latitude = latitude!!,
            longitude = longitude!!,
            locationFromGps = current.locationFromGps,
            contactPhone = current.contactPhone.trim(),
            waterLevelCm = waterLevel!!,
            rescueStatus = RescueStatus.PENDING.name,
            reportedAt = System.currentTimeMillis(),
            victims = current.addedVictims.map { draft ->
                VictimPerson(
                    fullName = draft.fullName,
                    gender = draft.gender.name,
                    age = draft.age,
                    chronicDisease = draft.chronicDisease,
                    bedridden = draft.isBedridden,
                    cannotSelfHelp = draft.cannotSelfHelp
                )
            }
        )

        _formState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            try {
                val outcome = repository.submitRescueRequest(rescueCase)
                // รีเซ็ตฟอร์มและแจ้งผลการส่ง
                _formState.value = VictimFormUiState(
                    successMessage = when (outcome) {
                        SubmitOutcome.CONFIRMED ->
                            "ส่งคำร้องขอความช่วยเหลือสำเร็จ! ทีมกู้ภัยเห็นข้อมูลของคุณแล้ว"
                        SubmitOutcome.QUEUED_OFFLINE ->
                            "บันทึกคำร้องไว้ในเครื่องแล้ว แต่ยังไม่มีสัญญาณ — แอปจะส่งให้ทีมกู้ภัยอัตโนมัติเมื่อกลับมาออนไลน์ (อย่าปิดแอป)"
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _formState.update {
                    it.copy(isSubmitting = false, errorMessage = e.toThaiFirebaseMessage())
                }
            }
        }
    }

    // --- Actions สำหรับฝั่งทีมกู้ภัย ---
    fun setPriorityFilter(priority: TriagePriority?) {
        _selectedPriorityFilter.value = priority
    }

    fun updateCaseStatus(caseId: String, newStatus: RescueStatus) {
        viewModelScope.launch {
            try {
                repository.updateStatus(caseId, newStatus)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dashboardActionError.value = "อัปเดตสถานะไม่สำเร็จ: ${e.toThaiFirebaseMessage()}"
            }
        }
    }

    fun dismissDashboardError() {
        _dashboardActionError.value = null
    }
}

/** แปลง error จาก Firebase เป็นข้อความภาษาไทยที่บอกวิธีแก้ */
private fun Throwable.toThaiFirebaseMessage(): String {
    val raw = message.orEmpty()
    return if (raw.contains("permission", ignoreCase = true)) {
        "Firebase ไม่อนุญาต (Permission denied) — ตั้ง Rules ของ Realtime Database ให้อ่าน/เขียน rescue_cases ได้"
    } else {
        "ติดต่อ Firebase ไม่สำเร็จ: ${raw.ifBlank { javaClass.simpleName }}"
    }
}

/**
 * ViewModelProvider.Factory สำหรับสร้าง RescueViewModel โดยไม่ต้องพึ่งพา DI Framework
 */
class RescueViewModelFactory(
    private val repository: RescueRepository,
    private val locationProvider: LocationProvider
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RescueViewModel::class.java)) {
            return RescueViewModel(repository, locationProvider) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

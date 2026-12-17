package com.cpe4231.floodrescuev17.data.repository

import com.cpe4231.floodrescuev17.data.awaitResult
import com.cpe4231.floodrescuev17.data.model.RescueCase
import com.cpe4231.floodrescuev17.data.model.RescueStatus
import com.cpe4231.floodrescuev17.data.model.statusEnum
import com.cpe4231.floodrescuev17.domain.TriageAssessment
import com.cpe4231.floodrescuev17.domain.TriageCalculator
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

// โมเดลที่รวมข้อมูลจาก Firebase และผลการวิเคราะห์ Triage เข้าด้วยกันสำหรับแสดงผลบน UI
data class EnrichedRescueCase(
    val rescueCase: RescueCase,
    val triage: TriageAssessment
)

/** ผลการส่งคำร้อง */
enum class SubmitOutcome {
    /** เซิร์ฟเวอร์ Firebase ยืนยันว่าบันทึกแล้ว */
    CONFIRMED,
    /** ยังไม่มีสัญญาณ: เก็บไว้ในเครื่องและจะส่งอัตโนมัติเมื่อออนไลน์ */
    QUEUED_OFFLINE
}

class RescueRepository(private val database: FirebaseDatabase) {

    private val casesRef = database.getReference(CASES_PATH)

    /**
     * ฟังข้อมูลทุกเคสแบบ Real-time จาก Firebase (เครื่องทีมกู้ภัยเห็นทันทีที่ผู้ประสบภัยส่ง)
     * คำนวณ Triage แล้วเรียง: เคสที่ช่วยเหลือสำเร็จแล้วไว้ล่างสุด ที่เหลือเรียงจากวิกฤตที่สุด
     */
    val prioritizedRescueCases: Flow<List<EnrichedRescueCase>> =
        observeCases().map { cases ->
            cases.map { rescueCase ->
                EnrichedRescueCase(
                    rescueCase = rescueCase,
                    triage = TriageCalculator.evaluate(rescueCase.victims, rescueCase.waterLevelCm)
                )
            }.sortedWith(
                compareBy<EnrichedRescueCase> { it.rescueCase.statusEnum == RescueStatus.RESCUED }
                    .thenByDescending { it.triage.priority.level }
                    .thenByDescending { it.triage.score }
            )
        }

    /** true = เครื่องนี้เชื่อมต่อกับเซิร์ฟเวอร์ Firebase อยู่ */
    val isConnected: Flow<Boolean> = callbackFlow {
        val connectedRef = database.getReference(".info/connected")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.value == true)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        connectedRef.addValueEventListener(listener)
        awaitClose { connectedRef.removeEventListener(listener) }
    }

    private fun observeCases(): Flow<List<RescueCase>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val cases = snapshot.children.mapNotNull { child ->
                    // ข้าม node ที่รูปแบบข้อมูลไม่ตรง แทนที่จะทำให้ทั้งรายการพัง
                    runCatching { child.getValue(RescueCase::class.java) }
                        .getOrNull()
                        ?.apply { id = child.key.orEmpty() }
                }
                trySend(cases)
            }

            override fun onCancelled(error: DatabaseError) {
                // เช่น Permission denied จาก Rules -> ส่งต่อให้ ViewModel แสดงข้อความ
                close(error.toException())
            }
        }
        casesRef.addValueEventListener(listener)
        awaitClose { casesRef.removeEventListener(listener) }
    }

    /**
     * ส่งคำร้องใหม่ขึ้น Firebase
     * ถ้าเซิร์ฟเวอร์ไม่ตอบใน 10 วินาที (ไม่มีสัญญาณ) ข้อมูลยังอยู่ในคิวของ Firebase และจะส่งเองภายหลัง
     * ถ้าถูกปฏิเสธ (เช่น Rules ไม่อนุญาต) จะ throw DatabaseException
     */
    suspend fun submitRescueRequest(rescueCase: RescueCase): SubmitOutcome {
        val writeTask = casesRef.push().setValue(rescueCase)
        val confirmed = withTimeoutOrNull(SERVER_CONFIRM_TIMEOUT_MS) {
            writeTask.awaitResult()
            true
        }
        return if (confirmed == true) SubmitOutcome.CONFIRMED else SubmitOutcome.QUEUED_OFFLINE
    }

    /** ทีมกู้ภัยอัปเดตสถานะ: เครื่องผู้ประสบภัยและทีมอื่นเห็นทันที */
    suspend fun updateStatus(caseId: String, status: RescueStatus) {
        val writeTask = casesRef.child(caseId).child("rescueStatus").setValue(status.name)
        withTimeoutOrNull(SERVER_CONFIRM_TIMEOUT_MS) { writeTask.awaitResult() }
    }

    companion object {
        const val CASES_PATH = "rescue_cases"
        private const val SERVER_CONFIRM_TIMEOUT_MS = 10_000L
    }
}

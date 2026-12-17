package com.cpe4231.floodrescuev17.data.model

import com.google.firebase.database.Exclude
import com.google.firebase.database.IgnoreExtraProperties

enum class Gender(val labelTh: String) {
    MALE("ชาย"),
    FEMALE("หญิง"),
    OTHER("อื่นๆ")
}

enum class RescueStatus(val labelTh: String) {
    PENDING("รอการช่วยเหลือ"),
    IN_PROGRESS("กำลังเข้าช่วยเหลือ"),
    RESCUED("ช่วยเหลือสำเร็จแล้ว")
}

/*
 * โครงสร้างข้อมูลบน Firebase Realtime Database (แทนตาราง Room ของงาน 15.1)
 *
 * rescue_cases/
 *   {pushId}/                      <- 1 จุดเกิดเหตุ (เดิมคือตาราง rescue_locations)
 *     addressOrLandmark, latitude, longitude, locationFromGps,
 *     contactPhone, waterLevelCm, rescueStatus, reportedAt
 *     victims/                     <- ผู้ประสบภัยหลายคนในจุดเดียวกัน (เดิมคือตาราง victim_persons)
 *       0/ { fullName, gender, age, chronicDisease, bedridden, cannotSelfHelp }
 *
 * Firebase แปลงข้อมูลเป็นคลาสด้วย reflection จึงต้องมี constructor ว่าง และ setter
 * -> ใช้ var และกำหนดค่าเริ่มต้นให้ทุกฟิลด์ / เก็บ enum เป็น String (ชื่อ enum)
 */

/** ผู้ประสบภัยรายบุคคล */
@IgnoreExtraProperties
data class VictimPerson(
    var fullName: String = "",
    var gender: String = Gender.MALE.name,
    var age: Int = 0,
    var chronicDisease: String = "",
    var bedridden: Boolean = false, // ผู้ป่วยติดเตียง
    var cannotSelfHelp: Boolean = false // ไม่สามารถช่วยเหลือตัวเองได้
)

/** 1 คำร้องขอความช่วยเหลือ = 1 จุดพิกัด + รายชื่อผู้ประสบภัยในจุดนั้น */
@IgnoreExtraProperties
data class RescueCase(
    // key ของ node บน Firebase (ไม่บันทึกซ้ำลงในข้อมูล)
    @get:Exclude @set:Exclude var id: String = "",
    var addressOrLandmark: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var locationFromGps: Boolean = false,
    var contactPhone: String = "",
    var waterLevelCm: Int = 0, // 0 = ไม่ระบุ
    var rescueStatus: String = RescueStatus.PENDING.name,
    var reportedAt: Long = 0L,
    var victims: List<VictimPerson> = emptyList()
)

// ใช้ extension แทนเมธอดในคลาส เพื่อไม่ให้ Firebase บันทึกค่าเหล่านี้ลงฐานข้อมูล
val VictimPerson.genderEnum: Gender
    get() = Gender.entries.firstOrNull { it.name == gender } ?: Gender.OTHER

val RescueCase.statusEnum: RescueStatus
    get() = RescueStatus.entries.firstOrNull { it.name == rescueStatus } ?: RescueStatus.PENDING

val RescueCase.hasCoordinates: Boolean
    get() = latitude != 0.0 || longitude != 0.0

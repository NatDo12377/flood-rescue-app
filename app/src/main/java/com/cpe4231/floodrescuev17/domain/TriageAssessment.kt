package com.cpe4231.floodrescuev17.domain

import com.cpe4231.floodrescuev17.data.model.VictimPerson

// ระดับความเร่งด่วนในการกู้ภัย (เรียงตามลำดับความสำคัญ)
enum class TriagePriority(val level: Int, val labelTh: String, val colorHex: Long) {
    CRITICAL(4, "วิกฤตสีแดง (ด่วนที่สุด)", 0xFFD32F2F),
    HIGH(3, "เร่งด่วนสีส้ม", 0xFFF57C00),
    MEDIUM(2, "เฝ้าระวังสีเหลือง", 0xFFFBC02D),
    NORMAL(1, "ทั่วไปสีเขียว", 0xFF388E3C)
}

/** ปุ่มลัดเลือกระดับน้ำ ให้ผู้ประสบภัยที่ไม่ทราบตัวเลขเลือกจากส่วนของร่างกายได้ */
enum class WaterLevelPreset(val labelTh: String, val cm: Int) {
    ANKLE("ข้อเท้า", 10),
    KNEE("เข่า", 50),
    WAIST("เอว", 100),
    CHEST("หน้าอก", 130),
    OVER_HEAD("มิดศีรษะ", 180),
    ROOF("ถึงหลังคา", 300)
}

// ผลลัพธ์การวิเคราะห์เพื่อวางแผนกู้ภัยในแต่ละจุด
data class TriageAssessment(
    val priority: TriagePriority,
    val score: Int,
    val totalPeople: Int,
    val bedriddenCount: Int,
    val cannotSelfHelpCount: Int,
    val vulnerableAgeCount: Int, // เด็กเล็ก (<= 5 ปี) หรือผู้สูงอายุ (>= 60 ปี)
    val chronicDiseaseCount: Int,
    val waterLevelCm: Int,
    val recommendedEquipment: List<String>
)

object TriageCalculator {
    /** น้ำสูงระดับนี้ขึ้นไป อย่างน้อยต้องเป็น "เร่งด่วนสีส้ม" */
    const val DEEP_WATER_CM = 150
    /** น้ำสูงระดับนี้ขึ้นไป อย่างน้อยต้องเป็น "เฝ้าระวังสีเหลือง" และต้องใช้เรือ */
    const val BOAT_WATER_CM = 100

    /**
     * คำนวณความเร่งด่วนและอุปกรณ์ที่ต้องเตรียม จากรายชื่อผู้ประสบภัยและระดับน้ำ ณ จุดนั้น
     */
    fun evaluate(victims: List<VictimPerson>, waterLevelCm: Int = 0): TriageAssessment {
        val water = waterLevelCm.coerceIn(0, 1000)
        val bedriddenCount = victims.count { it.bedridden }
        val cannotSelfHelpCount = victims.count { it.cannotSelfHelp }
        val vulnerableAgeCount = victims.count { it.age <= 5 || it.age >= 60 }
        val chronicDiseaseCount = victims.count { it.chronicDisease.isNotBlank() }

        // คะแนนความเร่งด่วน (Weight Scoring) + คะแนนระดับน้ำ (สูงสุด 150 คะแนนที่ 300 ซม.)
        val score = (bedriddenCount * 100) +
            (cannotSelfHelpCount * 70) +
            (chronicDiseaseCount * 40) +
            (vulnerableAgeCount * 25) +
            (victims.size * 5) +
            (minOf(water, 300) / 2)

        // ระดับจากสภาพของคนในจุดนั้น (เหมือนงาน 15.1)
        val peoplePriority = when {
            bedriddenCount >= 1 || cannotSelfHelpCount >= 1 -> TriagePriority.CRITICAL
            chronicDiseaseCount >= 1 || vulnerableAgeCount >= 2 -> TriagePriority.HIGH
            vulnerableAgeCount == 1 || victims.size >= 4 -> TriagePriority.MEDIUM
            else -> TriagePriority.NORMAL
        }
        // 17.1: น้ำยิ่งสูง ความเร่งด่วนขั้นต่ำยิ่งสูง
        val waterPriority = when {
            water >= DEEP_WATER_CM -> TriagePriority.HIGH
            water >= BOAT_WATER_CM -> TriagePriority.MEDIUM
            else -> TriagePriority.NORMAL
        }
        val priority = if (waterPriority.level > peoplePriority.level) waterPriority else peoplePriority

        // วิเคราะห์อุปกรณ์และทรัพยากรที่ทีมกู้ภัยต้องเตรียม
        val equipment = mutableListOf<String>()
        if (victims.isEmpty()) {
            equipment.add("เสื้อชูชีพมาตรฐาน")
        } else {
            equipment.add("เสื้อชูชีพ ${victims.size} ตัว")
            equipment.add("น้ำดื่มและอาหารยังชีพ")
        }
        if (water >= BOAT_WATER_CM) {
            equipment.add("เรือท้องแบน/เรือยาง (น้ำสูงประมาณ $water ซม.)")
        }
        if (water >= DEEP_WATER_CM) {
            equipment.add("เชือกกู้ภัยและห่วงชูชีพ (น้ำลึก)")
        }
        if (bedriddenCount >= 1) {
            equipment.add("เปลสนามเคลื่อนย้ายผู้ป่วยติดเตียง ($bedriddenCount เตียง)")
            equipment.add("ทีมแพทย์ฉุกเฉิน / เรือท้องแบนขนาดใหญ่")
        } else if (cannotSelfHelpCount >= 1) {
            equipment.add("อุปกรณ์พยุงตัวและเจ้าหน้าที่ช่วยพยุง ($cannotSelfHelpCount คน)")
        }
        if (chronicDiseaseCount >= 1) {
            val diseases = victims.mapNotNull { it.chronicDisease.trim().takeIf(String::isNotBlank) }.distinct()
            equipment.add("เวชภัณฑ์/ยาประจำตัว (${diseases.joinToString(", ")})")
        }
        if (victims.any { it.age <= 5 }) {
            equipment.add("ชูชีพเด็กเล็กและนม/อาหารเด็ก")
        }

        return TriageAssessment(
            priority = priority,
            score = score,
            totalPeople = victims.size,
            bedriddenCount = bedriddenCount,
            cannotSelfHelpCount = cannotSelfHelpCount,
            vulnerableAgeCount = vulnerableAgeCount,
            chronicDiseaseCount = chronicDiseaseCount,
            waterLevelCm = water,
            recommendedEquipment = equipment
        )
    }
}

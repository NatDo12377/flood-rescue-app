package com.cpe4231.floodrescuev17.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

/**
 * จุดเดียวที่สร้าง FirebaseDatabase ของแอป
 */
object FloodRescueFirebase {

    /**
     * เปิด offline persistence: ถ้าผู้ประสบภัยไม่มีสัญญาณ คำร้องจะถูกเก็บในเครื่อง
     * แล้วส่งขึ้น Firebase อัตโนมัติเมื่อกลับมาออนไลน์ (ต้องเรียกครั้งเดียวก่อนใช้งานอื่น จึงใช้ lazy)
     */
    val database: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance().apply { setPersistenceEnabled(true) }
    }

    /**
     * @return null ถ้าพร้อมใช้งาน หรือข้อความภาษาไทยบอกว่าตั้งค่าอะไรยังไม่ครบ
     */
    fun setupProblem(context: Context): String? {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return "ยังไม่พบไฟล์ google-services.json ของแอปนี้ (Firebase จึงยังไม่ถูกเริ่มต้น)"
        }
        return try {
            database
            null
        } catch (e: RuntimeException) {
            "เปิด Realtime Database ไม่ได้: ${e.message}"
        }
    }
}

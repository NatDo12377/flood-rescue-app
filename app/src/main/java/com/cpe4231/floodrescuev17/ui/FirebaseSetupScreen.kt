package com.cpe4231.floodrescuev17.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cpe4231.floodrescuev17.data.repository.RescueRepository
import com.cpe4231.floodrescuev17.ui.theme.NavyDeep

/**
 * แสดงเมื่อยังเชื่อม Firebase ไม่ได้ (เช่น ยังไม่ได้วาง google-services.json)
 * เพื่อให้แอปเปิดได้และบอกวิธีแก้ แทนการ crash
 */
@Composable
fun FirebaseSetupRequiredScreen(reason: String) {
    val packageName = LocalContext.current.packageName
    val steps = listOf(
        "เปิด Firebase console → โปรเจกต์ของกลุ่ม (เช่น cpe4231-413b9) → Project settings → Add app → Android",
        "Android package name: $packageName",
        "ดาวน์โหลด google-services.json แล้ววางในโฟลเดอร์ FloodRescueV17/app/",
        "Realtime Database → Rules: อนุญาตให้อ่าน/เขียน ${RescueRepository.CASES_PATH}",
        "Android Studio → File → Sync Project with Gradle Files แล้วกด Run ใหม่"
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "🌊 ยังเชื่อมต่อ Firebase ไม่ได้",
            style = MaterialTheme.typography.headlineSmall,
            color = NavyDeep
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = reason,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
        Text("วิธีตั้งค่า:", fontWeight = FontWeight.Bold)
        steps.forEachIndexed { index, step ->
            Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

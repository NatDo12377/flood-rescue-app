package com.cpe4231.floodrescuev17.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.cpe4231.floodrescuev17.data.awaitResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** พิกัดที่ได้จาก GPS */
data class GpsFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float
)

/** หาตำแหน่งไม่ได้ (ข้อความเป็นภาษาไทยพร้อมแสดงให้ผู้ใช้) */
class GpsUnavailableException(message: String) : Exception(message)

/**
 * อ่านตำแหน่งปัจจุบันของเครื่องด้วย FusedLocationProviderClient (Google Play services)
 */
class LocationProvider(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    /** อนุญาตอย่างน้อยตำแหน่งโดยประมาณ (COARSE) แล้วหรือยัง */
    fun hasPermission(): Boolean = LOCATION_PERMISSIONS.any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * ขอตำแหน่งใหม่แบบแม่นยำสูง ถ้าไม่ได้ใน 20 วินาทีจะใช้ตำแหน่งล่าสุดที่เครื่องจำไว้แทน
     * @throws GpsUnavailableException เมื่อไม่มีสิทธิ์ ปิด Location หรือหาตำแหน่งไม่ได้
     */
    @SuppressLint("MissingPermission") // ตรวจสิทธิ์ด้วย hasPermission() ก่อนเรียก API เสมอ
    suspend fun currentFix(): GpsFix {
        if (!hasPermission()) {
            throw GpsUnavailableException("ยังไม่ได้อนุญาตให้แอปเข้าถึงตำแหน่ง")
        }
        val location: Location? = try {
            val tokenSource = CancellationTokenSource()
            withTimeoutOrNull(GPS_TIMEOUT_MS) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                    .awaitResult(onCancel = tokenSource::cancel)
            } ?: client.lastLocation.awaitResult()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw GpsUnavailableException("ใช้งาน GPS ไม่ได้: ${e.message ?: e.javaClass.simpleName}")
        }

        location ?: throw GpsUnavailableException(
            "หาตำแหน่งไม่ได้ — เปิด Location/GPS ของเครื่องแล้วลองใหม่ หรือกรอกพิกัดเอง"
        )
        return GpsFix(location.latitude, location.longitude, location.accuracy)
    }

    companion object {
        val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        private const val GPS_TIMEOUT_MS = 20_000L
    }
}

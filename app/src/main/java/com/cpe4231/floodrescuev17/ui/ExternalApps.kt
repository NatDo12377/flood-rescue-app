package com.cpe4231.floodrescuev17.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

/**
 * เปิดแอปภายนอก: โทรศัพท์ และ Google Maps
 *
 * ใช้ Google Maps URLs (https://www.google.com/maps/...): ถ้าเครื่องมีแอป Google Maps จะเปิดในแอป
 * ถ้าไม่มีจะเปิดในเบราว์เซอร์แทน จึงไม่ต้องใช้ API key
 */
object ExternalApps {

    /** Google Maps URLs รองรับจุดแวะได้ 9 จุด + ปลายทาง 1 จุด (เบราว์เซอร์บนมือถือรับแค่ 3 จุดแวะ) */
    const val MAX_ROUTE_POINTS = 10

    /** เปิดหน้าโทรออกพร้อมเบอร์ (ACTION_DIAL ไม่ต้องขอสิทธิ์ CALL_PHONE ผู้ใช้กดโทรเอง) */
    fun dial(context: Context, phone: String) {
        val number = phone.filter { it.isDigit() || it == '+' }
        launch(
            context,
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)),
            "ไม่พบแอปโทรศัพท์ในเครื่องนี้"
        )
    }

    /** ปักหมุดพิกัดบน Google Maps */
    fun showOnMap(context: Context, latitude: Double, longitude: Double) {
        val uri = mapsUri("search")
            .appendQueryParameter("query", latLng(latitude, longitude))
            .build()
        launch(context, Intent(Intent.ACTION_VIEW, uri), MAPS_NOT_FOUND)
    }

    /** นำทางจากตำแหน่งปัจจุบันของทีมกู้ภัยไปยังจุดผู้ประสบภัย */
    fun navigateTo(context: Context, latitude: Double, longitude: Double) {
        val uri = mapsUri("dir")
            .appendQueryParameter("destination", latLng(latitude, longitude))
            .appendQueryParameter("dir_action", "navigate")
            .build()
        launch(context, Intent(Intent.ACTION_VIEW, uri), MAPS_NOT_FOUND)
    }

    /**
     * เปิดเส้นทางที่แวะทุกจุดตามลำดับที่ส่งมา (เรียงจากเร่งด่วนที่สุด)
     * จุดเริ่มต้นไม่ระบุ -> Google Maps ใช้ตำแหน่งปัจจุบันของเครื่องทีมกู้ภัย
     */
    fun openRescueRoute(context: Context, points: List<Pair<Double, Double>>) {
        val route = points.take(MAX_ROUTE_POINTS)
        if (route.isEmpty()) return
        val builder = mapsUri("dir")
            .appendQueryParameter("destination", latLng(route.last().first, route.last().second))
        if (route.size > 1) {
            builder.appendQueryParameter(
                "waypoints",
                route.dropLast(1).joinToString("|") { (lat, lng) -> latLng(lat, lng) }
            )
        }
        launch(context, Intent(Intent.ACTION_VIEW, builder.build()), MAPS_NOT_FOUND)
    }

    private fun mapsUri(action: String): Uri.Builder =
        Uri.parse("https://www.google.com/maps/$action/").buildUpon()
            .appendQueryParameter("api", "1")

    // ใช้ Locale.US เพื่อให้ทศนิยมเป็นจุดเสมอ (บางภาษาใช้จุลภาค)
    private fun latLng(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.6f,%.6f", latitude, longitude)

    private fun launch(context: Context, intent: Intent, notFoundMessage: String) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, notFoundMessage, Toast.LENGTH_LONG).show()
        }
    }

    private const val MAPS_NOT_FOUND = "ไม่พบแอปแผนที่หรือเบราว์เซอร์ในเครื่องนี้"
}

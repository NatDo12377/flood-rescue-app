package com.cpe4231.floodrescuev17.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// ใช้ธีมสว่างชุดเดียว (ไม่ใช้ Dynamic Color) เพื่อให้สีของแอปคงที่ทุกเครื่อง
private val OceanRescueColors = lightColorScheme(
    primary = NavyDeep,
    onPrimary = CardWhite,
    primaryContainer = NavyLight,
    onPrimaryContainer = NavyDeep,
    secondary = TealWave,
    onSecondary = CardWhite,
    secondaryContainer = TealLight,
    onSecondaryContainer = InkDark,
    tertiary = LifeJacket,
    onTertiary = CardWhite,
    tertiaryContainer = OrangeLight,
    onTertiaryContainer = InkDark,
    background = SkyMist,
    onBackground = InkDark,
    surface = SkyMist,
    onSurface = InkDark,
    surfaceVariant = CardWhite,
    onSurfaceVariant = InkSoft,
    surfaceContainerLow = CardWhite,
    surfaceContainer = CardWhite,
    surfaceContainerHigh = CardWhite,
    outline = OutlineGrey,
    error = AlertRed,
    errorContainer = ErrorPink,
    onErrorContainer = ErrorInk
)

// มุมโค้งมนมากขึ้น ให้หน้าตาต่างจากค่าเริ่มต้น
private val RoundShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun FloodRescueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OceanRescueColors,
        typography = Typography,
        shapes = RoundShapes,
        content = content
    )
}

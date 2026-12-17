package com.cpe4231.floodrescuev17.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.cpe4231.floodrescuev17.R

/**
 * ฟอนต์ภาษาไทย "Loma" (ชุดฟอนต์ TLWG / NECTEC, GPL + Font Exception)
 * มีไฟล์ตัวปกติและตัวหนาจริง จึงแสดงสระ/วรรณยุกต์ครบและเส้นไม่ขาด
 */
val LomaFamily = FontFamily(
    Font(R.font.loma_regular, FontWeight.Normal),
    Font(R.font.loma_regular, FontWeight.Medium),
    Font(R.font.loma_bold, FontWeight.SemiBold),
    Font(R.font.loma_bold, FontWeight.Bold),
    Font(R.font.loma_bold, FontWeight.ExtraBold)
)

// ระยะบรรทัดเผื่อสระบน-ล่างของภาษาไทยไม่ให้ถูกตัด
private val thaiLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun style(size: Int, weight: FontWeight): TextStyle = TextStyle(
    fontFamily = LomaFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.5f).sp,
    lineHeightStyle = thaiLineHeight
)

val Typography = Typography(
    displayLarge = style(52, FontWeight.Bold),
    displayMedium = style(42, FontWeight.Bold),
    displaySmall = style(34, FontWeight.Bold),
    headlineLarge = style(30, FontWeight.Bold),
    headlineMedium = style(26, FontWeight.Bold),
    headlineSmall = style(23, FontWeight.Bold),
    titleLarge = style(21, FontWeight.Bold),
    titleMedium = style(17, FontWeight.Bold),
    titleSmall = style(15, FontWeight.Bold),
    bodyLarge = style(16, FontWeight.Medium),
    bodyMedium = style(15, FontWeight.Medium),
    bodySmall = style(13, FontWeight.Medium),
    labelLarge = style(15, FontWeight.Bold),
    labelMedium = style(13, FontWeight.Bold),
    labelSmall = style(12, FontWeight.SemiBold)
)

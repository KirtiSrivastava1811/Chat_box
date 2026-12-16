package com.example.myapplicationto.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun style(size: Int, height: Int, weight: FontWeight, tracking: Double = 0.0) =
    TextStyle(fontSize = size.sp, lineHeight = height.sp, fontWeight = weight, letterSpacing = tracking.sp)

val Typography = Typography(
    headlineSmall = style(26, 33, FontWeight.Bold, -0.6),
    headlineMedium = style(30, 38, FontWeight.Bold, -0.7),
    titleLarge = style(22, 28, FontWeight.Bold, -0.35),
    titleMedium = style(17, 23, FontWeight.SemiBold, -0.15),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 21, FontWeight.Normal),
    bodySmall = style(12, 17, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 17, FontWeight.SemiBold)
)

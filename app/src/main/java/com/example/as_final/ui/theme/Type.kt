package com.example.as_final.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 大字版；全部用 sp，會跟著系統與 App 內的字體大小設定放大。
val Typography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black),
        headlineMedium = headlineMedium.copy(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontSize = 25.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold),
        bodyLarge = bodyLarge.copy(fontSize = 19.sp, lineHeight = 29.sp),
        bodyMedium = bodyMedium.copy(fontSize = 17.sp, lineHeight = 25.sp),
        labelLarge = labelLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    )
}

package com.example.as_final.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// 固定高對比淺色配色，不隨桌布變色，讓長者每次看到的畫面一致。
private val Scheme = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = GreenSoft,
    onPrimaryContainer = Green,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = GreenSoft,
    onSecondaryContainer = Green,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    // 對話框、選單、日期選擇器用的底色；不設會變成預設的淡紫色
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFFFFCF6),
    surfaceContainerHighest = Color(0xFFFBF6EC),
    surfaceVariant = Cream,
    onSurfaceVariant = Muted,
    outline = Color(0xFF8A938D),
    outlineVariant = Line,
    error = Danger,
)

@Composable
fun AS_FinalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        typography = Typography,
        shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp)),
        content = content,
    )
}

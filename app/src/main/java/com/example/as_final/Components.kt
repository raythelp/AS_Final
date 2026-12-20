@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.as_final

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.as_final.ui.theme.Danger
import com.example.as_final.ui.theme.DangerSoft
import com.example.as_final.ui.theme.Gold
import com.example.as_final.ui.theme.Green
import com.example.as_final.ui.theme.GreenSoft
import com.example.as_final.ui.theme.InfoBlue
import com.example.as_final.ui.theme.InfoSoft
import com.example.as_final.ui.theme.Line
import com.example.as_final.ui.theme.Muted
import com.example.as_final.ui.theme.TerraSoft
import com.example.as_final.ui.theme.Terracotta

/** 文字轉語音，由 MainActivity 提供；讓閱讀正式中文吃力的長者可以用聽的。 */
val LocalSpeak = staticCompositionLocalOf<(String) -> Unit> { {} }

/** 畫面底部的簡短提示（例如「已取消報名」），讓使用者知道按下去真的有反應。 */
val LocalToast = staticCompositionLocalOf<(String) -> Unit> { {} }

val pagePad = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp)

/* ---------- 版面元件 ---------- */

@Composable
fun Header(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            if (subtitle != null) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        action?.invoke()
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit, bg: Color = Color.White, tint: Color = Green) {
    Surface(shape = CircleShape, color = bg, shadowElevation = 2.dp, modifier = Modifier.size(52.dp)) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp)) }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
        action?.invoke()
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    border: Color = Line,
    bg: Color = Color.White,
    padding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val m = modifier.fillMaxWidth()
    val inner: @Composable () -> Unit = {
        Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
    if (onClick != null) Surface(onClick, m, shape = RoundedCornerShape(22.dp), color = bg, border = BorderStroke(1.dp, border), shadowElevation = 1.dp) { inner() }
    else Surface(m, shape = RoundedCornerShape(22.dp), color = bg, border = BorderStroke(1.dp, border), shadowElevation = 1.dp) { inner() }
}

@Composable
fun Pill(text: String, color: Color, icon: ImageVector? = null, bg: Color = color.copy(alpha = 0.12f)) {
    Surface(color = bg, contentColor = color, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)) }
            Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color = Green, bg: Color = GreenSoft, size: Dp = 48.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String?, trailing: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, if (value == null) Terracotta else Green, if (value == null) TerraSoft else GreenSoft, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
            Text(
                value ?: PENDING_TEXT,
                color = if (value == null) Terracotta else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (value == null) FontWeight.Bold else FontWeight.Medium,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun Note(text: String, icon: ImageVector? = null, color: Color = InfoBlue, bg: Color = InfoSoft) {
    Surface(color = bg, contentColor = color, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp)) {
            if (icon != null) { Icon(icon, null, Modifier.padding(top = 2.dp).size(22.dp)); Spacer(Modifier.width(10.dp)) }
            Text(text, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier.fillMaxWidth(), icon: ImageVector? = null, enabled: Boolean = true, color: Color = Green, onClick: () -> Unit) {
    Button(
        onClick, modifier.heightIn(min = 60.dp), enabled,
        shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = color),
    ) { ButtonContent(text, icon) }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier.fillMaxWidth(), icon: ImageVector? = null, enabled: Boolean = true, color: Color = Green, onClick: () -> Unit) {
    OutlinedButton(
        onClick, modifier.heightIn(min = 60.dp), enabled,
        shape = RoundedCornerShape(18.dp), border = BorderStroke(1.5.dp, if (enabled) color.copy(alpha = 0.6f) else Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) { ButtonContent(text, icon) }
}

@Composable
fun TonalButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick, modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { ButtonContent(text, icon) }
}

@Composable
private fun RowScope.ButtonContent(text: String, icon: ImageVector?) {
    if (icon != null) { Icon(icon, null, Modifier.size(24.dp)); Spacer(Modifier.width(8.dp)) }
    Text(text, textAlign = TextAlign.Center)
}

@Composable
fun SpeakButton(text: String, modifier: Modifier = Modifier) {
    val speak = LocalSpeak.current
    TonalButton("唸給我聽", Icons.AutoMirrored.Rounded.VolumeUp, modifier) { speak(text) }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(icon, size = 80.dp)
        Spacer(Modifier.size(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(text, color = Muted, textAlign = TextAlign.Center)
    }
}

/** 大塊可點選的選項（單選），整塊都能點。 */
@Composable
fun ChoiceCard(label: String, selected: Boolean, icon: ImageVector? = null, sub: String? = null, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    Surface(
        onClick = onClick, selected = selected, modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) GreenSoft else Color.White,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) Green else Line),
    ) {
        Row(Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, tint = Green, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                if (sub != null) Text(sub, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (selected) Icon(Icons.Rounded.CheckCircle, "已選擇", tint = Green, modifier = Modifier.size(28.dp))
        }
    }
}

/* ---------- 狀態外觀 ---------- */

fun statusColor(s: RegStatus) = when (s) {
    RegStatus.PENDING -> Terracotta
    RegStatus.CONFIRMED -> Green
    RegStatus.FULL -> Danger
    RegStatus.CANCELLED -> Muted
}

fun statusIcon(s: RegStatus) = when (s) {
    RegStatus.PENDING -> Icons.Rounded.HourglassTop
    RegStatus.CONFIRMED -> Icons.Rounded.CheckCircle
    RegStatus.FULL -> Icons.Rounded.Block
    RegStatus.CANCELLED -> Icons.Rounded.Cancel
}

@Composable
fun StatusPill(s: RegStatus) = Pill(s.label, statusColor(s), statusIcon(s))

fun reportIcon(t: ReportType) = when (t) {
    ReportType.ARRIVED -> Icons.Rounded.Flag
    ReportType.OK -> Icons.Rounded.ThumbUp
    ReportType.REST -> Icons.Rounded.Chair
    ReportType.LEAVE_EARLY -> Icons.AutoMirrored.Rounded.ExitToApp
    ReportType.LOST -> Icons.Rounded.PersonSearch
    ReportType.OTHER -> Icons.Rounded.SupportAgent
}

fun reportColors(t: ReportType): Pair<Color, Color> = when {
    t.urgent -> Danger to DangerSoft
    t.needsReply -> Terracotta to TerraSoft
    else -> Green to GreenSoft
}

/* ---------- 外部動作 ---------- */

fun dial(ctx: Context, phone: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
}

fun navigateTo(ctx: Context, place: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)))) }
}

fun notificationsOn(ctx: Context) = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

fun openNotifySettings(ctx: Context) {
    runCatching {
        ctx.startActivity(
            if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
        )
    }
}

@Composable
fun rememberCtx(): Context = LocalContext.current

fun speechFor(t: Trip): String = buildString {
    append("${t.name}。${fmtDate(t.start)}，在${t.meetPlace}集合，大約${t.returnTime}回來。")
    append(t.totalWalk?.let { "總共要走${it}分鐘，最長一段${t.longestWalk}分鐘。" } ?: "步行時間還有部分在確認中。")
    t.segments.forEachIndexed { i, s ->
        append("第${i + 1}段，從${s.from}到${s.to}，")
        append(s.walkMin?.let { "走${it}分鐘，" } ?: "步行時間尚待確認，")
        append("${s.seats ?: "座位尚待確認"}，${s.toilet ?: "廁所尚待確認"}。")
    }
    append(t.restPlan?.let { "如果走不完全程：$it" } ?: "走不完全程的安排目前還沒有，請先問帶隊者。")
}

/* ---------- 場景插圖（用畫的，不需要網路圖片） ---------- */

@Composable
fun SceneArt(scene: Scene, modifier: Modifier = Modifier, sunRise: Float = 1f) {
    Canvas(modifier) { drawScene(scene, sunRise) }
}

private fun DrawScope.drawScene(scene: Scene, sunRise: Float) {
    val w = size.width; val h = size.height
    val (skyTop, skyBottom) = when (scene) {
        Scene.PARK -> Color(0xFFB9E0EE) to Color(0xFFFFF1D9)
        Scene.MUSEUM -> Color(0xFFD9D3F0) to Color(0xFFFFE6D3)
        Scene.RIVER -> Color(0xFFA9D8F0) to Color(0xFFE9F6FA)
        Scene.TEMPLE -> Color(0xFFF6B98A) to Color(0xFFFFE9C9)
        Scene.FARM -> Color(0xFFC6E6F2) to Color(0xFFFFF6DA)
    }
    drawRect(Brush.verticalGradient(listOf(skyTop, skyBottom)))
    // 太陽（開場動畫會從地平線升起）
    val sunY = h * (0.95f - 0.62f * sunRise)
    drawCircle(Gold.copy(alpha = 0.18f), h * 0.22f, Offset(w * 0.76f, sunY))
    drawCircle(Gold, h * 0.12f, Offset(w * 0.76f, sunY))
    // 遠山
    drawPath(Path().apply {
        moveTo(0f, h * 0.62f); cubicTo(w * 0.2f, h * 0.45f, w * 0.4f, h * 0.5f, w * 0.55f, h * 0.6f)
        cubicTo(w * 0.7f, h * 0.48f, w * 0.88f, h * 0.5f, w, h * 0.58f); lineTo(w, h); lineTo(0f, h); close()
    }, Color(0xFF9DC3A8))
    when (scene) {
        Scene.PARK -> {
            hill(Color(0xFF6E9E7E), 0.74f)
            listOf(0.14f to 0.9f, 0.3f to 0.75f, 0.58f to 1f, 0.88f to 0.8f).forEach { (x, s) -> tree(w * x, h * 0.8f, h * 0.2f * s) }
            flowers(listOf(Color(0xFFF28BA8), Color(0xFFFFD166), Color.White))
        }
        Scene.MUSEUM -> {
            hill(Color(0xFF7FA88E), 0.78f)
            val left = w * 0.3f; val right = w * 0.7f; val base = h * 0.82f; val top = h * 0.5f
            drawRect(Color(0xFFF4EBDD), Offset(left, top), Size(right - left, base - top))
            drawPath(Path().apply { moveTo(left - w * 0.04f, top); lineTo(w * 0.5f, h * 0.32f); lineTo(right + w * 0.04f, top); close() }, Color(0xFFB5653F))
            for (i in 0..4) drawRect(Color(0xFFE2D4BF), Offset(left + (right - left) * (0.08f + i * 0.2f), top + h * 0.05f), Size(w * 0.025f, base - top - h * 0.08f))
            drawRect(Color(0xFFD9C9B0), Offset(left - w * 0.03f, base - h * 0.03f), Size(right - left + w * 0.06f, h * 0.04f))
        }
        Scene.RIVER -> {
            hill(Color(0xFF7FB08E), 0.7f)
            val river = Path().apply {
                moveTo(0f, h * 0.8f); cubicTo(w * 0.3f, h * 0.74f, w * 0.6f, h * 0.88f, w, h * 0.78f); lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(river, Color(0xFF6FB3D9))
            for (i in 0..3) drawLine(Color.White.copy(alpha = 0.7f), Offset(w * (0.1f + i * 0.22f), h * (0.88f + (i % 2) * 0.05f)), Offset(w * (0.18f + i * 0.22f), h * (0.88f + (i % 2) * 0.05f)), strokeWidth = h * 0.012f)
            tree(w * 0.12f, h * 0.74f, h * 0.15f); tree(w * 0.9f, h * 0.72f, h * 0.17f)
        }
        Scene.TEMPLE -> {
            hill(Color(0xFF8DAE8F), 0.8f)
            val left = w * 0.28f; val right = w * 0.72f; val base = h * 0.84f
            for (i in 0..3) drawRect(Color(0xFFC0392B), Offset(left + (right - left) * (0.05f + i * 0.3f), h * 0.56f), Size(w * 0.03f, base - h * 0.56f))
            drawPath(Path().apply {
                moveTo(left - w * 0.08f, h * 0.5f); quadraticTo(w * 0.5f, h * 0.36f, right + w * 0.08f, h * 0.5f)
                lineTo(right + w * 0.02f, h * 0.58f); lineTo(left - w * 0.02f, h * 0.58f); close()
            }, Color(0xFF8E3B2E))
            listOf(0.22f, 0.78f).forEach { drawCircle(Color(0xFFE74C3C), h * 0.045f, Offset(w * it, h * 0.62f)) }
        }
        Scene.FARM -> {
            for (i in 0..4) {
                val y0 = h * (0.66f + i * 0.07f)
                drawRect(if (i % 2 == 0) Color(0xFF8DC07A) else Color(0xFFB9D88A), Offset(0f, y0), Size(w, h * 0.07f))
            }
            drawRect(Color(0xFFB5653F), Offset(w * 0.12f, h * 0.5f), Size(w * 0.14f, h * 0.16f))
            drawPath(Path().apply { moveTo(w * 0.1f, h * 0.5f); lineTo(w * 0.19f, h * 0.4f); lineTo(w * 0.28f, h * 0.5f); close() }, Color(0xFF8E3B2E))
        }
    }
}

private fun DrawScope.hill(color: Color, at: Float) {
    val w = size.width; val h = size.height
    drawPath(Path().apply {
        moveTo(0f, h * at); cubicTo(w * 0.3f, h * (at - 0.1f), w * 0.65f, h * (at + 0.06f), w, h * (at - 0.04f))
        lineTo(w, h); lineTo(0f, h); close()
    }, color)
}

private fun DrawScope.tree(x: Float, groundY: Float, s: Float) {
    drawRect(Color(0xFF7A5236), Offset(x - s * 0.08f, groundY - s * 0.6f), Size(s * 0.16f, s * 0.6f))
    drawCircle(Color(0xFF3F7A57), s * 0.42f, Offset(x, groundY - s * 0.85f))
    drawCircle(Color(0xFF4E8D66), s * 0.3f, Offset(x - s * 0.2f, groundY - s * 0.7f))
}

private fun DrawScope.flowers(colors: List<Color>) {
    val w = size.width; val h = size.height
    for (i in 0 until 14) {
        val x = w * ((i * 0.137f + 0.05f) % 1f); val y = h * (0.86f + (i % 3) * 0.04f)
        drawCircle(colors[i % colors.size], h * 0.018f, Offset(x, y))
    }
}

@Composable
fun SceneThumb(scene: Scene, size: Dp, modifier: Modifier = Modifier) {
    SceneArt(scene, modifier.size(size).clip(RoundedCornerShape(18.dp)))
}


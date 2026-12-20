@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.as_final

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.as_final.ui.theme.Danger
import com.example.as_final.ui.theme.Gold
import com.example.as_final.ui.theme.Green
import com.example.as_final.ui.theme.GreenSoft
import com.example.as_final.ui.theme.Line
import com.example.as_final.ui.theme.Muted
import com.example.as_final.ui.theme.TerraSoft
import com.example.as_final.ui.theme.Terracotta
import java.util.Calendar


fun greeting(now: Long): String = when (Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "早安"
    in 11..13 -> "午安"
    in 14..17 -> "下午好"
    else -> "晚安"
}

fun sameDay(a: Long, b: Long) = fmtIso(a) == fmtIso(b)

/* ---------- 首頁 ---------- */

@Composable
fun ElderHome(store: Store, now: Long, onOpen: (String) -> Unit, onPlans: () -> Unit, onReport: (Trip, ReportType) -> Unit) {
    val next = store.regs.filter { it.mine && it.active }
        .mapNotNull { r -> store.trip(r.tripId)?.takeIf { !it.over }?.let { r to it } }
        .minByOrNull { it.second.start }
    val unseen = store.reports.filter { !it.seen }
    val myReports = store.reports.sortedByDescending { it.time }.take(3)
    val ctx = rememberCtx()
    // 每 30 秒（now 更新）重查一次，從系統設定開回來後提示會自己消失
    val notifyOff = remember(now) { !notificationsOn(ctx) }

    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.padding(top = 8.dp)) {
                Text(fmtToday(now), color = Muted)
                Text("${greeting(now)}，${store.profile.elderName}", style = MaterialTheme.typography.headlineMedium)
            }
        }
        if (notifyOff && next != null) item {
            Panel(border = Terracotta, bg = TerraSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.NotificationsOff, Terracotta, Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("手機通知沒有打開", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                }
                Text("報名結果、帶隊者回覆和出發提醒都不會跳出來，要自己打開 App 看。")
                SecondaryButton("去打開通知", color = Terracotta) { openNotifySettings(ctx) }
            }
        }
        if (unseen.isNotEmpty()) item {
            Panel(border = Green, bg = GreenSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.MarkChatRead, bg = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("帶隊者回覆你了", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                }
                unseen.forEach { Text("「${it.type.short}」→ ${it.reply}", fontWeight = FontWeight.Medium) }
                SecondaryButton("知道了") { store.markRepliesSeen() }
            }
        }
        if (next != null) item { NextTripCard(store, next.first, next.second, now, onOpen, onReport) }
        else {
            item {
                Panel {
                    EmptyState(Icons.Rounded.Explore, "目前沒有報名的出遊", "看看最近有哪些行程，\n不想去也沒關係，不會一直提醒你。")
                    PrimaryButton("看看出遊計畫", icon = Icons.Rounded.Search, onClick = onPlans)
                }
            }
            val upcoming = store.trips.filter { !it.over }.sortedBy { it.start }.take(2)
            if (upcoming.isNotEmpty()) item { SectionTitle("最近的出遊") }
            items(upcoming, key = { it.id }) { PlanCard(store, it) { onOpen(it.id) } }
        }
        if (myReports.isNotEmpty()) {
            item { SectionTitle("我最近的回報") }
            items(myReports, key = { it.id }) { ReportRow(store, it) }
        }
    }
}

@Composable
private fun NextTripCard(store: Store, r: Registration, t: Trip, now: Long, onOpen: (String) -> Unit, onReport: (Trip, ReportType) -> Unit) {
    val ctx = rememberCtx()
    val today = sameDay(now, t.start)
    Surface(shape = RoundedCornerShape(28.dp), color = Color.White, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().height(170.dp)) {
                SceneArt(t.scene, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000)))))
                Box(Modifier.padding(14.dp)) { Pill(if (today) "今天出遊！" else "下一次出遊", Color.White, bg = if (today) Gold else Green) }
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(t.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(if (now < t.start) "距離集合 ${countdown(t.start, now)}" else "行程進行中", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill(r.status)
                InfoRow(Icons.Rounded.Event, "集合時間", fmtDate(t.start))
                InfoRow(Icons.Rounded.Place, "集合地點", t.meetPlace) {
                    TextButton(onClick = { navigateTo(ctx, t.meetPlace) }) { Icon(Icons.Rounded.Navigation, null); Text(" 導航") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpeakButton(speechFor(t), Modifier.weight(1f))
                    TonalButton("行程細節", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f)) { onOpen(t.id) }
                }
                if (r.status == RegStatus.CONFIRMED) {
                    Spacer(Modifier.height(4.dp))
                    Text("行程中回報", style = MaterialTheme.typography.titleLarge)
                    Text("點一下就能告訴帶隊者${t.leader}，其他人看不到。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    ReportType.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { type -> ReportTile(type, Modifier.weight(1f)) { onReport(t, type) } }
                        }
                    }
                } else {
                    Note("還沒確定有名額。志工確認後，手機會通知你，這裡也會改成「已確認名額」。", Icons.Rounded.Info)
                }
                SecondaryButton("打電話給帶隊者 ${t.leader}", icon = Icons.Rounded.Call) { dial(ctx, t.phone) }
            }
        }
    }
}

@Composable
private fun ReportTile(type: ReportType, modifier: Modifier, onClick: () -> Unit) {
    val (fg, bg) = reportColors(type)
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 108.dp), shape = RoundedCornerShape(20.dp), color = bg) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(reportIcon(type), null, tint = fg, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(6.dp))
            Text(type.short, color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ReportRow(store: Store, p: Report) {
    val (fg, bg) = reportColors(p.type)
    Panel(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(reportIcon(p.type), fg, bg, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.type.label, style = MaterialTheme.typography.titleMedium)
                Text("${store.trip(p.tripId)?.name ?: ""}・${fmtShort(p.time)}", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (p.note.isNotBlank()) Text("補充：${p.note}", style = MaterialTheme.typography.bodyMedium)
        Text(p.statusText, fontWeight = FontWeight.Bold, color = if (p.reply != null) Green else if (p.waiting) Terracotta else Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 送出前先讓長者看清楚會傳給誰（US3 驗收 1）。 */
@Composable
fun ReportDialog(trip: Trip, type: ReportType, onSend: (String) -> Unit, onDismiss: () -> Unit) {
    var note by remember { mutableStateOf("") }
    val (fg, bg) = reportColors(type)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(reportIcon(type), fg, bg, 64.dp) },
        title = { Text("告訴帶隊者「${type.label}」？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Note("只會傳給帶隊者 ${trip.leader}。其他參加者、群組、家人都看不到，也不會傳送你的位置。", Icons.Rounded.Lock)
                OutlinedTextField(
                    note, { if (it.length <= 200) note = it }, Modifier.fillMaxWidth(),
                    label = { Text("想補充的話（可以不填）") }, placeholder = { Text("不需要寫身體狀況或原因") },
                    shape = RoundedCornerShape(14.dp), minLines = 2,
                )
            }
        },
        confirmButton = { Button(onClick = { onSend(note) }, Modifier.heightIn(min = 52.dp)) { Text("送出") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("先不要") } },
    )
}

@Composable
fun ReportSentDialog(trip: Trip, report: Report, onDismiss: () -> Unit) {
    val ctx = rememberCtx()
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.CheckCircle, null, tint = Green, modifier = Modifier.size(72.dp).scale(pop.value)) },
        title = { Text("已送出「${report.type.short}」") },
        text = {
            Text(
                when {
                    report.type.urgent -> "帶隊者還沒回覆，這不代表有人已經出發找你。\n請先待在原地，直接打電話最快。"
                    report.type.needsReply -> "現在是「等待帶隊者回覆」。這還不代表已經安排車輛或有人過去。\n急的話，請直接打電話。"
                    else -> "帶隊者會看到，不需要回覆。"
                },
            )
        },
        // 找不到隊伍時，打電話是主要動作，放在最顯眼的大按鈕
        confirmButton = {
            if (report.type.urgent) Button(onClick = { onDismiss(); dial(ctx, trip.phone) }, colors = ButtonDefaults.buttonColors(containerColor = Danger)) {
                Icon(Icons.Rounded.Call, null); Text(" 打電話給${trip.leader}")
            } else Button(onClick = onDismiss) { Text("好") }
        },
        dismissButton = when {
            report.type.urgent -> ({ TextButton(onClick = onDismiss) { Text("先不用") } })
            report.type.needsReply -> ({ TextButton(onClick = { dial(ctx, trip.phone) }) { Text("打電話給${trip.leader}") } })
            else -> null
        },
    )
}

/* ---------- 出遊計畫列表 ---------- */

@Composable
fun ElderPlans(store: Store, onOpen: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    var easy by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    val list = store.trips.filter { !it.over }.sortedBy { it.start }
        .filter { q.isBlank() || it.name.contains(q.trim()) || it.meetPlace.contains(q.trim()) || it.scene.label.contains(q.trim()) }
        .filter { !easy || (it.longestWalk ?: Int.MAX_VALUE) <= 12 }
        .filter { !checked || it.complete }
    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Header("出遊計畫", "選一個適合自己步調的行程") }
        item {
            OutlinedTextField(
                q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(18.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("搜尋地點或活動") },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(easy, { easy = !easy }, { Text("每段 12 分內") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null) })
                FilterChip(checked, { checked = !checked }, { Text("已實地查核") }, leadingIcon = { Icon(Icons.Rounded.Verified, null) })
            }
        }
        if (list.isEmpty()) item { EmptyState(Icons.Rounded.EventBusy, "沒有符合的行程", "換個條件試試看。") }
        items(list, key = { it.id }) { PlanCard(store, it) { onOpen(it.id) } }
    }
}

@Composable
fun PlanCard(store: Store, t: Trip, onClick: () -> Unit) {
    val mine = activeReg(store.regs, t.id)
    val left = store.seatsLeft(t)
    Surface(onClick = onClick, shape = RoundedCornerShape(26.dp), color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().height(130.dp)) {
                SceneArt(t.scene, Modifier.fillMaxSize())
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(fmtDay(t.start), Green, Icons.Rounded.Event, bg = Color.White)
                    if (mine != null) Pill(mine.status.label, Color.White, statusIcon(mine.status), bg = statusColor(mine.status))
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t.name, style = MaterialTheme.typography.titleLarge)
                Fact(Icons.AutoMirrored.Rounded.DirectionsWalk, t.totalWalk?.let { "共走 $it 分鐘・最長一段 ${t.longestWalk} 分" } ?: "步行時間部分待確認", t.totalWalk == null)
                Fact(Icons.Rounded.Place, t.meetPlace)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (t.complete) Pill("資訊已查核", Green, Icons.Rounded.Verified) else Pill("${t.pendingItems} 項待確認", Terracotta, Icons.Rounded.Info)
                    Pill(if (left > 0) "剩 $left 位" else "目前額滿", if (left > 0) Green else Danger, Icons.Rounded.Group)
                }
            }
        }
    }
}

@Composable
private fun Fact(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, warn: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (warn) Terracotta else Muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = if (warn) Terracotta else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
    }
}

/* ---------- 行程詳情 ---------- */

@Composable
fun ElderTripDetail(store: Store, t: Trip, onBack: () -> Unit, onRegister: () -> Unit, onMine: () -> Unit) {
    val ctx = rememberCtx()
    val reg = activeReg(store.regs, t.id)
    val left = store.seatsLeft(t)
    val open = System.currentTimeMillis() < t.regDeadline
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
      Box(Modifier.weight(1f)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(240.dp)) {
                SceneArt(t.scene, Modifier.fillMaxSize())
                Box(Modifier.statusBarsPadding().padding(16.dp)) { RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack) }
            }
            Column(
                Modifier.offset(y = (-28).dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.background).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(t.name, style = MaterialTheme.typography.headlineMedium)
                Text(t.desc, color = Muted)
                SpeakButton(speechFor(t))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickFact("集合", fmtTime(t.start), Modifier.weight(1f))
                    QuickFact("回來", t.returnTime, Modifier.weight(1f))
                    QuickFact("名額", if (left > 0) "剩 $left" else "額滿", Modifier.weight(1f), if (left > 0) Green else Danger)
                }
                Panel {
                    InfoRow(Icons.Rounded.Event, "集合時間", fmtDate(t.start))
                    InfoRow(Icons.Rounded.Place, "集合地點", t.meetPlace) {
                        TextButton(onClick = { navigateTo(ctx, t.meetPlace) }) { Icon(Icons.Rounded.Navigation, null); Text(" 導航") }
                    }
                    InfoRow(Icons.Rounded.Schedule, "預估回來", t.returnTime)
                }
                SectionTitle("走路負擔")
                Panel {
                    Row {
                        BigNumber(t.totalWalk?.toString() ?: "？", "總共走（分鐘）", Modifier.weight(1f))
                        BigNumber(t.longestWalk?.toString() ?: "？", "最長一段（分鐘）", Modifier.weight(1f))
                    }
                    Text("步行時間是帶隊志工實地走過的估計，每個人步調不同，可依自己的狀況決定。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                SectionTitle("沿路會經過")
                Panel { t.segments.forEachIndexed { i, s -> TimelineSegment(i, s, i == t.segments.lastIndex) } }
                SectionTitle("走不完全程怎麼辦？")
                if (t.restPlan != null) Note(t.restPlan, Icons.Rounded.Chair, Green, GreenSoft)
                else Note("目前「尚無安排」。不會自動安排接駁，請先打電話問帶隊者。", Icons.Rounded.Info, Terracotta, TerraSoft)
                SectionTitle("截止時間")
                Panel {
                    InfoRow(Icons.Rounded.Timer, "報名截止", fmtDate(t.regDeadline))
                    InfoRow(Icons.Rounded.EventBusy, "取消截止（不用說明理由）", fmtDate(t.cancelDeadline))
                }
                SectionTitle("帶隊者")
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(CircleShape).background(GreenSoft), contentAlignment = Alignment.Center) {
                            Text(t.leader.take(1), style = MaterialTheme.typography.titleLarge, color = Green)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.leader, style = MaterialTheme.typography.titleLarge)
                            Text("帶隊志工・${t.phone}", color = Muted)
                        }
                        RoundIconButton(Icons.Rounded.Call, "打電話給帶隊者", { dial(ctx, t.phone) }, bg = Green, tint = Color.White)
                    }
                }
            }
        }
        // 往下捲之後，狀態列後面補一條底色，避免文字疊在時間與電量上
        if (scroll.value > 400) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.background))
      }
        Surface(color = Color.White, shadowElevation = 12.dp) {
            Column(Modifier.padding(16.dp)) {
                when {
                    reg != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(reg.status); Spacer(Modifier.width(12.dp))
                        PrimaryButton("查看我的報名", Modifier.weight(1f), onClick = onMine)
                    }
                    !open -> PrimaryButton("報名已截止", enabled = false) {}
                    left <= 0 -> PrimaryButton("目前額滿", enabled = false) {}
                    else -> PrimaryButton("我要報名", icon = Icons.Rounded.CheckCircle, onClick = onRegister)
                }
            }
        }
    }
}

@Composable
private fun QuickFact(label: String, value: String, modifier: Modifier, color: Color = Green) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
            Text(value, color = color, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun BigNumber(value: String, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.displaySmall, color = if (value == "？") Terracotta else Green)
        Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TimelineSegment(i: Int, s: Segment, last: Boolean) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(Modifier.width(40.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) {
                Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (!last) Box(Modifier.width(3.dp).weight(1f).background(GreenSoft))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${s.from} → ${s.to}", style = MaterialTheme.typography.titleMedium)
            if (s.checked != null) Pill("已查核：${s.checked}", Green, Icons.Rounded.Verified) else Pill("這段尚未實地確認", Terracotta, Icons.Rounded.Info)
            SegFact(Icons.AutoMirrored.Rounded.DirectionsWalk, s.walkMin?.let { "走 $it 分鐘" })
            SegFact(Icons.Rounded.Stairs, s.surface)
            SegFact(Icons.Rounded.Chair, s.seats)
            SegFact(Icons.Rounded.Wc, s.toilet)
        }
    }
}

@Composable
private fun SegFact(icon: androidx.compose.ui.graphics.vector.ImageVector, v: String?) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = if (v == null) Terracotta else Muted, modifier = Modifier.padding(top = 3.dp).size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(v ?: PENDING_TEXT, color = if (v == null) Terracotta else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (v == null) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.bodyMedium)
    }
}

/* ---------- 報名流程：填寫 → 核對 → 完成 ---------- */

@Composable
fun RegisterFlow(store: Store, t: Trip, onBack: () -> Unit, onHome: () -> Unit, onMine: () -> Unit) {
    var nickname by remember { mutableStateOf(store.profile.elderName) }
    var count by remember { mutableStateOf(1) }
    var error by remember { mutableStateOf<String?>(null) }
    var step by remember { mutableStateOf(if (activeReg(store.regs, t.id) != null) 2 else 0) }
    val existing = activeReg(store.regs, t.id)
    val ctx = rememberCtx()
    // 報名後才問通知權限：這時候長者知道為什麼需要通知（Android 13+）
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun check() = validateRegistration(nickname, count, store.seatsLeft(t), t.regDeadline, System.currentTimeMillis())
    BackHandler(step == 1) { step = 0 }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header(listOf("填寫報名", "核對資料", "報名狀態")[step], t.name, onBack = if (step == 1) ({ step = 0 }) else onBack)
        Steps(step)
        when {
            step == 2 && existing != null -> {
                val pop = remember { Animatable(0.3f) }
                LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy)) }
                Panel(padding = 24.dp) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(statusIcon(existing.status), null, tint = statusColor(existing.status), modifier = Modifier.size(88.dp).scale(pop.value))
                        Text("已送出報名", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        StatusPill(existing.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${t.name}\n${fmtDate(t.start)}\n稱呼：${existing.nickname}　人數：${existing.count} 人")
                }
                if (existing.status == RegStatus.PENDING)
                    Note("「志工還沒確認」代表還沒確定有位子。志工確認後，手機會通知你，狀態會改成「已確認名額」。", Icons.Rounded.Info)
                PrimaryButton("查看我的報名", onClick = onMine)
                SecondaryButton("回首頁", onClick = onHome)
            }
            step == 0 -> {
                OutlinedTextField(
                    nickname, { nickname = it; error = null }, Modifier.fillMaxWidth(),
                    label = { Text("你的稱呼（讓志工認得你）") }, singleLine = true, isError = error != null,
                    supportingText = error?.let { { Text(it) } }, shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                )
                Text("幾個人參加？", style = MaterialTheme.typography.titleLarge)
                ChoiceCard("1 人", count == 1, Icons.Rounded.Person, "只有我自己") { count = 1; error = null }
                ChoiceCard("2 人", count == 2, Icons.Rounded.Group, "我和一位同行者（家人或朋友）") { count = 2; error = null }
                PrimaryButton("下一步：核對資料") {
                    error = check()
                    if (error == null) step = 1
                }
            }
            else -> {
                Panel {
                    Text("請核對以下資料", style = MaterialTheme.typography.titleLarge)
                    InfoRow(Icons.Rounded.Explore, "活動", t.name)
                    InfoRow(Icons.Rounded.Event, "日期", fmtDate(t.start))
                    InfoRow(Icons.Rounded.Place, "集合", t.meetPlace)
                    InfoRow(Icons.Rounded.Person, "稱呼", nickname.trim())
                    InfoRow(Icons.Rounded.Group, "人數", "共 $count 人" + if (count == 2) "（兩人都算進名額）" else "")
                }
                Note("送出後狀態會是「志工還沒確認」，還不代表有名額。", Icons.Rounded.Info)
                PrimaryButton("確認送出", icon = Icons.Rounded.CheckCircle) {
                    // 停在核對頁的時候，可能剛好過了截止時間
                    error = check()
                    if (error != null) { step = 0; return@PrimaryButton }
                    store.register(t.id, nickname, count)
                    if (store.profile.elderName.isBlank()) store.updateProfile { it.copy(elderName = nickname.trim()) }
                    if (Build.VERSION.SDK_INT >= 33 && !notificationsOn(ctx)) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                    step = 2
                }
                SecondaryButton("返回修改") { step = 0 }
            }
        }
    }
}

@Composable
private fun Steps(step: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        listOf("填寫", "核對", "完成").forEachIndexed { i, label ->
            val done = i <= step
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (done) Green else Line), contentAlignment = Alignment.Center) {
                Text("${i + 1}", color = if (done) Color.White else Muted, fontWeight = FontWeight.Bold)
            }
            Text(" $label", color = if (done) Green else Muted, fontWeight = FontWeight.Bold)
            if (i < 2) Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(3.dp).background(if (i < step) Green else Line))
        }
    }
}

/* ---------- 我的 ---------- */

@Composable
fun ElderMine(store: Store, onOpen: (String) -> Unit, onReplayGuide: () -> Unit) {
    val ctx = rememberCtx()
    val toast = LocalToast.current
    var cancelTarget by remember { mutableStateOf<Registration?>(null) }
    val mine = store.regs.filter { it.mine }.sortedByDescending { it.time }
    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(GreenSoft), contentAlignment = Alignment.Center) {
                    Text(store.profile.elderName.take(1), style = MaterialTheme.typography.headlineSmall, color = Green)
                }
                Spacer(Modifier.width(14.dp))
                Column { Text(store.profile.elderName, style = MaterialTheme.typography.headlineMedium); Text("我的報名與設定", color = Muted) }
            }
        }
        item { SectionTitle("我的報名") }
        if (mine.isEmpty()) item { Panel { EmptyState(Icons.Rounded.EventBusy, "還沒有報名紀錄", "到「出遊計畫」看看吧。") } }
        items(mine, key = { it.id }) { r ->
            val t = store.trip(r.tripId) ?: return@items
            Panel(border = if (r.active) statusColor(r.status).copy(alpha = 0.5f) else Line) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SceneThumb(t.scene, 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text("${fmtDate(t.start)}・${r.count} 人", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                StatusPill(r.status)
                Text(
                    when (r.status) {
                        RegStatus.PENDING -> "還沒確定有名額，請等志工確認。"
                        RegStatus.CONFIRMED -> "已確定有名額。出遊當天可以在首頁點一下回報狀況。"
                        RegStatus.FULL -> "這次名額已滿，沒有報上。"
                        RegStatus.CANCELLED -> "已取消。"
                    },
                    color = Muted, style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("看行程", Modifier.weight(1f)) { onOpen(t.id) }
                    if (r.active && !t.over) SecondaryButton("取消報名", Modifier.weight(1f), color = Danger) { cancelTarget = r }
                }
            }
        }
        if (store.reports.isNotEmpty()) {
            item { SectionTitle("我的回報紀錄") }
            items(store.reports.sortedByDescending { it.time }, key = { it.id }) { ReportRow(store, it) }
        }
        item { SectionTitle("設定") }
        item { SettingsPanel(store, Role.ELDER, onReplayGuide) }
    }

    cancelTarget?.let { r ->
        val t = store.trip(r.tripId)!!
        if (System.currentTimeMillis() < t.cancelDeadline) {
            AlertDialog(
                onDismissRequest = { cancelTarget = null },
                icon = { Icon(Icons.Rounded.EventBusy, null, tint = Danger, modifier = Modifier.size(48.dp)) },
                title = { Text("確定要取消嗎？") },
                text = { Text("${t.name}\n${fmtDate(t.start)}\n人數：${r.count} 人\n\n不需要填寫理由。") },
                confirmButton = {
                    Button(onClick = {
                        store.setStatus(r.id, RegStatus.CANCELLED); Notify.cancelReminders(ctx, t); cancelTarget = null
                        toast("已取消「${t.name}」的報名")
                    }) { Text("確定取消") }
                },
                dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("返回，不取消") } },
            )
        } else {
            AlertDialog(
                onDismissRequest = { cancelTarget = null },
                title = { Text("已過取消截止時間") },
                text = { Text("取消截止是 ${fmtDate(t.cancelDeadline)}。\n報名狀態維持「${r.status.label}」，沒有取消。\n需要調整的話，請直接打電話給帶隊者。") },
                confirmButton = { Button(onClick = { cancelTarget = null; dial(ctx, t.phone) }) { Text("打電話給${t.leader}") } },
                dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("知道了") } },
            )
        }
    }
}

/* ---------- 設定（兩種身分共用） ---------- */

@Composable
fun SettingsPanel(store: Store, role: Role, onReplayGuide: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val toast = LocalToast.current
    val name = if (role == Role.ELDER) store.profile.elderName else store.profile.volunteerName
    var draft by remember(name) { mutableStateOf(name) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.TextIncrease, null, tint = Green); Spacer(Modifier.width(10.dp))
            Text("字體大小", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1f to "標準", 1.15f to "大", 1.3f to "特大").forEach { (s, label) ->
                ChoiceCard(label, store.profile.fontScale == s, modifier = Modifier.weight(1f)) { store.updateProfile { it.copy(fontScale = s) } }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Panel {
        if (editing) {
            OutlinedTextField(draft, { if (it.length <= 20) draft = it }, Modifier.fillMaxWidth(), label = { Text("稱呼") }, singleLine = true, shape = RoundedCornerShape(14.dp))
            PrimaryButton("儲存", enabled = draft.isNotBlank()) {
                store.updateProfile { if (role == Role.ELDER) it.copy(elderName = draft.trim()) else it.copy(volunteerName = draft.trim()) }
                editing = false
                toast("稱呼已改成「${draft.trim()}」")
            }
        } else SettingRow(Icons.Rounded.Person, "稱呼：$name") { editing = true }
        SettingRow(Icons.AutoMirrored.Rounded.MenuBook, "再看一次使用教學", onReplayGuide)
        SettingRow(Icons.Rounded.SwapHoriz, if (role == Role.ELDER) "切換成志工模式" else "切換成長者模式") {
            store.updateProfile {
                if (role == Role.ELDER) it.copy(role = Role.VOLUNTEER, volunteerName = it.volunteerName.ifBlank { "志工" })
                else it.copy(role = Role.ELDER, elderName = it.elderName.ifBlank { "長者" })
            }
        }
    }
}

@Composable
private fun SettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, size = 40.dp); Spacer(Modifier.width(12.dp))
            Text(text, Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text("›", style = MaterialTheme.typography.headlineSmall, color = Muted)
        }
    }
}

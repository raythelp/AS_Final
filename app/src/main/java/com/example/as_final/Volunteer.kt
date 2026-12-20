@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.as_final

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.as_final.ui.theme.Danger
import com.example.as_final.ui.theme.DangerSoft
import com.example.as_final.ui.theme.Green
import com.example.as_final.ui.theme.GreenSoft
import com.example.as_final.ui.theme.Ink
import com.example.as_final.ui.theme.Line
import com.example.as_final.ui.theme.Muted
import com.example.as_final.ui.theme.TerraSoft
import com.example.as_final.ui.theme.Terracotta
import java.util.Calendar


/* ---------- 計畫管理 ---------- */

@Composable
fun VolunteerPlans(store: Store, onOpen: (String) -> Unit, onNew: () -> Unit, onInbox: () -> Unit) {
    val pendingRegs = store.regs.count { it.status == RegStatus.PENDING }
    val waiting = store.reports.count { it.waiting }
    val (upcoming, past) = store.trips.sortedBy { it.start }.partition { !it.over }
    // 點「待確認報名」直接跳到最近一個還有人在等確認的計畫
    val firstPending = (upcoming + past).firstOrNull { t -> store.regs.any { it.tripId == t.id && it.status == RegStatus.PENDING } }
    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Header("出遊計畫管理", "你好，${store.profile.volunteerName}") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("待確認報名", pendingRegs, Icons.Rounded.HourglassTop, Terracotta, TerraSoft, Modifier.weight(1f), firstPending?.let { { onOpen(it.id) } })
                StatTile("待回覆回報", waiting, Icons.Rounded.Inbox, if (waiting > 0) Danger else Green, if (waiting > 0) DangerSoft else GreenSoft, Modifier.weight(1f), onInbox)
            }
        }
        item { PrimaryButton("新增出遊計畫", icon = Icons.Rounded.Add, onClick = onNew) }
        if (upcoming.isEmpty()) item { EmptyState(Icons.Rounded.EventNote, "還沒有出遊計畫", "按上面的按鈕建立第一個。") }
        items(upcoming, key = { it.id }) { VPlanRow(store, it) { onOpen(it.id) } }
        if (past.isNotEmpty()) {
            item { SectionTitle("已結束") }
            items(past, key = { it.id }) { VPlanRow(store, it) { onOpen(it.id) } }
        }
    }
}

@Composable
private fun StatTile(label: String, n: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, fg: Color, bg: Color, modifier: Modifier, onClick: (() -> Unit)?) {
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = fg)
            Text("$n", style = MaterialTheme.typography.displaySmall, color = fg)
            Text(label, color = fg, fontWeight = FontWeight.Bold)
        }
    }
    // 沒事可做就不要做成按鈕，免得按了沒反應
    if (onClick != null) Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(22.dp), color = bg, content = content)
    else Surface(modifier = modifier, shape = RoundedCornerShape(22.dp), color = bg, content = content)
}

@Composable
private fun VPlanRow(store: Store, t: Trip, onClick: () -> Unit) {
    val used = usedSeats(store.regs, t.id)
    val pending = store.regs.count { it.tripId == t.id && it.status == RegStatus.PENDING }
    Panel(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SceneThumb(t.scene, 84.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.name, style = MaterialTheme.typography.titleMedium)
                Text(fmtDate(t.start), color = Muted, style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator({ (used.toFloat() / t.capacity).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), trackColor = Line)
                Text("報名 $used / ${t.capacity} 位", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (t.over) Pill("已結束", Muted)
            if (pending > 0) Pill("$pending 筆待確認", Terracotta, Icons.Rounded.HourglassTop)
            if (t.pendingItems > 0) Pill("${t.pendingItems} 項待查核", Danger, Icons.Rounded.Warning)
            else Pill("資訊完整", Green, Icons.Rounded.CheckCircle)
        }
    }
}

/* ---------- 單一計畫：報名名單 ---------- */

@Composable
fun VolunteerTrip(store: Store, t: Trip, onBack: () -> Unit, onEdit: () -> Unit) {
    val ctx = rememberCtx()
    val toast = LocalToast.current
    var confirmDelete by remember { mutableStateOf(false) }
    var fullTarget by remember { mutableStateOf<Registration?>(null) }
    val regs = store.regs.filter { it.tripId == t.id }.sortedWith(compareBy({ it.status != RegStatus.PENDING }, { it.time }))
    val used = usedSeats(store.regs, t.id)
    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Header(t.name, fmtDate(t.start), onBack) }
        item { SceneArt(t.scene, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(24.dp))) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("編輯計畫", Modifier.weight(1f), Icons.Rounded.Edit, onClick = onEdit)
                SecondaryButton("刪除", Modifier.weight(1f), Icons.Rounded.Delete, color = Danger) { confirmDelete = true }
            }
        }
        if (t.pendingItems > 0) item {
            Note("還有 ${t.pendingItems} 項資訊沒確認，長者會看到「尚待確認」。實地走過後到「編輯計畫」打勾。", Icons.Rounded.Warning, Terracotta, TerraSoft)
        }
        item {
            Panel {
                InfoRow(Icons.Rounded.Place, "集合地點", t.meetPlace)
                InfoRow(Icons.Rounded.Group, "名額", "已報名 $used / ${t.capacity} 位")
                LinearProgressIndicator({ (used.toFloat() / t.capacity).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), trackColor = Line)
            }
        }
        item { SectionTitle("報名名單（${regs.size}）") }
        if (regs.isEmpty()) item { EmptyState(Icons.Rounded.Group, "還沒有人報名", "長者報名後會出現在這裡。") }
        items(regs, key = { it.id }) { r ->
            Panel(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(GreenSoft), contentAlignment = Alignment.Center) {
                        Text(r.nickname.take(1), color = Green, style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${r.nickname}・${r.count} 人", style = MaterialTheme.typography.titleMedium)
                        Text("報名於 ${fmtShort(r.time)}", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    StatusPill(r.status)
                }
                if (r.status == RegStatus.PENDING) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("確認名額", Modifier.weight(1f), Icons.Rounded.CheckCircle) {
                        store.setStatus(r.id, RegStatus.CONFIRMED)
                        if (r.mine) {
                            Notify.post(ctx, r.id.toInt(), "報名成功：已確認名額", "${t.name}，${fmtDate(t.start)} 在「${t.meetPlace}」集合。共 ${r.count} 人。")
                            Notify.scheduleReminders(ctx, t)
                        }
                        toast("已確認 ${r.nickname} 的名額（${r.count} 人）")
                    }
                    SecondaryButton("額滿", Modifier.weight(1f), color = Danger) { fullTarget = r }
                }
            }
        }
    }
    // 「額滿」會通知長者沒報上，而且改不回來，先確認一次
    fullTarget?.let { r ->
        AlertDialog(
            onDismissRequest = { fullTarget = null },
            title = { Text("告訴 ${r.nickname} 名額已滿？") },
            text = { Text("${r.nickname} 會收到「這次沒有報上」的通知，之後無法改回。\n目前已報名 $used / ${t.capacity} 位。") },
            confirmButton = {
                Button(onClick = {
                    store.setStatus(r.id, RegStatus.FULL)
                    if (r.mine) Notify.post(ctx, r.id.toInt(), "這次名額已滿", "${t.name} 名額已滿，這次沒有報上。可以看看其他出遊計畫。")
                    fullTarget = null; toast("已通知 ${r.nickname} 名額已滿")
                }, colors = ButtonDefaults.buttonColors(containerColor = Danger)) { Text("確定額滿") }
            },
            dismissButton = { TextButton(onClick = { fullTarget = null }) { Text("返回") } },
        )
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("刪除「${t.name}」？") },
        text = { Text("報名名單與回報紀錄會一起刪除，無法復原。") },
        confirmButton = {
            Button(onClick = {
                Notify.cancelReminders(ctx, t); store.deleteTrip(t.id); confirmDelete = false; onBack(); toast("已刪除「${t.name}」")
            }) { Text("刪除") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
    )
}

/* ---------- 新增／編輯計畫 ---------- */

fun blankTrip(leader: String) = Trip(
    "t" + System.currentTimeMillis(), "", "", Scene.PARK, at(7, 9), "12:00", "", at(5, 18), at(6, 18),
    20, leader, "", null, listOf(Segment()),
)

@Composable
fun TripEditor(store: Store, existing: Trip?, onBack: () -> Unit, onSaved: (String) -> Unit) {
    val ctx = rememberCtx()
    val toast = LocalToast.current
    val me = store.profile.volunteerName
    val original = remember { existing ?: blankTrip(me) }
    var t by remember { mutableStateOf(original) }
    var capText by remember { mutableStateOf(t.capacity.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var askLeave by remember { mutableStateOf(false) }
    fun seg(i: Int, f: (Segment) -> Segment) { t = t.copy(segments = t.segments.toMutableList().also { it[i] = f(it[i]) }) }
    // 填了一堆還沒存就按返回，先問一下，免得白填
    val dirty = t != original
    BackHandler(dirty) { askLeave = true }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Header(if (existing == null) "新增出遊計畫" else "編輯計畫", "寫得越清楚，長者越敢報名", { if (dirty) askLeave = true else onBack() })
            SectionTitle("基本資料")
            Field("計畫名稱", t.name) { t = t.copy(name = it) }
            Field("簡單介紹", t.desc, lines = 3) { t = t.copy(desc = it) }
            Text("封面插圖", style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Scene.entries) { s ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { t = t.copy(scene = s) }, shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(if (t.scene == s) 3.dp else 0.dp, if (t.scene == s) Green else Color.Transparent),
                        ) { SceneThumb(s, 84.dp) }
                        Text(s.label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (t.scene == s) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            SectionTitle("時間與地點")
            DateTimeField("出發（集合）時間", t.start) { t = t.copy(start = it) }
            Field("預估回來時間（例如 12:00）", t.returnTime) { t = t.copy(returnTime = it) }
            Field("集合地點", t.meetPlace) { t = t.copy(meetPlace = it) }
            DateTimeField("報名截止", t.regDeadline) { t = t.copy(regDeadline = it) }
            DateTimeField("取消截止", t.cancelDeadline) { t = t.copy(cancelDeadline = it) }
            Field("名額（位）", capText, KeyboardType.Number) { v -> capText = v.filter(Char::isDigit).take(3); t = t.copy(capacity = capText.toIntOrNull() ?: 0) }
            SectionTitle("帶隊者")
            Field("帶隊者稱呼", t.leader) { t = t.copy(leader = it) }
            Field("聯絡電話", t.phone, KeyboardType.Phone) { t = t.copy(phone = it) }
            SectionTitle("分段路程")
            Note("每一段實地走過、確認無誤後再打勾。空白的欄位，長者會看到「尚待確認」。", Icons.Rounded.Info)
            t.segments.forEachIndexed { i, s ->
                Panel(border = if (s.checked != null) Green else Line) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("第 ${i + 1} 段", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (t.segments.size > 1) IconButton(onClick = { t = t.copy(segments = t.segments.filterIndexed { j, _ -> j != i }) }) {
                            Icon(Icons.Rounded.Delete, "刪除這段", tint = Danger)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { Field("起點", s.from) { v -> seg(i) { it.copy(from = v) } } }
                        Box(Modifier.weight(1f)) { Field("終點", s.to) { v -> seg(i) { it.copy(to = v) } } }
                    }
                    Field("步行分鐘", s.walkMin?.toString() ?: "", KeyboardType.Number) { v -> seg(i) { it.copy(walkMin = v.filter(Char::isDigit).take(3).toIntOrNull()) } }
                    Field("路面／階梯", s.surface ?: "") { v -> seg(i) { it.copy(surface = v.ifBlank { null }) } }
                    Field("座位與休息", s.seats ?: "") { v -> seg(i) { it.copy(seats = v.ifBlank { null }) } }
                    Field("廁所", s.toilet ?: "") { v -> seg(i) { it.copy(toilet = v.ifBlank { null }) } }
                    Surface(
                        onClick = { seg(i) { it.copy(checked = if (it.checked == null) "${fmtIso(System.currentTimeMillis())} 志工${me}實地確認" else null) } },
                        shape = RoundedCornerShape(14.dp), color = if (s.checked != null) GreenSoft else Color.Transparent,
                    ) {
                        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(s.checked != null, null)
                            Text(s.checked ?: "我已實地走過，資訊正確", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            SecondaryButton("新增一段", icon = Icons.Rounded.Add) { t = t.copy(segments = t.segments + Segment(from = t.segments.lastOrNull()?.to ?: "")) }
            SectionTitle("走不完全程的安排")
            Field("在哪裡休息、怎麼會合、怎麼聯絡（留空會顯示「尚無安排」）", t.restPlan ?: "", lines = 3) { t = t.copy(restPlan = it.ifBlank { null }) }
            Note("請只寫真的安排得到的事。例如沒有車，就寫「沒有安排車輛」。", Icons.Rounded.Warning, Terracotta, TerraSoft)
        }
        Surface(color = Color.White, shadowElevation = 12.dp) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { Note(it, Icons.Rounded.Warning, Danger, DangerSoft) }
                PrimaryButton("儲存計畫", icon = Icons.Rounded.Save) {
                    val clean = t.copy(name = t.name.trim(), meetPlace = t.meetPlace.trim(), leader = t.leader.trim(), phone = t.phone.trim())
                    error = validateTrip(clean, usedSeats(store.regs, clean.id))
                    if (error == null) {
                        store.saveTrip(clean)
                        if (store.regs.any { it.mine && it.tripId == clean.id && it.status == RegStatus.CONFIRMED }) {
                            Notify.cancelReminders(ctx, clean); Notify.scheduleReminders(ctx, clean)
                        }
                        toast("「${clean.name}」已儲存")
                        onSaved(clean.id)
                    }
                }
            }
        }
    }
    if (askLeave) AlertDialog(
        onDismissRequest = { askLeave = false },
        title = { Text("還沒儲存，要離開嗎？") },
        text = { Text("剛剛填寫的內容會不見。") },
        confirmButton = { TextButton(onClick = { askLeave = false; onBack() }) { Text("不儲存，離開", color = Danger) } },
        dismissButton = { Button(onClick = { askLeave = false }) { Text("繼續編輯") } },
    )
}

@Composable
private fun Field(label: String, value: String, keyboard: KeyboardType = KeyboardType.Text, lines: Int = 1, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, shape = RoundedCornerShape(14.dp),
        singleLine = lines == 1, minLines = lines, keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

@Composable
private fun DateTimeField(label: String, value: Long, onChange: (Long) -> Unit) {
    val ctx = rememberCtx()
    Surface(
        onClick = {
            val c = Calendar.getInstance().apply { timeInMillis = value }
            DatePickerDialog(ctx, { _, y, m, d ->
                TimePickerDialog(ctx, { _, hh, mm ->
                    onChange(Calendar.getInstance().apply { set(y, m, d, hh, mm, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        },
        shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text(fmtDate(value), fontWeight = FontWeight.Medium)
            }
            Icon(Icons.Rounded.Event, null, tint = Green)
        }
    }
}

/* ---------- 長者回報收件匣 ---------- */

private val replyTemplates = listOf(
    "收到，我馬上打電話給你。",
    "請在最近的椅子坐著等，我過去找你。",
    "收到，我們在下一個休息點會合。",
)

@Composable
fun VolunteerInbox(store: Store) {
    val ctx = rememberCtx()
    val toast = LocalToast.current
    var onlyWaiting by remember { mutableStateOf(true) }
    val list = store.reports.filter { !onlyWaiting || it.waiting }
        .sortedWith(compareBy<Report>({ !it.waiting }, { !it.type.urgent }).thenByDescending { it.time })
    LazyColumn(contentPadding = pagePad, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Header("長者回報", "需要回覆的排在最上面") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(onlyWaiting, { onlyWaiting = true }, { Text("待回覆（${store.reports.count { it.waiting }}）") })
                FilterChip(!onlyWaiting, { onlyWaiting = false }, { Text("全部（${store.reports.size}）") })
            }
        }
        if (list.isEmpty()) item { EmptyState(Icons.Rounded.Inbox, if (onlyWaiting) "目前沒有待回覆的回報" else "還沒有回報", "長者在出遊當天按回報按鈕後，會出現在這裡。") }
        items(list, key = { it.id }) { p ->
            var custom by remember { mutableStateOf("") }
            val (fg, bg) = reportColors(p.type)
            val trip = store.trip(p.tripId)
            fun send(text: String) {
                store.reply(p.id, text)
                Notify.post(ctx, p.id.toInt(), "帶隊者回覆了你", "「${p.type.short}」：$text")
                toast("已回覆 ${p.nickname}")
            }
            Panel(border = if (p.waiting) fg.copy(alpha = 0.5f) else Line) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(reportIcon(p.type), fg, bg, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${p.nickname}：${p.type.label}", style = MaterialTheme.typography.titleMedium)
                        Text("${trip?.name ?: ""}・${fmtShort(p.time)}", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (p.type.urgent && p.waiting) Pill("緊急", Danger)
                }
                if (p.note.isNotBlank()) Text("補充：${p.note}")
                when {
                    p.reply != null -> Pill("已回覆：${p.reply}", Green, Icons.Rounded.CheckCircle)
                    !p.type.needsReply -> Pill("已讀，不需要回覆", Muted)
                    else -> {
                        Text("一鍵回覆", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        replyTemplates.forEach { tpl ->
                            OutlinedButton(
                                onClick = { send(tpl) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            ) { Text(tpl, Modifier.fillMaxWidth(), color = Ink, style = MaterialTheme.typography.bodyLarge) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(custom, { custom = it }, Modifier.weight(1f), placeholder = { Text("自己寫回覆") }, shape = RoundedCornerShape(14.dp))
                            IconButton(onClick = { send(custom) }, enabled = custom.isNotBlank()) { Icon(Icons.AutoMirrored.Rounded.Send, "送出回覆", tint = Green) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VolunteerSettings(store: Store, onReplayGuide: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header("設定", "志工模式")
        SettingsPanel(store, Role.VOLUNTEER, onReplayGuide)
    }
}

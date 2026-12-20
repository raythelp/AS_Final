package com.example.as_final

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.as_final.ui.theme.Cream
import com.example.as_final.ui.theme.Green
import com.example.as_final.ui.theme.GreenSoft
import com.example.as_final.ui.theme.Line
import com.example.as_final.ui.theme.Muted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ---------- 進入 App 的開場動畫：太陽從山後升起，標題浮現 ---------- */

@Composable
fun SplashIntro(onDone: () -> Unit) {
    val sun = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { sun.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
        delay(600)
        text.animateTo(1f, tween(800))
        delay(700)
        onDone()
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFFF4E0), Cream)))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDone),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SceneArt(
                Scene.PARK,
                Modifier.size(220.dp).scale(0.85f + 0.15f * sun.value).clip(CircleShape),
                sunRise = sun.value,
            )
            Spacer(Modifier.height(32.dp))
            Column(
                Modifier.alpha(text.value).graphicsLayer { translationY = (1 - text.value) * 40f },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("樂齡出遊", style = MaterialTheme.typography.displaySmall, color = Green)
                Spacer(Modifier.height(8.dp))
                Text("照自己的步調，安心出門走走", color = Muted, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/* ---------- 第一次使用：選身分、填稱呼 ---------- */

@Composable
fun RoleSetup(store: Store) {
    var role by remember { mutableStateOf<Role?>(null) }
    var name by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("歡迎使用樂齡出遊", style = MaterialTheme.typography.displaySmall, color = Green)
        Text("先告訴我們你是誰，畫面會依身分調整。之後在「設定」隨時可以切換。", color = Muted)
        Spacer(Modifier.height(8.dp))
        RoleCard(Icons.Rounded.Elderly, "我要參加出遊", "看行程、報名、出遊當天回報狀況", role == Role.ELDER) { role = Role.ELDER }
        RoleCard(Icons.Rounded.VolunteerActivism, "我是帶隊志工／據點人員", "建立出遊計畫、確認名額、回覆長者", role == Role.VOLUNTEER) { role = Role.VOLUNTEER }
        if (role != null) {
            OutlinedTextField(
                name, { if (it.length <= 20) name = it }, Modifier.fillMaxWidth(),
                label = { Text(if (role == Role.ELDER) "大家怎麼稱呼你？（例如：阿春）" else "你的名字（長者會看到）") },
                singleLine = true, shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            PrimaryButton("開始使用", enabled = name.isNotBlank()) {
                val r = role!!
                store.updateProfile {
                    if (r == Role.ELDER) it.copy(role = r, elderName = name.trim()) else it.copy(role = r, volunteerName = name.trim())
                }
            }
        }
    }
}

@Composable
private fun RoleCard(icon: ImageVector, title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    Panel(border = if (selected) Green else Line, bg = if (selected) GreenSoft else Color.White, onClick = onClick, padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, size = 64.dp, bg = if (selected) Color.White else GreenSoft)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(sub, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/* ---------- 使用教學（第一次進入，或在設定裡重看） ---------- */

private data class GuidePage(val icon: ImageVector, val scene: Scene, val title: String, val body: String)

private val elderGuide = listOf(
    GuidePage(Icons.AutoMirrored.Rounded.DirectionsWalk, Scene.PARK, "出門前，先看清楚要走多久",
        "每個出遊計畫都寫好每一段要走幾分鐘、哪裡有椅子、哪裡有廁所。\n寫「尚待確認」的地方，代表還沒有人實地確認過。"),
    GuidePage(Icons.Rounded.HowToReg, Scene.MUSEUM, "報名後，隨時看得到結果",
        "送出後會顯示「志工還沒確認」；變成「已確認名額」才是確定有位子，手機也會通知你。\n不想去了，截止前可以直接取消，不用說理由。"),
    GuidePage(Icons.Rounded.TouchApp, Scene.RIVER, "出遊當天，點一下就能回報",
        "首頁有大按鈕：「我很好」「想休息」「找不到隊伍」……\n只有帶隊者看得到，不會在群組公開。"),
    GuidePage(Icons.Rounded.Shield, Scene.FARM, "你的事，你自己決定",
        "不會自動通知家人，也不會追蹤你的位置。\n看不清楚時，可以按「唸給我聽」，或到「我的」把字放大。"),
)

private val volunteerGuide = listOf(
    GuidePage(Icons.Rounded.EditCalendar, Scene.PARK, "建立出遊計畫",
        "填寫時間、集合地點與名額，把路程拆成一段一段：走幾分鐘、路面、座位、廁所。"),
    GuidePage(Icons.Rounded.FactCheck, Scene.MUSEUM, "實地走過再打勾",
        "沒有確認的欄位，長者會看到「尚待確認」，不會假裝可用。\n資料越完整，長者越敢報名。"),
    GuidePage(Icons.Rounded.Groups, Scene.RIVER, "確認報名名額",
        "在計畫裡看報名名單，按「確認名額」或「額滿」，長者手機會收到通知。"),
    GuidePage(Icons.Rounded.Forum, Scene.TEMPLE, "接住長者的回報",
        "「回報」分頁會把需要回覆的排在最上面，可以一鍵用常用句回覆。\n請只承諾真的安排得到的事，例如還沒有車就不要說有車。"),
)

@Composable
fun Guide(role: Role, onDone: () -> Unit) {
    val pages = if (role == Role.ELDER) elderGuide else volunteerGuide
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("使用教學 ${pager.currentPage + 1}/${pages.size}", color = Muted, modifier = Modifier.weight(1f))
            TextButton(onClick = onDone) { Text("跳過") }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val p = pages[i]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    SceneArt(p.scene, Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(32.dp)))
                    Box(Modifier.padding(16.dp)) { IconBadge(p.icon, size = 76.dp, bg = Color.White) }
                }
                Spacer(Modifier.height(28.dp))
                Text(p.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(p.body, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(16.dp))
                SpeakButton(p.title + "。" + p.body)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            pages.indices.forEach { i ->
                val width by animateDpAsState(if (i == pager.currentPage) 28.dp else 10.dp, label = "dot")
                val alpha by animateFloatAsState(if (i == pager.currentPage) 1f else 0.3f, label = "a")
                Box(Modifier.padding(4.dp).height(10.dp).width(width).clip(CircleShape).background(Green.copy(alpha = alpha)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (pager.currentPage > 0) SecondaryButton("上一步", Modifier.weight(1f)) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
            PrimaryButton(if (last) "開始使用" else "下一步", Modifier.weight(1f)) {
                if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            }
        }
    }
}

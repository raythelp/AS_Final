package com.example.as_final

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.as_final.ui.theme.AS_FinalTheme
import com.example.as_final.ui.theme.Green
import com.example.as_final.ui.theme.GreenSoft
import kotlinx.coroutines.delay
import java.util.Locale

sealed interface Screen {
    // 長者
    data object EHome : Screen
    data object EPlans : Screen
    data object EMine : Screen
    data class EDetail(val id: String) : Screen
    data class ERegister(val id: String) : Screen
    // 志工
    data object VPlans : Screen
    data object VInbox : Screen
    data object VSettings : Screen
    data class VTrip(val id: String) : Screen
    data class VEdit(val id: String?) : Screen
}

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notify.init(this)
        val store = Store(applicationContext)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale.TAIWAN }
        // 正在唸的時候再按一次就停下來，不用等整段唸完
        val speak: (String) -> Unit = { tts?.run { if (isSpeaking) stop() else speak(it, TextToSpeech.QUEUE_FLUSH, null, "speak") } }
        setContent {
            AS_FinalTheme {
                val d = LocalDensity.current
                CompositionLocalProvider(
                    LocalSpeak provides speak,
                    LocalDensity provides Density(d.density, d.fontScale * store.profile.fontScale),
                ) { App(store) }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun App(store: Store) {
    var splash by remember { mutableStateOf(true) }
    var replayGuide by remember { mutableStateOf(false) }
    val p = store.profile
    val stage = when {
        splash -> 0
        p.role == null -> 1
        replayGuide || (p.role == Role.ELDER && !p.seenElderGuide) || (p.role == Role.VOLUNTEER && !p.seenVolunteerGuide) -> 2
        p.role == Role.ELDER -> 3
        else -> 4
    }
    Box(Modifier.fillMaxSize()) {
        Crossfade(stage, animationSpec = tween(500), label = "stage") { s ->
            when (s) {
                0 -> SplashIntro { splash = false }
                1 -> RoleSetup(store)
                2 -> Guide(p.role!!) {
                    replayGuide = false
                    store.updateProfile { if (it.role == Role.ELDER) it.copy(seenElderGuide = true) else it.copy(seenVolunteerGuide = true) }
                }
                3 -> Shell(store, Role.ELDER) { replayGuide = true }
                else -> Shell(store, Role.VOLUNTEER) { replayGuide = true }
            }
        }
    }
}

private data class Tab(val screen: Screen, val label: String, val icon: ImageVector, val badge: Int = 0)

@Composable
private fun Shell(store: Store, role: Role, onReplayGuide: () -> Unit) {
    val root = if (role == Role.ELDER) Screen.EHome else Screen.VPlans
    val stack = remember(role) { mutableStateListOf(root) }
    var forward by remember { mutableStateOf(true) }
    val go: (Screen) -> Unit = { forward = true; stack += it }
    val back: () -> Unit = { if (stack.size > 1) { forward = false; stack.removeAt(stack.lastIndex) } }
    val tab: (Screen) -> Unit = { forward = true; stack.clear(); stack += it }
    BackHandler(stack.size > 1) { back() }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { msg -> scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(msg) } }

    val now by produceState(System.currentTimeMillis()) { while (true) { delay(30_000); value = System.currentTimeMillis() } }
    var reportFor by remember { mutableStateOf<Pair<Trip, ReportType>?>(null) }
    var sent by remember { mutableStateOf<Pair<Trip, Report>?>(null) }

    val tabs = if (role == Role.ELDER) listOf(
        Tab(Screen.EHome, "首頁", Icons.Rounded.Home, store.reports.count { !it.seen }),
        Tab(Screen.EPlans, "出遊計畫", Icons.Rounded.Explore),
        Tab(Screen.EMine, "我的", Icons.Rounded.Person),
    ) else listOf(
        Tab(Screen.VPlans, "計畫管理", Icons.Rounded.EventNote, store.regs.count { it.status == RegStatus.PENDING }),
        Tab(Screen.VInbox, "長者回報", Icons.Rounded.Inbox, store.reports.count { it.waiting }),
        Tab(Screen.VSettings, "設定", Icons.Rounded.Settings),
    )
    val current = stack.last()
    val fullBleed = current is Screen.EDetail // 詳情頁的插圖延伸到狀態列

    CompositionLocalProvider(LocalToast provides toast) {
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = stack.first() == t.screen,
                        onClick = { tab(t.screen) },
                        icon = {
                            BadgedBox(badge = { if (t.badge > 0) Badge { Text("${t.badge}") } }) { Icon(t.icon, null) }
                        },
                        label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = GreenSoft),
                    )
                }
            }
        },
    ) { pad ->
        val top = if (fullBleed) 0.dp else pad.calculateTopPadding()
        Box(Modifier.fillMaxSize().padding(top = top, bottom = pad.calculateBottomPadding())) {
            AnimatedContent(
                current,
                transitionSpec = {
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(tween(300)) { it / 5 * dir } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(250)) { -it / 5 * dir } + fadeOut(tween(200)))
                },
                label = "nav",
            ) { s ->
                when (s) {
                    Screen.EHome -> ElderHome(store, now, { go(Screen.EDetail(it)) }, { tab(Screen.EPlans) }) { t, type -> reportFor = t to type }
                    Screen.EPlans -> ElderPlans(store) { go(Screen.EDetail(it)) }
                    Screen.EMine -> ElderMine(store, { go(Screen.EDetail(it)) }, onReplayGuide)
                    is Screen.EDetail -> store.trip(s.id)?.let { t ->
                        ElderTripDetail(store, t, back, { go(Screen.ERegister(t.id)) }, { tab(Screen.EMine) })
                    }
                    is Screen.ERegister -> store.trip(s.id)?.let { t ->
                        RegisterFlow(store, t, back, { tab(Screen.EHome) }, { tab(Screen.EMine) })
                    }
                    Screen.VPlans -> VolunteerPlans(store, { go(Screen.VTrip(it)) }, { go(Screen.VEdit(null)) }, { tab(Screen.VInbox) })
                    Screen.VInbox -> VolunteerInbox(store)
                    Screen.VSettings -> VolunteerSettings(store, onReplayGuide)
                    is Screen.VTrip -> store.trip(s.id)?.let { t -> VolunteerTrip(store, t, back) { go(Screen.VEdit(t.id)) } }
                    is Screen.VEdit -> TripEditor(store, s.id?.let(store::trip), back) { id ->
                        forward = false; stack.removeAt(stack.lastIndex)
                        if (s.id == null) go(Screen.VTrip(id))
                    }
                }
            }
        }
    }

    reportFor?.let { (t, type) ->
        ReportDialog(t, type, onSend = { note ->
            sent = t to store.addReport(t.id, type, note); reportFor = null
        }, onDismiss = { reportFor = null })
    }
    sent?.let { (t, r) -> ReportSentDialog(t, r) { sent = null } }
    }
}


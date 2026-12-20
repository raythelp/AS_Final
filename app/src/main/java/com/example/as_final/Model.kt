package com.example.as_final

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val PENDING_TEXT = "尚待確認"
const val HOUR = 3_600_000L
const val DAY = 24 * HOUR

enum class Role { ELDER, VOLUNTEER }

enum class Scene(val label: String) {
    PARK("公園綠地"), MUSEUM("文化館"), RIVER("河濱步道"), TEMPLE("老街廟宇"), FARM("田園農場")
}

/** 一段路程。欄位為 null 代表「尚待確認」，畫面不可預設為可用。 */
data class Segment(
    val from: String = "",
    val to: String = "",
    val walkMin: Int? = null,
    val surface: String? = null,
    val seats: String? = null,
    val toilet: String? = null,
    val checked: String? = null, // 查核日期與查核者
)

data class Trip(
    val id: String,
    val name: String,
    val desc: String,
    val scene: Scene,
    val start: Long,
    val returnTime: String,
    val meetPlace: String,
    val regDeadline: Long,
    val cancelDeadline: Long,
    val capacity: Int,
    val leader: String,
    val phone: String,
    val restPlan: String?, // 不走完全程時的安排；null = 尚無安排
    val segments: List<Segment>,
) {
    val pendingItems
        get() = segments.sumOf { s -> listOf(s.walkMin, s.surface, s.seats, s.toilet, s.checked).count { it == null } } +
            (if (restPlan == null) 1 else 0)
    val complete get() = segments.isNotEmpty() && pendingItems == 0
    val totalWalk get() = if (segments.isNotEmpty() && segments.all { it.walkMin != null }) segments.sumOf { it.walkMin!! } else null
    val longestWalk get() = segments.mapNotNull { it.walkMin }.maxOrNull()
    val over get() = System.currentTimeMillis() > start + 12 * HOUR
}

enum class RegStatus(val label: String) {
    PENDING("志工還沒確認"), CONFIRMED("已確認名額"), FULL("目前額滿"), CANCELLED("已取消")
}

data class Registration(
    val id: Long, val tripId: String, val nickname: String, val count: Int,
    val status: RegStatus, val mine: Boolean, val time: Long = id,
) {
    val active get() = status == RegStatus.PENDING || status == RegStatus.CONFIRMED
}

enum class ReportType(val label: String, val short: String, val needsReply: Boolean, val urgent: Boolean = false) {
    ARRIVED("我已到集合點", "已到集合點", false),
    OK("我很好，跟得上", "一切都好", false),
    REST("想休息一下", "想休息", true),
    LEAVE_EARLY("想了解提前離隊安排", "想提早離開", true),
    LOST("找不到隊伍", "找不到隊伍", true, urgent = true),
    OTHER("其他協助", "其他協助", true),
}

data class Report(
    val id: Long, val tripId: String, val nickname: String, val type: ReportType,
    val note: String, val time: Long, val reply: String? = null, val replyTime: Long? = null, val seen: Boolean = true,
) {
    val waiting get() = type.needsReply && reply == null
    val statusText
        get() = reply?.let { "帶隊者回覆：$it" }
            ?: if (type.needsReply) "等待帶隊者回覆（還沒有人處理，不代表已安排車輛或有人前往）" else "帶隊者會看到，不需要回覆"
}

data class Profile(
    val role: Role? = null,
    val elderName: String = "",
    val volunteerName: String = "",
    val fontScale: Float = 1f,
    val seenElderGuide: Boolean = false,
    val seenVolunteerGuide: Boolean = false,
)

/* ---------- 規則（有單元測試） ---------- */

fun validateRegistration(nickname: String, count: Int, seatsLeft: Int, deadline: Long = Long.MAX_VALUE, now: Long = 0): String? = when {
    now >= deadline -> "報名已經截止了"
    nickname.isBlank() -> "請輸入稱呼，方便志工認出你"
    nickname.trim().length > 20 -> "稱呼請在 20 個字以內"
    count !in 1..2 -> "人數只能是 1 人或 2 人"
    count > seatsLeft -> if (seatsLeft <= 0) "這次名額已滿" else "目前只剩 $seatsLeft 個名額"
    else -> null
}

/** [used] = 已報名（含待確認）的人數，名額不能改得比它少。 */
fun validateTrip(t: Trip, used: Int = 0): String? = when {
    t.name.isBlank() -> "請填寫計畫名稱"
    t.meetPlace.isBlank() -> "請填寫集合地點"
    t.leader.isBlank() -> "請填寫帶隊者稱呼"
    t.phone.count(Char::isDigit) < 8 -> "請填寫帶隊者電話，長者需要時才打得通"
    t.capacity !in 1..200 -> "名額請填 1 到 200"
    t.capacity < used -> "已經有 $used 人報名，名額不能少於 $used"
    t.regDeadline > t.start -> "報名截止要早於出發時間"
    t.cancelDeadline > t.start -> "取消截止要早於出發時間"
    t.segments.any { it.from.isBlank() || it.to.isBlank() } -> "每一段都要填起點和終點"
    t.segments.any { (it.walkMin ?: 0) !in 0..300 } -> "步行分鐘數請填 0 到 300"
    else -> null
}

/** 自己仍有效的報名；同一行程只能有一筆，避免重複申請。 */
fun activeReg(regs: List<Registration>, tripId: String) = regs.lastOrNull { it.mine && it.tripId == tripId && it.active }

fun usedSeats(regs: List<Registration>, tripId: String) = regs.filter { it.tripId == tripId && it.active }.sumOf { it.count }

/* ---------- 時間格式 ---------- */

fun fmtToday(t: Long): String = SimpleDateFormat("M月d日 EEEE", Locale.TAIWAN).format(t)
fun fmtDate(t: Long): String = SimpleDateFormat("M月d日 (E) HH:mm", Locale.TAIWAN).format(t)
fun fmtDay(t: Long): String = SimpleDateFormat("M/d (E)", Locale.TAIWAN).format(t)
fun fmtTime(t: Long): String = SimpleDateFormat("HH:mm", Locale.TAIWAN).format(t)
fun fmtShort(t: Long): String = SimpleDateFormat("M/d HH:mm", Locale.TAIWAN).format(t)
fun fmtIso(t: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.TAIWAN).format(t)

/** 「還有 3 天 5 小時」這類白話倒數。 */
fun countdown(target: Long, now: Long): String {
    val d = target - now
    if (d <= 0) return "已經開始"
    val days = d / DAY; val hours = (d % DAY) / HOUR; val mins = (d % HOUR) / 60_000
    return when {
        days > 0 -> "還有 $days 天 $hours 小時"
        hours > 0 -> "還有 $hours 小時 $mins 分"
        else -> "還有 $mins 分鐘"
    }
}

fun at(daysFromNow: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, daysFromNow); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/* ---------- 初次安裝的範例計畫（日期相對於今天，示範時永遠有效） ---------- */

fun seedTrips(): List<Trip> {
    val checked = "${fmtIso(System.currentTimeMillis() - 2 * DAY)} 志工阿明實地走過"
    return listOf(
        Trip(
            "park", "社區公園半日遊", "到公園慢慢走、看花，途經平坦步道與休息涼亭。可依自己的步調，不必走完全程。",
            Scene.PARK, at(3, 9), "12:00", "社區活動中心大門口", at(1, 18), at(2, 18), 20, "阿明", "0912345678",
            "不想走完全程的人，可以留在「休息亭」坐著等，大家回程會經過這裡會合，帶隊者會打電話聯絡在休息的人。\n限制：提早回社區目前「沒有」安排車輛，需先和帶隊者討論。",
            listOf(
                Segment("集合處", "公園入口", 5, "平坦水泥路，無階梯", "途中有公園長椅", "無廁所", checked),
                Segment("公園入口", "園內步道", 12, "輕微坡道柏油路，無階梯", "步道兩側有休閒椅", "涼亭旁有無障礙廁所", checked),
                Segment("園內步道", "休息亭", 3, "石板路，無階梯", "休息亭內有座椅", "休息亭旁廁所（08:00–17:00）", checked),
            ),
        ),
        Trip(
            "museum", "文化館慢步行", "搭車到文化館看老照片展，館內有電梯與座椅。部分路段資訊還在確認中。",
            Scene.MUSEUM, at(10, 9, 30), "12:30", "社區活動中心大門口（搭車前往）", at(8, 18), at(9, 18), 15, "小芳", "0923456789",
            null,
            listOf(
                Segment("下車處", "文化館入口", 4, "平坦人行道，入口有斜坡", "入口旁有長椅", null, checked),
                Segment("文化館入口", "展區", null, "館內平面，有電梯", null, "館內有廁所", null),
            ),
        ),
        Trip(
            "river", "河濱賞花散步", "沿著河濱自行車道旁的步道賞花，全程平坦，有多處涼亭。",
            Scene.RIVER, at(17, 8, 30), "11:30", "社區活動中心大門口（搭車前往）", at(14, 18), at(16, 12), 25, "阿明", "0912345678",
            "走累了可以在第一個涼亭等，大家折返時會經過。帶隊者會打電話確認。",
            listOf(
                Segment("下車處", "第一涼亭", 8, "平坦步道，無階梯", "涼亭內有長椅", "停車場旁有廁所", checked),
                Segment("第一涼亭", "花海區", 10, "平坦步道，部分碎石", "花海區有休閒椅", "無廁所", checked),
                Segment("花海區", "下車處", 15, "原路折返", "沿途有長椅", "停車場旁有廁所", checked),
            ),
        ),
    )
}

/** 資料只存在這台手機（SharedPreferences），長者與志工兩種身分共用。 */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("outing", Context.MODE_PRIVATE)
    val trips = mutableStateListOf<Trip>()
    val regs = mutableStateListOf<Registration>()
    val reports = mutableStateListOf<Report>()
    var profile by mutableStateOf(Profile())
        private set

    init {
        if (!prefs.contains("trips")) seed()
        else runCatching { load() }.onFailure {
            // 讀不懂舊資料（例如改版後欄位變了）：原文另存一份，不要讓 App 一開就閃退
            prefs.edit().apply { KEYS.forEach { k -> putString("broken_$k", prefs.getString(k, null)) } }.apply()
            trips.clear(); regs.clear(); reports.clear(); profile = Profile()
            seed()
        }
    }

    fun trip(id: String) = trips.firstOrNull { it.id == id }
    fun seatsLeft(t: Trip) = t.capacity - usedSeats(regs, t.id)

    fun updateProfile(f: (Profile) -> Profile) { profile = f(profile); save() }

    fun saveTrip(t: Trip) {
        val i = trips.indexOfFirst { it.id == t.id }
        if (i >= 0) trips[i] = t else trips += t
        save()
    }

    fun deleteTrip(id: String) {
        trips.removeAll { it.id == id }; regs.removeAll { it.tripId == id }; reports.removeAll { it.tripId == id }
        save()
    }

    /** 重按或重開畫面都不會新增相同報名，直接回傳既有那筆。 */
    fun register(tripId: String, nickname: String, count: Int): Registration {
        activeReg(regs, tripId)?.let { return it }
        return Registration(System.currentTimeMillis(), tripId, nickname.trim(), count, RegStatus.PENDING, mine = true)
            .also { regs += it; save() }
    }

    fun setStatus(id: Long, status: RegStatus) {
        val i = regs.indexOfFirst { it.id == id }
        if (i >= 0) { regs[i] = regs[i].copy(status = status); save() }
    }

    fun addReport(tripId: String, type: ReportType, note: String): Report {
        val now = System.currentTimeMillis()
        return Report(now, tripId, profile.elderName.ifBlank { "長者" }, type, note.trim(), now)
            .also { reports += it; save() }
    }

    fun reply(id: Long, text: String) {
        val i = reports.indexOfFirst { it.id == id }
        if (i >= 0) { reports[i] = reports[i].copy(reply = text.trim(), replyTime = System.currentTimeMillis(), seen = false); save() }
    }

    fun markRepliesSeen() {
        reports.forEachIndexed { i, r -> if (!r.seen) reports[i] = r.copy(seen = true) }
        save()
    }

    private fun seed() {
        trips += seedTrips()
        // 其他長者的報名，讓名額與志工名單看起來像真的據點
        val now = System.currentTimeMillis()
        regs += Registration(now - 5000, "park", "王阿姨", 2, RegStatus.CONFIRMED, false)
        regs += Registration(now - 4000, "park", "陳伯伯", 1, RegStatus.PENDING, false)
        regs += Registration(now - 3000, "museum", "林奶奶", 1, RegStatus.CONFIRMED, false)
        regs += Registration(now - 2000, "river", "黃阿公", 2, RegStatus.PENDING, false)
        save()
    }

    private fun load() {
        JSONArray(prefs.getString("trips", "[]")).objects().forEach { trips += tripFrom(it) }
        JSONArray(prefs.getString("regs", "[]")).objects().forEach {
            regs += Registration(
                it.getLong("id"), it.getString("trip"), it.getString("nick"), it.getInt("count"),
                RegStatus.valueOf(it.getString("status")), it.getBoolean("mine"), it.optLong("time", it.getLong("id")),
            )
        }
        JSONArray(prefs.getString("reports", "[]")).objects().forEach {
            reports += Report(
                it.getLong("id"), it.getString("trip"), it.getString("nick"), ReportType.valueOf(it.getString("type")),
                it.getString("note"), it.getLong("time"), it.str("reply"),
                if (it.isNull("replyTime")) null else it.getLong("replyTime"), it.optBoolean("seen", true),
            )
        }
        prefs.getString("profile", null)?.let { JSONObject(it) }?.let {
            profile = Profile(
                it.str("role")?.let(Role::valueOf), it.getString("elder"), it.getString("volunteer"),
                it.getDouble("font").toFloat(), it.getBoolean("guideE"), it.getBoolean("guideV"),
            )
        }
    }

    private fun save() {
        prefs.edit()
            .putString("trips", JSONArray(trips.map(::tripJson)).toString())
            .putString("regs", JSONArray(regs.map {
                JSONObject().put("id", it.id).put("trip", it.tripId).put("nick", it.nickname).put("count", it.count)
                    .put("status", it.status.name).put("mine", it.mine).put("time", it.time)
            }).toString())
            .putString("reports", JSONArray(reports.map {
                JSONObject().put("id", it.id).put("trip", it.tripId).put("nick", it.nickname).put("type", it.type.name)
                    .put("note", it.note).put("time", it.time).put("reply", it.reply ?: JSONObject.NULL)
                    .put("replyTime", it.replyTime ?: JSONObject.NULL).put("seen", it.seen)
            }).toString())
            .putString("profile", profile.let {
                JSONObject().put("role", it.role?.name ?: JSONObject.NULL).put("elder", it.elderName).put("volunteer", it.volunteerName)
                    .put("font", it.fontScale.toDouble()).put("guideE", it.seenElderGuide).put("guideV", it.seenVolunteerGuide)
            }.toString())
            .apply()
    }
}

private val KEYS = listOf("trips", "regs", "reports", "profile")

private fun JSONObject.str(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)
private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
private fun Any?.orNull(): Any = this ?: JSONObject.NULL

private fun tripJson(t: Trip) = JSONObject()
    .put("id", t.id).put("name", t.name).put("desc", t.desc).put("scene", t.scene.name).put("start", t.start)
    .put("ret", t.returnTime).put("meet", t.meetPlace).put("regDl", t.regDeadline).put("canDl", t.cancelDeadline)
    .put("cap", t.capacity).put("leader", t.leader).put("phone", t.phone).put("rest", t.restPlan.orNull())
    .put("segs", JSONArray(t.segments.map {
        JSONObject().put("from", it.from).put("to", it.to).put("walk", it.walkMin.orNull()).put("surface", it.surface.orNull())
            .put("seats", it.seats.orNull()).put("toilet", it.toilet.orNull()).put("checked", it.checked.orNull())
    }))

private fun tripFrom(o: JSONObject) = Trip(
    o.getString("id"), o.getString("name"), o.getString("desc"), Scene.valueOf(o.getString("scene")), o.getLong("start"),
    o.getString("ret"), o.getString("meet"), o.getLong("regDl"), o.getLong("canDl"), o.getInt("cap"),
    o.getString("leader"), o.getString("phone"), o.str("rest"),
    o.getJSONArray("segs").objects().map {
        Segment(
            it.getString("from"), it.getString("to"), if (it.isNull("walk")) null else it.getInt("walk"),
            it.str("surface"), it.str("seats"), it.str("toilet"), it.str("checked"),
        )
    },
)

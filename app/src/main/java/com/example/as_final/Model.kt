package com.example.as_final

import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.contentValuesOf
import androidx.core.database.sqlite.transaction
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

/** 資料表結構。資料只存在這台手機的 SQLite（outing.db），長者與志工兩種身分共用。 */
private class Db(ctx: Context) : SQLiteOpenHelper(ctx, DB_NAME, null, 1) {
    override fun onConfigure(db: SQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)

    override fun onCreate(db: SQLiteDatabase) = listOf(
        """CREATE TABLE trips(id TEXT PRIMARY KEY, name TEXT NOT NULL, descr TEXT NOT NULL, scene TEXT NOT NULL,
            start INTEGER NOT NULL, ret TEXT NOT NULL, meet TEXT NOT NULL, reg_dl INTEGER NOT NULL, can_dl INTEGER NOT NULL,
            cap INTEGER NOT NULL, leader TEXT NOT NULL, phone TEXT NOT NULL, rest TEXT)""",
        // 欄位 NULL = 尚待確認
        """CREATE TABLE segments(trip_id TEXT NOT NULL REFERENCES trips(id) ON DELETE CASCADE, pos INTEGER NOT NULL,
            from_place TEXT NOT NULL, to_place TEXT NOT NULL, walk INTEGER, surface TEXT, seats TEXT, toilet TEXT, checked TEXT,
            PRIMARY KEY(trip_id, pos))""",
        """CREATE TABLE regs(id INTEGER PRIMARY KEY, trip_id TEXT NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
            nick TEXT NOT NULL, people INTEGER NOT NULL, status TEXT NOT NULL, mine INTEGER NOT NULL, time INTEGER NOT NULL)""",
        """CREATE TABLE reports(id INTEGER PRIMARY KEY, trip_id TEXT NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
            nick TEXT NOT NULL, type TEXT NOT NULL, note TEXT NOT NULL, time INTEGER NOT NULL,
            reply TEXT, reply_time INTEGER, seen INTEGER NOT NULL)""",
        """CREATE TABLE profile(id INTEGER PRIMARY KEY CHECK(id = 1), role TEXT, elder TEXT NOT NULL, volunteer TEXT NOT NULL,
            font REAL NOT NULL, guide_e INTEGER NOT NULL, guide_v INTEGER NOT NULL)""",
    ).forEach(db::execSQL)

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {} // 第一版，之後改欄位再寫升級
}

/** 畫面讀記憶體裡的清單，每次修改同時寫進 SQLite。 */
class Store(private val context: Context) {
    // shortcut: 在主執行緒寫資料庫，資料只有幾十筆感覺不到；資料量變大再改背景執行緒。
    private var db = Db(context).writableDatabase
    val trips = mutableStateListOf<Trip>()
    val regs = mutableStateListOf<Registration>()
    val reports = mutableStateListOf<Report>()
    var profile by mutableStateOf(Profile())
        private set

    init {
        if (DatabaseUtils.queryNumEntries(db, "profile") == 0L) seed() // 第一次開啟
        else runCatching { load() }.onFailure {
            // 讀不懂舊資料（例如改版後欄位變了）：原檔另存一份，不要讓 App 一開就閃退
            db.close()
            context.getDatabasePath(DB_NAME).copyTo(context.getDatabasePath("$DB_NAME.broken"), overwrite = true)
            context.deleteDatabase(DB_NAME)
            db = Db(context).writableDatabase
            trips.clear(); regs.clear(); reports.clear(); profile = Profile()
            seed()
        }
    }

    fun trip(id: String) = trips.firstOrNull { it.id == id }
    fun seatsLeft(t: Trip) = t.capacity - usedSeats(regs, t.id)

    fun updateProfile(f: (Profile) -> Profile) { profile = f(profile); writeProfile() }

    fun saveTrip(t: Trip) {
        val i = trips.indexOfFirst { it.id == t.id }
        if (i >= 0) trips[i] = t else trips += t
        db.transaction { writeTrip(t) }
    }

    /** 報名、回報、路段會跟著資料表的 ON DELETE CASCADE 一起刪掉。 */
    fun deleteTrip(id: String) {
        trips.removeAll { it.id == id }; regs.removeAll { it.tripId == id }; reports.removeAll { it.tripId == id }
        db.delete("trips", "id = ?", arrayOf(id))
    }

    /** 重按或重開畫面都不會新增相同報名，直接回傳既有那筆。 */
    fun register(tripId: String, nickname: String, count: Int): Registration {
        activeReg(regs, tripId)?.let { return it }
        val now = System.currentTimeMillis()
        return Registration(newId(now, regs.map { it.id }), tripId, nickname.trim(), count, RegStatus.PENDING, mine = true, time = now)
            .also { regs += it; insertReg(it) }
    }

    fun setStatus(id: Long, status: RegStatus) {
        val i = regs.indexOfFirst { it.id == id }
        if (i < 0) return
        regs[i] = regs[i].copy(status = status)
        db.update("regs", contentValuesOf("status" to status.name), "id = ?", arrayOf("$id"))
    }

    fun addReport(tripId: String, type: ReportType, note: String): Report {
        val now = System.currentTimeMillis()
        return Report(newId(now, reports.map { it.id }), tripId, profile.elderName.ifBlank { "長者" }, type, note.trim(), now).also {
            reports += it
            db.insertOrThrow("reports", null, contentValuesOf(
                "id" to it.id, "trip_id" to it.tripId, "nick" to it.nickname, "type" to it.type.name, "note" to it.note,
                "time" to it.time, "reply" to it.reply, "reply_time" to it.replyTime, "seen" to it.seen,
            ))
        }
    }

    fun reply(id: Long, text: String) {
        val i = reports.indexOfFirst { it.id == id }
        if (i < 0) return
        val r = reports[i].copy(reply = text.trim(), replyTime = System.currentTimeMillis(), seen = false).also { reports[i] = it }
        db.update("reports", contentValuesOf("reply" to r.reply, "reply_time" to r.replyTime, "seen" to false), "id = ?", arrayOf("$id"))
    }

    fun markRepliesSeen() {
        reports.forEachIndexed { i, r -> if (!r.seen) reports[i] = r.copy(seen = true) }
        db.update("reports", contentValuesOf("seen" to true), "seen = 0", null)
    }

    private fun seed() {
        trips += seedTrips()
        // 其他長者的報名，讓名額與志工名單看起來像真的據點
        val now = System.currentTimeMillis()
        regs += Registration(now - 5000, "park", "王阿姨", 2, RegStatus.CONFIRMED, false)
        regs += Registration(now - 4000, "park", "陳伯伯", 1, RegStatus.PENDING, false)
        regs += Registration(now - 3000, "museum", "林奶奶", 1, RegStatus.CONFIRMED, false)
        regs += Registration(now - 2000, "river", "黃阿公", 2, RegStatus.PENDING, false)
        db.transaction { trips.forEach(::writeTrip); regs.forEach(::insertReg); writeProfile() } // 寫一半失敗就整批不算
    }

    private fun load() {
        db.rawQuery("SELECT * FROM trips ORDER BY rowid", null).use { c ->
            while (c.moveToNext()) {
                val id = c.str("id")
                trips += Trip(
                    id, c.str("name"), c.str("descr"), Scene.valueOf(c.str("scene")), c.long("start"), c.str("ret"),
                    c.str("meet"), c.long("reg_dl"), c.long("can_dl"), c.int("cap"), c.str("leader"), c.str("phone"),
                    c.strOrNull("rest"), segments(id),
                )
            }
        }
        db.rawQuery("SELECT * FROM regs ORDER BY rowid", null).use { c ->
            while (c.moveToNext()) regs += Registration(
                c.long("id"), c.str("trip_id"), c.str("nick"), c.int("people"),
                RegStatus.valueOf(c.str("status")), c.bool("mine"), c.long("time"),
            )
        }
        db.rawQuery("SELECT * FROM reports ORDER BY rowid", null).use { c ->
            while (c.moveToNext()) reports += Report(
                c.long("id"), c.str("trip_id"), c.str("nick"), ReportType.valueOf(c.str("type")), c.str("note"),
                c.long("time"), c.strOrNull("reply"), if (c.isNull(c.col("reply_time"))) null else c.long("reply_time"), c.bool("seen"),
            )
        }
        db.rawQuery("SELECT * FROM profile", null).use { c ->
            if (c.moveToFirst()) profile = Profile(
                c.strOrNull("role")?.let(Role::valueOf), c.str("elder"), c.str("volunteer"),
                c.getFloat(c.col("font")), c.bool("guide_e"), c.bool("guide_v"),
            )
        }
    }

    private fun segments(tripId: String) = db.rawQuery("SELECT * FROM segments WHERE trip_id = ? ORDER BY pos", arrayOf(tripId)).use { c ->
        buildList {
            while (c.moveToNext()) add(Segment(
                c.str("from_place"), c.str("to_place"), if (c.isNull(c.col("walk"))) null else c.int("walk"),
                c.strOrNull("surface"), c.strOrNull("seats"), c.strOrNull("toilet"), c.strOrNull("checked"),
            ))
        }
    }

    /** 先 UPDATE 再 INSERT：用 REPLACE 會先刪掉舊列，連帶 CASCADE 刪光這個行程的報名。 */
    private fun writeTrip(t: Trip) {
        val v = contentValuesOf(
            "id" to t.id, "name" to t.name, "descr" to t.desc, "scene" to t.scene.name, "start" to t.start,
            "ret" to t.returnTime, "meet" to t.meetPlace, "reg_dl" to t.regDeadline, "can_dl" to t.cancelDeadline,
            "cap" to t.capacity, "leader" to t.leader, "phone" to t.phone, "rest" to t.restPlan,
        )
        if (db.update("trips", v, "id = ?", arrayOf(t.id)) == 0) db.insertOrThrow("trips", null, v)
        db.delete("segments", "trip_id = ?", arrayOf(t.id))
        t.segments.forEachIndexed { i, s ->
            db.insertOrThrow("segments", null, contentValuesOf(
                "trip_id" to t.id, "pos" to i, "from_place" to s.from, "to_place" to s.to, "walk" to s.walkMin,
                "surface" to s.surface, "seats" to s.seats, "toilet" to s.toilet, "checked" to s.checked,
            ))
        }
    }

    private fun insertReg(r: Registration) = db.insertOrThrow("regs", null, contentValuesOf(
        "id" to r.id, "trip_id" to r.tripId, "nick" to r.nickname, "people" to r.count,
        "status" to r.status.name, "mine" to r.mine, "time" to r.time,
    ))

    private fun writeProfile() = profile.let {
        db.insertWithOnConflict("profile", null, contentValuesOf(
            "id" to 1, "role" to it.role?.name, "elder" to it.elderName, "volunteer" to it.volunteerName,
            "font" to it.fontScale, "guide_e" to it.seenElderGuide, "guide_v" to it.seenVolunteerGuide,
        ), SQLiteDatabase.CONFLICT_REPLACE)
    }
}

private const val DB_NAME = "outing.db"

/** 用時間當主鍵；同一毫秒連按兩次時往後加 1，避免主鍵重複寫不進資料庫。 */
private fun newId(now: Long, used: List<Long>) = maxOf(now, (used.maxOrNull() ?: 0) + 1)

private fun Cursor.col(k: String) = getColumnIndexOrThrow(k)
private fun Cursor.str(k: String): String = getString(col(k))
private fun Cursor.strOrNull(k: String): String? = if (isNull(col(k))) null else getString(col(k))
private fun Cursor.int(k: String) = getInt(col(k))
private fun Cursor.long(k: String) = getLong(col(k))
private fun Cursor.bool(k: String) = getInt(col(k)) != 0

package com.example.as_final

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 存檔寫進去、重開 App 讀回來要一模一樣（會清掉這台裝置上 App 的資料）。 */
@RunWith(AndroidJUnit4::class)
class StoreTest {
    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clear() { ctx.deleteDatabase("outing.db"); ctx.getDatabasePath("outing.db.broken").delete() }

    @Test
    fun dataSurvivesRestart() {
        val a = Store(ctx)
        a.updateProfile { it.copy(role = Role.ELDER, elderName = "阿春", fontScale = 1.3f, seenElderGuide = true) }
        val reg = a.register("museum", "阿春", 2)
        a.setStatus(reg.id, RegStatus.CONFIRMED)
        val rep = a.addReport("museum", ReportType.LOST, "在廁所旁")
        a.reply(rep.id, "我過去找你")
        a.addReport("museum", ReportType.OK, "") // 沒有回覆的回報，null 欄位也要存得回來

        val b = Store(ctx)
        assertEquals(a.trips.toList(), b.trips.toList())
        assertEquals(a.regs.toList(), b.regs.toList())
        assertEquals(a.reports.toList(), b.reports.toList())
        assertEquals(a.profile, b.profile)
    }

    @Test
    fun brokenDataDoesNotCrash() {
        Store(ctx)
        SQLiteDatabase.openDatabase(ctx.getDatabasePath("outing.db").path, null, SQLiteDatabase.OPEN_READWRITE)
            .use { it.execSQL("UPDATE regs SET status = '看不懂的狀態'") }
        val s = Store(ctx)
        assertTrue(s.trips.isNotEmpty()) // 改用範例資料啟動
        assertTrue(ctx.getDatabasePath("outing.db.broken").exists()) // 原本的資料庫另存一份
    }
}

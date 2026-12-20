package com.example.as_final

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ModelTest {
    private val park = seedTrips().first { it.id == "park" }
    private val museum = seedTrips().first { it.id == "museum" }

    @Test
    fun registrationValidation() {
        assertNotNull(validateRegistration("  ", 1, 10))
        assertNotNull(validateRegistration("阿春", 3, 10))
        assertNotNull(validateRegistration("阿春", 2, 1)) // 只剩 1 位
        assertNotNull(validateRegistration("阿春", 1, 0)) // 額滿
        assertNull(validateRegistration("阿春", 2, 2))
    }

    @Test
    fun activeRegOnlyMineAndActive() {
        val regs = listOf(
            Registration(1, "park", "a", 1, RegStatus.CANCELLED, true),
            Registration(2, "park", "a", 1, RegStatus.FULL, true),
            Registration(3, "park", "王阿姨", 2, RegStatus.CONFIRMED, false),
        )
        assertNull(activeReg(regs, "park"))
        assertEquals(4L, activeReg(regs + Registration(4, "park", "a", 2, RegStatus.PENDING, true), "park")!!.id)
        assertEquals(2, usedSeats(regs, "park")) // 只算有效的報名
    }

    @Test
    fun walkSummaryAndPendingItems() {
        assertEquals(20, park.totalWalk)
        assertEquals(12, park.longestWalk)
        assertEquals(true, park.complete)
        assertNull(museum.totalWalk)
        assertEquals(false, museum.complete)
        assertEquals(5, museum.pendingItems) // 4 個空欄位 + 沒有休息安排
    }

    @Test
    fun tripValidation() {
        assertNull(validateTrip(park))
        assertNotNull(validateTrip(park.copy(name = " ")))
        assertNotNull(validateTrip(park.copy(regDeadline = park.start + 1)))
        assertNotNull(validateTrip(park.copy(segments = listOf(Segment("", "公園")))))
        assertNotNull(validateTrip(park.copy(phone = ""))) // 長者走失時要打得通
        assertNotNull(validateTrip(park.copy(leader = " ")))
        assertNotNull(validateTrip(park, used = 21)) // 名額不能少於已報名人數
        assertNull(validateTrip(park, used = 20))
    }

    @Test
    fun registrationAfterDeadline() {
        assertNotNull(validateRegistration("阿春", 1, 10, deadline = 100, now = 100))
        assertNull(validateRegistration("阿春", 1, 10, deadline = 100, now = 99))
    }

    @Test
    fun countdownText() {
        assertEquals("還有 2 天 3 小時", countdown(2 * DAY + 3 * HOUR + 5, 0))
        assertEquals("還有 45 分鐘", countdown(45 * 60_000L, 0))
        assertEquals("已經開始", countdown(0, 1))
    }
}

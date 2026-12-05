package com.gervasio.licham

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LunarCalendarTest {

    private fun lunar(y: Int, m: Int, d: Int) = LunarCalendar.fromSolar(LocalDate.of(y, m, d))

    @Test
    fun tetNguyenDan() {
        // Mùng 1 Tết các năm
        assertEquals(LunarDate(1, 1, 2024, false), lunar(2024, 2, 10))
        assertEquals(LunarDate(1, 1, 2025, false), lunar(2025, 1, 29))
        assertEquals(LunarDate(1, 1, 2026, false), lunar(2026, 2, 17))
        assertEquals(LunarDate(1, 1, 2027, false), lunar(2027, 2, 6))
    }

    @Test
    fun thangNhuan2025() {
        // Năm 2025 nhuận tháng 6
        assertEquals(LunarDate(1, 6, 2025, true), lunar(2025, 7, 25))
        assertEquals(LunarDate(2, 7, 2025, false), lunar(2025, 8, 24))
    }

    @Test
    fun cuoiNamDuong() {
        assertEquals(LunarDate(28, 10, 2026, false), lunar(2026, 12, 6))
        assertEquals(LunarDate(1, 11, 2026, false), lunar(2026, 12, 9))
        assertEquals(LunarDate(24, 11, 2026, false), lunar(2027, 1, 1))
    }

    @Test
    fun canChiVaHienThi() {
        assertEquals("Bính Ngọ", LunarCalendar.canChiYear(2026))
        assertEquals("Ất Tỵ", LunarCalendar.canChiYear(2025))
        assertEquals("1/6N", LunarCalendar.shortText(LunarDate(1, 6, 2025, true)))
        assertEquals("CN", LunarCalendar.weekdayShort(LocalDate.of(2026, 12, 6)))
        assertEquals("T2", LunarCalendar.weekdayShort(LocalDate.of(2026, 12, 7)))
    }
}

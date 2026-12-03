package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.orders.templateDueAt
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class OrderTemplatePresentationTest {
    private val cairo = ZoneId.of("Africa/Cairo")
    private val now = LocalDateTime.of(2026, 9, 3, 18, 45).atZone(cairo).toInstant().toEpochMilli()

    @Test fun noDurationMeansNoDueDate() {
        assertEquals(0L, templateDueAt(null, now, cairo))
    }

    @Test fun durationUsesLocalCalendarAndStartsAtLocalMidnight() {
        val expected = LocalDateTime.of(2026, 9, 8, 0, 0).atZone(cairo).toInstant().toEpochMilli()
        assertEquals(expected, templateDueAt(5, now, cairo))
    }

    @Test fun zeroDaysMeansTodayNotTwentyFourHoursFromNow() {
        val expected = LocalDateTime.of(2026, 9, 3, 0, 0).atZone(cairo).toInstant().toEpochMilli()
        assertEquals(expected, templateDueAt(0, now, cairo))
    }
}

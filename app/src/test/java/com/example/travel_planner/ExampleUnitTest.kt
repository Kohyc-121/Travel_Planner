package com.example.travel_planner

import com.example.travel_planner.data.BookingFormatUtils
import org.junit.Test
import org.junit.Assert.*

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testFormatTimeAmPm() {
        assertEquals("12pm", BookingFormatUtils.formatTimeAmPm("12:00", concise = true))
        assertEquals("12:00 PM", BookingFormatUtils.formatTimeAmPm("12:00", concise = false))
        assertEquals("8am", BookingFormatUtils.formatTimeAmPm("08:00", concise = true))
        assertEquals("08:00 AM", BookingFormatUtils.formatTimeAmPm("08:00", concise = false))
        assertEquals("12:30pm", BookingFormatUtils.formatTimeAmPm("12:30", concise = true))
    }

    @Test
    fun testFormatFlightDateTimeRange() {
        // Overnight flight: Mar 1 12pm -> Mar 2 8am
        val range1 = BookingFormatUtils.formatFlightDateTimeRange("2026-03-01", "12:00", "08:00")
        assertEquals("Mar 1 12pm → Mar 2 8am", range1)

        // Same day flight: Mar 1 9am -> Mar 1 11:30am
        val range2 = BookingFormatUtils.formatFlightDateTimeRange("2026-03-01", "09:00", "11:30")
        assertEquals("Mar 1 9am → Mar 1 11:30am", range2)
    }
}
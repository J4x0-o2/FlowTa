package com.j4x.flowta.feature.debts.presentation

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class PickerDatesTest {

    private val bogota = ZoneId.of("America/Bogota") // UTC-5
    private val auckland = ZoneId.of("Pacific/Auckland") // UTC+13 in december

    private fun utcMidnight(y: Int, m: Int, d: Int) =
        LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun localMidnight(y: Int, m: Int, d: Int, zone: ZoneId) =
        LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun pickerMillis_becomeLocalMidnightOfTheSameCalendarDate() {
        assertEquals(localMidnight(2026, 12, 5, bogota), pickerMillisToLocalMillis(utcMidnight(2026, 12, 5), bogota))
        assertEquals(localMidnight(2026, 12, 5, auckland), pickerMillisToLocalMillis(utcMidnight(2026, 12, 5), auckland))
    }

    @Test
    fun localMillis_becomeUtcMidnightForThePicker() {
        assertEquals(utcMidnight(2026, 12, 5), localMillisToPickerMillis(localMidnight(2026, 12, 5, bogota), bogota))
        assertEquals(utcMidnight(2026, 12, 5), localMillisToPickerMillis(localMidnight(2026, 12, 5, auckland), auckland))
    }
}

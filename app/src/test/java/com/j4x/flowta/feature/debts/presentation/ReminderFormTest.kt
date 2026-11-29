package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderFormTest {

    private val zone = ZoneId.of("America/Bogota")
    private val now = Instant.parse("2026-11-28T15:00:00Z") // sat 28 nov 2026, 10:00 local

    private fun millis(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun monthly_buildsAReminderFromTheDayText() {
        val form = ReminderForm(kind = ReminderKind.MONTHLY, dayOfMonthText = "10", minuteOfDay = 540)
        assertEquals(DebtReminder.Monthly(10, 540), form.toReminder())
    }

    @Test
    fun monthly_rejectsMissingOrOutOfRangeDays() {
        listOf("", "0", "32", "x").forEach {
            assertNull("day '$it'", ReminderForm(ReminderKind.MONTHLY, dayOfMonthText = it).toReminder())
        }
        assertEquals(
            DebtReminder.Monthly(31, 540),
            ReminderForm(ReminderKind.MONTHLY, dayOfMonthText = "31").toReminder()
        )
    }

    @Test
    fun weekly_usesTheSelectedWeekday() {
        assertEquals(
            DebtReminder.Weekly(3, 600),
            ReminderForm(ReminderKind.WEEKLY, dayOfWeek = 3, minuteOfDay = 600).toReminder()
        )
    }

    @Test
    fun once_needsADate() {
        assertNull(ReminderForm(ReminderKind.ONCE).toReminder())
        val date = millis(2026, 12, 5)
        assertEquals(DebtReminder.Once(date, 540), ReminderForm(ReminderKind.ONCE, onceDateMillis = date).toReminder())
    }

    @Test
    fun isValid_onceInThePastIsRejected() {
        val past = ReminderForm(ReminderKind.ONCE, onceDateMillis = millis(2026, 11, 28), minuteOfDay = 9 * 60)
        val future = ReminderForm(ReminderKind.ONCE, onceDateMillis = millis(2026, 11, 28), minuteOfDay = 18 * 60)
        assertFalse(past.isValid(zone, now))
        assertTrue(future.isValid(zone, now))
    }

    @Test
    fun withDayOfMonthText_keepsOnlyTwoDigits() {
        assertEquals("12", ReminderForm().withDayOfMonthText("1a2b3").dayOfMonthText)
        assertEquals("", ReminderForm().withDayOfMonthText("abc").dayOfMonthText)
    }

    @Test
    fun from_roundTripsEveryKind() {
        listOf(
            DebtReminder.Monthly(15, 600),
            DebtReminder.Weekly(5, 480),
            DebtReminder.Once(millis(2026, 12, 5), 540)
        ).forEach { assertEquals(it, ReminderForm.from(it).toReminder()) }
    }

    @Test
    fun summary_monthly() {
        val s = ReminderForm(ReminderKind.MONTHLY, dayOfMonthText = "10", minuteOfDay = 540).summary(zone, now)
        assertEquals("el 10 de cada mes a las 9:00 a. m.", s?.schedule)
        assertEquals("jueves 10 dic", s?.firstNotice)
    }

    @Test
    fun summary_weekly() {
        val s = ReminderForm(ReminderKind.WEEKLY, dayOfWeek = 1, minuteOfDay = 540).summary(zone, now)
        assertEquals("cada lunes a las 9:00 a. m.", s?.schedule)
        assertEquals("lunes 30 nov", s?.firstNotice)
    }

    @Test
    fun summary_once() {
        val s = ReminderForm(ReminderKind.ONCE, onceDateMillis = millis(2026, 12, 5), minuteOfDay = 540).summary(zone, now)
        assertEquals("el 5 dic a las 9:00 a. m.", s?.schedule)
        assertEquals("sábado 5 dic", s?.firstNotice)
    }

    @Test
    fun summary_nullWhenIncompleteOrNeverFires() {
        assertNull(ReminderForm(ReminderKind.MONTHLY, dayOfMonthText = "").summary(zone, now))
        assertNull(ReminderForm(ReminderKind.ONCE, onceDateMillis = millis(2026, 11, 1)).summary(zone, now))
    }
}

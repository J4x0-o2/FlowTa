package com.j4x.flowta.feature.debts.domain.reminder

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DebtReminderTriggerTest {

    private val bogota = ZoneId.of("America/Bogota") // UTC-5, no DST
    private val madrid = ZoneId.of("Europe/Madrid")   // CET/CEST, DST

    private fun at(zone: ZoneId, text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()
    private fun minute(h: Int, m: Int = 0) = h * 60 + m
    private fun dateMillis(zone: ZoneId, date: String) =
        LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun next(reminder: DebtReminder, zone: ZoneId, now: Instant) =
        DebtReminderTrigger.next(reminder, zone, now)

    // --- Once

    @Test
    fun once_inTheFuture_returnsThatMomentInTheZone() {
        val reminder = DebtReminder.Once(dateMillis(bogota, "2026-12-10"), minute(9, 30))

        assertEquals(at(bogota, "2026-12-10T09:30"), next(reminder, bogota, at(bogota, "2026-11-28T12:00")))
    }

    @Test
    fun once_laterTodayStillCounts() {
        val reminder = DebtReminder.Once(dateMillis(bogota, "2026-11-28"), minute(18))

        assertEquals(at(bogota, "2026-11-28T18:00"), next(reminder, bogota, at(bogota, "2026-11-28T12:00")))
    }

    @Test
    fun once_alreadyPassed_isNull() {
        val reminder = DebtReminder.Once(dateMillis(bogota, "2026-11-28"), minute(8))

        assertNull(next(reminder, bogota, at(bogota, "2026-11-28T12:00")))
    }

    @Test
    fun once_exactlyNow_isNull_becauseTheTriggerMustBeStrictlyAfter() {
        val reminder = DebtReminder.Once(dateMillis(bogota, "2026-11-28"), minute(12))

        assertNull(next(reminder, bogota, at(bogota, "2026-11-28T12:00")))
    }

    @Test
    fun once_dateIsTheLocalDateOfTheStoredInstant() {
        // Stored at local midnight of Dec 10 in Bogota (05:00Z): still Dec 10 locally.
        val reminder = DebtReminder.Once(dateMillis(bogota, "2026-12-10"), minute(0, 5))

        assertEquals(at(bogota, "2026-12-10T00:05"), next(reminder, bogota, at(bogota, "2026-12-01T00:00")))
    }

    // --- Weekly (ISO: 1 = Monday .. 7 = Sunday)

    @Test
    fun weekly_sameDayBeforeTheTime_firesToday() {
        // 2026-11-28 is a Saturday (6).
        val reminder = DebtReminder.Weekly(6, minute(15))

        assertEquals(at(bogota, "2026-11-28T15:00"), next(reminder, bogota, at(bogota, "2026-11-28T10:00")))
    }

    @Test
    fun weekly_sameDayAfterTheTime_firesNextWeek() {
        val reminder = DebtReminder.Weekly(6, minute(15))

        assertEquals(at(bogota, "2026-12-05T15:00"), next(reminder, bogota, at(bogota, "2026-11-28T16:00")))
    }

    @Test
    fun weekly_sameDayExactlyAtTheTime_firesNextWeek() {
        val reminder = DebtReminder.Weekly(6, minute(15))

        assertEquals(at(bogota, "2026-12-05T15:00"), next(reminder, bogota, at(bogota, "2026-11-28T15:00")))
    }

    @Test
    fun weekly_otherDayOfTheWeek() {
        val monday = DebtReminder.Weekly(1, minute(8))
        val sunday = DebtReminder.Weekly(7, minute(8))
        val now = at(bogota, "2026-11-28T10:00") // Saturday

        assertEquals(at(bogota, "2026-11-30T08:00"), next(monday, bogota, now))
        assertEquals(at(bogota, "2026-11-29T08:00"), next(sunday, bogota, now))
    }

    @Test
    fun weekly_usesTheLocalDayNotTheUtcDay() {
        // 2026-11-28T23:00 Bogota is already Sunday 04:00Z; locally it is still Saturday.
        val reminder = DebtReminder.Weekly(6, minute(23, 30))

        assertEquals(at(bogota, "2026-11-28T23:30"), next(reminder, bogota, at(bogota, "2026-11-28T23:00")))
    }

    // --- Monthly

    @Test
    fun monthly_laterThisMonth() {
        val reminder = DebtReminder.Monthly(15, minute(9))

        assertEquals(at(bogota, "2026-11-15T09:00"), next(reminder, bogota, at(bogota, "2026-11-10T00:00")))
    }

    @Test
    fun monthly_dayAlreadyPassed_rollsToNextMonth() {
        val reminder = DebtReminder.Monthly(15, minute(9))

        assertEquals(at(bogota, "2026-12-15T09:00"), next(reminder, bogota, at(bogota, "2026-11-15T09:00")))
    }

    @Test
    fun monthly_rollsOverTheYear() {
        val reminder = DebtReminder.Monthly(5, minute(9))

        assertEquals(at(bogota, "2027-01-05T09:00"), next(reminder, bogota, at(bogota, "2026-12-20T00:00")))
    }

    @Test
    fun monthly_day31_clampsToTheLastDayOfShortMonths() {
        val reminder = DebtReminder.Monthly(31, minute(9))

        assertEquals(at(bogota, "2027-02-28T09:00"), next(reminder, bogota, at(bogota, "2027-01-31T09:00")))
        assertEquals(at(bogota, "2026-04-30T09:00"), next(reminder, bogota, at(bogota, "2026-04-01T00:00")))
        assertEquals(at(bogota, "2026-12-31T09:00"), next(reminder, bogota, at(bogota, "2026-11-30T09:00")))
    }

    @Test
    fun monthly_day29And30_clampInNonLeapFebruary() {
        val now = at(bogota, "2027-01-31T10:00")

        assertEquals(at(bogota, "2027-02-28T09:00"), next(DebtReminder.Monthly(29, minute(9)), bogota, now))
        assertEquals(at(bogota, "2027-02-28T09:00"), next(DebtReminder.Monthly(30, minute(9)), bogota, now))
    }

    @Test
    fun monthly_leapYearFebruaryKeepsTheTwentyNinth() {
        val now = at(bogota, "2028-01-31T10:00")

        assertEquals(at(bogota, "2028-02-29T09:00"), next(DebtReminder.Monthly(31, minute(9)), bogota, now))
        assertEquals(at(bogota, "2028-02-29T09:00"), next(DebtReminder.Monthly(29, minute(9)), bogota, now))
    }

    @Test
    fun monthly_clampedDayStillBeforeTheTimeOnTheLastDay_firesThatDay() {
        val reminder = DebtReminder.Monthly(31, minute(18))

        assertEquals(at(bogota, "2026-04-30T18:00"), next(reminder, bogota, at(bogota, "2026-04-30T09:00")))
    }

    // --- DST

    @Test
    fun noDstZone_keepsTheSameLocalTimeAllYear() {
        val reminder = DebtReminder.Weekly(1, minute(8))

        assertEquals(at(bogota, "2026-03-30T08:00"), next(reminder, bogota, at(bogota, "2026-03-25T00:00")))
        assertEquals(at(bogota, "2026-11-02T08:00"), next(reminder, bogota, at(bogota, "2026-10-28T00:00")))
    }

    @Test
    fun dstZone_keepsTheLocalTimeAcrossTheFallBackChange() {
        // Madrid leaves DST on Sunday 2026-10-25: Monday 08:00 is 06:00Z before and 07:00Z after.
        val reminder = DebtReminder.Weekly(1, minute(8))

        assertEquals(Instant.parse("2026-10-19T06:00:00Z"), next(reminder, madrid, at(madrid, "2026-10-12T09:00")))
        assertEquals(Instant.parse("2026-10-26T07:00:00Z"), next(reminder, madrid, at(madrid, "2026-10-19T09:00")))
    }

    @Test
    fun dstZone_keepsTheLocalTimeAcrossTheSpringForwardChange() {
        // Madrid enters DST on Sunday 2026-03-29: Monday 08:00 is 07:00Z before and 06:00Z after.
        val reminder = DebtReminder.Weekly(1, minute(8))

        assertEquals(Instant.parse("2026-03-30T06:00:00Z"), next(reminder, madrid, at(madrid, "2026-03-29T12:00")))
    }

    @Test
    fun dstZone_aLocalTimeInTheSpringForwardGapMovesForward() {
        // 02:30 does not exist on 2026-03-29 in Madrid; it resolves to 03:30 CEST = 01:30Z.
        val reminder = DebtReminder.Weekly(7, minute(2, 30))

        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), next(reminder, madrid, at(madrid, "2026-03-28T12:00")))
    }

    @Test
    fun dstZone_aLocalTimeInTheFallBackOverlapUsesTheEarlierInstant() {
        // 02:30 happens twice on 2026-10-25 in Madrid; the first one is 02:30 CEST = 00:30Z.
        val reminder = DebtReminder.Weekly(7, minute(2, 30))

        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), next(reminder, madrid, at(madrid, "2026-10-24T12:00")))
    }

    @Test
    fun theZoneChangesTheInstant() {
        val reminder = DebtReminder.Weekly(6, minute(15))
        val now = Instant.parse("2026-11-28T00:00:00Z")

        assertEquals(Instant.parse("2026-11-28T20:00:00Z"), next(reminder, bogota, now))
        assertEquals(Instant.parse("2026-11-28T14:00:00Z"), next(reminder, madrid, now))
    }

    // --- nextFor(debt)

    private fun debt(reminder: DebtReminder?, paidOffAt: Long? = null) =
        Debt("d", "Car", "Bank", 100.0, 50.0, null, reminder, paidOffAt, 1)

    @Test
    fun nextFor_openDebtWithReminder_usesTheReminder() {
        val reminder = DebtReminder.Weekly(6, minute(15))

        assertEquals(
            at(bogota, "2026-11-28T15:00"),
            DebtReminderTrigger.nextFor(debt(reminder), bogota, at(bogota, "2026-11-28T10:00"))
        )
    }

    @Test
    fun nextFor_paidOffOrNoReminder_isNull() {
        val now = at(bogota, "2026-11-28T10:00")

        assertNull(DebtReminderTrigger.nextFor(debt(DebtReminder.Weekly(6, 900), paidOffAt = 5), bogota, now))
        assertNull(DebtReminderTrigger.nextFor(debt(null), bogota, now))
    }
}

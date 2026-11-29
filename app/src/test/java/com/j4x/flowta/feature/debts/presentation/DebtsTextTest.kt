package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DebtsTextTest {

    private val zone = ZoneId.of("America/Bogota")
    private fun millis(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun formatMinute_usesTwelveHourClockInSpanish() {
        assertEquals("9:00 a. m.", formatMinute(9 * 60))
        assertEquals("12:00 a. m.", formatMinute(0))
        assertEquals("12:30 p. m.", formatMinute(12 * 60 + 30))
        assertEquals("1:05 p. m.", formatMinute(13 * 60 + 5))
        assertEquals("11:59 p. m.", formatMinute(23 * 60 + 59))
    }

    @Test
    fun dateFormats_areDeterministicSpanish() {
        assertEquals("10 jun 2027", formatDate(millis(2027, 6, 10), zone))
        assertEquals("sáb 5 dic", formatDayDate(millis(2026, 12, 5), zone))
        assertEquals("jueves 10 dic", formatFullDayDate(millis(2026, 12, 10), zone))
    }

    @Test
    fun reminderLabel_coversEveryKindAndNone() {
        assertEquals("Sin recordatorio", reminderLabel(null, zone))
        assertEquals("Mensual · día 10", reminderLabel(DebtReminder.Monthly(10, 540), zone))
        assertEquals("Semanal · lunes", reminderLabel(DebtReminder.Weekly(1, 540), zone))
        assertEquals("Una vez · 5 dic", reminderLabel(DebtReminder.Once(millis(2026, 12, 5), 540), zone))
    }

    @Test
    fun reminderDetailLabel_appendsTheTime() {
        assertEquals("Mensual · día 10 · 9:00 a. m.", reminderDetailLabel(DebtReminder.Monthly(10, 540), zone))
        assertEquals("Sin recordatorio", reminderDetailLabel(null, zone))
    }

    @Test
    fun reminderDetailLabel_readsAsOffOncePaidOff() {
        assertEquals("Apagado · deuda saldada", reminderDetailLabel(DebtReminder.Monthly(10, 540), zone, isPaidOff = true))
        assertEquals("Apagado · deuda saldada", reminderDetailLabel(null, zone, isPaidOff = true))
    }

    @Test
    fun deadlineDetailLabel_dropsTheCountdownOncePaidOff() {
        val today = LocalDate.of(2026, 12, 1)
        assertEquals("10 jun 2027 · faltan 6 meses", deadlineDetailLabel(millis(2027, 6, 10), today, zone, isPaidOff = false))
        assertEquals("10 jun 2027", deadlineDetailLabel(millis(2027, 6, 10), today, zone, isPaidOff = true))
    }

    @Test
    fun confirmationTail_doesNotDoubleTheFinalPeriod() {
        val am = ReminderSummary("el 10 de cada mes a las 9:00 a. m.", "jueves 10 dic")
        assertEquals(" Primer aviso: jueves 10 dic.", confirmationTail(am))
        val plain = ReminderSummary("el 10 de cada mes", "jueves 10 dic")
        assertEquals(". Primer aviso: jueves 10 dic.", confirmationTail(plain))
    }

    @Test
    fun deadlineRemaining_picksMonthsThenDays() {
        val today = LocalDate.of(2026, 12, 1)
        assertEquals("faltan 6 meses", deadlineRemaining(millis(2027, 6, 10), today, zone))
        assertEquals("falta 1 mes", deadlineRemaining(millis(2027, 1, 5), today, zone))
        assertEquals("faltan 12 días", deadlineRemaining(millis(2026, 12, 13), today, zone))
        assertEquals("falta 1 día", deadlineRemaining(millis(2026, 12, 2), today, zone))
        assertEquals("vence hoy", deadlineRemaining(millis(2026, 12, 1), today, zone))
        assertEquals("vencida", deadlineRemaining(millis(2026, 11, 30), today, zone))
    }

    @Test
    fun paidLabel_pluralizesPayments() {
        assertEquals("30% pagado · 4 abonos", paidLabel(30, 4))
        assertEquals("20% pagado · 1 abono", paidLabel(20, 1))
        assertEquals("0% pagado · sin abonos", paidLabel(0, 0))
    }

    @Test
    fun percentPaid_floorsAndSurvivesFloatingPointNoise() {
        assertEquals(30, percentPaid(paid = 1200.0, total = 4000.0))
        assertEquals(27, percentPaid(paid = 1650.0, total = 6000.0))
        assertEquals(99, percentPaid(paid = 996.0, total = 1000.0))
        assertEquals(100, percentPaid(paid = 1000.0, total = 1000.0))
        assertEquals(0, percentPaid(paid = 0.0, total = 0.0))
        assertEquals(29, percentPaid(paid = 0.29 * 100, total = 100.0))
    }

    @Test
    fun paymentErrorMessage_mapsEveryDomainError() {
        val money = { v: Double -> "\$" + v.toLong() }
        assertEquals(
            "El abono supera el saldo pendiente (\$500)",
            paymentErrorMessage(DebtPaymentError.ExceedsBalance(500.0), money)
        )
        assertEquals("Ingresa un monto mayor a cero", paymentErrorMessage(DebtPaymentError.InvalidAmount, money))
        assertEquals("No se encontró la deuda", paymentErrorMessage(DebtPaymentError.DebtNotFound, money))
        assertEquals("Esta deuda ya está saldada", paymentErrorMessage(DebtPaymentError.DebtAlreadyPaidOff, money))
        assertEquals("No se encontró la cuenta", paymentErrorMessage(DebtPaymentError.AccountNotFound, money))
        assertEquals("No se pudo registrar el abono", paymentErrorMessage(IllegalStateException("db"), money))
    }

    @Test
    fun createErrorMessage_translatesKnownDomainMessages() {
        assertEquals(
            "El recordatorio debe ser en el futuro",
            createErrorMessage(IllegalArgumentException("Reminder must be in the future"))
        )
        assertEquals("Revisa los datos del recordatorio", createErrorMessage(IllegalArgumentException("Invalid reminder")))
        assertEquals("Escribe un nombre", createErrorMessage(IllegalArgumentException("Name is required")))
        assertEquals("Indica a quién le debes", createErrorMessage(IllegalArgumentException("Creditor is required")))
        assertEquals(
            "El monto debe ser mayor a cero",
            createErrorMessage(IllegalArgumentException("Total must be greater than zero"))
        )
        assertEquals("No se pudo guardar la deuda", createErrorMessage(IllegalStateException("db")))
    }
}

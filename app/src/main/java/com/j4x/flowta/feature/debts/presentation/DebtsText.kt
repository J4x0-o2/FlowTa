package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor

// Spanish text is built by hand (not DateTimeFormatter) so it is identical on every device and JVM.
private val shortDays = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")
private val fullDays = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
private val shortMonths = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** Weekday name, 1 (Monday) .. 7 (Sunday). */
fun fullDayName(dayOfWeek: Int): String = fullDays[dayOfWeek - 1]

fun shortDayName(dayOfWeek: Int): String = shortDays[dayOfWeek - 1]

private fun localDate(millis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

private fun dayMonth(date: LocalDate) = "${date.dayOfMonth} ${shortMonths[date.monthValue - 1]}"

/** e.g. "9:00 a. m." */
fun formatMinute(minuteOfDay: Int): String {
    val hour = (minuteOfDay / 60) % 12
    val label = if (hour == 0) 12 else hour
    val minutes = (minuteOfDay % 60).toString().padStart(2, '0')
    return "$label:$minutes ${if (minuteOfDay < 720) "a. m." else "p. m."}"
}

/** e.g. "10 jun 2027" */
fun formatDate(millis: Long, zone: ZoneId): String {
    val d = localDate(millis, zone)
    return "${dayMonth(d)} ${d.year}"
}

/** e.g. "5 dic" */
fun formatDayMonth(millis: Long, zone: ZoneId): String = dayMonth(localDate(millis, zone))

/** e.g. "sáb 5 dic" */
fun formatDayDate(millis: Long, zone: ZoneId): String {
    val d = localDate(millis, zone)
    return "${shortDays[d.dayOfWeek.value - 1]} ${dayMonth(d)}"
}

/** e.g. "jueves 10 dic" */
fun formatFullDayDate(millis: Long, zone: ZoneId): String {
    val d = localDate(millis, zone)
    return "${fullDays[d.dayOfWeek.value - 1]} ${dayMonth(d)}"
}

/** List label, e.g. "Mensual · día 10". */
fun reminderLabel(reminder: DebtReminder?, zone: ZoneId): String = when (reminder) {
    null -> "Sin recordatorio"
    is DebtReminder.Monthly -> "Mensual · día ${reminder.dayOfMonth}"
    is DebtReminder.Weekly -> "Semanal · ${fullDayName(reminder.dayOfWeek)}"
    is DebtReminder.Once -> "Una vez · ${formatDayMonth(reminder.dateMillis, zone)}"
}

/** Detail label: the list label plus the time of day; a paid-off debt's reminder is cancelled. */
fun reminderDetailLabel(reminder: DebtReminder?, zone: ZoneId, isPaidOff: Boolean = false): String = when {
    isPaidOff -> "Apagado · deuda saldada"
    reminder == null -> reminderLabel(null, zone)
    else -> "${reminderLabel(reminder, zone)} · ${formatMinute(reminder.minuteOfDay)}"
}

/** Deadline row value; the countdown is dropped once the debt is paid off. */
fun deadlineDetailLabel(deadlineMillis: Long, today: LocalDate, zone: ZoneId, isPaidOff: Boolean): String =
    if (isPaidOff) formatDate(deadlineMillis, zone)
    else "${formatDate(deadlineMillis, zone)} · ${deadlineRemaining(deadlineMillis, today, zone)}"

/** Text after the bold schedule; a schedule ending in "a. m."/"p. m." already closes the sentence. */
fun confirmationTail(summary: ReminderSummary): String =
    (if (summary.schedule.endsWith(".")) "" else ".") + " Primer aviso: ${summary.firstNotice}."

/** "faltan 6 meses", "falta 1 día", "vence hoy", "vencida". */
fun deadlineRemaining(deadlineMillis: Long, today: LocalDate, zone: ZoneId): String {
    val date = localDate(deadlineMillis, zone)
    if (date.isBefore(today)) return "vencida"
    if (date == today) return "vence hoy"
    val months = ChronoUnit.MONTHS.between(today, date)
    if (months >= 1) return if (months == 1L) "falta 1 mes" else "faltan $months meses"
    val days = ChronoUnit.DAYS.between(today, date)
    return if (days == 1L) "falta 1 día" else "faltan $days días"
}

/** "30% pagado · 4 abonos" */
fun paidLabel(percent: Int, paymentCount: Int): String {
    val payments = when (paymentCount) {
        0 -> "sin abonos"
        1 -> "1 abono"
        else -> "$paymentCount abonos"
    }
    return "$percent% pagado · $payments"
}

/** Whole percent paid, rounded down so a nearly-paid debt never reads as 100%. */
fun percentPaid(paid: Double, total: Double): Int =
    if (total <= 0.0) 0 else floor(paid / total * 100 + 1e-9).toInt().coerceIn(0, 100)

fun paymentErrorMessage(error: Throwable, money: (Double) -> String): String = when (error) {
    is DebtPaymentError.ExceedsBalance -> "El abono supera el saldo pendiente (${money(error.remaining)})"
    DebtPaymentError.InvalidAmount -> "Ingresa un monto mayor a cero"
    DebtPaymentError.DebtNotFound -> "No se encontró la deuda"
    DebtPaymentError.DebtAlreadyPaidOff -> "Esta deuda ya está saldada"
    DebtPaymentError.AccountNotFound -> "No se encontró la cuenta"
    else -> "No se pudo registrar el abono"
}

/** Spanish message for failures of the create / update-reminder use cases. */
fun createErrorMessage(error: Throwable): String {
    if (error !is IllegalArgumentException) return "No se pudo guardar la deuda"
    return when (error.message) {
        "Reminder must be in the future" -> "El recordatorio debe ser en el futuro"
        "Invalid reminder" -> "Revisa los datos del recordatorio"
        "Name is required" -> "Escribe un nombre"
        "Creditor is required" -> "Indica a quién le debes"
        "Total must be greater than zero" -> "El monto debe ser mayor a cero"
        else -> "No se pudo guardar la deuda"
    }
}

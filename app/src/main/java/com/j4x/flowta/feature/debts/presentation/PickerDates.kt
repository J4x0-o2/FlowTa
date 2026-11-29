package com.j4x.flowta.feature.debts.presentation

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * The Material3 DatePicker works in UTC midnight; the domain reads a date as local midnight of
 * the current zone. These convert the same calendar date between both.
 */
fun pickerMillisToLocalMillis(utcMillis: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(zone).toInstant().toEpochMilli()

fun localMillisToPickerMillis(localMillis: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(localMillis).atZone(zone).toLocalDate()
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

package com.rietalgharib.ordernest.ui.orders

import java.time.Instant
import java.time.ZoneId

fun templateDueAt(durationDays: Int?, nowMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Long =
    durationDays?.let {
        Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().plusDays(it.toLong())
            .atStartOfDay(zoneId).toInstant().toEpochMilli()
    } ?: 0L

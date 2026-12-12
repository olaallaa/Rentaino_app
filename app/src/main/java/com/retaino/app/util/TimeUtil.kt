package com.retaino.app.util

import java.util.Calendar

object TimeUtil {
    fun startOfDay(ms: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /** Start (00:00) of the day that is [days] days after the day containing [ms]. */
    fun startOfDayPlus(ms: Long, days: Int): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = startOfDay(ms)
        c.add(Calendar.DAY_OF_YEAR, days)
        return c.timeInMillis
    }

    fun endOfDay(ms: Long = System.currentTimeMillis()): Long = startOfDayPlus(ms, 1) - 1
}

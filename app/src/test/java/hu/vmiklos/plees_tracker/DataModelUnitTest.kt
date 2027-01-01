/*
 * Copyright 2023 Miklos Vajna
 *
 * SPDX-License-Identifier: MIT
 */

package hu.vmiklos.plees_tracker

import java.io.StringReader
import java.util.ArrayList
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for DataModel.
 */
class DataModelUnitTest {
    @Test
    fun testParseLegacySleepCsvLeavesHealthConnectIdentityEmpty() = runBlocking {
        val csv = "sid,start,stop,rating,comment,wakes\n0,10000,20000,3,hi,2\n"

        val sleep = DataModel.parseSleepsCsv(StringReader(csv))?.single() ?: Sleep()

        assertTrue(sleep.healthConnectId.isEmpty())
        assertEquals(0L, sleep.healthConnectVersion)
    }

    @Test
    fun testParseSleepCsvPreservesHealthConnectIdentity() = runBlocking {
        val id = "21e61dba-2d6a-43e8-b86d-21ad27ee7508"
        val csv = "sid,start,stop,rating,comment,wakes,health_connect_id," +
            "health_connect_version\n0,10000,20000,3,hi,2,$id,7\n"

        val sleep = DataModel.parseSleepsCsv(StringReader(csv))?.single() ?: Sleep()

        assertEquals(id, sleep.healthConnectId)
        assertEquals(7L, sleep.healthConnectVersion)
    }

    @Test
    fun testFormatDuration() {
        val actual = DataModel.formatDuration(61, false)
        assertEquals("0:01:01", actual)
    }

    @Test
    fun testFormatTimestamp() {
        val actual = DataModel.formatTimestamp(Date(0), false)
        assertTrue(actual.startsWith("1970-01-01"))
    }

    @Test
    fun testFormatDateTimeDate() {
        val actual = DataModel.formatDateTime(Date(0), false, false)
        assertEquals("1970-01-01", actual)
    }

    @Test
    fun testFormatDateTimeTimeCompactYes() {
        val actual = DataModel.formatDateTime(Date(60 * 1000), true, true)
        assertTrue(actual.endsWith(":01"))
    }

    @Test
    fun testFormatDateTimeTimeCompactNo() {
        val actual = DataModel.formatDateTime(Date(60 * 1000), true, false)
        assertTrue(actual.endsWith(":01:00"))
    }

    @Test
    fun testGetSleepCountStat() {
        val sleeps = ArrayList<Sleep>()
        val sleep = Sleep()
        sleep.start = 10000
        sleep.stop = 20000
        sleeps.add(sleep)
        sleeps.add(sleep)
        assertEquals("2", DataModel.getSleepCountStat(sleeps))
    }

    @Test
    fun testGetSleepDurationStat() {
        val sleeps = ArrayList<Sleep>()
        // 10 seconds.
        var sleep = Sleep()
        sleep.start = 10000
        sleep.stop = 20000
        sleeps.add(sleep)

        // 20 seconds.
        sleep = Sleep()
        sleep.start = 10000
        sleep.stop = 30000
        sleeps.add(sleep)

        assertEquals(
            "0:00:15",
            DataModel.getSleepDurationStat(sleeps, false)
        )
    }

    @Test
    fun testGetSleepDurationDailyStat() {
        val sleeps = ArrayList<Sleep>()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = 0

        // 1+1 seconds on the first day
        var sleep = Sleep()
        calendar.set(2020, 2, 12, 21, 26, 56)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 21, 26, 57)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        calendar.set(2020, 2, 12, 21, 26, 58)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 21, 26, 59)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 10 + 10 seconds on the second day
        sleep = Sleep()
        calendar.set(2020, 2, 13, 21, 26, 29)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 13, 21, 26, 39)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        calendar.set(2020, 2, 13, 21, 26, 49)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 13, 21, 26, 59)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // Note how this is 11, not 5.5.
        val func = DataModel.StatFunction.AVERAGE
        assertEquals(
            "0:00:11",
            DataModel.getSleepDurationDailyStat(sleeps, false, false, func)
        )
    }

    @Test
    fun testGetSleepDurationDailyStatEmptyDays() {
        val sleeps = ArrayList<Sleep>()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = 0

        // 12 hours on 12th
        var sleep = Sleep()
        calendar.set(2020, 2, 12, 1, 26, 56)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 13, 26, 56)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 12 hours on 14th
        sleep = Sleep()
        calendar.set(2020, 2, 14, 1, 26, 29)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 14, 13, 26, 29)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // Note how this is 8 hours per day, not 12.
        val func = DataModel.StatFunction.AVERAGE
        assertEquals(
            "8:00:00",
            DataModel.getSleepDurationDailyStat(sleeps, false, false, func)
        )
    }

    @Test
    fun testGetSleepDurationDailyStatDaylightSaving() {
        // Given 8 hours on each day of a week, daylight saving time starts on 29th:
        val defaultTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Budapest"))
        try {
            val sleeps = ArrayList<Sleep>()
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = 0
            for (day in 25..31) {
                val sleep = Sleep()
                calendar.set(2026, Calendar.MARCH, day, 8, 0, 0)
                sleep.stop = calendar.timeInMillis
                sleep.start = sleep.stop - 8 * 3600 * 1000
                sleeps.add(sleep)
            }

            // When calculating the average of the daily sums:
            val func = DataModel.StatFunction.AVERAGE
            val actual = DataModel.getSleepDurationDailyStat(sleeps, false, false, func)

            // Then make sure that all 7 days are counted:
            // Without the accompanying fix in place, this test would have failed with:
            // expected:<[8:0]0:00> but was:<[9:2]0:00>
            // i.e. the sum was divided by 6.
            assertEquals("8:00:00", actual)
        } finally {
            TimeZone.setDefault(defaultTimeZone)
        }
    }

    @Test
    fun testMedianOfDailySums() {
        val sleeps = ArrayList<Sleep>()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = 0

        // 5 hours on 12th
        var sleep = Sleep()
        calendar.set(2020, 2, 12, 0, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 5, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 8 hours on 13th
        sleep = Sleep()
        calendar.set(2020, 2, 13, 0, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 13, 8, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 9 hours on 14th
        sleep = Sleep()
        calendar.set(2020, 2, 14, 0, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 14, 9, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // Note how this is 8, not 7 hours.
        assertEquals(
            "8:00:00",
            DataModel.getSleepDurationDailyStat(sleeps, false, true, DataModel.StatFunction.MEDIAN)
        )
    }

    @Test
    fun testAvgOfDailySumsIgnoreEmptyDays() {
        val sleeps = ArrayList<Sleep>()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = 0

        // 5+1 hours on 12th
        var sleep = Sleep()
        calendar.set(2020, 2, 12, 0, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 5, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)
        sleep = Sleep()
        calendar.set(2020, 2, 12, 6, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 7, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 7 hours on 14th
        sleep = Sleep()
        calendar.set(2020, 2, 14, 0, 0, 0)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 14, 7, 0, 0)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // Note how this is 6.5 hours per day, not 4.33.
        assertEquals(
            "6:30:00",
            DataModel.getSleepDurationDailyStat(sleeps, false, true, DataModel.StatFunction.AVERAGE)
        )
    }

    @Test
    fun testFilterSleeps() {
        val sleeps = mutableListOf<Sleep>()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = 0

        // 12 hours on 12th
        var sleep = Sleep()
        calendar.set(2020, 2, 12, 1, 26, 56)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 12, 13, 26, 56)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // 12 hours on 14th
        sleep = Sleep()
        calendar.set(2020, 2, 14, 1, 26, 29)
        sleep.start = calendar.timeInMillis
        calendar.set(2020, 2, 14, 13, 26, 29)
        sleep.stop = calendar.timeInMillis
        sleeps.add(sleep)

        // Note how the first is filtered out but not the second.
        calendar.set(2020, 2, 14, 12, 0, 0)
        val filtered = DataModel.filterSleeps(sleeps, calendar.time)
        assertEquals(filtered.size, 1)
    }

    @Test
    fun testParseSleepsCsvSecondsToMilliseconds() = runBlocking {
        val data = """
sid,start,stop,rating,comment
1,1625105400,1625121600,0,
        """.trimIndent()
        val reader = StringReader(data)
        val sleeps = DataModel.parseSleepsCsv(reader)
        assertEquals(1, sleeps?.size)
        assertEquals(1625105400000L, sleeps?.get(0)?.start)
        assertEquals(1625121600000L, sleeps?.get(0)?.stop)
    }

    @Test
    fun testFilterCalendarSleeps() {
        assertEquals(1795642608000L, DataModel.floorToSecondMillis(1795642608065L))
        assertEquals(1795642612000L, DataModel.floorToSecondMillis(1795642612598L))
        val synced = createSleep(1795642608000L, 1795642612000L)
        val edited = createSleep(1795642608065L, 1795642612598L)
        edited.rating = 4
        edited.comment = "good"
        edited.wakes = 2
        val added = createSleep(1795729000123L, 1795757800456L)
        val duplicate = createSleep(1795729000999L, 1795757800000L)
        val sleeps = listOf(edited, added, duplicate)
        assertEquals(listOf(added), DataModel.filterCalendarSleeps(sleeps, listOf(synced)))
        assertEquals(
            emptyList<Sleep>(),
            DataModel.filterCalendarSleeps(listOf(synced), listOf(edited))
        )
    }

    private fun createSleep(start: Long, stop: Long) = Sleep().apply {
        this.start = start
        this.stop = stop
    }
}

/* vim:set shiftwidth=4 softtabstop=4 expandtab: */

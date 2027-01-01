/*
 * Copyright 2023 Miklos Vajna
 *
 * SPDX-License-Identifier: MIT
 */

package hu.vmiklos.plees_tracker

import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.formatter.IAxisValueFormatter
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** [IAxisValueFormatter] for showing dates on the axis of a graph. */
class DateAxisFormatter : IAxisValueFormatter {
    override fun getFormattedValue(value: Float, axis: AxisBase): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date(value.toLong()))
    }
}

/** [IAxisValueFormatter] for showing times on the axis of a graph, converted to UTC. */
class TimeAxisFormatter : IAxisValueFormatter {
    override fun getFormattedValue(value: Float, axis: AxisBase): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(value.toLong()))
    }
}

/** [IAxisValueFormatter] for showing float numbers on the axis of a graph, up to one decimal place. */
class FloatAxisFormatter : IAxisValueFormatter {
    private val decimalFormat = DecimalFormat("0.#")
        .apply { isDecimalSeparatorAlwaysShown = false }

    override fun getFormattedValue(value: Float, axis: AxisBase): String {
        return decimalFormat.format(value)
    }
}

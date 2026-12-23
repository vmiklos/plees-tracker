/*
 * Copyright 2023 Miklos Vajna
 *
 * SPDX-License-Identifier: MIT
 */

package hu.vmiklos.plees_tracker

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ContentResolver
import android.content.Context
import android.text.format.DateFormat
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatEditText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.launch

/**
 * This is the view model of SleepActivity, providing coroutine scopes.
 */
class SleepViewModel : ViewModel() {

    private var sleepCommentCallback: SleepCommentCallback? = null
    private var sleepWakesCallback: SleepWakesCallback? = null

    fun showSleep(activity: SleepActivity, sid: Int) {
        val viewModel = this
        viewModelScope.launch {
            val sleep = DataModel.getSleepById(sid)

            val startDate = activity.findViewById<TextView>(R.id.sleep_start_date)
            val compactView = DataModel.getCompactView()
            startDate.text = DataModel.formatDateTime(Date(sleep.start), false, compactView)
            val startTime = activity.findViewById<TextView>(R.id.sleep_start_time)
            startTime.text = DataModel.formatDateTime(Date(sleep.start), true, compactView)
            val stopDate = activity.findViewById<TextView>(R.id.sleep_stop_date)
            stopDate.text = DataModel.formatDateTime(Date(sleep.stop), false, compactView)
            val stopTime = activity.findViewById<TextView>(R.id.sleep_stop_time)
            stopTime.text = DataModel.formatDateTime(Date(sleep.stop), true, compactView)
            val rating = activity.findViewById<RatingBar>(R.id.sleep_item_rating)
            rating.rating = sleep.rating.toFloat()
            rating.onRatingBarChangeListener = SleepRateCallback(
                viewModel, sleep, activity.applicationContext, activity.contentResolver
            )
            val comment = activity.findViewById<AppCompatEditText>(R.id.sleep_item_comment)
            viewModel.sleepCommentCallback?.let {
                comment.removeTextChangedListener(it)
            }
            comment.setText(sleep.comment)
            viewModel.sleepCommentCallback = SleepCommentCallback(viewModel, sleep)
            comment.addTextChangedListener(viewModel.sleepCommentCallback)

            val wakes = activity.findViewById<AppCompatEditText>(R.id.sleep_item_wakes)
            viewModel.sleepWakesCallback?.let {
                wakes.removeTextChangedListener(it)
            }
            wakes.setText(sleep.wakes.toString())
            viewModel.sleepWakesCallback = SleepWakesCallback(viewModel, sleep)
            wakes.addTextChangedListener(viewModel.sleepWakesCallback)
        }
    }

    fun editSleepDate(
        activity: SleepActivity,
        sid: Int,
        isStart: Boolean,
        context: Context,
        cr: ContentResolver
    ) {
        viewModelScope.launch {
            val sleep = DataModel.getSleepById(sid)
            val dateTime = Calendar.getInstance()
            dateTime.time = if (isStart) Date(sleep.start) else Date(sleep.stop)

            DatePickerDialog(
                activity,
                { _/*view*/, year, monthOfYear, dayOfMonth ->
                    dateTime.set(year, monthOfYear, dayOfMonth)
                    if (isStart) {
                        sleep.start = dateTime.time.time
                    } else {
                        sleep.stop = dateTime.time.time
                    }
                    if (sleep.start < sleep.stop) {
                        updateSleep(activity, sleep, context, cr)
                    } else {
                        val text = context.getString(R.string.negative_duration)
                        val duration = Toast.LENGTH_SHORT
                        val toast = Toast.makeText(context, text, duration)
                        toast.show()
                    }
                },
                dateTime[Calendar.YEAR], dateTime[Calendar.MONTH], dateTime[Calendar.DATE]
            ).show()
        }
    }

    fun editSleepTime(
        activity: SleepActivity,
        sid: Int,
        isStart: Boolean,
        context: Context,
        cr: ContentResolver
    ) {
        viewModelScope.launch {
            val sleep = DataModel.getSleepById(sid)
            val dateTime = Calendar.getInstance()
            dateTime.time = if (isStart) Date(sleep.start) else Date(sleep.stop)

            val dialog = TimePickerDialog(
                activity,
                { _/*view*/, hourOfDay, minute ->
                    dateTime[Calendar.HOUR_OF_DAY] = hourOfDay
                    dateTime[Calendar.MINUTE] = minute
                    if (isStart) {
                        sleep.start = dateTime.time.time
                    } else {
                        sleep.stop = dateTime.time.time
                    }
                    if (sleep.start < sleep.stop) {
                        updateSleep(activity, sleep, context, cr)
                    } else {
                        val text = context.getString(R.string.negative_duration)
                        val duration = Toast.LENGTH_SHORT
                        val toast = Toast.makeText(context, text, duration)
                        toast.show()
                    }
                },
                dateTime[Calendar.HOUR_OF_DAY], dateTime[Calendar.MINUTE],
                /*is24HourView=*/DateFormat.is24HourFormat(activity)
            )

            fun setNow() {
                val now = Calendar.getInstance()
                dialog.updateTime(now[Calendar.HOUR_OF_DAY], now[Calendar.MINUTE])
            }

            dialog.setButton(AlertDialog.BUTTON_NEUTRAL, context.getString(R.string.now)) { _, _ ->
                setNow()
            }
            dialog.show()
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { setNow() }
        }
    }

    private fun updateSleep(
        activity: SleepActivity,
        sleep: Sleep,
        context: Context,
        cr: ContentResolver
    ) {
        viewModelScope.launch {
            DataModel.updateSleep(sleep)
            DataModel.backupSleeps(context, cr)
            showSleep(activity, sleep.sid)
        }
    }

    fun updateSleep(sleep: Sleep) {
        viewModelScope.launch {
            DataModel.updateSleep(sleep)
        }
    }

    fun updateSleep(sleep: Sleep, context: Context, cr: ContentResolver) {
        viewModelScope.launch {
            DataModel.updateSleep(sleep)
            DataModel.backupSleeps(context, cr)
        }
    }
}

/* vim:set shiftwidth=4 softtabstop=4 expandtab: */

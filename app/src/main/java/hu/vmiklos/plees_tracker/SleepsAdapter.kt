/*
 * Copyright 2023 Miklos Vajna
 *
 * SPDX-License-Identifier: MIT
 */

package hu.vmiklos.plees_tracker

import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import java.util.ArrayList
import java.util.Date

/**
 * This is the adapter between RecyclerView and SleepDao.
 */
class SleepsAdapter(
    private val preferences: SharedPreferences
) : RecyclerView.Adapter<SleepsAdapter.SleepViewHolder>() {
    var data: List<Sleep> = ArrayList()
        set(newData) {
            val previousData = field
            field = newData
            DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                override fun getOldListSize(): Int {
                    return previousData.size
                }

                override fun getNewListSize(): Int {
                    return newData.size
                }

                /**
                 * Compares old and new based on their ID only.
                 */
                override fun areItemsTheSame(
                    oldItemPosition: Int,
                    newItemPosition: Int
                ): Boolean {
                    val oldSid = previousData[oldItemPosition].sid
                    val newSid = newData[newItemPosition].sid
                    return oldSid == newSid
                }

                /**
                 * Compares old and new based on their value.
                 */
                override fun areContentsTheSame(
                    oldItemPosition: Int,
                    newItemPosition: Int
                ): Boolean {
                    return previousData[oldItemPosition] == newData[newItemPosition]
                }
            }).dispatchUpdatesTo(this)
        }

    var clickCallback: View.OnClickListener? = null

    override fun getItemCount(): Int {
        return data.size
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SleepViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.layout_sleep_item, parent, false)
        clickCallback?.let {
            view.setOnClickListener(it)
        }
        return SleepViewHolder(view)
    }

    override fun onBindViewHolder(holder: SleepViewHolder, position: Int) {
        val sleep = data[position]
        holder.start.text = DataModel.formatTimestamp(Date(sleep.start), DataModel.getCompactView())
        holder.stop.text = DataModel.formatTimestamp(Date(sleep.stop), DataModel.getCompactView())
        val durationMS = sleep.stop - sleep.start
        val durationText = DataModel.formatDuration(durationMS / 1000, DataModel.getCompactView())
        holder.duration.text = durationText

        if (preferences.getBoolean("show_awake_for", false)) {
            val nextSleepReferenceTime = if (position == 0) {
                System.currentTimeMillis()
            } else {
                data[position - 1].start
            }
            val durationWakeMS = nextSleepReferenceTime - sleep.stop
            val durationWakeText = DataModel.formatDuration(
                durationWakeMS / 1000,
                DataModel.getCompactView()
            )
            holder.durationWake.text = durationWakeText
            holder.durationWakeImage.visibility = View.VISIBLE
            holder.durationWakeHeader.visibility = View.VISIBLE
            holder.durationWake.visibility = View.VISIBLE
        } else {
            holder.durationWakeImage.visibility = View.GONE
            holder.durationWakeHeader.visibility = View.GONE
            holder.durationWake.visibility = View.GONE
        }

        if (preferences.getBoolean("show_rating", false)) {
            holder.rating.rating = sleep.rating.toFloat()
            holder.rating.visibility = View.VISIBLE
            if (sleep.comment.isNotEmpty()) {
                holder.hasComment.visibility = View.VISIBLE
            } else {
                holder.hasComment.visibility = View.GONE
            }
        } else {
            holder.rating.visibility = View.GONE
            holder.hasComment.visibility = View.GONE
        }

        if (sleep.wakes > 0) {
            holder.wakes.text = sleep.wakes.toString()
            holder.wakes.visibility = View.VISIBLE
            holder.wakesHeader.visibility = View.VISIBLE
            holder.wakesImage.visibility = View.VISIBLE
        } else {
            holder.wakes.visibility = View.GONE
            holder.wakesHeader.visibility = View.GONE
            holder.wakesImage.visibility = View.GONE
        }
    }

    /**
     * The view holder holds all views that will display one Sleep.
     */
    inner class SleepViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val start: TextView = view.findViewById(R.id.sleep_item_start)
        val stop: TextView = view.findViewById(R.id.sleep_item_stop)
        val duration: TextView = view.findViewById(R.id.sleep_item_duration)

        val durationWakeImage: View = view.findViewById(R.id.wake_time_image)
        val durationWakeHeader: View = view.findViewById(R.id.wake_time_header)

        val durationWake: TextView = view.findViewById(R.id.wake_item_duration)

        val rating: RatingBar = view.findViewById(R.id.sleep_item_rating)
        val hasComment: ImageView = view.findViewById(R.id.sleep_item_has_comment)
        val wakes: TextView = view.findViewById(R.id.sleep_item_wakes)
        val wakesHeader: TextView = view.findViewById(R.id.wakes_header)
        val wakesImage: ImageView = view.findViewById(R.id.wakes_image)

        val swipeable: View = view.findViewById(R.id.sleep_swipeable)
        private val deleteLeft: ImageView = view.findViewById(R.id.sleep_delete_left)
        private val deleteRight: ImageView = view.findViewById(R.id.sleep_delete_right)

        fun showSwipeDelete(left: Boolean) {
            deleteLeft.visibility = if (left) View.VISIBLE else View.INVISIBLE
            deleteRight.visibility = if (left) View.INVISIBLE else View.VISIBLE
        }
    }
}

/* vim:set shiftwidth=4 softtabstop=4 expandtab: */

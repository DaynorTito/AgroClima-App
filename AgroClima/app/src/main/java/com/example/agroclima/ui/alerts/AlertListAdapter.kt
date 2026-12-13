package com.example.agroclima.ui.alerts

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemAlertBinding
import com.example.agroclima.domain.model.ClimateAlert
import java.util.Date

class AlertListAdapter(
    private val onClick: (ClimateAlert) -> Unit
) : ListAdapter<ClimateAlert, AlertListAdapter.AlertViewHolder>(AlertDiff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder =
        AlertViewHolder(
            ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onClick
        )

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) =
        holder.bind(getItem(position))

    class AlertViewHolder(
        private val binding: ItemAlertBinding,
        private val onClick: (ClimateAlert) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(alert: ClimateAlert) = with(binding) {
            alertTitle.setText(AlertPresentation.titleResource(alert))
            val relativeTime = DateUtils.getRelativeTimeSpanString(
                root.context,
                alert.generatedAt.toEpochMilli()
            )
            alertMeta.text = root.context.getString(
                R.string.alerts_row_meta,
                root.context.getString(AlertPresentation.severityResource()),
                alert.cropName,
                relativeTime
            )
            alertUnseenDot.visibility = if (alert.seen) View.GONE else View.VISIBLE
            root.setOnClickListener { onClick(alert) }
            root.contentDescription = root.context.getString(
                R.string.alert_row_accessibility,
                root.context.getString(AlertPresentation.titleResource(alert)),
                alert.cropName
            )
        }
    }

    private companion object {
        val AlertDiff = object : DiffUtil.ItemCallback<ClimateAlert>() {
            override fun areItemsTheSame(oldItem: ClimateAlert, newItem: ClimateAlert): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ClimateAlert, newItem: ClimateAlert): Boolean =
                oldItem == newItem
        }
    }
}

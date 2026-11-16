package com.example.agroclima.ui.viewmodel.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.domain.model.Health
import com.example.agroclima.domain.model.Plant

class PlantAdapter(
    private val onItemClick: (Plant) -> Unit
) : ListAdapter<Plant, PlantAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_plant, parent, false)
        return ViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        itemView: View,
        private val onItemClick: (Plant) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvName: TextView = itemView.findViewById(R.id.tvPlantName)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvPlantDescription)
        private val tvHealth: TextView = itemView.findViewById(R.id.tvPlantHealth)

        fun bind(plant: Plant) {
            tvName.text = plant.name
            tvDescription.text = plant.description
            tvHealth.text = "Health: ${plant.health.toDisplay()}"
            itemView.setOnClickListener { onItemClick(plant) }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<Plant>() {
            override fun areItemsTheSame(oldItem: Plant, newItem: Plant) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Plant, newItem: Plant) =
                oldItem == newItem
        }
    }
}

private fun Health.toDisplay(): String = when (this) {
    Health.Healthy -> "Healthy"
    Health.Monitoring -> "Monitoring"
    Health.Warning -> "Warning"
    Health.Emergency -> "Emergency"
}
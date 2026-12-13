package com.example.agroclima.ui.plant

import android.view.LayoutInflater
import android.view.ViewGroup
import android.text.format.DateUtils
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemCropPlantBinding
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.ui.crop.iconResource
import com.example.agroclima.ui.crop.labelResource
import com.example.agroclima.ui.crop.tintResource

class PlantListAdapter(
    private val onClick: (CropPlant) -> Unit
) : ListAdapter<CropPlant, PlantListAdapter.PlantViewHolder>(PlantDiff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlantViewHolder =
        PlantViewHolder(
            ItemCropPlantBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onClick
        )

    override fun onBindViewHolder(holder: PlantViewHolder, position: Int) =
        holder.bind(getItem(position))

    class PlantViewHolder(
        private val binding: ItemCropPlantBinding,
        private val onClick: (CropPlant) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(plant: CropPlant) = with(binding) {
            plantName.text = plant.name
            plantThumbnail.contentDescription = root.context.getString(
                if (plant.thumbnailUrl == null) {
                    R.string.plant_photo_placeholder
                } else {
                    R.string.plant_photo_description_for
                },
                plant.name
            )
            Glide.with(plantThumbnail)
                .load(plant.thumbnailUrl)
                .placeholder(R.drawable.ic_plant)
                .error(R.drawable.ic_plant)
                .centerCrop()
                .into(plantThumbnail)
            plantSummary.text = if (plant.age == null) {
                plant.type
            } else {
                root.context.getString(R.string.plant_summary, plant.type, plant.age)
            }
            plantHealthIcon.setImageResource(plant.health.iconResource)
            plantHealthIcon.imageTintList =
                ContextCompat.getColorStateList(root.context, plant.health.tintResource)
            plantHealthIcon.contentDescription = root.context.getString(plant.health.labelResource)
            plantUpdated.text = root.context.getString(
                R.string.label_updated,
                DateUtils.getRelativeTimeSpanString(
                    root.context,
                    plant.lastUpdated.toEpochMilli()
                )
            )
            root.setOnClickListener { onClick(plant) }
            root.contentDescription = root.context.getString(
                R.string.plant_row_accessibility,
                plant.name,
                plantSummary.text,
                root.context.getString(plant.health.labelResource)
            )
        }
    }

    private companion object {
        val PlantDiff = object : DiffUtil.ItemCallback<CropPlant>() {
            override fun areItemsTheSame(oldItem: CropPlant, newItem: CropPlant): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: CropPlant, newItem: CropPlant): Boolean =
                oldItem == newItem
        }
    }
}

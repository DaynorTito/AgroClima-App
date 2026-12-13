package com.example.agroclima.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.databinding.ItemHomeCropBinding
import com.example.agroclima.domain.model.CropSummary
import com.example.agroclima.ui.crop.iconResource
import com.example.agroclima.ui.crop.labelResource
import com.example.agroclima.ui.crop.tintResource

class HomeCropAdapter(
    private val onClick: (CropSummary) -> Unit
) : ListAdapter<CropSummary, HomeCropAdapter.CropViewHolder>(CropDiff) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CropViewHolder =
        CropViewHolder(
            ItemHomeCropBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onClick
        )

    override fun onBindViewHolder(holder: CropViewHolder, position: Int) =
        holder.bind(getItem(position))

    class CropViewHolder(
        private val binding: ItemHomeCropBinding,
        private val onClick: (CropSummary) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(crop: CropSummary) = with(binding) {
            homeCropName.text = crop.name
            homeCropHealth.setText(crop.health.labelResource)
            homeCropHealthIcon.setImageResource(crop.health.iconResource)
            homeCropHealthIcon.imageTintList =
                ContextCompat.getColorStateList(root.context, crop.health.tintResource)
            root.contentDescription = root.context.getString(
                com.example.agroclima.R.string.home_crop_row_accessibility,
                crop.name,
                root.context.getString(crop.health.labelResource)
            )
            root.setOnClickListener { onClick(crop) }
        }
    }

    private companion object {
        val CropDiff = object : DiffUtil.ItemCallback<CropSummary>() {
            override fun areItemsTheSame(oldItem: CropSummary, newItem: CropSummary): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: CropSummary, newItem: CropSummary): Boolean =
                oldItem == newItem
        }
    }
}

package com.example.agroclima.ui.crop

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemCropBinding
import com.example.agroclima.databinding.ItemCropDraftBinding
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.CropSummary

sealed interface CropListItem {
    data class Crop(val value: CropSummary) : CropListItem
    data class Draft(val value: CropDraft) : CropListItem
}

class CropListAdapter(
    private val onCropClick: (CropSummary) -> Unit,
    private val onContinueDraft: (CropDraft) -> Unit,
    private val onDeleteDraft: (CropDraft) -> Unit
) : ListAdapter<CropListItem, RecyclerView.ViewHolder>(DiffCallback) {
    override fun getItemViewType(position: Int): Int =
        when (getItem(position)) {
            is CropListItem.Crop -> VIEW_TYPE_CROP
            is CropListItem.Draft -> VIEW_TYPE_DRAFT
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_CROP -> CropViewHolder(
                ItemCropBinding.inflate(inflater, parent, false),
                onCropClick
            )
            else -> DraftViewHolder(
                ItemCropDraftBinding.inflate(inflater, parent, false),
                onContinueDraft,
                onDeleteDraft
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is CropListItem.Crop -> (holder as CropViewHolder).bind(item.value)
            is CropListItem.Draft -> (holder as DraftViewHolder).bind(item.value)
        }
    }

    private class CropViewHolder(
        private val binding: ItemCropBinding,
        private val onClick: (CropSummary) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(crop: CropSummary) = with(binding) {
            cropName.text = crop.name
            cropHealth.text = root.context.getString(crop.health.labelResource)
            cropHealth.setChipIconResource(crop.health.iconResource)
            cropHealth.chipIconTint =
                ContextCompat.getColorStateList(root.context, crop.health.tintResource)
            cropPlantCount.text = root.context.getString(R.string.crops_plant_count, crop.plantCount)
            cropUpdated.text = root.context.getString(
                R.string.crops_updated,
                DateUtils.getRelativeTimeSpanString(
                    crop.lastUpdated.toEpochMilli(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
                )
            )
            cropMember.visibility = if (crop.role == CropRole.MEMBER) View.VISIBLE else View.GONE
            cropThumbnail.contentDescription = root.context.getString(
                if (crop.thumbnailUrl == null) R.string.crop_placeholder_description
                else R.string.crop_photo_description_for,
                crop.name
            )
            Glide.with(cropThumbnail)
                .load(crop.thumbnailUrl)
                .placeholder(R.drawable.ic_crops_outline)
                .error(R.drawable.ic_crops_outline)
                .centerCrop()
                .into(cropThumbnail)
            root.setOnClickListener { onClick(crop) }
        }
    }

    private class DraftViewHolder(
        private val binding: ItemCropDraftBinding,
        private val onContinue: (CropDraft) -> Unit,
        private val onDelete: (CropDraft) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(draft: CropDraft) = with(binding) {
            draftName.text = draft.name.ifBlank { root.context.getString(R.string.draft_untitled) }
            draftContinue.setOnClickListener { onContinue(draft) }
            draftDelete.setOnClickListener { onDelete(draft) }
        }
    }

    private companion object {
        const val VIEW_TYPE_CROP = 0
        const val VIEW_TYPE_DRAFT = 1

        val DiffCallback = object : DiffUtil.ItemCallback<CropListItem>() {
            override fun areItemsTheSame(oldItem: CropListItem, newItem: CropListItem): Boolean =
                when {
                    oldItem is CropListItem.Crop && newItem is CropListItem.Crop ->
                        oldItem.value.id == newItem.value.id
                    oldItem is CropListItem.Draft && newItem is CropListItem.Draft ->
                        oldItem.value.id == newItem.value.id
                    else -> false
                }

            override fun areContentsTheSame(oldItem: CropListItem, newItem: CropListItem): Boolean =
                oldItem == newItem
        }
    }
}

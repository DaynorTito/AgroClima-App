package com.example.agroclima.ui.photos

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemPhotoThumbnailBinding
import com.example.agroclima.databinding.ViewPhotoPickerRowBinding
import java.io.File

class PhotoPickerRow @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    private val binding = ViewPhotoPickerRowBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )
    private val adapter = PhotoPickerAdapter()

    var onAddPhoto: (() -> Unit)? = null
    var onRemovePhoto: ((PhotoPickerItem) -> Unit)? = null
    var onRetryUploads: (() -> Unit)? = null
    var placeholderResource: Int = R.drawable.ic_plant

    init {
        orientation = VERTICAL
        binding.photoThumbnails.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(
                context,
                RecyclerView.HORIZONTAL,
                false
            )
        binding.photoThumbnails.adapter = adapter
        binding.photoAddButton.setOnClickListener { onAddPhoto?.invoke() }
        binding.photoRetryButton.setOnClickListener { onRetryUploads?.invoke() }
        adapter.onRemovePhoto = { onRemovePhoto?.invoke(it) }
    }

    fun render(items: List<PhotoPickerItem>, canAdd: Boolean, hasFailedUploads: Boolean) {
        adapter.placeholderResource = placeholderResource
        adapter.submitList(items)
        binding.photoAddButton.visibility = if (canAdd) View.VISIBLE else View.GONE
        binding.photoRetryButton.visibility =
            if (hasFailedUploads) View.VISIBLE else View.GONE
    }
}

private class PhotoPickerAdapter :
    ListAdapter<PhotoPickerItem, PhotoPickerAdapter.PhotoViewHolder>(PhotoDiffCallback) {
    var placeholderResource: Int = R.drawable.ic_plant
    var onRemovePhoto: ((PhotoPickerItem) -> Unit)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder =
        PhotoViewHolder(
            ItemPhotoThumbnailBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        holder.bind(getItem(position), placeholderResource, onRemovePhoto)
    }

    class PhotoViewHolder(
        private val binding: ItemPhotoThumbnailBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: PhotoPickerItem,
            placeholderResource: Int,
            onRemove: ((PhotoPickerItem) -> Unit)?
        ) {
            val request = Glide.with(binding.photoThumbnail)
                .load(if (item.isLocalFile) File(item.image) else item.image)
                .placeholder(placeholderResource)
                .error(placeholderResource)
                .centerCrop()
                .override(
                    binding.root.resources.getDimensionPixelSize(R.dimen.photo_form_thumbnail_size)
                )
            request.into(binding.photoThumbnail)
            binding.photoThumbnail.contentDescription =
                binding.root.context.getString(R.string.photo_item_description)
            binding.photoRemove.contentDescription =
                binding.root.context.getString(R.string.photo_remove_cd)
            binding.photoRemove.setOnClickListener { onRemove?.invoke(item) }
            binding.photoFailedBadge.visibility = if (item.isFailed) View.VISIBLE else View.GONE
        }
    }

    private companion object {
        val PhotoDiffCallback = object : DiffUtil.ItemCallback<PhotoPickerItem>() {
            override fun areItemsTheSame(oldItem: PhotoPickerItem, newItem: PhotoPickerItem) =
                oldItem.id == newItem.id && oldItem.kind == newItem.kind

            override fun areContentsTheSame(oldItem: PhotoPickerItem, newItem: PhotoPickerItem) =
                oldItem == newItem
        }
    }
}

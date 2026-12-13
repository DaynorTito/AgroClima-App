package com.example.agroclima.ui.photos

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.agroclima.R
import com.example.agroclima.databinding.ItemCropPhotoBinding
import java.io.File

class PhotoCarousel(
    private val pager: ViewPager2,
    private val dots: LinearLayout,
    private val placeholder: ImageView
) {
    private val adapter = PhotoCarouselAdapter()
    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            renderDots(adapter.itemCount, position)
        }
    }

    init {
        pager.adapter = adapter
        pager.registerOnPageChangeCallback(pageCallback)
    }

    fun render(
        photos: List<PhotoCarouselItem>,
        placeholderResource: Int,
        placeholderDescription: String
    ) {
        adapter.placeholderResource = placeholderResource
        val selectedPosition = if (photos.isEmpty()) {
            0
        } else {
            pager.currentItem.coerceIn(0, photos.lastIndex)
        }
        adapter.submitList(photos) {
            pager.setCurrentItem(selectedPosition, false)
            renderDots(photos.size, selectedPosition)
        }
        pager.visibility = if (photos.isEmpty()) View.GONE else View.VISIBLE
        placeholder.visibility = if (photos.isEmpty()) View.VISIBLE else View.GONE
        placeholder.setImageResource(placeholderResource)
        placeholder.contentDescription = placeholderDescription
        if (photos.isEmpty()) renderDots(0, 0)
    }

    fun setOnPhotoLongClick(listener: (PhotoCarouselItem) -> Unit) {
        adapter.onPhotoLongClick = listener
    }

    fun clear() {
        pager.unregisterOnPageChangeCallback(pageCallback)
        pager.adapter = null
    }

    private fun renderDots(count: Int, selectedPosition: Int) {
        dots.removeAllViews()
        dots.visibility = if (count > 1) View.VISIBLE else View.GONE
        if (count < 2) return
        val size = dots.resources.getDimensionPixelSize(R.dimen.crop_photo_dot_size)
        val spacing = dots.resources.getDimensionPixelSize(R.dimen.crop_photo_dot_spacing)
        repeat(count) { index ->
            val dot = ImageView(dots.context).apply {
                contentDescription = null
                setBackgroundResource(
                    if (index == selectedPosition) {
                        R.drawable.bg_crop_photo_dot_selected
                    } else {
                        R.drawable.bg_crop_photo_dot
                    }
                )
            }
            dots.addView(
                dot,
                LinearLayout.LayoutParams(size, size).apply {
                    marginStart = spacing
                    marginEnd = spacing
                }
            )
        }
    }
}

private class PhotoCarouselAdapter :
    ListAdapter<PhotoCarouselItem, PhotoCarouselAdapter.PhotoViewHolder>(PhotoDiffCallback) {
    var placeholderResource: Int = R.drawable.ic_plant
    var onPhotoLongClick: ((PhotoCarouselItem) -> Unit)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder =
        PhotoViewHolder(
            ItemCropPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        holder.bind(getItem(position), placeholderResource, onPhotoLongClick)
    }

    class PhotoViewHolder(
        private val binding: ItemCropPhotoBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: PhotoCarouselItem,
            placeholderResource: Int,
            onPhotoLongClick: ((PhotoCarouselItem) -> Unit)?
        ) {
            Glide.with(binding.cropPhoto)
                .load(if (item.isLocalFile) File(item.url) else item.url)
                .placeholder(placeholderResource)
                .error(placeholderResource)
                .centerCrop()
                .into(binding.cropPhoto)
            binding.cropPhoto.contentDescription =
                binding.root.context.getString(R.string.photo_item_description)
            binding.root.setOnLongClickListener {
                onPhotoLongClick?.invoke(item)
                onPhotoLongClick != null
            }
        }
    }

    private companion object {
        val PhotoDiffCallback = object : DiffUtil.ItemCallback<PhotoCarouselItem>() {
            override fun areItemsTheSame(oldItem: PhotoCarouselItem, newItem: PhotoCarouselItem) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: PhotoCarouselItem, newItem: PhotoCarouselItem) =
                oldItem == newItem
        }
    }
}

package com.example.agroclima.ui.species

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.databinding.ItemSpeciesBinding
import com.example.agroclima.domain.model.SpeciesSummary

class SpeciesSearchAdapter(
    private val onSelected: (SpeciesSummary) -> Unit
) : ListAdapter<SpeciesSummary, SpeciesSearchAdapter.ViewHolder>(DiffCallback) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(
            ItemSpeciesBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemSpeciesBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(species: SpeciesSummary) {
            binding.speciesCommonName.text = species.commonName
            binding.speciesScientificName.text = species.scientificName
            binding.root.setOnClickListener { onSelected(species) }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<SpeciesSummary>() {
            override fun areItemsTheSame(
                oldItem: SpeciesSummary,
                newItem: SpeciesSummary
            ): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: SpeciesSummary,
                newItem: SpeciesSummary
            ): Boolean =
                oldItem == newItem
        }
    }
}

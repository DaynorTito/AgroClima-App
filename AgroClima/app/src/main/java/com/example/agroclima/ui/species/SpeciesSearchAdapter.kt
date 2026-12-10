package com.example.agroclima.ui.species

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.databinding.ItemSpeciesBinding
import com.example.agroclima.domain.model.SpeciesCatalogItem

class SpeciesSearchAdapter(
    private val onSpeciesClick: (SpeciesCatalogItem) -> Unit
) : ListAdapter<SpeciesCatalogItem, SpeciesSearchAdapter.SpeciesViewHolder>(SpeciesDiffCallback) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpeciesViewHolder =
        SpeciesViewHolder(
            ItemSpeciesBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onSpeciesClick
        )

    override fun onBindViewHolder(holder: SpeciesViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SpeciesViewHolder(
        private val binding: ItemSpeciesBinding,
        private val onSpeciesClick: (SpeciesCatalogItem) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(species: SpeciesCatalogItem) {
            binding.speciesCommonName.text = species.commonName
            binding.speciesScientificName.text = species.scientificName
            binding.root.setOnClickListener { onSpeciesClick(species) }
        }
    }

    private companion object {
        val SpeciesDiffCallback = object : DiffUtil.ItemCallback<SpeciesCatalogItem>() {
            override fun areItemsTheSame(
                oldItem: SpeciesCatalogItem,
                newItem: SpeciesCatalogItem
            ): Boolean = oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: SpeciesCatalogItem,
                newItem: SpeciesCatalogItem
            ): Boolean = oldItem == newItem
        }
    }
}

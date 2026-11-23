package com.example.agroclima.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.navArgs
import com.example.agroclima.R
import com.example.agroclima.domain.model.Health
import com.example.agroclima.ui.viewmodel.PlantDetailUiState
import com.example.agroclima.ui.viewmodel.PlantDetailViewModel
import kotlinx.coroutines.launch

class DetailsFragment : Fragment() {

    private val viewModel: PlantDetailViewModel by viewModels()
    private val args: DetailsFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val progress = view.findViewById<ProgressBar>(R.id.detailProgress)
        val status = view.findViewById<TextView>(R.id.detailStatus)
        val content = view.findViewById<View>(R.id.detailContent)
        viewModel.loadPlant(args.plantId)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        PlantDetailUiState.Loading -> {
                            progress.visibility = View.VISIBLE
                            status.visibility = View.GONE
                            content.visibility = View.GONE
                        }
                        is PlantDetailUiState.Success -> {
                            progress.visibility = View.GONE
                            status.visibility = View.GONE
                            content.visibility = View.VISIBLE
                            bindPlant(view, state.plant)
                        }
                        is PlantDetailUiState.Error -> {
                            progress.visibility = View.GONE
                            content.visibility = View.GONE
                            status.text = state.message
                            status.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun bindPlant(view: View, plant: com.example.agroclima.domain.model.Plant) {
        view.findViewById<TextView>(R.id.tvDetailName).text = plant.name
        view.findViewById<TextView>(R.id.tvDetailDescription).text = plant.description
        view.findViewById<TextView>(R.id.tvDetailType).text = plant.type
        view.findViewById<TextView>(R.id.tvDetailAge).text = "${plant.age} months"
        view.findViewById<TextView>(R.id.tvDetailHealth).text = plant.health.toDisplay()
        view.findViewById<TextView>(R.id.tvDetailLocation).text =
            "Lat: ${plant.locationLatitude}, Lng: ${plant.locationLongitude}"
        view.findViewById<TextView>(R.id.tvDetailCropId).text = plant.cropId ?: "None"
        view.findViewById<TextView>(R.id.tvDetailSpeciesId).text = plant.speciesId ?: "None"
        view.findViewById<TextView>(R.id.tvDetailCreatedBy).text = plant.createdBy
    }

    private fun Health.toDisplay(): String = when (this) {
        Health.Healthy    -> "Healthy"
        Health.Monitoring -> "Monitoring"
        Health.Warning    -> "Warning"
        Health.Emergency  -> "Emergency"
    }
}
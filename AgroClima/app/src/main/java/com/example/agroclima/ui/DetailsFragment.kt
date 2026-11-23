package com.example.agroclima.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.domain.model.Health

class DetailsFragment : Fragment() {

    companion object {
        const val ARG_PLANT_ID = "arg_plant_id"

        fun newInstance(plantId: String): DetailsFragment = DetailsFragment().apply {
            arguments = bundleOf(ARG_PLANT_ID to plantId)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val plantId = requireArguments().getString(ARG_PLANT_ID)
        val plant = PlantMockData.allPlants.find { it.id == plantId }

        if (plant == null) {
            findNavController().popBackStack()
            return
        }

        view.findViewById<TextView>(R.id.tvDetailName).text = plant.name
        view.findViewById<TextView>(R.id.tvDetailDescription).text = plant.description
        view.findViewById<TextView>(R.id.tvDetailType).text = plant.type.toString()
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
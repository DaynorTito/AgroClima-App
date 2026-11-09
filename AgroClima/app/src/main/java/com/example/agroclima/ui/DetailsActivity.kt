package com.example.agroclima.ui

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.agroclima.R
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.domain.model.Health

class DetailsActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PLANT_ID = "extra_plant_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)

        val plantId = intent.getStringExtra(EXTRA_PLANT_ID)
        val plant = PlantMockData.allPlants.find { it.id == plantId }
        if (plant == null) {
            finish()
            return
        }

        findViewById<TextView>(R.id.tvDetailName).text = plant.name
        findViewById<TextView>(R.id.tvDetailDescription).text = plant.description
        findViewById<TextView>(R.id.tvDetailType).text = plant.type.toString()
        findViewById<TextView>(R.id.tvDetailAge).text = "${plant.age} months"
        findViewById<TextView>(R.id.tvDetailHealth).text = plant.health.toDisplay()
        findViewById<TextView>(R.id.tvDetailLocation).text =
            "Lat: ${plant.locationLatitude}, Lng: ${plant.locationLongitude}"
        findViewById<TextView>(R.id.tvDetailCropId).text = plant.cropId ?: "None"
        findViewById<TextView>(R.id.tvDetailSpeciesId).text = plant.speciesId ?: "None"
        findViewById<TextView>(R.id.tvDetailCreatedBy).text = plant.createdBy
    }

    private fun Health.toDisplay(): String = when (this) {
        Health.Healthy -> "Healthy"
        Health.Monitoring -> "Monitoring"
        Health.Warning -> "Warning"
        Health.Emergency -> "Emergency"
    }
}
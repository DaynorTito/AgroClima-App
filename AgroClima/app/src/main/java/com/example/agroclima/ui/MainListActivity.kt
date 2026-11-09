package com.example.agroclima.ui

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.example.agroclima.R
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.domain.model.Health

class MainListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_list)

        val container = findViewById<LinearLayout>(R.id.llPlantList)

        for (plant in PlantMockData.allPlants) {
            val item = layoutInflater.inflate(R.layout.item_plant, container, false)

            item.findViewById<TextView>(R.id.tvPlantName).text = plant.name
            item.findViewById<TextView>(R.id.tvPlantDescription).text = plant.description
            item.findViewById<TextView>(R.id.tvPlantHealth).text =
                "Health: ${plant.health.toDisplay()}"

            item.setOnClickListener {
                val intent = Intent(this@MainListActivity, DetailsActivity::class.java)
                intent.putExtra(DetailsActivity.EXTRA_PLANT_ID, plant.id)
                startActivity(intent)
            }

            container.addView(item)
        }
    }

    private fun Health.toDisplay(): String = when (this) {
        Health.Healthy -> "Healthy"
        Health.Monitoring -> "Monitoring"
        Health.Warning -> "Warning"
        Health.Emergency -> "Emergency"
    }
}
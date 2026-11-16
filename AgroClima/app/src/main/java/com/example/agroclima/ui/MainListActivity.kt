package com.example.agroclima.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.ui.viewmodel.BetweenItemsDivider
import com.example.agroclima.ui.viewmodel.adapter.PlantAdapter

class MainListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_list)

        val recyclerView = findViewById<RecyclerView>(R.id.rvPlantList)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val adapter = PlantAdapter { plant ->
            val intent = Intent(this, DetailsActivity::class.java)
            intent.putExtra(DetailsActivity.EXTRA_PLANT_ID, plant.id)
            startActivity(intent)
        }
        recyclerView.adapter = adapter

        ContextCompat.getDrawable(this, R.drawable.list_divider)?.let {
            recyclerView.addItemDecoration(BetweenItemsDivider(it))
        }

        adapter.submitList(PlantMockData.allPlants)
    }
}
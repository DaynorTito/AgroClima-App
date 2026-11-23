package com.example.agroclima.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.ui.viewmodel.BetweenItemsDivider
import com.example.agroclima.ui.viewmodel.adapter.PlantAdapter

class MainListFragment : Fragment() {

    private var adapter: PlantAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_main_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvPlantList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val plantAdapter = PlantAdapter { plant ->
            findNavController().navigate(
                R.id.action_plantList_to_details,
                bundleOf(DetailsFragment.ARG_PLANT_ID to plant.id)
            )
        }
        recyclerView.adapter = plantAdapter
        adapter = plantAdapter

        ContextCompat.getDrawable(requireContext(), R.drawable.list_divider)?.let {
            recyclerView.addItemDecoration(BetweenItemsDivider(it))
        }

        plantAdapter.submitList(PlantMockData.allPlants)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        view?.findViewById<RecyclerView>(R.id.rvPlantList)?.adapter = null
        adapter = null
    }
}
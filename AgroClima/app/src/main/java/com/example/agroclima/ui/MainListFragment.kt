package com.example.agroclima.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.ui.viewmodel.BetweenItemsDivider
import com.example.agroclima.ui.viewmodel.PlantListUiState
import com.example.agroclima.ui.viewmodel.PlantListViewModel
import com.example.agroclima.ui.viewmodel.adapter.PlantAdapter
import kotlinx.coroutines.launch

class MainListFragment : Fragment() {

    private val viewModel: PlantListViewModel by viewModels()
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

        view.findViewById<Button>(R.id.btnLogin).setOnClickListener {
            findNavController().navigate(R.id.action_mainList_to_welcome)
        }

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvPlantList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        view.findViewById<Button>(R.id.btnOpenCamera).setOnClickListener {
            startActivity(Intent(requireContext(), CameraActivity::class.java))
        }

        val plantAdapter = PlantAdapter { plant ->
            findNavController().navigate(
                MainListFragmentDirections.actionPlantListToDetails(
                    plantId = plant.id,
                    cropId = plant.cropId
                )
            )
        }
        recyclerView.adapter = plantAdapter
        adapter = plantAdapter

        ContextCompat.getDrawable(requireContext(), R.drawable.list_divider)?.let {
            recyclerView.addItemDecoration(BetweenItemsDivider(it))
        }

        val progress = view.findViewById<ProgressBar>(R.id.listProgress)
        val status = view.findViewById<TextView>(R.id.listStatus)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        PlantListUiState.Loading -> {
                            progress.visibility = View.VISIBLE
                            status.visibility = View.GONE
                        }
                        is PlantListUiState.Success -> {
                            progress.visibility = View.GONE
                            status.visibility = View.GONE
                            plantAdapter.submitList(state.plants)
                        }
                        is PlantListUiState.Error -> {
                            progress.visibility = View.GONE
                            status.text = state.message
                            status.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        view?.findViewById<RecyclerView>(R.id.rvPlantList)?.adapter = null
        adapter = null
    }
}
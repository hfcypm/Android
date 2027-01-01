package com.example.androidmodernlab.case04

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase04Binding
import kotlinx.coroutines.launch

class Case04Fragment : Fragment() {
    private var _binding: FragmentCase04Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: ProductSearchViewModel by viewModels {
        ProductSearchViewModelFactory(DemoProductSearchRepository())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase04Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.queryInput.doAfterTextChanged { editable ->
            viewModel.onQueryChanged(editable?.toString().orEmpty())
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.statusText.text = when (state) {
                        ProductSearchUiState.Loading -> "Searching…"
                        is ProductSearchUiState.Success ->
                            "Found ${state.products.size} products for '${state.query}'"
                        is ProductSearchUiState.Error -> "Error: ${state.message}"
                    }
                    binding.resultsText.text = when (state) {
                        ProductSearchUiState.Loading -> "Loading results"
                        is ProductSearchUiState.Success ->
                            state.products.joinToString(separator = "\n") { "• ${it.name}" }
                                .ifBlank { "No products found" }
                        is ProductSearchUiState.Error -> "Try another query."
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}


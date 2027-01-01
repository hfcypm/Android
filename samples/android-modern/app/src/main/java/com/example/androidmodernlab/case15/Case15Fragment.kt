package com.example.androidmodernlab.case15

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase15Binding
import kotlinx.coroutines.launch

class Case15Fragment : Fragment() {
    private var _binding: FragmentCase15Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case15ViewModel by viewModels {
        Case15ViewModelFactory(
            object : TestableRepository {
                override suspend fun load() = listOf(
                    TestableItem("1", "Success path"),
                    TestableItem("2", "Fake repository")
                )
            }
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase15Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.loadButton.setOnClickListener { viewModel.load() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.statusText.text = when (state) {
                        TestingUiState.Idle -> "Tap Load to run the fake repository."
                        TestingUiState.Loading -> "Loading…"
                        is TestingUiState.Success -> state.items.joinToString("\n") { it.title }
                        is TestingUiState.Error -> "Error: ${state.message}"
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

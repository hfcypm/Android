package com.example.androidmodernlab.case03

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase03Binding
import kotlinx.coroutines.launch

class Case03Fragment : Fragment() {
    private var _binding: FragmentCase03Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case03ViewModel by viewModels {
        Case03ViewModelFactory(DemoGreetingRepository())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCase03Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.loadButton.setOnClickListener { viewModel.load() }
        binding.cancelButton.setOnClickListener { viewModel.cancelLoad() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.statusText.text = when (state) {
                        GreetingUiState.Idle -> "Ready. Tap Load to start."
                        GreetingUiState.Loading -> "Loading…"
                        is GreetingUiState.Success -> state.message
                        is GreetingUiState.Error -> "Load failed: " + state.message
                    }
                    binding.loadButton.isEnabled = state !is GreetingUiState.Loading
                    binding.cancelButton.isEnabled = state is GreetingUiState.Loading
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

package com.example.androidmodernlab.case04

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
    private val viewModel: CounterViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase04Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.incrementButton.setOnClickListener { viewModel.onAction(CounterAction.Increment) }
        binding.resetButton.setOnClickListener { viewModel.onAction(CounterAction.Reset) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.countText.text = "Count: ${state.count}\n${state.message}"
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

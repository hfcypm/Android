package com.example.androidmodernlab.case02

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
import com.example.androidmodernlab.databinding.FragmentCase02Binding
import kotlinx.coroutines.launch

class Case02Fragment : Fragment() {
    private var _binding: FragmentCase02Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: QueryViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase02Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.queryInput.doAfterTextChanged { viewModel.onQueryChanged(it?.toString().orEmpty()) }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.query.collect { value ->
                    if (binding.queryInput.text.toString() != value) {
                        binding.queryInput.setText(value)
                        binding.queryInput.setSelection(value.length)
                    }
                    binding.queryOutput.text = "Current query: $value"
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

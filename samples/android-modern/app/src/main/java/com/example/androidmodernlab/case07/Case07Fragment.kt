package com.example.androidmodernlab.case07

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase07Binding
import kotlinx.coroutines.launch

class Case07Fragment : Fragment() {
    private var _binding: FragmentCase07Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case07ViewModel by viewModels {
        Case07ViewModelFactory(SettingsRepository.from(requireContext()))
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase07Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.systemButton.setOnClickListener { viewModel.selectTheme("system") }
        binding.lightButton.setOnClickListener { viewModel.selectTheme("light") }
        binding.darkButton.setOnClickListener { viewModel.selectTheme("dark") }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.theme.collect { value ->
                    binding.themeText.text = "Persisted theme preference: $value"
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

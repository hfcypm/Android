package com.example.androidmodernlab.case18

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.case06.CatalogDatabase
import com.example.androidmodernlab.case06.CatalogRepository
import com.example.androidmodernlab.databinding.FragmentCase18Binding
import kotlinx.coroutines.launch

class Case18Fragment : Fragment() {
    private var _binding: FragmentCase18Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case18ViewModel by viewModels {
        val dao = CatalogDatabase.getInstance(requireContext()).productDao()
        Case18ViewModelFactory(OfflineCatalogRepository(dao))
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase18Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.refreshButton.setOnClickListener { viewModel.refresh() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.products.collect { products ->
                    binding.productsText.text = products.joinToString("\n") { it.title }
                        .ifBlank { "No cached products. Tap Refresh while online." }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

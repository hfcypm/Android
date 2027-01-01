package com.example.androidmodernlab.case06

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase06Binding
import kotlinx.coroutines.launch

class Case06Fragment : Fragment() {
    private var _binding: FragmentCase06Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case06ViewModel by viewModels {
        val database = CatalogDatabase.getInstance(requireContext())
        Case06ViewModelFactory(CatalogRepository(database.productDao()))
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase06Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.seedButton.setOnClickListener { viewModel.seedProducts() }
        binding.favoriteButton.setOnClickListener {
            viewModel.products.value.firstOrNull()?.let(viewModel::toggleFavorite)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.products.collect { products ->
                    binding.productsText.text = products.joinToString("\n") {
                        "${if (it.isFavorite) "★" else "☆"} ${it.title} (${it.category})"
                    }.ifBlank { "No rows yet. Tap Seed sample products." }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

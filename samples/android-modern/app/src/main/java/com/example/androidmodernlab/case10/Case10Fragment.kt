package com.example.androidmodernlab.case10

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.androidmodernlab.databinding.FragmentCase10Binding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class Case10Fragment : Fragment() {
    private var _binding: FragmentCase10Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case10ViewModel by viewModels {
        Case10ViewModelFactory(PagingProductsRepository())
    }
    private val adapter = PagingProductAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase10Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.productsList.layoutManager = LinearLayoutManager(requireContext())
        binding.productsList.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.products.collectLatest { pagingData -> adapter.submitData(pagingData) }
            }
        }
    }

    override fun onDestroyView() {
        binding.productsList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}

package com.example.androidmodernlab.case08

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.androidmodernlab.databinding.FragmentCase08DetailBinding

class Case08DetailFragment : Fragment() {
    private var _binding: FragmentCase08DetailBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase08DetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val productId = ProductRouteParser.parse(arguments?.getString("productId"))
        binding.detailText.text = productId?.let { "Loaded product route: $it" }
            ?: "Invalid product id"
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

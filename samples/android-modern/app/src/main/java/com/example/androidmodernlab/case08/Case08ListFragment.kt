package com.example.androidmodernlab.case08

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.androidmodernlab.R
import com.example.androidmodernlab.databinding.FragmentCase08ListBinding

class Case08ListFragment : Fragment() {
    private var _binding: FragmentCase08ListBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase08ListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.openDetailButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_case08List_to_case08Detail,
                Bundle().apply { putString("productId", "p-100") }
            )
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

package com.example.androidmodernlab.case01

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.androidmodernlab.databinding.FragmentCase01Binding

class Case01Fragment : Fragment() {
    private var _binding: FragmentCase01Binding? = null
    private val binding: FragmentCase01Binding
        get() = checkNotNull(_binding) { "Binding is valid only between onCreateView and onDestroyView." }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase01Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.changeButton.setOnClickListener {
            binding.messageText.text = "The current View has its own Binding instance."
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

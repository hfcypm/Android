package com.example.androidmodernlab.case05

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.androidmodernlab.databinding.FragmentCase05Binding
import kotlinx.coroutines.launch

class Case05Fragment : Fragment() {
    private var _binding: FragmentCase05Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case05ViewModel by viewModels {
        Case05ViewModelFactory(RetrofitPostsRepository(PostsServiceFactory.create()))
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase05Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.loadButton.setOnClickListener { viewModel.loadPost() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.statusText.text = when (state) {
                        PostUiState.Idle -> "Tap Load to request post #1."
                        PostUiState.Loading -> "Loading from JSONPlaceholder…"
                        is PostUiState.Success -> "${state.post.title}\n\n${state.post.body}"
                        is PostUiState.Error -> "Request failed: ${state.message}"
                    }
                    binding.loadButton.isEnabled = state !is PostUiState.Loading
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

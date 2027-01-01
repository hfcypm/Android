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
import com.example.androidmodernlab.databinding.FragmentCase18Binding
import kotlinx.coroutines.launch
class Case18Fragment : Fragment() {
 private var _binding: FragmentCase18Binding? = null
 private val binding get() = checkNotNull(_binding)
 private val viewModel: Case18ViewModel by viewModels {
  val database = Case18Database.getInstance(requireContext())
  val repository = OfflineCatalogRepository(database.productDao())
  Case18ViewModelFactory(repository, { repository.refresh(database) })
 }
 override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
  _binding = FragmentCase18Binding.inflate(inflater, container, false); return binding.root
 }
 override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
  super.onViewCreated(view, savedInstanceState)
  binding.refreshButton.setOnClickListener { viewModel.refresh() }
  binding.resetButton.setOnClickListener { viewModel.reset() }
  viewLifecycleOwner.lifecycleScope.launch {
   viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
    launch { viewModel.products.collect { rows ->
     binding.productsText.text = rows.joinToString("\n") { it.title }.ifBlank { "No cached products. Tap Refresh." }
    } }
    launch { viewModel.refreshState.collect { state ->
     binding.statusText.text = when (state) {
      CatalogRefreshState.Idle -> "Room is the source of truth."
      CatalogRefreshState.Refreshing -> "Refreshing remote snapshot…"
      CatalogRefreshState.Success -> "Refresh completed; UI reads Room."
      is CatalogRefreshState.Error -> "Refresh failed; cached rows kept. " + state.message
     }
     binding.refreshButton.isEnabled = state != CatalogRefreshState.Refreshing
    } }
   }
  }
 }
 override fun onDestroyView() { _binding = null; super.onDestroyView() }
}

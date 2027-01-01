package com.example.androidmodernlab.case11

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.example.androidmodernlab.databinding.FragmentCase11Binding
import androidx.work.WorkInfo

class Case11Fragment : Fragment() {
    private var _binding: FragmentCase11Binding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: Case11ViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase11Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.enqueueButton.setOnClickListener { viewModel.enqueueSync() }
        viewModel.workInfo.observe(viewLifecycleOwner, Observer { workInfos ->
            val info = workInfos.firstOrNull()
            binding.statusText.text = when (info?.state) {
                WorkInfo.State.ENQUEUED -> "Queued"
                WorkInfo.State.RUNNING -> "Running"
                WorkInfo.State.SUCCEEDED -> info?.outputData?.getString(CatalogSyncWorker.KEY_RESULT) ?: "Succeeded" ?: "Succeeded"
                WorkInfo.State.FAILED -> "Failed"
                WorkInfo.State.CANCELLED -> "Cancelled"
                WorkInfo.State.BLOCKED -> "Blocked"
                null -> "No work has been enqueued"
            }
        })
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

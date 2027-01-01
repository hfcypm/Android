package com.example.androidmodernlab.case16

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.androidmodernlab.BuildConfig
import com.example.androidmodernlab.databinding.FragmentCase16Binding

class Case16ReleaseFragment : Fragment() {
    private var _binding: FragmentCase16Binding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCase16Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.releaseInfo.text = buildString {
            appendLine("Build type: ${BuildConfig.BUILD_TYPE}")
            appendLine("Application id: ${BuildConfig.APPLICATION_ID}")
            appendLine("Release minification is configured in app/build.gradle.kts.")
            append("Inspect mapping.txt after assembleRelease.")
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

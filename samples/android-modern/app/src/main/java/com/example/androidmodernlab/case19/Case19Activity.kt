package com.example.androidmodernlab.case19

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.androidmodernlab.databinding.ActivityCase19Binding
import com.example.androidmodernlab.shared.GreetingService

class Case19Activity : AppCompatActivity() {
    private lateinit var binding: ActivityCase19Binding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCase19Binding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.greetingButton.setOnClickListener {
            binding.greetingText.text = GreetingService().greeting(
                binding.nameInput.text?.toString().orEmpty()
            )
        }
    }
}

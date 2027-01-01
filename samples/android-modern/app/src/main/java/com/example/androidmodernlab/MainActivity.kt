package com.example.androidmodernlab

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import dagger.hilt.android.AndroidEntryPoint
import com.example.androidmodernlab.case01.Case01Fragment
import com.example.androidmodernlab.case01.Case01JavaFragment
import com.example.androidmodernlab.case02.Case02Fragment
import com.example.androidmodernlab.case03.Case03Fragment
import com.example.androidmodernlab.case04.Case04Fragment
import com.example.androidmodernlab.case05.Case05Fragment
import com.example.androidmodernlab.case06.Case06Fragment
import com.example.androidmodernlab.case07.Case07Fragment
import com.example.androidmodernlab.case08.Case08Activity
import com.example.androidmodernlab.case09.Case09Fragment
import com.example.androidmodernlab.case10.Case10Fragment
import com.example.androidmodernlab.case11.Case11Fragment
import com.example.androidmodernlab.case12.Case12Activity
import com.example.androidmodernlab.case13.Case13Activity
import com.example.androidmodernlab.case14.Case14Activity
import com.example.androidmodernlab.case15.Case15Fragment
import com.example.androidmodernlab.case16.Case16ReleaseFragment
import com.example.androidmodernlab.case17.Case17Activity
import com.example.androidmodernlab.case18.Case18Fragment
import com.example.androidmodernlab.case19.Case19Activity
import com.example.androidmodernlab.case20.Case20Activity
import com.example.androidmodernlab.case21.Case21Activity
import com.example.androidmodernlab.case22.Case22Activity
import com.example.androidmodernlab.databinding.ActivityMainBinding

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.case01Button.setOnClickListener { showCase { Case01Fragment() } }
        binding.case01JavaButton.setOnClickListener { showCase { Case01JavaFragment() } }
        binding.case02Button.setOnClickListener { showCase { Case02Fragment() } }
        binding.case03Button.setOnClickListener { showCase { Case03Fragment() } }
        binding.case04Button.setOnClickListener { showCase { Case04Fragment() } }
        binding.case05Button.setOnClickListener { showCase { Case05Fragment() } }
        binding.case06Button.setOnClickListener { showCase { Case06Fragment() } }
        binding.case07Button.setOnClickListener { showCase { Case07Fragment() } }
        binding.case08Button.setOnClickListener { startActivity(Intent(this, Case08Activity::class.java)) }
        binding.case09Button.setOnClickListener { showCase { Case09Fragment() } }
        binding.case10Button.setOnClickListener { showCase { Case10Fragment() } }
        binding.case11Button.setOnClickListener { showCase { Case11Fragment() } }
        binding.case12Button.setOnClickListener { startActivity(Intent(this, Case12Activity::class.java)) }
        binding.case13Button.setOnClickListener { startActivity(Intent(this, Case13Activity::class.java)) }
        binding.case14Button.setOnClickListener { startActivity(Intent(this, Case14Activity::class.java)) }
        binding.case15Button.setOnClickListener { showCase { Case15Fragment() } }
        binding.case16Button.setOnClickListener { showCase { Case16ReleaseFragment() } }
        binding.case17Button.setOnClickListener { startActivity(Intent(this, Case17Activity::class.java)) }
        binding.case18Button.setOnClickListener { showCase { Case18Fragment() } }
        binding.case19Button.setOnClickListener { startActivity(Intent(this, Case19Activity::class.java)) }
        binding.case20Button.setOnClickListener { startActivity(Intent(this, Case20Activity::class.java)) }
        binding.case21Button.setOnClickListener { startActivity(Intent(this, Case21Activity::class.java)) }
        binding.case22Button.setOnClickListener { startActivity(Intent(this, Case22Activity::class.java)) }
        if (savedInstanceState == null) showCase { Case01Fragment() }
    }

    private fun showCase(create: () -> Fragment) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(binding.contentContainer.id, create())
        }
    }
}

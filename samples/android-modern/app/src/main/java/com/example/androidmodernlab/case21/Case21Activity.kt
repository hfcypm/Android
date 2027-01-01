package com.example.androidmodernlab.case21

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.lifecycle.lifecycleScope
import com.example.androidmodernlab.databinding.ActivityCase21Binding
import kotlinx.coroutines.launch

class Case21Activity : AppCompatActivity() {
    private lateinit var binding: ActivityCase21Binding
    private lateinit var credentialManager: CredentialManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCase21Binding.inflate(layoutInflater)
        setContentView(binding.root)
        credentialManager = CredentialManager.create(this)

        binding.getPasskeyButton.setOnClickListener {
            val requestJson = PasskeyRequestValidator.validate(
                binding.requestJsonInput.text?.toString().orEmpty()
            )
            if (requestJson == null) {
                binding.resultText.text = "Paste server-generated request JSON first."
                return@setOnClickListener
            }
            binding.getPasskeyButton.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = credentialManager.getCredential(
                        this@Case21Activity,
                        GetCredentialRequest(
                            listOf(GetPublicKeyCredentialOption(requestJson))
                        )
                    )
                    val passkey = response.credential as? PublicKeyCredential
                    binding.resultText.text = passkey?.authenticationResponseJson
                        ?: "Credential returned: ${response.credential.type}"
                } catch (error: GetCredentialException) {
                    binding.resultText.text = "Credential flow did not complete: ${error.type}"
                } finally {
                    binding.getPasskeyButton.isEnabled = true
                }
            }
        }
    }
}

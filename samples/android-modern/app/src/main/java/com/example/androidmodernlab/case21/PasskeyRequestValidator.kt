package com.example.androidmodernlab.case21

object PasskeyRequestValidator {
    fun validate(requestJson: String): String? =
        requestJson.trim().takeIf { it.isNotEmpty() }
}

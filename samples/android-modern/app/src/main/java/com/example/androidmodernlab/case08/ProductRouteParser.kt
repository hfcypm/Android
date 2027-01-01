package com.example.androidmodernlab.case08

object ProductRouteParser {
    private val validId = Regex("^[A-Za-z0-9_-]{1,64}$")

    fun parse(rawId: String?): String? =
        rawId?.takeIf(validId::matches)
}

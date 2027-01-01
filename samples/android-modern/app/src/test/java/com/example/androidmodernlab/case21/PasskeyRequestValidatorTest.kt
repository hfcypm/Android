package com.example.androidmodernlab.case21

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasskeyRequestValidatorTest {
    @Test
    fun acceptsServerGeneratedJsonWithoutMutatingIt() {
        val json = """{"challenge":"server-value"}"""
        assertEquals(json, PasskeyRequestValidator.validate(json))
    }

    @Test
    fun rejectsBlankRequest() {
        assertNull(PasskeyRequestValidator.validate("   "))
    }
}

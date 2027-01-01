package com.example.androidmodernlab.case08

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductRouteParserTest {
    @Test
    fun acceptsStableProductIdentifiers() {
        assertEquals("p-100_2", ProductRouteParser.parse("p-100_2"))
    }

    @Test
    fun rejectsMissingOversizedAndUnsafeIdentifiers() {
        assertNull(ProductRouteParser.parse(null))
        assertNull(ProductRouteParser.parse(""))
        assertNull(ProductRouteParser.parse("../admin"))
        assertNull(ProductRouteParser.parse("x".repeat(65)))
    }
}

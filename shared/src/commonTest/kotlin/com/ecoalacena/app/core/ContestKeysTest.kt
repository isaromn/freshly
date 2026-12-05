package com.ecoalacena.app.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContestKeysTest {

    @Test
    fun theTemporaryKeysDecodeToUsableValues() {
        assertTrue(ContestKeys.geminiApiKey.startsWith("AQ."))
        assertTrue(ContestKeys.geminiApiKey.length > 30)
        assertTrue(ContestKeys.unsplashAccessKey.length > 30)
        assertTrue(ContestKeys.geminiApiKey.none { it.isWhitespace() })
    }

    @Test
    fun decodingEmptyPartsGivesAnEmptyKey() {
        assertEquals("", ContestKeys.decode(emptyList()))
    }
}

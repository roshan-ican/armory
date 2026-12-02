package com.armory.kiosk.ui

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageTest {
    @After
    fun backToEnglish() = Language.reset()

    @Test
    fun englishIsTheDefault() {
        assertFalse(Language.arabic)
        assertEquals("Done", tr("Done", "تم"))
        assertEquals("rifles", kindWord("rifle", true))
        assertEquals("Keep your eyes open.", line("Keep your eyes open."))
    }

    @Test
    fun arabicSwitchesEverything() {
        Language.toggle()
        assertTrue(Language.arabic)
        assertEquals("تم", tr("Done", "تم"))
        assertEquals("بنادق", kindWord("rifle", true))
        assertEquals("مسدس", kindWord("pistol"))
        assertEquals("أبقِ عينيك مفتوحتين.", line("Keep your eyes open."))
    }

    @Test
    fun unknownLinesStayAsTheyAre() {
        Language.toggle()
        assertEquals("Server said no.", line("Server said no."))
    }

    @Test
    fun resetGoesBackToEnglish() {
        Language.toggle()
        Language.reset()
        assertFalse(Language.arabic)
    }
}

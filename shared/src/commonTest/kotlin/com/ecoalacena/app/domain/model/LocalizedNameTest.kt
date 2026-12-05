package com.ecoalacena.app.domain.model

import com.ecoalacena.app.core.i18n.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocalizedNameTest {

    private val honey = PantryItem(
        id = "1",
        name = "Miel de abejas",
        quantity = 1.0,
        unit = "unit",
        expirationDate = null,
        isOrganic = false,
        category = Category.PANTRY_STAPLE,
        nameEs = "Miel de abejas",
        nameEn = "Honey",
    )

    @Test
    fun scannedFoodIsShownInTheLanguageOfTheDevice() {
        assertEquals("Honey", honey.displayName(AppLanguage.EN))
        assertEquals("Miel de abejas", honey.displayName(AppLanguage.ES))
    }

    @Test
    fun foodTypedByHandIsShownAsWrittenExceptKnownFoods() {
        val typed = honey.copy(name = "Arepas de choclo", nameEs = null, nameEn = null)
        assertEquals("Arepas de choclo", typed.displayName(AppLanguage.EN))
        assertEquals("Eggs", typed.copy(name = "Huevos").displayName(AppLanguage.EN))
    }

    @Test
    fun aBlankTranslationIsIgnored() {
        assertEquals("Miel de abejas", honey.copy(nameEn = " ").displayName(AppLanguage.EN))
    }

    @Test
    fun renamingDropsTheTranslationsAndKeepingTheNameKeepsThem() {
        val renamed = honey.renamed("Miel orgánica")
        assertEquals("Miel orgánica", renamed.displayName(AppLanguage.EN))
        assertNull(renamed.nameEn)
        assertEquals(honey, honey.renamed("Miel de abejas"))
    }

    @Test
    fun recipesCanMatchEveryName() {
        assertEquals(listOf("Miel de abejas", "Honey"), honey.allNames())
    }
}

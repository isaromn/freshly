package com.ecoalacena.app.domain.model

import com.ecoalacena.app.core.i18n.AppLanguage

/**
 * The name of a food to show in [language].
 *
 * Scanned food keeps the scanner's name in both languages ([nameEs] and [nameEn]), so it follows the
 * language of the device even if that changes later. Food typed by hand has only [name]: it is shown
 * as written, except one-word foods the app knows ("Huevos" is shown as "Eggs" in English).
 */
fun localizedName(name: String, nameEs: String?, nameEn: String?, language: AppLanguage): String {
    val translated = when (language) {
        AppLanguage.ES -> nameEs
        AppLanguage.EN -> nameEn
    }
    return translated?.takeIf { it.isNotBlank() } ?: name.localizedFoodName(language)
}

/** The name of this item in [language]. See [localizedName]. */
fun PantryItem.displayName(language: AppLanguage): String = localizedName(name, nameEs, nameEn, language)

/** The name of this shopping item in [language]. See [localizedName]. */
fun ShoppingItem.displayName(language: AppLanguage): String = localizedName(name, nameEs, nameEn, language)

/**
 * This item with a new [newName] typed by the user. The scanner's translations no longer describe
 * it, so they are dropped and the name is shown as written; an unchanged name keeps them.
 */
fun PantryItem.renamed(newName: String): PantryItem =
    if (newName == name) this else copy(name = newName, nameEs = null, nameEn = null)

/** Every name this item is known by, to match it against recipes in either language. */
fun PantryItem.allNames(): List<String> = listOfNotNull(name, nameEs, nameEn).distinct()

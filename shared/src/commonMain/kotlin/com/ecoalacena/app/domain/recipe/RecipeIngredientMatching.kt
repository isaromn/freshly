package com.ecoalacena.app.domain.recipe

import com.ecoalacena.app.core.i18n.AppLanguage
import com.ecoalacena.app.domain.model.PantryItem
import com.ecoalacena.app.domain.model.allNames
import com.ecoalacena.app.domain.model.foodTokens
import com.ecoalacena.app.domain.model.localizedFoodName

/**
 * The pantry items that a recipe really cooks with: those whose name appears in its ingredient
 * list. Gemini receives a whole list of candidate items but may use only a few of them, and only
 * those should be offered for discounting when the recipe is done ("Cake" must not use up a pizza).
 *
 * Names are compared word by word, plurals included, and well-known foods also match across
 * Spanish and English ("Huevos" matches "3 eggs"). Words that say nothing about the food itself
 * ("de", "fresh", "organic"…) are ignored.
 */
internal fun List<PantryItem>.usedIn(ingredientLines: List<String>): List<PantryItem> {
    val recipeWords = ingredientLines.flatMap { it.foodTokens() }.toSet()
    if (recipeWords.isEmpty()) return emptyList()
    return filter { item -> item.allNames().flatMap { it.significantWords() }.any { word -> recipeWords.any { it.isFormOf(word) } } }
}

/** The words of a product name that identify the food, with their Spanish and English forms. */
private fun String.significantWords(): Set<String> =
    foodTokens()
        .filter { it.length >= MIN_WORD_LENGTH && it !in IGNORED_WORDS && it.any(Char::isLetter) }
        .flatMap { word ->
            listOf(word) + AppLanguage.entries.flatMap { language -> word.localizedFoodName(language).foodTokens() }
        }
        .toSet()

/** Same word, or one of them is the plural of the other ("egg" / "eggs", "tomate" / "tomates"). */
private fun String.isFormOf(other: String): Boolean =
    this == other ||
        this == other + "s" || other == this + "s" ||
        this == other + "es" || other == this + "es" ||
        (other.endsWith("y") && this == other.dropLast(1) + "ies") ||
        (endsWith("y") && other == dropLast(1) + "ies")

private const val MIN_WORD_LENGTH = 3

private val IGNORED_WORDS = setOf(
    "con", "del", "los", "las", "una", "uno", "para", "sin", "and", "the", "with", "for",
    "fresco", "fresca", "frescos", "frescas", "fresh", "organico", "organica", "organic",
    "natural", "entero", "entera", "whole", "grande", "large", "small", "pequeno",
    "light", "bolsa", "pack", "paquete", "unidad", "unidades",
)

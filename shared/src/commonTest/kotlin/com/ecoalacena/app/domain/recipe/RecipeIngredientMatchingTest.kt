package com.ecoalacena.app.domain.recipe

import com.ecoalacena.app.testing.testItem
import kotlin.test.Test
import kotlin.test.assertEquals

class RecipeIngredientMatchingTest {

    private val pizza = testItem("pizza", "Pizza congelada")
    private val flour = testItem("flour", "Harina de trigo")
    private val eggs = testItem("eggs", "Huevos")
    private val milk = testItem("milk", "Leche entera")

    @Test
    fun aCakeDoesNotUseUpAPizzaItWasGiven() {
        val cake = listOf("250 g de harina de trigo", "3 huevos", "200 ml de leche", "150 g de azúcar")

        assertEquals(listOf("flour", "eggs", "milk"), listOf(pizza, flour, eggs, milk).usedIn(cake).map { it.id })
    }

    @Test
    fun spanishNamesMatchEnglishIngredients() {
        val cake = listOf("250 g flour", "3 eggs", "200 ml milk")

        assertEquals(listOf("flour", "eggs", "milk"), listOf(pizza, flour, eggs, milk).usedIn(cake).map { it.id })
    }

    @Test
    fun wordsThatDoNotNameTheFoodDoNotCount() {
        // "entera" (whole) alone must not make "Leche entera" match "whole wheat bread".
        val toast = listOf("2 slices of whole wheat bread")

        assertEquals(emptyList(), listOf(milk).usedIn(toast))
    }

    @Test
    fun aRecipeWithoutIngredientsUsesNothing() {
        assertEquals(emptyList(), listOf(pizza, flour).usedIn(emptyList()))
    }
}

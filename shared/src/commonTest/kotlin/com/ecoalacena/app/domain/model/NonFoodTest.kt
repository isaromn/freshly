package com.ecoalacena.app.domain.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NonFoodTest {

    @Test
    fun recognisesCleaningPersonalCareAndHouseholdProducts() {
        listOf(
            "Detergente líquido", "Jabón de manos", "Shampoo", "Papel higiénico", "Toallas de cocina",
            "Servilletas", "Bolsas de basura", "Crema dental", "Pañales", "Comida para perro",
            "Dish soap", "Toilet paper", "Paper towels", "Batteries", "Cat litter",
        ).forEach { name -> assertTrue(NonFood.isNonFood(name), name) }
    }

    @Test
    fun keepsFoodWhoseNameLooksSimilar() {
        listOf(
            "Arroz en bolsa", "Pan tajado", "Leche entera", "Papas", "Algodón de azúcar",
            "Jugo de naranja", "Whole milk", "Chicken breast", "Coffee",
        ).forEach { name -> assertFalse(NonFood.isNonFood(name), name) }
    }
}

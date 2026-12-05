package com.ecoalacena.app.domain.model

/**
 * Recognises products that are clearly not food from their name, in Spanish or English: cleaning
 * products, toiletries, paper goods, pet food… The scanner asks the AI to leave them out, and this is
 * the safety net for when it does not, so they never reach the pantry.
 *
 * Only unambiguous words are listed: "bolsa" alone is not, because "Arroz en bolsa" is food.
 */
internal object NonFood {

    /** Single words; plurals match too ("esponjas", "batteries"). Accents are ignored. */
    private val WORDS = setOf(
        // Cleaning
        "detergente", "detergent", "cloro", "bleach", "blanqueador", "suavizante", "softener",
        "lavaloza", "lavaplatos", "limpiador", "limpiavidrios", "cleaner", "desinfectante",
        "disinfectant", "esponja", "sponge", "insecticida", "insecticide", "ambientador",
        // Personal care
        "jabon", "soap", "shampoo", "champu", "acondicionador", "conditioner", "desodorante",
        "deodorant", "toothpaste", "toothbrush", "cuchilla", "razor", "afeitadora", "panales",
        "diaper", "tampon", "maquillaje", "makeup", "perfume", "colonia",
        "medicamento", "medicine", "acetaminofen", "ibuprofeno", "ibuprofen", "paracetamol",
        // Paper and household goods
        "servilleta", "napkin", "panuelo", "tissue", "battery", "bombillo", "bombilla", "fosforo",
        "encendedor", "lighter", "vela", "candle", "cigarrillo", "cigarette", "tabaco", "tobacco",
    )

    /** Multi-word names, matched from the start of a word. */
    private val PHRASES = listOf(
        "papel higienico", "toilet paper", "toalla de cocina", "toallas de cocina", "paper towel",
        "toalla higienica", "toallas higienicas", "protector diario", "crema dental", "cepillo de dientes",
        "papel aluminio", "aluminum foil", "aluminium foil", "plastic wrap", "papel film",
        "bolsa de basura", "bolsas de basura", "trash bag", "garbage bag", "bolsa plastica", "plastic bag",
        "shopping bag", "arena para gato", "cat litter", "comida para perro", "comida para gato",
        "concentrado para perro", "concentrado para gato", "dog food", "cat food", "pet food",
    )

    fun isNonFood(name: String): Boolean {
        val tokens = name.foodTokens()
        if (tokens.isEmpty()) return false
        val text = tokens.joinToString(separator = " ", prefix = " ")
        return PHRASES.any { " $it" in text } || tokens.hasAny(WORDS)
    }
}

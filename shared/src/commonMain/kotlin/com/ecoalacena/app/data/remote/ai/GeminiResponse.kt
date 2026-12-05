package com.ecoalacena.app.data.remote.ai

import kotlinx.serialization.Serializable

/**
 * One food product recognised by Gemini.
 *
 * Every field except [name] has a default so that a slightly incomplete
 * answer from the model does not make the whole parse fail.
 */
@Serializable
data class GeminiAnalysisResult(
    val name: String,
    /** The same name in Spanish, so the item can follow the language of the device. */
    val nameEs: String? = null,
    /** The same name in English, so the item can follow the language of the device. */
    val nameEn: String? = null,
    /** `false` for anything people do not eat or drink (cleaning products, toiletries, bags…). */
    val isFood: Boolean = true,
    /** A category code (`FRUIT_VEG`, `DAIRY`, `MEAT`…); mapped with `Category.fromRaw`. */
    val category: String = "OTHER",
    val quantity: Double = 1.0,
    val unit: String = "unit",
    /** Days from today until the product is expected to expire, or `null` if unknown. */
    val estimatedDaysUntilExpiration: Int? = null,
    /** How sure the model is of this item, from 0 to 1. */
    val confidence: Double = 1.0,
    val isOrganic: Boolean = false,
    /** kcal per 100 g / 100 ml, or per piece or pack, depending on [unit]. */
    val caloriesPerUnit: Int? = null,
    val proteinGrams: Double? = null,
    val carbsGrams: Double? = null,
    val fatGrams: Double? = null,
    /** `true` when the photo shows the food rotten, mouldy or otherwise unfit to eat. */
    val isSpoiled: Boolean = false,
    /** What is wrong with it ("Mould on the skin"), in the app language; only when spoiled. */
    val spoilageReason: String? = null,
    /** A circular-economy use for it ("Good for compost"), in the app language; only when spoiled. */
    val ecoDisposalTip: String? = null,
)

/**
 * The JSON document the model is instructed to return.
 * A single product photo yields one item; a supermarket receipt yields many.
 */
@Serializable
data class GeminiAnalysisResponse(
    val items: List<GeminiAnalysisResult> = emptyList(),
    /** Purchase date printed on a receipt, as `YYYY-MM-DD`; `null` for photos or when unreadable. */
    val receiptDate: String? = null,
)

// --- Envelope returned by the Gemini `generateContent` endpoint (only the fields we use) ---

@Serializable
internal data class GeminiGenerateContentResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val promptFeedback: GeminiPromptFeedback? = null,
)

@Serializable
internal data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null,
)

@Serializable
internal data class GeminiContent(
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
internal data class GeminiPart(
    val text: String? = null,
)

@Serializable
internal data class GeminiPromptFeedback(
    val blockReason: String? = null,
)

package com.ecoalacena.app.domain.usecase

import com.ecoalacena.app.core.MILLIS_PER_DAY
import com.ecoalacena.app.core.i18n.AppLanguage
import com.ecoalacena.app.core.parseIsoDate
import com.ecoalacena.app.data.remote.ai.GeminiConfig
import com.ecoalacena.app.data.remote.ai.GeminiException
import com.ecoalacena.app.data.remote.ai.GeminiVisionService
import com.ecoalacena.app.data.remote.ai.geminiJson
import com.ecoalacena.app.domain.model.Category
import com.ecoalacena.app.domain.model.NutritionBasis
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AnalyzeFoodUseCaseTest {

    private val imageBytes = byteArrayOf(1, 2, 3)

    @Test
    fun mapsGeminiResultToPantryItemWithSuggestedExpiration() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"Leche entera","category":"DAIRY","quantity":1.0,"unit":"l","estimatedDaysUntilExpiration":7,"isOrganic":true}]}""",
            ),
        )

        val items = useCase(imageBytes).getOrThrow()

        assertEquals(1, items.size)
        val item = items.single()
        assertEquals("Leche entera", item.name)
        assertEquals(Category.DAIRY, item.category)
        assertEquals(1.0, item.quantity)
        assertEquals("l", item.unit)
        assertTrue(item.isOrganic)
        assertEquals(NOW + 7 * MILLIS_PER_DAY, item.expirationDate)
        assertTrue(item.id.isNotBlank())
    }

    @Test
    fun normalizesIncompleteOrUnexpectedValues() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"  Pollo ","category":"frozen","quantity":0,"unit":" KG ","isOrganic":false}]}""",
            ),
        )

        val item = useCase(imageBytes).getOrThrow().single()

        assertEquals("Pollo", item.name)
        assertEquals(1.0, item.quantity)
        assertEquals("kg", item.unit)
        // The unknown category "frozen" is replaced by the one the name points to...
        assertEquals(Category.MEAT_FISH, item.category)
        // ...and, with no estimate from the model, the expiration date comes from the shelf-life rules.
        assertEquals(NOW + 5 * MILLIS_PER_DAY, item.expirationDate)
    }

    @Test
    fun aProductThatIsNotRecognisedStaysOtherWithTheDefaultShelfLife() = runTest {
        val useCase = useCaseReturning(
            geminiBody("""{"items":[{"name":"Xyzzy","category":"frozen","quantity":1,"unit":"unit"}]}"""),
        )

        val item = useCase(imageBytes).getOrThrow().single()

        assertEquals(Category.OTHER, item.category)
        assertEquals(NOW + 30 * MILLIS_PER_DAY, item.expirationDate)
    }

    @Test
    fun mapsEnglishReceiptProductsToTheCategoriesOfTheApp() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[
                    {"name":"Milk","category":"unknown","quantity":1,"unit":"l"},
                    {"name":"Whole Wheat Bread","category":"unknown","quantity":1,"unit":"unit"},
                    {"name":"Eggs","category":"unknown","quantity":12,"unit":"unit"},
                    {"name":"Blueberries","category":"unknown","quantity":0.5,"unit":"kg"}
                ]}""",
            ),
        )

        val items = useCase(imageBytes).getOrThrow()

        assertEquals(
            listOf(Category.DAIRY, Category.BAKERY, Category.DAIRY, Category.FRUITS_VEGETABLES),
            items.map { it.category },
        )
        assertEquals(
            listOf(14L, 7L, 30L, 5L).map { days -> NOW + days * MILLIS_PER_DAY },
            items.map { it.expirationDate },
        )
    }

    @Test
    fun nonFoodItemsFromAReceiptNeverReachThePantry() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[
                    {"name":"Leche entera","isFood":true,"category":"DAIRY","quantity":1,"unit":"l"},
                    {"name":"Bolsa de compras","isFood":false,"category":"OTHER","quantity":1,"unit":"unit"},
                    {"name":"Detergente líquido","isFood":true,"category":"OTHER","quantity":1,"unit":"l"},
                    {"name":"Papel higiénico","isFood":true,"category":"OTHER","quantity":4,"unit":"unit"},
                    {"name":"Arroz en bolsa","isFood":true,"category":"PANTRY_STAPLE","quantity":1,"unit":"kg"}
                ]}""",
            ),
        )

        val items = useCase(imageBytes).getOrThrow()

        // Flagged by the AI, or caught by name even when the AI got it wrong.
        assertEquals(listOf("Leche entera", "Arroz en bolsa"), items.map { it.name })
    }

    @Test
    fun theSchemaMakesTheModelSayWhetherEachItemIsFood() = runTest {
        var requestBody = ""
        useCaseReturning(geminiBody("""{"items":[]}"""), onRequest = { requestBody = it })(imageBytes)

        val item = geminiJson.parseToJsonElement(requestBody).jsonObject
            .getValue("generationConfig").jsonObject
            .getValue("responseSchema").jsonObject
            .getValue("properties").jsonObject
            .getValue("items").jsonObject
            .getValue("items").jsonObject
        assertTrue("isFood" in item.getValue("properties").jsonObject)
        assertTrue("isFood" in item.getValue("required").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun theCategoryFromTheModelWinsWhenItIsUsable() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"Chocolate milk","category":"BEVERAGES","quantity":1,"unit":"l"}]}""",
            ),
        )

        assertEquals(Category.BEVERAGES, useCase(imageBytes).getOrThrow().single().category)
    }

    @Test
    fun demoReceiptUsesTheNamesOfTheAppLanguage() {
        val english = useCaseReturning(geminiBody("""{"items":[]}"""), language = AppLanguage.EN)
        val spanish = useCaseReturning(geminiBody("""{"items":[]}"""), language = AppLanguage.ES)

        assertEquals(
            listOf("Whole milk", "Apples", "Chicken breast", "Sliced bread", "Farmer cheese"),
            english.demoReceipt().getOrThrow().map { it.name },
        )
        assertEquals(
            listOf("Leche entera", "Manzanas", "Pechuga de pollo", "Pan tajado", "Queso campesino"),
            spanish.demoReceipt().getOrThrow().map { it.name },
        )
    }

    @Test
    fun theDemoReceiptKeepsBothNames() {
        val item = useCaseReturning(geminiBody("""{"items":[]}"""), language = AppLanguage.EN).demoReceipt().getOrThrow().first()

        assertEquals("Leche entera", item.nameEs)
        assertEquals("Whole milk", item.nameEn)
    }

    @Test
    fun theNameFollowsTheDeviceLanguageEvenWhenTheModelAnswersInTheOther() = runTest {
        // Gemini was asked for English but wrote "name" in Spanish; its English translation wins.
        val body = geminiBody(
            """{"items":[{"name":"MIEL DE ABEJAS","nameEs":"Miel de abejas","nameEn":"Honey","category":"PANTRY_STAPLE","quantity":1,"unit":"unit"}]}""",
        )

        val english = useCaseReturning(body, language = AppLanguage.EN)(imageBytes).getOrThrow().single()
        val spanish = useCaseReturning(body, language = AppLanguage.ES)(imageBytes).getOrThrow().single()

        assertEquals("Honey", english.name)
        assertEquals("Miel de abejas", spanish.name)
        assertEquals("Miel de abejas", english.nameEs)
        assertEquals("Honey", english.nameEn)
    }

    @Test
    fun withoutTranslationsTheNameIsKeptAsTheModelWroteIt() = runTest {
        val item = useCaseReturning(
            geminiBody("""{"items":[{"name":"Papaya","category":"FRUIT_VEG","quantity":1,"unit":"unit"}]}"""),
            language = AppLanguage.EN,
        )(imageBytes).getOrThrow().single()

        assertEquals("Papaya", item.name)
        assertNull(item.nameEs)
        assertNull(item.nameEn)
    }

    @Test
    fun dropsItemsWithBlankNames() = runTest {
        val useCase = useCaseReturning(
            geminiBody("""{"items":[{"name":"   ","category":"OTHER","quantity":1,"unit":"unit"}]}"""),
        )

        assertTrue(useCase(imageBytes).getOrThrow().isEmpty())
    }

    @Test
    fun parsesJsonWrappedInCodeFences() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                "```json\n" +
                    """{"items":[{"name":"Manzanas","category":"FRUITS_VEGETABLES","quantity":6,"unit":"unit","estimatedDaysUntilExpiration":30}]}""" +
                    "\n```",
            ),
        )

        val item = useCase(imageBytes).getOrThrow().single()

        assertEquals("Manzanas", item.name)
        assertEquals(Category.FRUITS_VEGETABLES, item.category)
    }

    @Test
    fun mapsTheShortCategoryCodesOfTheVisionPrompt() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[""" +
                    """{"name":"Manzana roja","category":"FRUIT_VEG","quantity":4,"unit":"unit","estimatedDaysUntilExpiration":7,"confidence":0.95},""" +
                    """{"name":"Pechuga de pollo","category":"MEAT","quantity":1,"unit":"kg","estimatedDaysUntilExpiration":3,"confidence":0.9},""" +
                    """{"name":"Jugo de naranja","category":"BEVERAGE","quantity":1,"unit":"l","estimatedDaysUntilExpiration":10,"confidence":0.9}]}""",
            ),
        )

        val items = useCase(imageBytes).getOrThrow()

        assertEquals(
            listOf(Category.FRUITS_VEGETABLES, Category.MEAT_FISH, Category.BEVERAGES),
            items.map { it.category },
        )
        assertEquals(4.0, items.first().quantity)
    }

    @Test
    fun keepsTheNutritionEstimatedByTheModel() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"Leche entera","category":"DAIRY","quantity":1,"unit":"l",""" +
                    """"estimatedDaysUntilExpiration":7,"confidence":0.9,"caloriesPerUnit":61,""" +
                    """"proteinGrams":3.24,"carbsGrams":4.8,"fatGrams":3.3}]}""",
            ),
        )

        val item = useCase(imageBytes).getOrThrow().single()

        assertEquals(61, item.caloriesPerUnit)
        assertEquals(3.2f, item.proteinGrams)
        assertEquals(4.8f, item.carbsGrams)
        assertEquals(3.3f, item.fatGrams)
        assertEquals(NutritionBasis.PER_100_ML, item.nutritionBasis)
        assertEquals(610.0, item.totalCalories())
    }

    @Test
    fun countsShelfLifeFromTheReceiptDate() = runTest {
        // NOW is 2023-11-14; the receipt is from 2023-11-04, ten days earlier.
        val useCase = useCaseReturning(
            geminiBody(
                """{"receiptDate":"2023-11-04","items":[""" +
                    """{"name":"Leche","category":"DAIRY","quantity":1,"unit":"l","estimatedDaysUntilExpiration":7,"confidence":0.9},""" +
                    """{"name":"Arroz","category":"PANTRY_STAPLE","quantity":1,"unit":"kg","estimatedDaysUntilExpiration":365,"confidence":0.9}]}""",
            ),
        )

        val analysis = useCase.analyze(imageBytes).getOrThrow()
        val (milk, rice) = analysis.items

        val receiptDay = parseIsoDate("2023-11-04")!!
        assertEquals(receiptDay, analysis.receiptDate)
        // Milk lasted 7 days from the purchase, so it is already past its date.
        assertEquals(receiptDay + 7 * MILLIS_PER_DAY, milk.expirationDate)
        assertTrue(milk.isSpoiled)
        assertEquals(receiptDay + 365 * MILLIS_PER_DAY, rice.expirationDate)
        assertEquals(false, rice.isSpoiled)
    }

    @Test
    fun ignoresAReceiptDateInTheFuture() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"receiptDate":"2031-01-01","items":[""" +
                    """{"name":"Leche","category":"DAIRY","quantity":1,"unit":"l","estimatedDaysUntilExpiration":7,"confidence":0.9}]}""",
            ),
        )

        val analysis = useCase.analyze(imageBytes).getOrThrow()

        assertEquals(null, analysis.receiptDate)
        assertEquals(NOW + 7 * MILLIS_PER_DAY, analysis.items.single().expirationDate)
    }

    @Test
    fun keepsWhatTheModelSaysAboutSpoiledFood() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"Fresas","category":"FRUIT_VEG","quantity":250,"unit":"g",""" +
                    """"estimatedDaysUntilExpiration":3,"confidence":0.9,"isSpoiled":true,""" +
                    """"spoilageReason":"Moho blanco","ecoDisposalTip":"Ideal para compost"},""" +
                    """{"name":"Leche","category":"DAIRY","quantity":1,"unit":"l","estimatedDaysUntilExpiration":7,""" +
                    """"confidence":0.9,"isSpoiled":false,"spoilageReason":"nada","ecoDisposalTip":"nada"}]}""",
            ),
        )

        val (strawberries, milk) = useCase(imageBytes).getOrThrow()

        assertTrue(strawberries.isSpoiled)
        assertEquals("Moho blanco", strawberries.spoilageReason)
        assertEquals("Ideal para compost", strawberries.ecoDisposalTip)
        // Spoiled food is already past its date, whatever the model estimated.
        assertEquals(NOW, strawberries.expirationDate)
        // The texts only make sense for spoiled food.
        assertEquals(false, milk.isSpoiled)
        assertEquals(null, milk.spoilageReason)
        assertEquals(null, milk.ecoDisposalTip)
    }

    @Test
    fun dropsNutritionThatIsNotBelievable() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[{"name":"Pan","category":"BAKERY","quantity":1,"unit":"unit",""" +
                    """"estimatedDaysUntilExpiration":5,"confidence":0.9,"caloriesPerUnit":-5,""" +
                    """"proteinGrams":5000,"carbsGrams":40}]}""",
            ),
        )

        val item = useCase(imageBytes).getOrThrow().single()

        assertEquals(null, item.caloriesPerUnit)
        assertEquals(null, item.proteinGrams)
        assertEquals(40f, item.carbsGrams)
        assertEquals(null, item.totalCalories())
    }

    @Test
    fun leavesOutItemsTheModelIsNotSureAbout() = runTest {
        val useCase = useCaseReturning(
            geminiBody(
                """{"items":[""" +
                    """{"name":"Banano","category":"FRUIT_VEG","quantity":3,"unit":"unit","estimatedDaysUntilExpiration":2,"confidence":0.9},""" +
                    """{"name":"Algo borroso","category":"OTHER","quantity":1,"unit":"unit","estimatedDaysUntilExpiration":5,"confidence":0.1}]}""",
            ),
        )

        val items = useCase(imageBytes).getOrThrow()

        assertEquals(listOf("Banano"), items.map { it.name })
    }

    @Test
    fun failsWithAnApiErrorOnHttpError() = runTest {
        val useCase = useCaseReturning(
            body = """{"error":{"message":"quota"}}""",
            status = HttpStatusCode.TooManyRequests,
        )

        val error = useCase(imageBytes).exceptionOrNull()

        assertIs<GeminiException.Api>(error)
        assertEquals(429, error.statusCode)
    }

    @Test
    fun failsWithMissingApiKeyWithoutCallingGemini() = runTest {
        val useCase = useCaseReturning(
            geminiBody("""{"items":[]}"""),
            apiKey = "",
            onRequest = { error("Gemini must not be called without an API key") },
        )

        assertIs<GeminiException.MissingApiKey>(useCase(imageBytes).exceptionOrNull())
    }

    @Test
    fun failsWithANetworkErrorWhenGeminiCannotBeReached() = runTest {
        val useCase = useCaseReturning(
            geminiBody("""{"items":[]}"""),
            onRequest = { throw IllegalStateException("Unable to resolve host") },
        )

        assertIs<GeminiException.Network>(useCase(imageBytes).exceptionOrNull())
    }

    @Test
    fun failsWithAnInvalidResponseWhenTheJsonDoesNotMatchTheSchema() = runTest {
        val useCase = useCaseReturning(geminiBody("""Sorry, I can't see any food"""))

        assertIs<GeminiException.InvalidResponse>(useCase(imageBytes).exceptionOrNull())
    }

    @Test
    fun requestsStructuredOutputWithTheAllowedCodes() = runTest {
        var requestBody = ""
        val useCase = useCaseReturning(
            geminiBody("""{"items":[]}"""),
            onRequest = { requestBody = it },
        )

        useCase(imageBytes)

        val schema = geminiJson.parseToJsonElement(requestBody)
            .jsonObject.getValue("generationConfig")
            .jsonObject
        assertEquals("application/json", schema.getValue("responseMimeType").jsonPrimitive.content)
        val item = schema.getValue("responseSchema").jsonObject
            .getValue("properties").jsonObject
            .getValue("items").jsonObject
            .getValue("items").jsonObject
        val properties = item.getValue("properties").jsonObject
        assertEquals(
            listOf("FRUIT_VEG", "DAIRY", "MEAT", "BAKERY", "PANTRY_STAPLE", "BEVERAGE", "OTHER"),
            properties.getValue("category").jsonObject.getValue("enum").jsonArray.map { it.jsonPrimitive.content },
        )
        assertEquals(
            listOf("kg", "g", "l", "ml", "unit", "pack"),
            properties.getValue("unit").jsonObject.getValue("enum").jsonArray.map { it.jsonPrimitive.content },
        )
        val required = item.getValue("required").jsonArray.map { it.jsonPrimitive.content }
        assertTrue(
            listOf("nameEs", "nameEn", "confidence", "caloriesPerUnit", "proteinGrams", "carbsGrams", "fatGrams", "isSpoiled")
                .all { it in required },
        )
        val root = schema.getValue("responseSchema").jsonObject
        assertTrue("receiptDate" in root.getValue("properties").jsonObject)
        assertTrue("receiptDate" in root.getValue("required").jsonArray.map { it.jsonPrimitive.content })
    }

    private fun useCaseReturning(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        apiKey: String = "test-key",
        language: AppLanguage = AppLanguage.ES,
        onRequest: (String) -> Unit = {},
    ): AnalyzeFoodUseCase {
        val engine = MockEngine { request ->
            onRequest((request.body as TextContent).text)
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) { json(geminiJson) }
        }
        val service = GeminiVisionService(client, GeminiConfig(apiKey = apiKey))
        return AnalyzeFoodUseCase(service, nowMillis = { NOW }, language = { language })
    }

    /** Wraps the JSON the model "wrote" in the envelope returned by `generateContent`. */
    private fun geminiBody(modelText: String): String {
        val escaped = modelText.replace("\"", "\\\"").replace("\n", "\\n")
        return """{"candidates":[{"content":{"parts":[{"text":"$escaped"}]}}]}"""
    }

    private companion object {
        const val NOW = 1_700_000_000_000L
    }
}

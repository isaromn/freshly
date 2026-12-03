package com.ecoalacena.app.di

import com.ecoalacena.app.data.local.DatabaseDriverFactory
import com.ecoalacena.app.data.notification.AlertingPantryRepository
import com.ecoalacena.app.data.notification.ExpirationAlertPlanner
import com.ecoalacena.app.data.notification.PantryAlerts
import com.ecoalacena.app.data.remote.ai.GeminiConfig
import com.ecoalacena.app.data.remote.ai.GeminiConfigSource
import com.ecoalacena.app.data.remote.ai.GeminiRecipeService
import com.ecoalacena.app.data.remote.ai.GeminiVisionService
import com.ecoalacena.app.data.remote.ai.UserGeminiConfigSource
import com.ecoalacena.app.data.remote.ai.geminiJson
import com.ecoalacena.app.data.remote.image.UnsplashConfig
import com.ecoalacena.app.data.remote.image.UnsplashPhotoFinder
import com.ecoalacena.app.data.repository.PantryRepositoryImpl
import com.ecoalacena.app.data.repository.SettingsRepositoryImpl
import com.ecoalacena.app.data.repository.ShoppingRepositoryImpl
import com.ecoalacena.app.database.PantryDatabase
import com.ecoalacena.app.domain.recipe.RecipePhotoFinder
import com.ecoalacena.app.domain.repository.PantryRepository
import com.ecoalacena.app.domain.repository.SettingsRepository
import com.ecoalacena.app.domain.repository.ShoppingRepository
import com.ecoalacena.app.domain.usecase.AnalyzeFoodUseCase
import com.ecoalacena.app.domain.usecase.CalculateImpactUseCase
import com.ecoalacena.app.domain.usecase.ConsumeRecipeIngredientsUseCase
import com.ecoalacena.app.domain.usecase.EstimateExpirationDateUseCase
import com.ecoalacena.app.domain.usecase.GetHybridRecipeUseCase
import com.ecoalacena.app.domain.usecase.GetShoppingListUseCase
import com.ecoalacena.app.platform.ShareService
import com.ecoalacena.app.presentation.impact.ImpactViewModel
import com.ecoalacena.app.presentation.pantry.PantryViewModel
import com.ecoalacena.app.presentation.recipes.RecipeViewModel
import com.ecoalacena.app.presentation.scan.ScanViewModel
import com.ecoalacena.app.presentation.settings.SettingsViewModel
import com.ecoalacena.app.presentation.shopping.ShoppingViewModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * Shared Koin module: local database, networking, AI service, repositories,
 * use cases and MVI view models.
 */
val appModule = module {
    // Local persistence (single source of truth)
    single { PantryDatabase(get<DatabaseDriverFactory>().createDriver()) }
    single { PantryRepositoryImpl(get()) }
    single<ShoppingRepository> { ShoppingRepositoryImpl(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }

    // Notifications: every pantry change goes through AlertingPantryRepository, which schedules
    // or cancels the alerts (NotificationService is bound per platform in platformModule).
    single { ExpirationAlertPlanner() }
    single { PantryAlerts(notifier = get(), settings = get()) }
    single<PantryRepository> { AlertingPantryRepository(delegate = get<PantryRepositoryImpl>(), alerts = get()) }

    // Networking: the engine is picked per platform (OkHttp on Android/Desktop, Darwin on iOS)
    single {
        HttpClient {
            install(ContentNegotiation) { json(geminiJson) }
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 60_000
                requestTimeoutMillis = 60_000
            }
        }
    }

    // Vision AI
    // The key saved in Settings wins over the one the app was built with.
    single<GeminiConfigSource> { UserGeminiConfigSource(buildConfig = get<GeminiConfig>(), settings = get()) }
    single { GeminiVisionService(httpClient = get(), configSource = get<GeminiConfigSource>()) }
    factory { EstimateExpirationDateUseCase() }
    factory { AnalyzeFoodUseCase(visionService = get(), estimateExpiration = get()) }

    // Hybrid recipes: Gemini first, offline templates as a fallback
    single { GeminiRecipeService(httpClient = get(), configSource = get<GeminiConfigSource>()) }
    single<RecipePhotoFinder> { UnsplashPhotoFinder(httpClient = get(), config = get<UnsplashConfig>()) }
    factory { GetHybridRecipeUseCase(repository = get(), recipeService = get(), photoFinder = get()) }
    factory { ConsumeRecipeIngredientsUseCase(repository = get(), calculateImpact = get()) }

    // Smart shopping list
    factory { GetShoppingListUseCase(pantryRepository = get(), shoppingRepository = get()) }

    // Impact dashboard (SDG 12)
    factory { CalculateImpactUseCase() }

    // Presentation (MVI)
    viewModel { PantryViewModel(repository = get(), estimateExpiration = get()) }
    viewModel { ScanViewModel(analyzeFood = get(), repository = get(), estimateExpiration = get()) }
    viewModel { RecipeViewModel(getRecipes = get(), repository = get(), consumeIngredients = get()) }
    viewModel { ImpactViewModel(repository = get(), calculateImpact = get()) }
    viewModel { ShoppingViewModel(shoppingList = get(), shareText = get<ShareService>()::shareText) }
    viewModel {
        SettingsViewModel(
            settings = get(),
            notifier = get(),
            hasBuiltInGeminiKey = get<GeminiConfig>().apiKey.isNotBlank(),
        )
    }
}

/**
 * Starts Koin with [platformModule] and the shared [appModule].
 *
 * @param geminiConfig API key and model for Gemini, provided by the platform
 * (for example from a BuildConfig field on Android).
 * @param unsplashConfig access key for recipe photos; an empty key keeps the local illustrations.
 * @param appDeclaration extra platform configuration, e.g. `androidContext(...)` on Android.
 */
fun initKoin(
    geminiConfig: GeminiConfig,
    unsplashConfig: UnsplashConfig = UnsplashConfig(accessKey = ""),
    appDeclaration: KoinAppDeclaration = {},
): KoinApplication =
    startKoin {
        appDeclaration()
        modules(
            module {
                single { geminiConfig }
                single { unsplashConfig }
            },
            platformModule,
            appModule,
        )
    }

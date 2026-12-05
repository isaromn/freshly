package com.ecoalacena.app.presentation.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecoalacena.app.core.MILLIS_PER_DAY
import com.ecoalacena.app.core.currentEpochMillis
import com.ecoalacena.app.core.formatDate
import com.ecoalacena.app.core.i18n.AppStrings
import com.ecoalacena.app.core.i18n.currentStrings
import com.ecoalacena.app.domain.model.FoodClassifier
import com.ecoalacena.app.domain.model.PantryItem
import com.ecoalacena.app.domain.model.displayName
import com.ecoalacena.app.domain.model.renamed
import com.ecoalacena.app.domain.repository.PantryRepository
import com.ecoalacena.app.domain.usecase.AnalyzeFoodUseCase
import com.ecoalacena.app.domain.usecase.EstimateExpirationDateUseCase
import com.ecoalacena.app.presentation.util.toGeminiUserMessage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScanViewModel(
    private val analyzeFood: AnalyzeFoodUseCase,
    private val repository: PantryRepository,
    private val nowMillis: () -> Long = ::currentEpochMillis,
    /** Gives a renamed product the shelf life of the new food. */
    private val estimateExpiration: EstimateExpirationDateUseCase = EstimateExpirationDateUseCase(nowMillis),
    /** Texts for the user's language; read each time a message is built. */
    private val strings: () -> AppStrings = ::currentStrings,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanState())
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private val _effects = Channel<ScanEffect>(Channel.BUFFERED)
    val effects: Flow<ScanEffect> = _effects.receiveAsFlow()

    private var analysisJob: Job? = null

    fun onIntent(intent: ScanIntent) {
        when (intent) {
            is ScanIntent.ImageSelected -> analyze(intent.image)
            is ScanIntent.ImagePickFailed -> sendEffect(ScanEffect.ShowMessage(intent.message))
            ScanIntent.Retry -> _state.value.image?.let(::analyze)
            ScanIntent.Reset -> reset()
            is ScanIntent.RemoveDraft -> removeDraft(intent.id)
            is ScanIntent.AdjustExpiration -> adjustExpiration(intent.id, intent.deltaDays)
            is ScanIntent.RenameDraft -> renameDraft(intent.id, intent.name)
            is ScanIntent.CompostSpoiled -> compostSpoiled(intent.id)
            is ScanIntent.UpdateQuantity -> updateQuantity(intent.id, intent.quantity)
            is ScanIntent.SetExpiration -> setExpiration(intent.id, intent.expirationDate)
            ScanIntent.Confirm -> confirm()
            ScanIntent.LoadDemoReceipt -> loadDemoReceipt()
        }
    }

    private fun analyze(image: ScanImage) {
        analysisJob?.cancel()
        _state.value = ScanState(status = ScanStatus.ANALYZING, image = image)

        analysisJob = viewModelScope.launch {
            val result = analyzeFood.analyze(image.bytes, image.mimeType)
            val texts = strings()
            val receiptDate = result.getOrNull()?.receiptDate
            val drafts = result.getOrNull()?.items?.map { draft ->
                // Food that went off according to the receipt date, not by its look.
                if (draft.isSpoiled && draft.spoilageReason == null && receiptDate != null) {
                    draft.copy(
                        spoilageReason = texts.expiredByReceiptDate(
                            formatDate(draft.expirationDate ?: receiptDate, texts.language),
                        ),
                    )
                } else {
                    draft
                }
            }

            _state.update { current ->
                when {
                    drafts == null -> current.copy(
                        status = ScanStatus.ERROR,
                        errorMessage = result.exceptionOrNull().toGeminiUserMessage(
                            strings = texts,
                            fallback = texts.analyzeError,
                        ),
                    )

                    drafts.isEmpty() -> current.copy(
                        status = ScanStatus.ERROR,
                        errorMessage = texts.noFoodFound,
                    )

                    else -> current.copy(
                        status = ScanStatus.REVIEW,
                        drafts = drafts,
                        receiptDate = receiptDate,
                        errorMessage = null,
                    )
                }
            }
        }
    }

    /** Shows the preloaded receipt for review instantly: no network, no API key, no image. */
    private fun loadDemoReceipt() {
        analysisJob?.cancel()

        _state.value = analyzeFood.demoReceipt().fold(
            onSuccess = { drafts -> ScanState(status = ScanStatus.REVIEW, drafts = drafts) },
            onFailure = {
                ScanState(
                    status = ScanStatus.ERROR,
                    errorMessage = strings().demoLoadError,
                )
            },
        )
    }

    private fun reset() {
        analysisJob?.cancel()
        _state.value = ScanState()
    }

    private fun removeDraft(id: String) {
        _state.update { current ->
            current.copy(drafts = current.drafts.filterNot { it.id == id })
        }
    }

    private fun adjustExpiration(id: String, deltaDays: Int) {
        val now = nowMillis()
        updateDraft(id) { draft ->
            val base = draft.expirationDate ?: now
            draft.copy(expirationDate = (base + deltaDays * MILLIS_PER_DAY).coerceAtLeast(now))
        }
    }

    private fun renameDraft(id: String, name: String) {
        val cleanName = name.trim().replace(Regex("\\s+"), " ")
        if (cleanName.isEmpty()) return
        val now = nowMillis()
        updateDraft(id) { draft ->
            // The old date belonged to the food the AI saw, so it is estimated again for the new one.
            val category = FoodClassifier.categoryOf(cleanName) ?: draft.category
            draft.renamed(cleanName).copy(
                category = category,
                expirationDate = estimateExpiration(cleanName, category, now),
            )
        }
    }

    private fun updateQuantity(id: String, quantity: Double) {
        if (!quantity.isFinite() || quantity <= 0.0) return
        updateDraft(id) { draft -> draft.copy(quantity = quantity) }
    }

    private fun setExpiration(id: String, expirationDate: Long) {
        val now = nowMillis()
        updateDraft(id) { draft -> draft.copy(expirationDate = expirationDate.coerceAtLeast(now)) }
    }

    private fun updateDraft(id: String, change: (PantryItem) -> PantryItem) {
        _state.update { current ->
            current.copy(drafts = current.drafts.map { draft -> if (draft.id == id) change(draft) else draft })
        }
    }

    /**
     * Wasted food is recorded in the pantry history (so the shopping list can suggest it again) but
     * never added to the pantry, and it never counts as food saved.
     */
    private fun compostSpoiled(id: String) {
        val current = _state.value
        val draft = current.spoiledDrafts.firstOrNull { it.id == id } ?: return
        if (current.status != ScanStatus.REVIEW) return

        viewModelScope.launch {
            try {
                repository.discard(draft, nowMillis())
                _state.update { state -> state.copy(drafts = state.drafts.filterNot { it.id == id }) }
                sendEffect(ScanEffect.ShowMessage(strings().let { it.compostedMessage(draft.displayName(it.language)) }))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                sendEffect(ScanEffect.ShowMessage(strings().saveItemsError))
            }
        }
    }

    private fun confirm() {
        val current = _state.value
        val fresh = current.freshDrafts
        if (current.status != ScanStatus.REVIEW || fresh.isEmpty()) return

        _state.update { it.copy(status = ScanStatus.SAVING) }

        viewModelScope.launch {
            try {
                fresh.forEach { draft -> repository.upsert(draft) }
                _state.value = ScanState()
                sendEffect(ScanEffect.NavigateBack)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _state.update { it.copy(status = ScanStatus.REVIEW) }
                sendEffect(ScanEffect.ShowMessage(strings().saveItemsError))
            }
        }
    }

    private fun sendEffect(effect: ScanEffect) {
        _effects.trySend(effect)
    }
}

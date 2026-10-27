package com.signswipe.korea.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.signswipe.korea.application.*
import com.signswipe.korea.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.net.URI
import javax.inject.Inject

enum class AppTab { HOME, REVIEW, SCAN, ME }

data class AppUiState(
    val loading: Boolean = true,
    val tab: AppTab = AppTab.HOME,
    val decks: List<Deck> = emptyList(),
    val progress: ProgressSummary = ProgressSummary(),
    val reviewCards: List<SignCard> = emptyList(),
    val dueReviewCount: Int = 0,
    val settings: UserSettings = UserSettings(),
    val session: StudySession? = null,
    val cardStack: List<SignCard> = emptyList(),
    val processing: Boolean = false,
    val scanCandidates: List<ScanCandidate> = emptyList(),
    val scanBusy: Boolean = false,
    val message: String? = null,
    val onboardingVisible: Boolean = true,
    val authState: AuthState = AuthState(),
    val syncState: SyncState = SyncState(),
)

@HiltViewModel
class SignSwipeViewModel @Inject constructor(
    private val catalog: CardCatalogPort,
    private val store: StudyStorePort,
    private val settingsPort: SettingsPort,
    private val study: StudyService,
    private val playPronunciation: PlayPronunciation,
    private val resetLocalData: ResetLocalData,
    private val ocr: OcrPort,
    private val auth: AuthPort,
    private val sync: SyncPort,
) : ViewModel() {
    private val mutable = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                settingsPort.settings,
                store.observeProgress(),
                store.observeReviewIds(),
                store.observeDueReviewIds(),
            ) { settings, progress, review, due -> HomeSnapshot(settings, progress, review, due) }
                .collectLatest { snapshot ->
                val settings = snapshot.settings
                val progress = snapshot.progress
                val reviewIds = snapshot.reviewIds
                val dueIds = snapshot.dueIds
                val decks = catalog.decks(settings.locale)
                val reviewCards = reviewIds.mapNotNull { catalog.card(it, settings.locale) }
                mutable.update {
                    it.copy(
                        loading = false,
                        decks = decks,
                        progress = progress.copy(reviewCount = reviewCards.size),
                        reviewCards = reviewCards,
                        dueReviewCount = dueIds.size,
                        settings = settings,
                        onboardingVisible = !settings.onboardingCompleted,
                    )
                }
                refreshStack()
            }
        }
        viewModelScope.launch { auth.state.collectLatest { value -> mutable.update { it.copy(authState = value) } } }
        viewModelScope.launch { sync.state.collectLatest { value -> mutable.update { it.copy(syncState = value) } } }
        viewModelScope.launch {
            study.resume()?.let { restored ->
                mutable.update { it.copy(session = restored, onboardingVisible = false) }
                refreshStack()
            }
        }
    }

    fun selectTab(tab: AppTab) { mutable.update { it.copy(tab = tab, session = null, message = null) } }
    fun dismissOnboarding() {
        mutable.update { it.copy(onboardingVisible = false) }
        updateSettings(state.value.settings.copy(onboardingCompleted = true))
    }

    fun startDeck(deckId: DeckId) = launchMutation {
        study.start(deckId).getOrThrow().also { session -> mutable.update { it.copy(session = session) }; refreshStack() }
    }

    fun startReview() = launchMutation {
        val session = study.startReview().getOrThrow()
        mutable.update { it.copy(session = session) }
        refreshStack()
    }

    fun revealUnknown() = withCurrent { session, card -> study.revealUnknown(session.id, card.id) }
    fun answerKnown() = withCurrent { session, card -> study.answerKnown(session.id, card.id) }
    fun saveReview() = withCurrent { session, card -> study.saveReview(session.id, card.id) }
    fun undo() = launchMutation {
        val session = checkNotNull(state.value.session)
        mutable.update { it.copy(session = study.undo(session.id).getOrThrow()) }
        refreshStack()
    }

    fun closeLesson() { mutable.update { it.copy(session = null, tab = AppTab.HOME) } }

    fun playAudio() = viewModelScope.launch {
        val card = state.value.cardStack.firstOrNull() ?: return@launch
        playPronunciation(card.id, state.value.settings.locale, state.value.settings.slowPronunciation)
            .onFailure { setMessage("audio_unavailable") }
    }

    fun toggleSlow(value: Boolean) = updateSettings(state.value.settings.copy(slowPronunciation = value))
    fun toggleMotion(value: Boolean) = updateSettings(state.value.settings.copy(reduceMotion = value))
    fun changeLocale(tag: String) {
        val settings = state.value.settings.copy(locale = LocaleTag(tag))
        mutable.update { it.copy(settings = settings) }
        updateSettings(settings)
    }

    fun reset(confirmed: Boolean) = viewModelScope.launch {
        resetLocalData(confirmed).onSuccess { mutable.value = AppUiState(onboardingVisible = false, loading = false) }
            .onFailure { setMessage("reset_failed") }
    }

    fun scan(uri: String) = viewModelScope.launch {
        mutable.update { it.copy(scanBusy = true, scanCandidates = emptyList()) }
        val candidates = ocr.recognize(URI(uri)).getOrElse { emptyList() }
        mutable.update { it.copy(scanBusy = false, scanCandidates = candidates, message = if (candidates.isEmpty()) "scan_empty" else null) }
    }

    fun demoScan() { mutable.update { it.copy(scanCandidates = listOf(ScanCandidate("약국", 0.94f))) } }

    fun saveScanCandidate(candidate: ScanCandidate) = viewModelScope.launch {
        val deckCards = buildList {
            for (deck in catalog.decks(state.value.settings.locale)) {
                addAll(catalog.cards(deck.id, state.value.settings.locale))
            }
        }
        val known = deckCards
            .distinctBy { it.id }
            .firstOrNull { it.korean == candidate.text }
        if (known != null) {
            store.addReview(known.id)
            setMessage("scan_saved")
        } else {
            setMessage("scan_unmatched")
        }
    }

    fun signIn() = viewModelScope.launch { auth.signInAnonymously().onFailure { setMessage("auth_failed") } }
    fun signOut() = viewModelScope.launch { auth.signOut() }
    fun synchronize() = viewModelScope.launch { sync.synchronize().onFailure { setMessage("sync_failed") } }
    fun reportCard() { setMessage("report_opened") }
    fun consumeMessage() { mutable.update { it.copy(message = null) } }

    private fun updateSettings(settings: UserSettings) = viewModelScope.launch { settingsPort.update(settings) }

    private fun withCurrent(action: suspend (StudySession, SignCard) -> Result<StudySession>) = launchMutation {
        val current = checkNotNull(state.value.session)
        val card = checkNotNull(state.value.cardStack.firstOrNull())
        mutable.update { it.copy(session = action(current, card).getOrThrow()) }
        refreshStack()
    }

    private fun launchMutation(block: suspend () -> Unit) = viewModelScope.launch {
        if (state.value.processing) return@launch
        mutable.update { it.copy(processing = true) }
        runCatching { block() }
            .onFailure { setMessage(it.message ?: "operation_failed") }
        mutable.update { it.copy(processing = false) }
    }

    private suspend fun refreshStack() {
        val current = state.value.session ?: return
        val ids = current.orderedCards.drop(current.currentIndex).take(3)
        val cards = ids.mapNotNull { catalog.card(it, state.value.settings.locale) }
        mutable.update { it.copy(cardStack = cards) }
    }

    private fun setMessage(value: String) { mutable.update { it.copy(message = value) } }
}

private data class HomeSnapshot(
    val settings: UserSettings,
    val progress: ProgressSummary,
    val reviewIds: Set<CardId>,
    val dueIds: Set<CardId>,
)

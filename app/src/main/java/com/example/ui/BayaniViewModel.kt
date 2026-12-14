package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CostumeDefinition
import com.example.data.GameCatalog
import com.example.data.GameRepository
import com.example.data.GameRun
import com.example.data.HeroDefinition
import com.example.data.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab(val label: String) {
    HOME("Kanto"),
    WARDROBE("Porma"),
    ACHIEVEMENTS("Alamat")
}

class BayaniViewModel(
    private val repository: GameRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _musicEnabled = MutableStateFlow(true)
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(true)
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _voiceEnabled = MutableStateFlow(true)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> =
        repository.observeProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                if (profile != null) {
                    UiState.Success(profile)
                } else {
                    UiState.Loading
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load Bayani profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val recentRunsState: StateFlow<UiState<List<GameRun>>> =
        repository.observeRecentRuns(currentUserId)
            .map<List<GameRun>, UiState<List<GameRun>>> { runs -> UiState.Success(runs) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing runs", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load run history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(Firebase.auth.currentUser?.displayName)
            result.onFailure { err ->
                _statusToast.value = err.localizedMessage ?: "Could not initialize profile"
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun startGame() {
        _isPlaying.value = true
    }

    fun exitGame() {
        _isPlaying.value = false
    }

    fun toggleMusic() {
        _musicEnabled.value = !_musicEnabled.value
    }

    fun toggleSfx() {
        _sfxEnabled.value = !_sfxEnabled.value
    }

    fun toggleVoice() {
        _voiceEnabled.value = !_voiceEnabled.value
    }

    fun clearStatusToast() {
        _statusToast.value = null
    }

    fun selectOrUnlockHero(hero: HeroDefinition) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.selectOrUnlockHero(current, hero)
            result.onSuccess {
                _statusToast.value = if (hero.id in current.unlockedHeroes) {
                    "Equipped ${hero.name}!"
                } else {
                    "Na-unlock na si ${hero.name}!"
                }
            }.onFailure { err ->
                _statusToast.value = err.localizedMessage ?: "Hindi ma-unlock ang bayani"
            }
        }
    }

    fun selectOrUnlockCostume(costume: CostumeDefinition) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.selectOrUnlockCostume(current, costume)
            result.onSuccess {
                _statusToast.value = if (costume.id in current.unlockedCostumes) {
                    "Suot mo na ang ${costume.name}!"
                } else {
                    "Bagong porma unlocked: ${costume.name}!"
                }
            }.onFailure { err ->
                _statusToast.value = err.localizedMessage ?: "Hindi ma-unlock ang costume"
            }
        }
    }

    suspend fun saveCompletedRun(
        heroId: String,
        costumeId: String,
        locationId: String,
        score: Long,
        distanceMeters: Long,
        coinsCollected: Long,
        bossDefeated: Boolean,
        discoveredEggs: Set<String>
    ): List<String> {
        val current = (profileState.value as? UiState.Success)?.data ?: return emptyList()
        val result = repository.recordRunResult(
            currentProfile = current,
            heroId = heroId,
            costumeId = costumeId,
            locationId = locationId,
            score = score,
            distanceMeters = distanceMeters,
            coinsCollected = coinsCollected,
            bossDefeated = bossDefeated,
            newEasterEggs = discoveredEggs
        )
        return result.getOrElse { err ->
            _statusToast.value = err.localizedMessage ?: "Hindi nai-save ang takbo"
            emptyList()
        }
    }

    fun retryProfileInit() {
        viewModelScope.launch {
            repository.ensureProfileExists(Firebase.auth.currentUser?.displayName)
                .onFailure { err ->
                    _statusToast.value = err.localizedMessage ?: "Failed to sync profile"
                }
        }
    }

    companion object {
        private const val TAG = "BayaniVM"
    }
}

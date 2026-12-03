package com.mindtwist.game.ui.screens.game

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.mindtwist.game.data.repository.ProgressRepository
import com.mindtwist.game.data.repository.PuzzleRepository
import com.mindtwist.game.domain.audio.SoundHapticsManager
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.HandlerRegistry
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.domain.monetization.AdShowResult
import com.mindtwist.game.domain.monetization.AdsService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val puzzleRepository: PuzzleRepository,
    private val progressRepository: ProgressRepository,
    private val handlerRegistry: HandlerRegistry,
    private val adsService: AdsService,
    private val soundHapticsManager: SoundHapticsManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var activeHandler: InteractionHandler? = null

    init {
        viewModelScope.launch {
            progressRepository.progressFlow.collect { progress ->
                val currentId = _uiState.value.puzzle?.id
                _uiState.update { state ->
                    state.copy(
                        bulbs = progress.bulbs,
                        vibrationEnabled = progress.vibrationEnabled,
                        hintTier = if (currentId != null) progress.hintTierFor(currentId) else state.hintTier
                    )
                }
            }
        }

        viewModelScope.launch {
            val argLevelId = savedStateHandle.get<Int>(ARG_LEVEL_ID)?.takeIf { it > 0 }
            val savedLevel = savedStateHandle.get<Int>(KEY_LEVEL_ID)?.takeIf { it > 0 }
            val startLevel = savedLevel ?: argLevelId ?: progressRepository.getProgress().currentLevelId
            loadLevel(startLevel)
        }
    }

    fun getHandler(): InteractionHandler? = activeHandler

    fun loadLevel(levelId: Int) {
        try {
            val puzzles = puzzleRepository.getPuzzles()
            val target = puzzles.firstOrNull { it.id == levelId } ?: puzzles.firstOrNull()
            if (target == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "No puzzles available.") }
                return
            }

            savedStateHandle[KEY_LEVEL_ID] = target.id
            activeHandler = handlerRegistry.createHandler(target)

            viewModelScope.launch {
                progressRepository.setCurrentLevelId(target.id)
                val progress = progressRepository.getProgress()
                _uiState.value = GameUiState(
                    isLoading = false,
                    puzzle = target,
                    totalLevels = puzzles.size,
                    bulbs = progress.bulbs,
                    hintTier = progress.hintTierFor(target.id),
                    progressState = emptyMap(),
                    isSolved = false,
                    isCampaignComplete = false
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = e.message ?: "Failed to load puzzle.")
            }
        }
    }

    fun onGesture(event: GestureEvent) {
        val currentPuzzle = _uiState.value.puzzle ?: return
        if (_uiState.value.isSolved) return
        val handler = activeHandler ?: return

        when (val result = handler.onGesture(event)) {
            is PuzzleResult.Correct -> {
                val nextId = findNextLevelId(currentPuzzle.id)
                if (nextId == null) {
                    soundHapticsManager?.playWin()
                } else {
                    soundHapticsManager?.playCorrect()
                }
                viewModelScope.launch {
                    progressRepository.markLevelSolved(currentPuzzle.id, nextId)
                }
                _uiState.update {
                    it.copy(
                        isSolved = true,
                        successMessage = result.message ?: currentPuzzle.successMessage,
                        wrongMessage = null
                    )
                }
            }
            is PuzzleResult.Wrong -> {
                soundHapticsManager?.playWrong()
                _uiState.update {
                    it.copy(
                        wrongAttempts = it.wrongAttempts + 1,
                        wrongFeedbackToken = System.nanoTime(),
                        wrongMessage = result.reason ?: "Try again!"
                    )
                }
            }
            is PuzzleResult.Progress -> {
                if (event is GestureEvent.Tap || event is GestureEvent.TapAt) {
                    soundHapticsManager?.playTap()
                }
                _uiState.update {
                    it.copy(progressState = result.state, wrongMessage = null)
                }
            }
        }
    }

    fun onNextLevel(activity: Activity? = null) {
        val currentId = _uiState.value.puzzle?.id ?: return
        val nextId = findNextLevelId(currentId)
        viewModelScope.launch {
            val progress = progressRepository.getProgress()
            adsService.showInterstitialIfReady(
                activity = activity,
                levelId = currentId,
                totalSolvedCount = progress.solvedLevelIds.size,
                removeAds = progress.removeAds
            ) {
                if (nextId != null) {
                    loadLevel(nextId)
                } else {
                    _uiState.update { it.copy(isCampaignComplete = true) }
                }
            }
        }
    }

    fun onUseHint() {
        val puzzle = _uiState.value.puzzle ?: return
        val currentTier = _uiState.value.hintTier
        if (currentTier >= 2) return
        val nextTier = currentTier + 1

        viewModelScope.launch {
            val unlocked = progressRepository.unlockHintTier(puzzle.id, nextTier, cost = 1)
            if (unlocked) {
                soundHapticsManager?.playHint()
                val updated = progressRepository.getProgress()
                _uiState.update {
                    it.copy(
                        bulbs = updated.bulbs,
                        hintTier = updated.hintTierFor(puzzle.id),
                        hintStatusMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(hintStatusMessage = "No bulbs left! Watch an ad or buy bulbs.")
                }
            }
        }
    }

    fun onSkipLevel() {
        val puzzle = _uiState.value.puzzle ?: return
        val nextId = findNextLevelId(puzzle.id)

        viewModelScope.launch {
            val skipped = progressRepository.skipLevel(puzzle.id, nextId, cost = 1)
            if (skipped) {
                _uiState.update { it.copy(showHintDialog = false, hintStatusMessage = null) }
                if (nextId != null) {
                    loadLevel(nextId)
                } else {
                    _uiState.update { it.copy(isCampaignComplete = true) }
                }
            } else {
                _uiState.update {
                    it.copy(hintStatusMessage = "No bulbs left to skip!")
                }
            }
        }
    }

    fun onWatchAdForBulb(activity: Activity?) {
        adsService.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    progressRepository.addBulbs(1)
                    val updated = progressRepository.getProgress()
                    _uiState.update {
                        it.copy(
                            bulbs = updated.bulbs,
                            hintStatusMessage = "+1 bulb earned!"
                        )
                    }
                }
            },
            onFinished = { result ->
                if (result is AdShowResult.Unavailable) {
                    _uiState.update {
                        it.copy(hintStatusMessage = result.message)
                    }
                }
            }
        )
    }

    fun onRestartFromLevelOne() {
        loadLevel(1)
    }

    fun setHintDialogVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                showHintDialog = visible,
                hintStatusMessage = if (!visible) null else it.hintStatusMessage
            )
        }
    }

    private fun findNextLevelId(currentId: Int): Int? {
        val puzzles = puzzleRepository.getPuzzles()
        val idx = puzzles.indexOfFirst { it.id == currentId }
        return if (idx >= 0 && idx + 1 < puzzles.size) puzzles[idx + 1].id else null
    }

    companion object {
        const val ARG_LEVEL_ID = "levelId"
        private const val KEY_LEVEL_ID = "current_level_id"

        fun factory(
            puzzleRepository: PuzzleRepository,
            progressRepository: ProgressRepository,
            handlerRegistry: HandlerRegistry,
            adsService: AdsService,
            soundHapticsManager: SoundHapticsManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val savedStateHandle = extras.createSavedStateHandle()
                return GameViewModel(
                    savedStateHandle = savedStateHandle,
                    puzzleRepository = puzzleRepository,
                    progressRepository = progressRepository,
                    handlerRegistry = handlerRegistry,
                    adsService = adsService,
                    soundHapticsManager = soundHapticsManager
                ) as T
            }
        }
    }
}

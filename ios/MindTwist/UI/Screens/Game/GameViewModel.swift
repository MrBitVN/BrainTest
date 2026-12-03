// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/game/{GameUiState.kt,GameViewModel.kt}
import Combine
import Foundation

struct GameUiState {
    var isLoading: Bool = true
    var puzzle: Puzzle? = nil
    var totalLevels: Int = 0
    var bulbs: Int = UserProgress.initialBulbs
    var hintTier: Int = 0
    var vibrationEnabled: Bool = true
    var hintStatusMessage: String? = nil
    var progressState: [String: Any] = [:]
    var isSolved: Bool = false
    var showVictoryOverlay: Bool = false
    var successMessage: String = ""
    var wrongAttempts: Int = 0
    var wrongMessage: String? = nil
    var showHintDialog: Bool = false
    var isCampaignComplete: Bool = false
    var errorMessage: String? = nil
}

@MainActor
final class GameViewModel: ObservableObject {
    @Published private(set) var uiState = GameUiState()
    private(set) var activeHandler: InteractionHandler?

    private let puzzleRepository: PuzzleRepository
    private let progressRepository: UserDefaultsProgressRepository
    private let handlerRegistry: HandlerRegistry
    private let adsService: AdsService
    private let soundHapticsManager: SoundHapticsManager
    private var cancellable: AnyCancellable?

    init(
        initialLevelId: Int?,
        puzzleRepository: PuzzleRepository,
        progressRepository: UserDefaultsProgressRepository,
        handlerRegistry: HandlerRegistry,
        adsService: AdsService,
        soundHapticsManager: SoundHapticsManager
    ) {
        self.puzzleRepository = puzzleRepository
        self.progressRepository = progressRepository
        self.handlerRegistry = handlerRegistry
        self.adsService = adsService
        self.soundHapticsManager = soundHapticsManager

        cancellable = progressRepository.progressPublisher.sink { [weak self] progress in
            guard let self else { return }
            let currentId = self.uiState.puzzle?.id
            self.uiState.bulbs = progress.bulbs
            self.uiState.vibrationEnabled = progress.vibrationEnabled
            if let currentId {
                self.uiState.hintTier = progress.hintTier(for: currentId)
            }
        }

        let target = (initialLevelId ?? 0) > 0 ? initialLevelId! : progressRepository.progress.currentLevelId
        loadLevel(target)
    }

    func loadLevel(_ levelId: Int) {
        do {
            let puzzles = try puzzleRepository.getPuzzles()
            guard let target = puzzles.first(where: { $0.id == levelId }) ?? puzzles.first else {
                uiState.isLoading = false
                uiState.errorMessage = "No puzzles available."
                return
            }

            activeHandler = handlerRegistry.createHandler(for: target)
            progressRepository.setCurrentLevelId(target.id)
            let p = progressRepository.progress
            uiState = GameUiState(
                isLoading: false,
                puzzle: target,
                totalLevels: puzzles.count,
                bulbs: p.bulbs,
                hintTier: p.hintTier(for: target.id),
                vibrationEnabled: p.vibrationEnabled
            )
        } catch {
            uiState.isLoading = false
            uiState.errorMessage = error.localizedDescription
        }
    }

    func onGesture(_ event: GestureEvent) {
        guard let currentPuzzle = uiState.puzzle, !uiState.isSolved, let handler = activeHandler else { return }
        let result = handler.onGesture(event)
        let soundOn = progressRepository.progress.soundEnabled
        let vibOn = progressRepository.progress.vibrationEnabled

        switch result {
        case .progress(let state):
            uiState.progressState = state
            uiState.wrongMessage = nil
        case .wrong(let reason):
            soundHapticsManager.play(.wrong, soundEnabled: soundOn)
            soundHapticsManager.hapticError(enabled: vibOn)
            uiState.wrongAttempts += 1
            uiState.wrongMessage = reason
        case .correct(let message):
            soundHapticsManager.play(.win, soundEnabled: soundOn)
            soundHapticsManager.hapticSuccess(enabled: vibOn)
            uiState.isSolved = true
            uiState.showVictoryOverlay = false
            uiState.successMessage = message
            uiState.wrongMessage = nil
            let puzzles = (try? puzzleRepository.getPuzzles()) ?? []
            let nextId = puzzles.first(where: { $0.id > currentPuzzle.id })?.id
            progressRepository.markLevelSolved(currentPuzzle.id, nextLevelId: nextId)
            Task {
                try? await Task.sleep(nanoseconds: 900_000_000)
                if self.uiState.puzzle?.id == currentPuzzle.id && self.uiState.isSolved {
                    self.uiState.showVictoryOverlay = true
                }
            }
        }
    }

    func nextLevel() {
        guard let current = uiState.puzzle else { return }
        let puzzles = (try? puzzleRepository.getPuzzles()) ?? []
        if let next = puzzles.first(where: { $0.id > current.id }) {
            Task {
                _ = await adsService.showInterstitialIfEligible(
                    completedLevelId: current.id,
                    removeAds: progressRepository.progress.removeAds
                )
                loadLevel(next.id)
            }
        } else {
            uiState.isCampaignComplete = true
        }
    }

    func restartLevel() {
        if let id = uiState.puzzle?.id {
            loadLevel(id)
        }
    }

    func setHintDialogVisible(_ visible: Bool) {
        uiState.showHintDialog = visible
        uiState.hintStatusMessage = nil
    }

    func unlockHint(tier: Int) {
        guard let id = uiState.puzzle?.id else { return }
        if progressRepository.unlockHintTier(levelId: id, targetTier: tier, cost: 1) {
            soundHapticsManager.play(.hint, soundEnabled: progressRepository.progress.soundEnabled)
            uiState.hintTier = progressRepository.progress.hintTier(for: id)
            uiState.hintStatusMessage = nil
        } else {
            uiState.hintStatusMessage = "Not enough bulbs! Watch an ad or visit Store."
        }
    }

    func skipCurrentLevel() {
        guard let current = uiState.puzzle else { return }
        let puzzles = (try? puzzleRepository.getPuzzles()) ?? []
        let nextId = puzzles.first(where: { $0.id > current.id })?.id
        if progressRepository.skipLevel(levelId: current.id, nextLevelId: nextId, cost: 1) {
            uiState.showHintDialog = false
            if let nextId { loadLevel(nextId) } else { uiState.isCampaignComplete = true }
        } else {
            uiState.hintStatusMessage = "Need 1 bulb to skip!"
        }
    }

    func watchRewardedAdForBulb() {
        Task {
            _ = await adsService.showRewardedAd { [weak self] in
                self?.progressRepository.addBulbs(1)
                self?.uiState.hintStatusMessage = "+1 Bulb earned!"
            }
        }
    }
}

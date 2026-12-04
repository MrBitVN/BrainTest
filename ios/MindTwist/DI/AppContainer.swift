// Mirrors: app/src/main/java/com/mindtwist/game/di/AppContainer.kt
import Combine
import Foundation

@MainActor
final class AppContainer: ObservableObject {
    let puzzleRepository: PuzzleRepository
    let progressRepository: UserDefaultsProgressRepository
    let handlerRegistry: HandlerRegistry
    let soundHapticsManager: SoundHapticsManager
    let adsService: DefaultAdsService
    let billingService: StoreKit2BillingService

    init() {
        self.puzzleRepository = PuzzleRepository()
        self.progressRepository = UserDefaultsProgressRepository()
        self.handlerRegistry = HandlerRegistry()
        self.soundHapticsManager = SoundHapticsManager()
        self.adsService = DefaultAdsService()
        self.billingService = StoreKit2BillingService(progressRepository: progressRepository)
    }
}

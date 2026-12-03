// Mirrors: app/src/main/java/com/mindtwist/game/{MindTwistApp.kt,MainActivity.kt,ui/navigation/MindTwistNavHost.kt}
import SwiftUI

enum AppRoute: Hashable {
    case game(levelId: Int)
    case levels
    case settings
    case store
}

@main
struct MindTwistApp: App {
    @StateObject private var container = AppContainer()
    @State private var path = NavigationPath()

    var body: some Scene {
        WindowGroup {
            NavigationStack(path: $path) {
                HomeView(
                    currentLevelId: container.progressRepository.progress.currentLevelId,
                    bulbs: container.progressRepository.progress.bulbs,
                    onPlayClick: { path.append(AppRoute.game(levelId: -1)) },
                    onLevelsClick: { path.append(AppRoute.levels) },
                    onSettingsClick: { path.append(AppRoute.settings) }
                )
                .navigationDestination(for: AppRoute.self) { route in
                    switch route {
                    case .game(let levelId):
                        GameView(
                            viewModel: GameViewModel(
                                initialLevelId: levelId,
                                puzzleRepository: container.puzzleRepository,
                                progressRepository: container.progressRepository,
                                handlerRegistry: container.handlerRegistry,
                                adsService: container.adsService,
                                soundHapticsManager: container.soundHapticsManager
                            ),
                            onNavigateHome: { path = NavigationPath() },
                            onNavigateLevels: { path.append(AppRoute.levels) },
                            onNavigateSettings: { path.append(AppRoute.settings) },
                            onNavigateStore: { path.append(AppRoute.store) }
                        )
                    case .levels:
                        let puzzles = (try? container.puzzleRepository.getPuzzles()) ?? []
                        LevelSelectView(
                            puzzles: puzzles,
                            progress: container.progressRepository.progress,
                            onSelectLevel: { id in
                                path.append(AppRoute.game(levelId: id))
                            },
                            onBack: { if !path.isEmpty { path.removeLast() } }
                        )
                    case .settings:
                        SettingsView(
                            progressRepository: container.progressRepository,
                            billingService: container.billingService,
                            onOpenStore: { path.append(AppRoute.store) },
                            onBack: { if !path.isEmpty { path.removeLast() } }
                        )
                    case .store:
                        StoreView(
                            billingService: container.billingService,
                            progressRepository: container.progressRepository,
                            onBack: { if !path.isEmpty { path.removeLast() } }
                        )
                    }
                }
            }
            .preferredColorScheme(.light)
        }
    }
}

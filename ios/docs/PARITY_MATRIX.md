# Mind Twist — Android to iOS Parity Matrix

| Feature / Screen | Android Source Files | iOS Target File | Status |
|---|---|---|---|
| App Entry & DI Container | `MindTwistApp.kt`, `MainActivity.kt`, `AppContainer.kt` | `ios/MindTwist/App/MindTwistApp.swift`, `ios/MindTwist/DI/AppContainer.swift` | done |
| Theme, Colors & Typography | `Color.kt`, `Theme.kt`, `Type.kt`, `fredoka.ttf`, `patrick_hand.ttf` | `ios/MindTwist/UI/Theme/Theme.swift`, `ios/MindTwist/Resources/Fonts/` | done |
| Notebook Scaffold & Mascot | `NotebookScaffold.kt` | `ios/MindTwist/UI/Components/NotebookScaffold.swift` | done |
| Puzzle Data Models | `Puzzle.kt`, `PuzzleType.kt`, `TrickType.kt`, `SceneObject.kt`, `UserProgress.kt` | `ios/MindTwist/Data/Model/` | done |
| Puzzle & Progress Repositories | `PuzzleRepository.kt`, `ProgressRepository.kt` | `ios/MindTwist/Data/Repository/` | done |
| Core Engine & Registry | `GestureEvent.kt`, `InteractionHandler.kt`, `PuzzleResult.kt`, `HandlerRegistry.kt` | `ios/MindTwist/Domain/Engine/PuzzleEngine.swift` | done |
| Choice, Tap, MultiTap, OrderedTap | `ChoiceHandler.kt`, `TapHandler.kt`, `MultiTapHandler.kt`, `OrderedTapHandler.kt` | `ios/MindTwist/Domain/Engine/Handlers/BasicHandlers.swift` | done |
| InputNumber, InputText, NoAnswer | `InputNumberHandler.kt`, `InputTextHandler.kt`, `NoAnswerHandler.kt`, `CartoonInputPads.kt` | `ios/MindTwist/Domain/Engine/Handlers/InputHandlers.swift`, `CartoonInputPads.swift` | done |
| DragDrop, DragReveal, Merge, ColorMix | `DragDropHandler.kt`, `DragRevealHandler.kt`, `MergeHandler.kt`, `ColorMixHandler.kt`, `DragEngine.kt` | `ios/MindTwist/Domain/Engine/Handlers/DragHandlers.swift`, `DragEngine.swift` | done |
| DragText, LongPress, Darkness, TwoFinger | `DragTextHandler.kt`, `LongPressHandler.kt`, `DarknessHandler.kt`, `TwoFingerHandler.kt` | `DragHandlers.swift`, `SensorAndRealtimeHandlers.swift` | done |
| Shake, TiltFlip, RealtimeCatch, Memory, TimerTrap | `ShakeHandler.kt`, `TiltFlipHandler.kt`, `RealtimeCatchHandler.kt`, `MemorySequenceHandler.kt`, `TimerTrapHandler.kt`, `MotionSensorManager.kt` | `SensorAndRealtimeHandlers.swift`, `MotionSensorManager.swift` | done |
| SpriteKit / Vector Cartoon Sprites | `CartoonSpriteCanvas.kt`, `SceneObjectRenderer.kt`, `StickFigureCanvas.kt` | `CartoonSpriteView.swift`, `SpriteKitGameScene.swift` | done |
| Victory & Confetti Overlay | `VictoryOverlay.kt`, `ConfettiOverlay.kt` | `ios/MindTwist/UI/Components/VictoryOverlay.swift` | done |
| Home Screen | `HomeScreen.kt` | `ios/MindTwist/UI/Screens/Home/HomeView.swift` | done |
| Level Select Screen | `LevelSelectScreen.kt` | `ios/MindTwist/UI/Screens/Levels/LevelSelectView.swift` | done |
| Game Screen & ViewModel | `GameScreen.kt`, `GameUiState.kt`, `GameViewModel.kt` | `ios/MindTwist/UI/Screens/Game/GameView.swift`, `GameViewModel.swift` | done |
| Settings & Store Screens | `SettingsScreen.kt`, `StoreScreen.kt` | `ios/MindTwist/UI/Screens/Settings/SettingsView.swift`, `StoreView.swift` | done |
| Audio & Haptics | `SoundHapticsManager.kt`, `assets/sounds/*.wav` | `ios/MindTwist/Domain/Audio/SoundHapticsManager.swift`, `ios/MindTwist/Resources/Sounds/` | done |
| Monetization (StoreKit 2 & Ads) | `AdConfig.kt`, `AdsService.kt`, `BillingService.kt`, `ConsentService.kt` | `ios/MindTwist/Domain/Monetization/Monetization.swift` | done |
| Parity & Playthrough Tests | `All69PuzzlesPlaythroughTest.kt`, `PuzzleRepositoryTest.kt` | `ios/MindTwistTests/AllPuzzlesPlaythroughTests.swift` | done |
| CI/CD APK + IPA Workflow | `build.gradle.kts` | `.github/workflows/build.yml`, `ios/project.yml` | done |

# Platform Mapping: Android (Kotlin/Compose) -> iOS (Swift/SwiftUI/SpriteKit)

| Android Technology | iOS Equivalent | Notes |
|---|---|---|
| Jetpack Compose (`@Composable`) | SwiftUI (`View`) | Declarative UI with warm notebook paper aesthetic |
| `Canvas` / `Compose` animations | SpriteKit (`SKScene`) + SwiftUI `Canvas` / `TimelineView` | SpriteKit used for 60fps real-time falling-apple & physics scenes; SwiftUI `Canvas` for doodle vectors & notebook paper |
| `ViewModel` + `StateFlow` | `ObservableObject` + `@Published` (`@MainActor`) | Clean MVVM with `MindTwistApp` DI container |
| Kotlin Coroutines / `Flow` | Swift `async/await` + `Combine` | Async loading, sound playback, StoreKit 2 |
| Jetpack DataStore (`mind_twist_prefs`) | `UserDefaults` (`ProgressRepository` protocol) | Identical keys: `current_level_id`, `highest_unlocked_level_id`, `bulbs`, `solved_levels`, `hints_used`, `sound_enabled`, `vibration_enabled`, `remove_ads` |
| `NavigationCompose` (`NavHost`) | `NavigationStack` + `NavigationPath` | Supports native iOS swipe-back navigation |
| `SensorManager` (Accelerometer/Gravity) | `CoreMotion` (`CMMotionManager`) | Shake & tilt/flip detection with simulator fallback buttons |
| `SoundPool` + `Vibrator` | `AVFoundation` (`AVAudioPlayer`) + `UIImpactFeedbackGenerator` / `UINotificationFeedbackGenerator` | Same 5 `.wav` sound effects |
| Google Play Billing | `StoreKit 2` (`Product.purchase()`, `Transaction.currentEntitlements`) | Same product IDs: `mindtwist_remove_ads`, `mindtwist_bulbs_10`, `mindtwist_bulbs_30` |
| AdMob (Test IDs + UMP) | AdMob-compatible `AdsService` protocol (Test IDs + `ATTrackingManager` usage string) | Cooldown `60s`, min level `4`, every `3` levels |
| `R.font.fredoka` / `patrick_hand` | `UIAppFonts` in `Info.plist` (`fredoka.ttf`, `patrick_hand.ttf`) | Identical cartoon typography |
| `assets/puzzles_en.json` & `assets/sprites/*.png` | Bundle resources (`puzzles_en.json`, `sprites/*.png`) | Synced via `ios/tools/sync_assets.sh` |

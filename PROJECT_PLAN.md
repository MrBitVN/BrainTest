# Mind Twist — Project Plan (`braintest_android`)

## 1. Overview
**Mind Twist** is a 100% offline, English-only native Android trick-puzzle brain game built with **Kotlin + Jetpack Compose** (min SDK 24, target/compile SDK 35) using **MVVM** architecture.
Every level is a single trick puzzle featuring literal wording, misleading visuals, device sensors, or hidden objects. All art is original vector art (Compose `Canvas` stick-figure/cartoon primitives and Android Vector Drawables).

---

## 2. Architecture & Data Flow

```
assets/puzzles_en.json ──▶ PuzzleRepository ──┐
                                              ├──▶ GameViewModel ──▶ GameUiState ──▶ GameScreen (Compose)
DataStore (local prefs) ──▶ ProgressRepository ┘         │                                │
                                                         │ (delegates gestures)           │ (emits GestureEvent)
                                                         ▼                                ▼
                                                 HandlerRegistry ──▶ InteractionHandler.onGesture(event)
                                                                           │
                                                                           ▼
                                                              Result { Correct, Wrong, Progress }
```

### Key Architectural Rules
1. **Strict Separation of Concerns**:
   - **Interaction logic** lives exclusively in `InteractionHandler` implementations.
   - **Question text & puzzle metadata** live in `puzzles_en.json` and `Puzzle` model.
   - **Scene rendering** lives in `SceneRenderer` / Compose `Canvas` components, driven by `Puzzle.assets` and `Puzzle.params` plus `Result.Progress` state.
   - Adding a new puzzle requires **only** adding an entry to `puzzles_en.json` (+ optional vector assets), with **zero new Kotlin code** unless introducing a new `PuzzleType`.
2. **Offline-First**: No backend, no required network calls. Ads/IAP degrade gracefully when offline.

---

## 3. Project Structure

```
c:\work\BrainTest\
├── PROJECT_PLAN.md
├── PROGRESS.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── assets/
        │   │   └── puzzles_en.json
        │   ├── res/
        │   │   ├── drawable/          # Original Vector Drawables
        │   │   └── values/            # Strings, themes, colors
        │   └── java/com/mindtwist/game/
        │       ├── MindTwistApp.kt
        │       ├── MainActivity.kt
        │       ├── di/
        │       │   └── AppContainer.kt
        │       ├── data/
        │       │   ├── model/
        │       │   │   ├── Puzzle.kt
        │       │   │   ├── PuzzleType.kt
        │       │   │   ├── TrickType.kt
        │       │   │   └── UserProgress.kt
        │       │   └── repository/
        │       │       ├── PuzzleRepository.kt
        │       │       └── ProgressRepository.kt
        │       ├── domain/
        │       │   ├── engine/
        │       │   │   ├── InteractionHandler.kt
        │       │   │   ├── GestureEvent.kt
        │       │   │   ├── PuzzleResult.kt
        │       │   │   ├── HandlerRegistry.kt
        │       │   │   └── handlers/   # 20 InteractionHandler classes
        │       │   ├── sensors/
        │       │   │   └── MotionSensorManager.kt
        │       │   └── monetization/
        │       │       ├── AdManager.kt
        │       │       └── BillingManager.kt
        │       └── ui/
        │           ├── theme/          # Color.kt, Type.kt, Theme.kt
        │           ├── navigation/     # MindTwistNavHost.kt
        │           ├── components/     # StickFigureCanvas.kt, SceneRenderer.kt, HUD, overlays
        │           └── screens/
        │               ├── home/       # HomeScreen.kt, HomeViewModel.kt
        │               ├── game/       # GameScreen.kt, GameViewModel.kt, GameUiState.kt
        │               ├── levels/     # LevelSelectScreen.kt, LevelSelectViewModel.kt
        │               └── settings/   # SettingsScreen.kt, SettingsViewModel.kt
        └── test/                       # Unit tests for all 20 handlers & repositories
```

---

## 4. Puzzle Schema (`puzzles_en.json`)

Each puzzle object in `assets/puzzles_en.json` follows this schema:

```json
{
  "id": 1,
  "type": "TAP",
  "trickType": "WORDPLAY",
  "question": "Tap the biggest animal.",
  "options": [],
  "answer": "mouse_word",
  "hint1": "Read the question literally, or look at the sizes carefully.",
  "hint2": "The word 'elephant' is smaller than the actual mouse!",
  "successMessage": "Size isn't always what it seems!",
  "assets": {
    "background": "park",
    "objects": []
  },
  "params": {
    "targetId": "mouse"
  }
}
```

### Fields
| Field | Type | Description |
|---|---|---|
| `id` | `Int` | Unique 1-based level number |
| `type` | `PuzzleType` | One of the 20 interaction types |
| `trickType` | `TrickType` | `WORDPLAY`, `TEXT_AS_OBJECT`, `SENSOR`, `MISDIRECTION`, `MEMORY`, `REALTIME`, `GESTURE` |
| `question` | `String` | Displayed puzzle prompt (also interactive for `DRAG_TEXT` / `TEXT_AS_OBJECT`) |
| `options` | `List<String>` | Answer choices (used by `CHOICE`, `ORDERED_TAP`, etc.) |
| `answer` | `JsonElement` | Expected solution (string, number, list, or object depending on `type`) |
| `hint1` | `String` | Tier-1 gentle nudge |
| `hint2` | `String` | Tier-2 direct spoiler/solution hint |
| `successMessage` | `String` | Funny punchline shown on puzzle completion |
| `assets` | `JsonObject` | Declarative scene/object definitions for `SceneRenderer` |
| `params` | `JsonObject` | Type-specific parameters (thresholds, durations, coordinates, colors, etc.) |

---

## 5. Interaction Handlers (20 Types)

Common interface:
```kotlin
interface InteractionHandler {
    fun onGesture(event: GestureEvent): PuzzleResult // Correct | Wrong | Progress
}
```

| # | `PuzzleType` | Handler Class | Behavior |
|---|---|---|---|
| 1 | `CHOICE` | `ChoiceHandler` | Select the correct option from `options[]` |
| 2 | `TAP` | `TapHandler` | Tap a specific target object/hotspot |
| 3 | `MULTI_TAP` | `MultiTapHandler` | Tap target(s) N times or tap multiple required targets |
| 4 | `ORDERED_TAP` | `OrderedTapHandler` | Tap targets in a strict sequence |
| 5 | `INPUT_TEXT` | `InputTextHandler` | Case-insensitive/normalized text entry |
| 6 | `INPUT_NUMBER` | `InputNumberHandler` | Exact or tolerance-based numeric entry |
| 7 | `LONG_PRESS` | `LongPressHandler` | Hold target for `params.durationMs` |
| 8 | `DRAG_DROP` | `DragDropHandler` | Drag item(s) onto target drop zone(s) |
| 9 | `DRAG_REVEAL` | `DragRevealHandler` | Drag/rub away an occluder to expose hidden target |
| 10 | `MERGE` | `MergeHandler` | Drag item A onto item B to combine into item C |
| 11 | `DRAG_TEXT` | `DragTextHandler` | Drag a word/character from `question` into the scene |
| 12 | `COLOR_MIX` | `ColorMixHandler` | Combine two or more colors to produce target color |
| 13 | `DARKNESS` | `DarknessHandler` | Move light source / flashlight mask to find hidden target |
| 14 | `TWO_FINGER` | `TwoFingerHandler` | Simultaneous multi-touch / pinch / dual-hold gesture |
| 15 | `SHAKE` | `ShakeHandler` | Shake device above acceleration threshold |
| 16 | `TILT_FLIP` | `TiltFlipHandler` | Tilt or turn device upside-down using gravity/accelerometer |
| 17 | `REALTIME_CATCH` | `RealtimeCatchHandler` | Tap/catch moving object(s) within frame updates |
| 18 | `MEMORY_SEQUENCE` | `MemorySequenceHandler` | Observe flashed sequence, then reproduce it |
| 19 | `TIMER_TRAP` | `TimerTrapHandler` | Countdown trap where waiting or acting before/after timer solves it |
| 20 | `NO_ANSWER` | `NoAnswerHandler` | Do nothing for `params.waitMs` (any tap/input resets or fails) |

---

## 6. Phases & Definition of Done

### Phase 1: Core Engine
- **Scope**: `Puzzle` / `PuzzleType` / `TrickType` models, `PuzzleRepository` parsing `puzzles_en.json`, `InteractionHandler` interface, `GestureEvent`, `PuzzleResult`, `HandlerRegistry`, `GameViewModel` + `GameUiState` wiring, basic `SceneRenderer` shell.
- **Definition of Done**:
  - `puzzles_en.json` deserializes cleanly into typed `Puzzle` objects.
  - `HandlerRegistry` resolves all 20 `PuzzleType` values without crashing.
  - Unit tests verify JSON parsing and `GameViewModel` state transitions (`Playing` -> `Correct` / `Wrong` / `Progress`).

### Phase 2: Basic Handlers
- **Scope**: Implement and unit-test `CHOICE`, `TAP`, `MULTI_TAP`, `ORDERED_TAP`, `INPUT_TEXT`, `INPUT_NUMBER`, `LONG_PRESS`, `NO_ANSWER`, plus their UI controls in `SceneRenderer`.
- **Definition of Done**:
  - All 8 handlers implemented with unit tests covering `Correct`, `Wrong`, and `Progress` cases.
  - Interactive UI renders and routes gestures for all 8 types on emulator.

### Phase 3: Drag Handlers
- **Scope**: Implement and unit-test `DRAG_DROP`, `DRAG_REVEAL`, `MERGE`, `DRAG_TEXT`, `COLOR_MIX`, `DARKNESS`, `TWO_FINGER`, plus Compose pointer/drag/multi-touch gesture wiring.
- **Definition of Done**:
  - All 7 handlers implemented with unit tests.
  - Smooth drag, drop-zone hit-testing, text-token dragging, darkness spotlight mask, and two-finger detection work on emulator.

### Phase 4: Sensors & Realtime
- **Scope**: Implement `MotionSensorManager` (`SensorManager` accelerometer/gravity), `SHAKE`, `TILT_FLIP`, `REALTIME_CATCH`, `MEMORY_SEQUENCE`, `TIMER_TRAP`, and game loop ticker in `GameViewModel`.
- **Definition of Done**:
  - All 5 handlers implemented with unit tests (mocked sensor/time events).
  - Sensor listeners register/unregister lifecycle-safely (`ON_RESUME` / `ON_PAUSE`).
  - Realtime animation & timers run smoothly at 60fps without leaks.

### Phase 5: Hints, Bulbs & Progress
- **Scope**: `ProgressRepository` (DataStore), 2-tier light-bulb hint system (`hint1`, `hint2`), bulb currency economy (starting bulbs, level completion rewards, spending bulbs), level select screen, skip level flow.
- **Definition of Done**:
  - Progress, unlocked levels, and bulb balance persist across app restarts.
  - Tier 1 and Tier 2 hints deduct bulbs properly and never double-charge on the same level.
  - Level Select shows locked/unlocked/completed states.

### Phase 6: Content (69 Puzzles + Vector Art)
- **Scope**: Author 69+ original, funny, trick puzzles in `assets/puzzles_en.json` covering all 20 `PuzzleType`s and all 7 `TrickType`s, plus original Compose `Canvas` stick-figure & cartoon vector art assets.
- **Definition of Done**:
  - `puzzles_en.json` has >= 69 valid, unique puzzles with zero copyrighted content.
  - Schema validation test passes for every puzzle in `puzzles_en.json`.
  - Every puzzle is playable and solvable end-to-end on emulator.

### Phase 7: Monetization
- **Scope**: `AdManager` (Rewarded ads for free bulbs / skip, Interstitial ads every N levels) and `BillingManager` (IAP: Remove Ads, Bulb Packs) with offline-safe handling and test IDs.
- **Definition of Done**:
  - Rewarded ad flow grants bulbs/skip on reward callback and handles offline/load-failure gracefully.
  - Interstitial pacing respects cooldowns and is suppressed when "Remove Ads" is purchased.
  - IAP flows compile cleanly and update local entitlements.

### Phase 8: Polish & Settings
- **Scope**: Sound effects / haptics toggles, stick-figure animations, victory/wrong feedback polish, Settings screen, Home screen polish, accessibility & screen-size responsiveness.
- **Definition of Done**:
  - Settings persist (sound, vibration, reset progress).
  - Animations, haptics, and cartoon UI look crisp on phone & tablet emulator sizes.

### Phase 9: Audit & Release Checklist
- **Scope**: Full playthrough/automated audit of all 69+ puzzles, ProGuard/R8 release build verification, lint & unit test suite, privacy/offline audit, store-readiness checklist.
- **Definition of Done**:
  - `./gradlew testDebugUnitTest lintDebug assembleRelease` passes with 0 errors.
  - All 69+ puzzles verified solvable.
  - Release checklist signed off in `PROGRESS.md`.

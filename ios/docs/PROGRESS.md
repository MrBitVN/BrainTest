# iOS Port Progress (`PROGRESS.md`)

- **Current Step**: Completed (Ready for GitHub Actions CI build for APK + IPA)
- **Next Slice**: Push to `https://github.com/MrBitVN/BrainTest` and trigger `.github/workflows/build.yml`
- **Done**:
  - Complete native iOS Swift + SwiftUI + SpriteKit port under `ios/MindTwist/` (zero Flutter)
  - Synced all 23 PNG sprites, 5 WAV sounds, 2 TTF fonts, and `puzzles_en.json` (60 levels)
  - Ported all 20 `InteractionHandler`s, `DragEngine`, `CartoonSpriteView`, `FallingApplesSKScene`, `VictoryOverlay`, `NotebookScaffold`
  - Ported `HomeView`, `LevelSelectView`, `GameView`, `GameViewModel`, `SettingsView`, `StoreView`
  - Added `AllPuzzlesPlaythroughTests.swift` & `.github/workflows/build.yml` (produces `app-debug.apk` & `MindTwist-unsigned.ipa`)
- **Blocked**: None locally; iOS `.ipa` build and Simulator test run automatically on GitHub Actions `macos-latest`.

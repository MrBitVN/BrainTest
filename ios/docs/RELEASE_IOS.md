# iOS Release Checklist (`RELEASE_IOS.md`)

- **Bundle ID**: `com.mindtwist.game`
- **Version**: `1.0.0` (Build `1`), Deployment Target `iOS 16.0`
- **Orientation**: Portrait only (`UIInterfaceOrientationPortrait`)
- **CI/CD IPA**: `.github/workflows/build.yml` builds `MindTwist-unsigned.ipa` on `macos-latest` and runs `AllPuzzlesPlaythroughTests` across all 60 levels on iOS Simulator.
- **Owner Actions Before App Store Submission**:
  1. Open `ios/BrainTest.xcodeproj` (generated via `xcodegen generate`) and select your Apple Developer Team for signing.
  2. Replace Google Test AdMob IDs in `ios/MindTwist/Domain/Monetization/Monetization.swift` with production iOS AdMob IDs and add `GADApplicationIdentifier` to `Info.plist`.
  3. Configure In-App Purchase product IDs in App Store Connect (`mindtwist_remove_ads`, `mindtwist_bulbs_10`, `mindtwist_bulbs_30`).
  4. Add a 1024×1024 App Icon in Xcode Asset Catalog (`Assets.xcassets/AppIcon.appiconset`).

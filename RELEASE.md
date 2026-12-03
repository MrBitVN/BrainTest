# Mind Twist — Release Guide & Store Checklist

## 1. Store Listing Text (English)

- **App Name**: Mind Twist
- **Short Description (<= 80 chars)**:
  `69 hilarious trick puzzles! Think outside the box—no internet needed.`
- **Full Description**:
  > Ready to twist your brain? **Mind Twist** is an offline trick-puzzle game packed with 69 original riddles, visual illusions, wordplay traps, drag-and-drop surprises, and device-sensor challenges!
  >
  > **Features:**
  > - 69 handcrafted levels across 20 unique interaction mechanics
  > - 7 trick styles: Wordplay, Text-as-Object, Sensors, Misdirection, Memory, Realtime, and Gestures
  > - 100% playable offline — no Wi-Fi required
  > - 2-tier light-bulb hint system when you get stuck
  > - Bright, original stick-figure & cartoon vector art
- **Keywords**:
  `brain game, trick puzzle, riddle, offline puzzle, logic game, brain teaser, wordplay, mind twist`
- **Age Rating Notes**:
  - **Everyone / PEGI 3 / 4+**: No violence, no user-generated content, no chat, no real-money gambling. Contains optional ads and in-app purchases.
- **Recommended Screenshots (Phone + Tablet)**:
  1. Home screen (`Mind Twist` logo + Play)
  2. Wordplay / Choice puzzle (Level 1)
  3. Drag-and-drop / Text-as-Object puzzle (Level 17 or Level 56)
  4. Darkness spotlight puzzle (Level 66)
  5. Hint dialog + Confetti victory screen
  6. Level Select grid & Store screen

---

## 2. Google Play Data Safety & App Store Privacy Answers

| Question | Answer | Notes |
|---|---|---|
| Does the app collect or share user data? | **Yes (AdMob SDK only in Release)** | Game progress, bulbs, and settings are stored **locally only** (no backend). In release builds, Google Mobile Ads SDK may collect Device/Ad IDs and coarse diagnostics for ad delivery & UMP consent. |
| Data encrypted in transit? | **Yes** | AdMob & Play Billing SDKs use HTTPS/TLS. |
| Account creation required? | **No** | Zero login, zero backend. |
| Children / Families | **Not directed primarily to children under 13** (or configure AdMob child-directed tag if targeting kids). |

---

## 3. Building Signed Release Artifacts

### Android (`.aab` for Google Play)
1. Generate an upload keystore (once, keep it safe outside Git):
   ```powershell
   keytool -genkey -v -keystore mindtwist-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mindtwist
   ```
2. Configure `signingConfigs.release` in `app/build.gradle.kts` (via `keystore.properties`, never commit passwords).
3. Build the signed Android App Bundle:
   ```powershell
   .\gradlew.bat bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab` (unsigned release AAB verified at `app/build/outputs/bundle/release/`).

### iOS (`.ipa` / Xcode Archive — for `braintest_ios` counterpart)
1. Open `MindTwist.xcodeproj` in Xcode on macOS.
2. Select **Any iOS Device (arm64)** as build target.
3. Run **Product → Archive**.
4. In **Organizer**, click **Distribute App → App Store Connect → Upload**.

---

## 4. Manual Owner Configuration Checklist (Before Publishing)

1. **AdMob**:
   - Create **Mind Twist** in AdMob Console, replace the test App ID in `app/src/main/AndroidManifest.xml`, and replace the test Interstitial & Rewarded IDs in `app/src/main/java/com/mindtwist/game/domain/monetization/AdConfig.kt`.
   - Publish a GDPR/UK **UMP Consent** message in AdMob *Privacy & messaging*.
2. **Google Play Console**:
   - Create managed in-app products matching `AdConfig`: `mindtwist_remove_ads`, `mindtwist_bulbs_10`, `mindtwist_bulbs_30`.
   - Upload `app-release.aab` to Internal Testing, complete the **Data Safety** form and **Content Rating** questionnaire, and add your Privacy Policy URL.

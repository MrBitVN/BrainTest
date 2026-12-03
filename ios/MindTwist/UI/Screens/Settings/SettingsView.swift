// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/settings/SettingsScreen.kt
import SwiftUI

struct SettingsView: View {
    @ObservedObject var progressRepository: UserDefaultsProgressRepository
    @ObservedObject var billingService: StoreKit2BillingService
    let onOpenStore: () -> Void
    let onBack: () -> Void

    @State private var statusMessage: String? = nil
    @State private var showResetAlert = false
    @State private var showPrivacyAlert = false

    var body: some View {
        NotebookPageContainer {
            VStack(spacing: 14) {
                HStack {
                    Button(action: onBack) {
                        Image(systemName: "arrow.left")
                            .font(.system(size: 20, weight: .bold))
                            .foregroundColor(MindTwistColors.inkDark)
                            .frame(width: 48, height: 48)
                            .background(MindTwistColors.sunnyYellow)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                    }
                    Spacer()
                    Text("Settings")
                        .font(MindTwistFonts.heading(26))
                        .foregroundColor(MindTwistColors.inkDark)
                    Spacer()
                    Color.clear.frame(width: 48, height: 48)
                }
                .padding(.horizontal, 12)

                NotebookHeaderDivider()

                ScrollView {
                    VStack(spacing: 14) {
                        Toggle("Sound Effects", isOn: Binding(
                            get: { progressRepository.progress.soundEnabled },
                            set: { progressRepository.setSoundEnabled($0) }
                        ))
                        .font(MindTwistFonts.body(19, weight: .bold))

                        Toggle("Vibration / Haptics", isOn: Binding(
                            get: { progressRepository.progress.vibrationEnabled },
                            set: { progressRepository.setVibrationEnabled($0) }
                        ))
                        .font(MindTwistFonts.body(19, weight: .bold))

                        Button("Open Bulb & Remove Ads Store", action: onOpenStore)
                            .font(MindTwistFonts.heading(18))
                            .foregroundColor(MindTwistColors.inkDark)
                            .frame(maxWidth: .infinity, minHeight: 50)
                            .background(MindTwistColors.sunnyYellow)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .overlay(RoundedRectangle(cornerRadius: 16).stroke(MindTwistColors.inkDark, lineWidth: 2))

                        Button("Restore Purchases") {
                            Task {
                                _ = await billingService.restorePurchases()
                                statusMessage = "Purchases restored."
                            }
                        }
                        .font(MindTwistFonts.heading(16))
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .buttonStyle(.bordered)

                        Button("Privacy Policy") { showPrivacyAlert = true }
                            .font(MindTwistFonts.heading(16))
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .buttonStyle(.bordered)

                        Button("Reset All Progress", role: .destructive) { showResetAlert = true }
                            .font(MindTwistFonts.heading(16))
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .buttonStyle(.bordered)

                        if let msg = statusMessage {
                            Text(msg)
                                .font(MindTwistFonts.body(16, weight: .bold))
                                .foregroundColor(MindTwistColors.mintGreen)
                        }
                    }
                    .padding(18)
                }
            }
        }
        .navigationBarHidden(true)
        .alert("Reset Progress?", isPresented: $showResetAlert) {
            Button("Cancel", role: .cancel) {}
            Button("Reset", role: .destructive) {
                progressRepository.resetProgress()
                statusMessage = "Progress reset to Level 1."
            }
        } message: {
            Text("This clears solved levels and resets bulbs to \(UserProgress.initialBulbs).")
        }
        .alert("Privacy Policy", isPresented: $showPrivacyAlert) {
            Button("OK", role: .cancel) {}
        } message: {
            Text("Mind Twist stores your progress locally on-device using UserDefaults.")
        }
    }
}

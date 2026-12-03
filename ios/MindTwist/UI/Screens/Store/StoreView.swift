// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/store/StoreScreen.kt
import SwiftUI

struct StoreView: View {
    @ObservedObject var billingService: StoreKit2BillingService
    @ObservedObject var progressRepository: UserDefaultsProgressRepository
    let onBack: () -> Void

    @State private var statusMessage: String? = nil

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
                    Text("Store")
                        .font(MindTwistFonts.heading(26))
                        .foregroundColor(MindTwistColors.inkDark)
                    Spacer()
                    Text("\(progressRepository.progress.bulbs) Bulbs")
                        .font(MindTwistFonts.heading(15))
                        .foregroundColor(MindTwistColors.inkDark)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .background(Color.white)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
                }
                .padding(.horizontal, 12)

                NotebookHeaderDivider()

                if let msg = statusMessage {
                    Text(msg)
                        .font(MindTwistFonts.body(16, weight: .bold))
                        .foregroundColor(MindTwistColors.mintGreen)
                }

                ScrollView {
                    VStack(spacing: 12) {
                        ForEach(billingService.products) { product in
                            let owned = product.id == AdConfig.productRemoveAds && progressRepository.progress.removeAds
                            HStack {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(product.title)
                                        .font(MindTwistFonts.heading(19))
                                        .foregroundColor(MindTwistColors.inkDark)
                                    Text(product.description)
                                        .font(MindTwistFonts.body(15))
                                        .foregroundColor(.secondary)
                                }
                                Spacer()
                                Button(owned ? "Owned" : product.displayPrice) {
                                    Task {
                                        let outcome = await billingService.purchase(productId: product.id)
                                        switch outcome {
                                        case .success: statusMessage = "Purchased \(product.title)!"
                                        case .cancelled: statusMessage = "Purchase cancelled."
                                        case .pending: statusMessage = "Purchase pending."
                                        case .failed(let err): statusMessage = err
                                        }
                                    }
                                }
                                .disabled(owned)
                                .font(MindTwistFonts.heading(16))
                                .foregroundColor(MindTwistColors.inkDark)
                                .padding(.horizontal, 16)
                                .padding(.vertical, 10)
                                .background(owned ? Color.gray.opacity(0.3) : MindTwistColors.limeGreenButton)
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
                            }
                            .padding(14)
                            .background(Color.white)
                            .clipShape(RoundedRectangle(cornerRadius: 18))
                            .overlay(RoundedRectangle(cornerRadius: 18).stroke(MindTwistColors.inkDark, lineWidth: 2))
                        }
                    }
                    .padding(14)
                }
            }
        }
        .navigationBarHidden(true)
    }
}

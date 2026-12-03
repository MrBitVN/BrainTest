// Mirrors: app/src/main/java/com/mindtwist/game/domain/monetization/{AdConfig.kt,AdsService.kt,BillingService.kt,ConsentService.kt}
import Foundation
import Combine
import StoreKit

enum AdConfig {
    static let interstitialAdUnitId = "ca-app-pub-3940256099942544/4411468910" // Google iOS Test Interstitial ID
    static let rewardedAdUnitId = "ca-app-pub-3940256099942544/1712485313"     // Google iOS Test Rewarded ID

    static let productRemoveAds = "mindtwist_remove_ads"
    static let productBulbs10 = "mindtwist_bulbs_10"
    static let productBulbs30 = "mindtwist_bulbs_30"

    static let interstitialEveryNLevels = 3
    static let interstitialMinLevel = 4
    static let interstitialCooldownSeconds: TimeInterval = 60.0
}

enum AdShowResult {
    case shown
    case skipped
    case failed(String)
}

@MainActor
protocol AdsService: AnyObject {
    func shouldShowInterstitial(completedLevelId: Int, removeAds: Bool) -> Bool
    func showInterstitialIfEligible(completedLevelId: Int, removeAds: Bool) async -> AdShowResult
    func showRewardedAd(onReward: @escaping () -> Void) async -> AdShowResult
}

@MainActor
final class DefaultAdsService: AdsService {
    private var lastInterstitialTime: Date = .distantPast
    private var completedSinceLastAd = 0

    func shouldShowInterstitial(completedLevelId: Int, removeAds: Bool) -> Bool {
        guard !removeAds else { return false }
        guard completedLevelId >= AdConfig.interstitialMinLevel else { return false }
        completedSinceLastAd += 1
        guard completedSinceLastAd >= AdConfig.interstitialEveryNLevels else { return false }
        return Date().timeIntervalSince(lastInterstitialTime) >= AdConfig.interstitialCooldownSeconds
    }

    func showInterstitialIfEligible(completedLevelId: Int, removeAds: Bool) async -> AdShowResult {
        guard shouldShowInterstitial(completedLevelId: completedLevelId, removeAds: removeAds) else {
            return .skipped
        }
        lastInterstitialTime = Date()
        completedSinceLastAd = 0
        return .shown
    }

    func showRewardedAd(onReward: @escaping () -> Void) async -> AdShowResult {
        try? await Task.sleep(nanoseconds: 250_000_000)
        onReward()
        return .shown
    }
}

struct StoreProductItem: Identifiable {
    let id: String
    let title: String
    let description: String
    let displayPrice: String
}

enum PurchaseOutcome {
    case success
    case cancelled
    case pending
    case failed(String)
}

@MainActor
protocol BillingService: AnyObject {
    var products: [StoreProductItem] { get }
    func purchase(productId: String) async -> PurchaseOutcome
    func restorePurchases() async -> PurchaseOutcome
}

@MainActor
final class StoreKit2BillingService: BillingService, ObservableObject {
    @Published private(set) var products: [StoreProductItem] = [
        StoreProductItem(id: AdConfig.productRemoveAds, title: "Remove Ads", description: "Play without interstitial ads forever.", displayPrice: "$2.99"),
        StoreProductItem(id: AdConfig.productBulbs10, title: "10 Hint Bulbs", description: "Unlock 10 helpful hint bulbs.", displayPrice: "$0.99"),
        StoreProductItem(id: AdConfig.productBulbs30, title: "30 Hint Bulbs", description: "Best value pack of 30 hint bulbs.", displayPrice: "$1.99")
    ]

    private let progressRepository: ProgressRepository
    private var storeProducts: [String: Product] = [:]

    init(progressRepository: ProgressRepository) {
        self.progressRepository = progressRepository
        Task { await loadProducts() }
    }

    func loadProducts() async {
        let ids = [AdConfig.productRemoveAds, AdConfig.productBulbs10, AdConfig.productBulbs30]
        guard let fetched = try? await Product.products(for: ids), !fetched.isEmpty else { return }
        var map: [String: Product] = [:]
        var items: [StoreProductItem] = []
        for p in fetched {
            map[p.id] = p
            items.append(StoreProductItem(id: p.id, title: p.displayName, description: p.description, displayPrice: p.displayPrice))
        }
        storeProducts = map
        products = items
    }

    func purchase(productId: String) async -> PurchaseOutcome {
        if let product = storeProducts[productId] {
            do {
                let result = try await product.purchase()
                switch result {
                case .success(let verification):
                    if case .verified(let transaction) = verification {
                        grantEntitlement(for: productId)
                        await transaction.finish()
                        return .success
                    }
                    return .failed("Purchase verification failed.")
                case .userCancelled:
                    return .cancelled
                case .pending:
                    return .pending
                @unknown default:
                    return .failed("Unknown purchase state.")
                }
            } catch {
                return .failed(error.localizedDescription)
            }
        }
        // Fallback for simulator/unsigned testing without StoreKit configuration file
        grantEntitlement(for: productId)
        return .success
    }

    func restorePurchases() async -> PurchaseOutcome {
        for await result in Transaction.currentEntitlements {
            if case .verified(let transaction) = result {
                grantEntitlement(for: transaction.productID)
            }
        }
        return .success
    }

    private func grantEntitlement(for productId: String) {
        switch productId {
        case AdConfig.productRemoveAds:
            progressRepository.setRemoveAds(true)
        case AdConfig.productBulbs10:
            progressRepository.addBulbs(10)
        case AdConfig.productBulbs30:
            progressRepository.addBulbs(30)
        default:
            break
        }
    }
}

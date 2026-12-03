// Mirrors: app/src/main/java/com/mindtwist/game/data/repository/ProgressRepository.kt
import Foundation
import Combine

@MainActor
protocol ProgressRepository: AnyObject {
    var progress: UserProgress { get }
    var progressPublisher: AnyPublisher<UserProgress, Never> { get }
    func setCurrentLevelId(_ levelId: Int)
    func markLevelSolved(_ levelId: Int, nextLevelId: Int?)
    func unlockHintTier(levelId: Int, targetTier: Int, cost: Int) -> Bool
    func skipLevel(levelId: Int, nextLevelId: Int?, cost: Int) -> Bool
    func addBulbs(_ amount: Int)
    func setSoundEnabled(_ enabled: BooleanLiteralType)
    func setVibrationEnabled(_ enabled: Bool)
    func setRemoveAds(_ enabled: Bool)
    func resetProgress()
}

@MainActor
final class UserDefaultsProgressRepository: ProgressRepository, ObservableObject {
    private enum Keys {
        static let currentLevelId = "current_level_id"
        static let highestUnlockedLevelId = "highest_unlocked_level_id"
        static let bulbs = "bulbs"
        static let solvedLevels = "solved_levels"
        static let hintsUsed = "hints_used"
        static let soundEnabled = "sound_enabled"
        static let vibrationEnabled = "vibration_enabled"
        static let removeAds = "remove_ads"
    }

    private let defaults: UserDefaults
    @Published private(set) var progress: UserProgress

    var progressPublisher: AnyPublisher<UserProgress, Never> {
        $progress.eraseToAnyPublisher()
    }

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        self.progress = Self.load(from: defaults)
    }

    func setCurrentLevelId(_ levelId: Int) {
        let clamped = max(1, levelId)
        progress.currentLevelId = clamped
        if clamped > progress.highestUnlockedLevelId {
            progress.highestUnlockedLevelId = clamped
        }
        save()
    }

    func markLevelSolved(_ levelId: Int, nextLevelId: Int?) {
        progress.solvedLevelIds.insert(levelId)
        let unlockTarget = nextLevelId ?? levelId
        if unlockTarget > progress.highestUnlockedLevelId {
            progress.highestUnlockedLevelId = unlockTarget
        }
        save()
    }

    func unlockHintTier(levelId: Int, targetTier: Int, cost: Int = 1) -> Bool {
        let currentTier = progress.hintTier(for: levelId)
        if currentTier >= targetTier { return true }
        guard progress.bulbs >= cost else { return false }
        progress.bulbs -= cost
        progress.hintsUsedByLevel[levelId] = max(currentTier, targetTier)
        save()
        return true
    }

    func skipLevel(levelId: Int, nextLevelId: Int?, cost: Int = 1) -> Bool {
        guard progress.bulbs >= cost else { return false }
        progress.bulbs -= cost
        progress.solvedLevelIds.insert(levelId)
        let target = nextLevelId ?? levelId
        if target > progress.highestUnlockedLevelId {
            progress.highestUnlockedLevelId = target
        }
        progress.currentLevelId = target
        save()
        return true
    }

    func addBulbs(_ amount: Int) {
        guard amount > 0 else { return }
        progress.bulbs += amount
        save()
    }

    func setSoundEnabled(_ enabled: Bool) {
        progress.soundEnabled = enabled
        save()
    }

    func setVibrationEnabled(_ enabled: Bool) {
        progress.vibrationEnabled = enabled
        save()
    }

    func setRemoveAds(_ enabled: Bool) {
        progress.removeAds = enabled
        save()
    }

    func resetProgress() {
        let sound = progress.soundEnabled
        let vibration = progress.vibrationEnabled
        let removeAds = progress.removeAds
        progress = UserProgress(
            currentLevelId: 1,
            highestUnlockedLevelId: 1,
            bulbs: UserProgress.initialBulbs,
            solvedLevelIds: [],
            hintsUsedByLevel: [:],
            soundEnabled: sound,
            vibrationEnabled: vibration,
            removeAds: removeAds
        )
        save()
    }

    private func save() {
        defaults.set(progress.currentLevelId, forKey: Keys.currentLevelId)
        defaults.set(progress.highestUnlockedLevelId, forKey: Keys.highestUnlockedLevelId)
        defaults.set(progress.bulbs, forKey: Keys.bulbs)
        defaults.set(progress.solvedLevelIds.sorted().map(String.init).joined(separator: ","), forKey: Keys.solvedLevels)
        let hintsRaw = progress.hintsUsedByLevel.sorted { $0.key < $1.key }
            .map { "\($0.key):\($0.value)" }
            .joined(separator: ",")
        defaults.set(hintsRaw, forKey: Keys.hintsUsed)
        defaults.set(progress.soundEnabled, forKey: Keys.soundEnabled)
        defaults.set(progress.vibrationEnabled, forKey: Keys.vibrationEnabled)
        defaults.set(progress.removeAds, forKey: Keys.removeAds)
    }

    private static func load(from defaults: UserDefaults) -> UserProgress {
        let current = defaults.object(forKey: Keys.currentLevelId) as? Int ?? 1
        let highest = defaults.object(forKey: Keys.highestUnlockedLevelId) as? Int ?? 1
        let bulbs = defaults.object(forKey: Keys.bulbs) as? Int ?? UserProgress.initialBulbs
        let solvedRaw = defaults.string(forKey: Keys.solvedLevels) ?? ""
        let solved = Set(solvedRaw.split(separator: ",").compactMap { Int($0) })
        let hintsRaw = defaults.string(forKey: Keys.hintsUsed) ?? ""
        var hints: [Int: Int] = [:]
        for entry in hintsRaw.split(separator: ",") {
            let parts = entry.split(separator: ":")
            if parts.count == 2, let k = Int(parts[0]), let v = Int(parts[1]) {
                hints[k] = v
            }
        }
        let sound = defaults.object(forKey: Keys.soundEnabled) as? Bool ?? true
        let vibration = defaults.object(forKey: Keys.vibrationEnabled) as? Bool ?? true
        let removeAds = defaults.object(forKey: Keys.removeAds) as? Bool ?? false
        return UserProgress(
            currentLevelId: max(1, current),
            highestUnlockedLevelId: max(1, highest),
            bulbs: max(0, bulbs),
            solvedLevelIds: solved,
            hintsUsedByLevel: hints,
            soundEnabled: sound,
            vibrationEnabled: vibration,
            removeAds: removeAds
        )
    }
}

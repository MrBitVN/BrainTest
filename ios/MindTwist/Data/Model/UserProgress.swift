// Mirrors: app/src/main/java/com/mindtwist/game/data/model/UserProgress.kt
import Foundation

struct UserProgress: Equatable {
    static let initialBulbs = 3

    var currentLevelId: Int = 1
    var highestUnlockedLevelId: Int = 1
    var bulbs: Int = UserProgress.initialBulbs
    var solvedLevelIds: Set<Int> = []
    var hintsUsedByLevel: [Int: Int] = [:]
    var soundEnabled: Bool = true
    var vibrationEnabled: Bool = true
    var removeAds: Bool = false

    func hintTier(for levelId: Int) -> Int {
        hintsUsedByLevel[levelId] ?? 0
    }

    func isLevelUnlocked(_ levelId: Int) -> Bool {
        levelId <= highestUnlockedLevelId || solvedLevelIds.contains(levelId)
    }
}

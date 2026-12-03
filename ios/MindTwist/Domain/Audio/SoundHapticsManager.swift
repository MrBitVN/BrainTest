// Mirrors: app/src/main/java/com/mindtwist/game/domain/audio/SoundHapticsManager.kt
import AVFoundation
import UIKit

enum SoundEffect: String, CaseIterable {
    case tap
    case correct
    case wrong
    case win
    case hint
}

@MainActor
final class SoundHapticsManager {
    private var players: [SoundEffect: AVAudioPlayer] = [:]
    private let impactLight = UIImpactFeedbackGenerator(style: .light)
    private let notification = UINotificationFeedbackGenerator()

    init() {
        preloadSounds()
    }

    private func preloadSounds() {
        for effect in SoundEffect.allCases {
            if let url = Bundle.main.url(forResource: effect.rawValue, withExtension: "wav", subdirectory: "Sounds")
                ?? Bundle.main.url(forResource: effect.rawValue, withExtension: "wav") {
                if let player = try? AVAudioPlayer(contentsOf: url) {
                    player.prepareToPlay()
                    players[effect] = player
                }
            }
        }
    }

    func play(_ effect: SoundEffect, soundEnabled: Bool) {
        guard soundEnabled else { return }
        guard let player = players[effect] else { return }
        player.currentTime = 0
        player.play()
    }

    func hapticTap(enabled: Bool) {
        guard enabled else { return }
        impactLight.impactOccurred()
    }

    func hapticSuccess(enabled: Bool) {
        guard enabled else { return }
        notification.notificationOccurred(.success)
    }

    func hapticError(enabled: Bool) {
        guard enabled else { return }
        notification.notificationOccurred(.error)
    }
}

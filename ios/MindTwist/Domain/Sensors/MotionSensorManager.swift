// Mirrors: app/src/main/java/com/mindtwist/game/domain/sensors/MotionSensorManager.kt
import Combine
import CoreMotion
import Foundation

final class MotionSensorManager: ObservableObject {
    private let manager = CMMotionManager()
    private var lastShakeTime: Date = .distantPast
    private let queue = OperationQueue()

    var onShake: (() -> Void)?
    var onTiltFlip: ((_ x: Double, _ y: Double, _ z: Double) -> Void)?

    func start() {
        guard manager.isAccelerometerAvailable, !manager.isAccelerometerActive else { return }
        manager.accelerometerUpdateInterval = 1.0 / 30.0
        manager.startAccelerometerUpdates(to: queue) { [weak self] data, _ in
            guard let self, let acc = data?.acceleration else { return }
            let magnitude = sqrt(acc.x * acc.x + acc.y * acc.y + acc.z * acc.z)
            if magnitude > 2.1 {
                let now = Date()
                if now.timeIntervalSince(self.lastShakeTime) > 0.35 {
                    self.lastShakeTime = now
                    DispatchQueue.main.async {
                        self.onShake?()
                    }
                }
            }
            DispatchQueue.main.async {
                self.onTiltFlip?(acc.x, acc.y, acc.z)
            }
        }
    }

    func stop() {
        if manager.isAccelerometerActive {
            manager.stopAccelerometerUpdates()
        }
    }

    deinit {
        stop()
    }
}

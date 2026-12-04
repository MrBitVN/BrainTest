// Mirrors: LongPressHandler.kt, DarknessHandler.kt, TwoFingerHandler.kt, ShakeHandler.kt, TiltFlipHandler.kt, RealtimeCatchHandler.kt, TimerTrapHandler.kt
import SwiftUI

final class LongPressHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let targetId: String
    private let requiredHoldMs: Int64
    private var progressRatio: CGFloat = 0

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.targetId = puzzle.answer.stringValue ?? ""
        self.requiredHoldMs = Int64(puzzle.params["holdMs"]?.intValue ?? 1500)
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .longPressStart(let id):
            if id != targetId { return .wrong(reason: "Hold the right spot!") }
            progressRatio = 0.05
            return .progress(state: ["progress": progressRatio])
        case .longPressTick(let id, let elapsedMs):
            guard id == targetId else { return .progress(state: ["progress": progressRatio]) }
            progressRatio = min(CGFloat(elapsedMs) / CGFloat(max(requiredHoldMs, 1)), 1.0)
            if elapsedMs >= requiredHoldMs {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: ["progress": progressRatio])
        case .longPressCancel:
            progressRatio = 0
            return .progress(state: ["progress": progressRatio])
        default:
            return .progress(state: ["progress": progressRatio])
        }
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let ratio = progressState["progress"] as? CGFloat ?? 0
        return AnyView(LongPressSceneView(objects: objects, targetId: targetId, ratio: ratio, onGesture: onGesture))
    }
}

private struct LongPressSceneView: View {
    let objects: [SceneObject]
    let targetId: String
    let ratio: CGFloat
    let onGesture: (GestureEvent) -> Void
    @State private var timer: Timer? = nil
    @State private var startDate: Date? = nil

    var body: some View {
        ZStack {
            SceneObjectLayerView(objects: objects, ringProgress: [targetId: ratio])
                .allowsHitTesting(false)
            Color.clear
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { _ in
                            if startDate == nil {
                                startDate = Date()
                                onGesture(.longPressStart(targetId: targetId))
                                timer = Timer.scheduledTimer(withTimeInterval: 0.05, repeats: true) { _ in
                                    guard let s = startDate else { return }
                                    let ms = Int64(Date().timeIntervalSince(s) * 1000)
                                    onGesture(.longPressTick(targetId: targetId, elapsedMs: ms))
                                }
                            }
                        }
                        .onEnded { _ in
                            timer?.invalidate()
                            timer = nil
                            startDate = nil
                            onGesture(.longPressCancel(targetId: targetId))
                        }
                )
        }
    }
}

final class DarknessHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let targetId: String
    private let lightRadius: CGFloat
    private var lightX: CGFloat = 0.5
    private var lightY: CGFloat = 0.5

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.targetId = puzzle.answer.stringValue ?? ""
        self.lightRadius = puzzle.params["lightRadius"]?.floatValue ?? 0.22
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .lightMove(let nx, let ny):
            lightX = nx
            lightY = ny
            return .progress(state: ["lx": lightX, "ly": lightY])
        case .tap(let id):
            return id == targetId ? .correct(message: puzzle.successMessage) : .wrong(reason: "Nothing there!")
        case .tapAt(let nx, let ny):
            guard let hit = SceneObject.hitTest(objects, nx: nx, ny: ny) else { return .progress(state: ["lx": lightX, "ly": lightY]) }
            return hit.id == targetId ? .correct(message: puzzle.successMessage) : .wrong(reason: "Too spooky! Find the bulb!")
        default:
            return .progress(state: ["lx": lightX, "ly": lightY])
        }
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let lx = progressState["lx"] as? CGFloat ?? 0.5
        let ly = progressState["ly"] as? CGFloat ?? 0.5
        let objs = self.objects
        let radius = self.lightRadius
        return AnyView(
            GeometryReader { geo in
                ZStack {
                    SceneObjectLayerView(objects: objs) { nx, ny in
                        onGesture(.tapAt(nx: nx, ny: ny))
                    }
                    Canvas { context, size in
                        var ctx = context
                        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(.black.opacity(0.92)))
                        let r = min(size.width, size.height) * radius
                        let center = CGPoint(x: lx * size.width, y: ly * size.height)
                        ctx.blendMode = .destinationOut
                        ctx.fill(Path(ellipseIn: CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2)), with: .color(.white))
                    }
                    .compositingGroup()
                    .allowsHitTesting(false)
                }
                .gesture(
                    DragGesture(minimumDistance: 1)
                        .onChanged { val in
                            onGesture(.lightMove(
                                nx: min(max(val.location.x / max(geo.size.width, 1), 0), 1),
                                ny: min(max(val.location.y / max(geo.size.height, 1), 0), 1)
                            ))
                        }
                )
            }
        )
    }
}

final class TwoFingerHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let mode: String
    private let targetScale: CGFloat

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.mode = puzzle.params["mode"]?.stringValue ?? "spread"
        self.targetScale = puzzle.params["targetScale"]?.floatValue ?? 1.8
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        guard case .twoFingerZoom(let scale) = event else { return .progress() }
        let solved = (mode == "pinch") ? (scale <= targetScale) : (scale >= targetScale)
        if solved {
            return .correct(message: puzzle.successMessage)
        }
        return .progress(state: ["scale": scale])
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let scale = progressState["scale"] as? CGFloat ?? 1.0
        let currentMode = self.mode
        return AnyView(
            VStack {
                SceneObjectLayerView(objects: objects)
                    .scaleEffect(scale)
                    .gesture(
                        MagnificationGesture()
                            .onChanged { val in onGesture(.twoFingerZoom(scale: val)) }
                    )
                Button(currentMode == "pinch" ? "Pinch Together" : "Spread Apart") {
                    onGesture(.twoFingerZoom(scale: currentMode == "pinch" ? 0.5 : 2.0))
                }
                .font(MindTwistFonts.heading(16))
                .foregroundColor(MindTwistColors.inkDark)
                .padding(.horizontal, 18)
                .padding(.vertical, 10)
                .background(MindTwistColors.sunnyYellow)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
            }
        )
    }
}

final class ShakeHandler: InteractionHandler {
    static let fallbackShakeId = "fallback_shake"
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let requiredShakes: Int
    private var count = 0

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.requiredShakes = puzzle.params["requiredShakes"]?.intValue ?? puzzle.params["shakes"]?.intValue ?? 1
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .shakeDetected:
            count += 1
        case .tap(let id) where id == Self.fallbackShakeId:
            count = requiredShakes
        default:
            return .progress(state: ["shakes": count])
        }
        if count >= requiredShakes {
            return .correct(message: puzzle.successMessage)
        }
        return .progress(state: ["shakes": count])
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(
            VStack(spacing: 16) {
                SceneObjectLayerView(objects: objects)
                Button("Shake Device") {
                    onGesture(.tap(targetId: Self.fallbackShakeId))
                }
                .font(MindTwistFonts.heading(18))
                .foregroundColor(MindTwistColors.inkDark)
                .padding(.horizontal, 22)
                .padding(.vertical, 12)
                .background(MindTwistColors.sunnyYellow)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2.5))
            }
        )
    }
}

final class TiltFlipHandler: InteractionHandler {
    static let fallbackTiltId = "fallback_tilt"
    private let puzzle: Puzzle
    private let objects: [SceneObject]

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .tiltChanged(_, let y, _):
            if y > 0.7 {
                return .correct(message: puzzle.successMessage)
            }
            return .progress()
        case .tap(let id) where id == Self.fallbackTiltId:
            return .correct(message: puzzle.successMessage)
        default:
            return .progress()
        }
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(
            VStack(spacing: 16) {
                SceneObjectLayerView(objects: objects)
                Button("Flip / Tilt Device") {
                    onGesture(.tap(targetId: Self.fallbackTiltId))
                }
                .font(MindTwistFonts.heading(18))
                .foregroundColor(MindTwistColors.inkDark)
                .padding(.horizontal, 22)
                .padding(.vertical, 12)
                .background(MindTwistColors.sunnyYellow)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2.5))
            }
        )
    }
}

final class RealtimeCatchHandler: InteractionHandler {
    var handlesQuestionHeader: Bool { true }

    private let puzzle: Puzzle
    private let targetCount: Int
    private var caught = 0

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.targetCount = puzzle.params["targetCount"]?.intValue ?? puzzle.answer.intValue ?? 5
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .tap(let id) where id == "apple":
            caught += 1
            if caught >= targetCount {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: ["caught": caught])
        case .frameTick:
            return .progress(state: ["caught": caught])
        default:
            return .progress(state: ["caught": caught])
        }
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let currentCaught = progressState["caught"] as? Int ?? 0
        let remaining = max(targetCount - currentCaught, 0)
        return AnyView(
            VStack(spacing: 8) {
                Text("Catch \(remaining) Falling Apples!")
                    .font(MindTwistFonts.body(22, weight: .bold))
                    .foregroundColor(MindTwistColors.inkDark)
                FallingApplesSpriteKitView {
                    onGesture(.tap(targetId: "apple"))
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        )
    }
}

final class TimerTrapHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let timerId: String
    private let finishId: String
    private var timerDisabled = false

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.timerId = puzzle.params["timerId"]?.stringValue ?? "timer"
        self.finishId = puzzle.answer.stringValue ?? "finish_btn"
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        let tappedId: String?
        switch event {
        case .tap(let id): tappedId = id
        case .tapAt(let nx, let ny): tappedId = SceneObject.hitTest(objects, nx: nx, ny: ny)?.id
        default: return .progress(state: ["disabled": timerDisabled])
        }
        guard let id = tappedId else { return .progress(state: ["disabled": timerDisabled]) }
        if id == timerId {
            timerDisabled = true
            return .progress(state: ["disabled": true])
        }
        if id == finishId {
            return timerDisabled
                ? .correct(message: puzzle.successMessage)
                : .wrong(reason: "Time keeps running! Stop the timer first!")
        }
        return .wrong(reason: "Watch the clock!")
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let disabled = progressState["disabled"] as? Bool ?? false
        return AnyView(
            VStack {
                Text(disabled ? "CLOCK STOPPED!" : "TICK TOCK...")
                    .font(MindTwistFonts.heading(18))
                    .foregroundColor(disabled ? MindTwistColors.mintGreen : MindTwistColors.twistOrange)
                SceneObjectLayerView(objects: objects) { nx, ny in
                    onGesture(.tapAt(nx: nx, ny: ny))
                }
            }
        )
    }
}

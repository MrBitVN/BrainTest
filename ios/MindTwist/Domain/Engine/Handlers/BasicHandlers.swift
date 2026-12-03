// Mirrors: ChoiceHandler.kt, TapHandler.kt, MultiTapHandler.kt, OrderedTapHandler.kt, MemorySequenceHandler.kt
import SwiftUI

final class ChoiceHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let expected: String

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.expected = puzzle.answer.stringValue ?? ""
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        guard case .selectOption(let option) = event else { return .progress() }
        if option.caseInsensitiveCompare(expected) == .orderedSame {
            return .correct(message: puzzle.successMessage)
        }
        return .wrong(reason: "Not quite! Try another option.")
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objects = SceneObject.fromAssets(puzzle.assets)
        return AnyView(
            VStack(spacing: 12) {
                if !objects.isEmpty {
                    SceneObjectLayerView(objects: objects)
                        .frame(maxHeight: 200)
                }
                Spacer(minLength: 4)
                ForEach(puzzle.options, id: \.self) { opt in
                    Button {
                        onGesture(.selectOption(option: opt))
                    } label: {
                        Text(opt)
                            .font(MindTwistFonts.heading(20))
                            .foregroundColor(MindTwistColors.inkDark)
                            .frame(maxWidth: .infinity, minHeight: 52)
                            .background(Color.white)
                            .clipShape(RoundedRectangle(cornerRadius: 18))
                            .overlay(RoundedRectangle(cornerRadius: 18).stroke(MindTwistColors.inkDark, lineWidth: 2.5))
                    }
                }
            }
            .padding(.horizontal, 12)
        )
    }
}

final class TapHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let expectedId: String

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.expectedId = puzzle.answer.stringValue ?? ""
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        let tappedId: String?
        switch event {
        case .tap(let targetId): tappedId = targetId
        case .tapAt(let nx, let ny): tappedId = SceneObject.hitTest(objects, nx: nx, ny: ny)?.id
        default: return .progress()
        }
        guard let id = tappedId else { return .progress() }
        if id == expectedId {
            return .correct(message: puzzle.successMessage)
        }
        return .wrong(reason: "Look closer!")
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(
            SceneObjectLayerView(objects: objects) { nx, ny in
                onGesture(.tapAt(nx: nx, ny: ny))
            }
        )
    }
}

final class MultiTapHandler: InteractionHandler {
    private let puzzle: Puzzle
    private var currentObjects: [SceneObject]
    private let targetId: String
    private let requiredTaps: Int
    private var tapCount = 0

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.currentObjects = SceneObject.fromAssets(puzzle.assets)
        self.targetId = puzzle.answer.stringValue ?? ""
        self.requiredTaps = puzzle.params["taps"]?.intValue ?? 5
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        let tappedId: String?
        switch event {
        case .tap(let id): tappedId = id
        case .tapAt(let nx, let ny): tappedId = SceneObject.hitTest(currentObjects, nx: nx, ny: ny)?.id
        default: return .progress(state: snapshot())
        }
        guard let id = tappedId else { return .progress(state: snapshot()) }
        if id == targetId {
            tapCount += 1
            if tapCount >= requiredTaps {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: snapshot())
        }
        return .wrong(reason: "Tap the right target \(requiredTaps) times!")
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "tapCount": tapCount]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let count = progressState["tapCount"] as? Int ?? tapCount
        return AnyView(
            VStack {
                Text("\(count) / \(requiredTaps)")
                    .font(MindTwistFonts.heading(18))
                    .foregroundColor(MindTwistColors.twistOrange)
                SceneObjectLayerView(objects: objs) { nx, ny in
                    onGesture(.tapAt(nx: nx, ny: ny))
                }
            }
        )
    }
}

final class OrderedTapHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let initialObjects: [SceneObject]
    private var currentObjects: [SceneObject]
    private let expectedOrder: [String]
    private let moveActorId: String?
    private let stepPositions: [(CGFloat, CGFloat)]
    private var stepIndex = 0
    private var completedIds: [String] = []

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.initialObjects = SceneObject.fromAssets(puzzle.assets)
        self.currentObjects = self.initialObjects
        self.expectedOrder = puzzle.params["order"]?.arrayValue?.compactMap { $0.stringValue }
            ?? puzzle.answer.arrayValue?.compactMap { $0.stringValue }
            ?? []
        self.moveActorId = puzzle.params["moveActor"]?.stringValue
        self.stepPositions = puzzle.params["stepPositions"]?.arrayValue?.compactMap { el in
            guard let o = el.objectValue, let x = o["x"]?.floatValue, let y = o["y"]?.floatValue else { return nil }
            return (x, y)
        } ?? []
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        let tappedId: String?
        switch event {
        case .tap(let id): tappedId = id
        case .tapAt(let nx, let ny): tappedId = SceneObject.hitTest(currentObjects, nx: nx, ny: ny)?.id
        default: return .progress(state: snapshot())
        }
        guard let id = tappedId, stepIndex < expectedOrder.count else { return .progress(state: snapshot()) }
        if id == expectedOrder[stepIndex] {
            completedIds.append(id)
            if let actor = moveActorId, stepIndex < stepPositions.count,
               let idx = currentObjects.firstIndex(where: { $0.id == actor }) {
                currentObjects[idx].x = stepPositions[stepIndex].0
                currentObjects[idx].y = stepPositions[stepIndex].1
            }
            stepIndex += 1
            if stepIndex >= expectedOrder.count {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: snapshot())
        } else {
            stepIndex = 0
            completedIds.removeAll()
            currentObjects = initialObjects
            return .wrong(reason: "Wrong order! Sequence reset.")
        }
    }

    private func snapshot() -> [String: Any] {
        ["step": stepIndex, "completedIds": completedIds, "objects": currentObjects]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let done = progressState["completedIds"] as? [String] ?? []
        var badges: [String: String] = [:]
        if moveActorId == nil {
            for (idx, id) in done.enumerated() { badges[id] = "#\(idx + 1)" }
        }
        return AnyView(
            SceneObjectLayerView(objects: objs, highlightedIds: moveActorId == nil ? Set(done) : [], badges: badges) { nx, ny in
                onGesture(.tapAt(nx: nx, ny: ny))
            }
        )
    }
}

final class MemorySequenceHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let expectedOrder: [String]
    private let hideQuestionAfterFirstTap: Bool
    private var stepIndex = 0
    private var completedIds: [String] = []

    var handlesQuestionHeader: Bool { hideQuestionAfterFirstTap }

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.expectedOrder = puzzle.params["order"]?.arrayValue?.compactMap { $0.stringValue }
            ?? puzzle.answer.arrayValue?.compactMap { $0.stringValue }
            ?? []
        self.hideQuestionAfterFirstTap = puzzle.params["hideQuestionAfterFirstTap"]?.boolValue ?? false
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        let tappedId: String?
        switch event {
        case .tap(let id): tappedId = id
        case .tapAt(let nx, let ny): tappedId = SceneObject.hitTest(objects, nx: nx, ny: ny)?.id
        default: return .progress(state: snapshot())
        }
        guard let id = tappedId, stepIndex < expectedOrder.count else { return .progress(state: snapshot()) }
        if id == expectedOrder[stepIndex] {
            completedIds.append(id)
            stepIndex += 1
            if stepIndex >= expectedOrder.count {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: snapshot())
        } else {
            stepIndex = 0
            completedIds.removeAll()
            return .wrong(reason: "Wrong order! Sequence reset.")
        }
    }

    private func snapshot() -> [String: Any] {
        ["completedIds": completedIds, "started": !completedIds.isEmpty]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let done = progressState["completedIds"] as? [String] ?? []
        let started = progressState["started"] as? Bool ?? false
        var badges: [String: String] = [:]
        for (idx, id) in done.enumerated() { badges[id] = "#\(idx + 1)" }
        let headerText = (hideQuestionAfterFirstTap && started) ? "Tap them in order" : puzzle.question
        return AnyView(
            VStack(spacing: 8) {
                if hideQuestionAfterFirstTap {
                    Text(headerText)
                        .font(MindTwistFonts.body(22, weight: .bold))
                        .foregroundColor(MindTwistColors.inkDark)
                        .multilineTextAlignment(.center)
                }
                SceneObjectLayerView(objects: objects, highlightedIds: Set(done), badges: badges) { nx, ny in
                    onGesture(.tapAt(nx: nx, ny: ny))
                }
            }
        )
    }
}

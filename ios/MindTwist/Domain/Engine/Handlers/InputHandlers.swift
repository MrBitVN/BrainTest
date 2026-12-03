// Mirrors: InputNumberHandler.kt, InputTextHandler.kt, NoAnswerHandler.kt
import SwiftUI

final class InputNumberHandler: InteractionHandler {
    private let puzzle: Puzzle
    private var currentObjects: [SceneObject]
    private let expectedNumber: String
    private let uiMode: String
    private let draggableObjects: Bool
    private var draggingId: String?

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.currentObjects = SceneObject.fromAssets(puzzle.assets)
        self.expectedNumber = puzzle.answer.stringValue ?? ""
        self.uiMode = puzzle.params["uiMode"]?.stringValue ?? "numpad"
        self.draggableObjects = puzzle.params["draggableObjects"]?.boolValue ?? false
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .submitNumber(let num):
            let trimmed = num.trimmingCharacters(in: .whitespacesAndNewlines)
            if trimmed == expectedNumber {
                return .correct(message: puzzle.successMessage)
            }
            return .wrong(reason: "Not quite! Check again.")
        case .dragStart(let id, _, _):
            draggingId = id
            return .progress(state: snapshot())
        case .dragMove(let id, let nx, let ny):
            if let idx = currentObjects.firstIndex(where: { $0.id == id }) {
                let (cx, cy) = DragEngine.clampPosition(obj: currentObjects[idx], nx: nx, ny: ny)
                currentObjects[idx].x = cx
                currentObjects[idx].y = cy
            }
            return .progress(state: snapshot())
        case .dragEnd:
            draggingId = nil
            return .progress(state: snapshot())
        default:
            return .progress(state: snapshot())
        }
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "draggingId": draggingId as Any]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let dragging = progressState["draggingId"] as? String
        return AnyView(
            InputNumberSceneView(
                objects: objs,
                uiMode: uiMode,
                draggableObjects: draggableObjects,
                draggingId: dragging,
                onGesture: onGesture
            )
        )
    }
}

private struct InputNumberSceneView: View {
    let objects: [SceneObject]
    let uiMode: String
    let draggableObjects: Bool
    let draggingId: String?
    let onGesture: (GestureEvent) -> Void

    @State private var counter = 0
    @State private var numText = ""

    var body: some View {
        VStack(spacing: 8) {
            if !objects.isEmpty {
                if draggableObjects {
                    DraggableSceneLayerView(
                        objects: objects,
                        draggableIds: Set(objects.map { $0.id }),
                        draggingId: draggingId,
                        onDragStart: { id, nx, ny in onGesture(.dragStart(itemId: id, nx: nx, ny: ny)) },
                        onDragMove: { id, nx, ny in onGesture(.dragMove(itemId: id, nx: nx, ny: ny)) },
                        onDragEnd: { id, nx, ny in onGesture(.dragEnd(itemId: id, nx: nx, ny: ny)) }
                    )
                    .frame(maxHeight: .infinity)
                } else {
                    SceneObjectLayerView(objects: objects)
                        .frame(maxHeight: .infinity)
                }
            } else {
                Spacer()
            }

            if uiMode == "counter" {
                CartoonCounterControl(
                    value: counter,
                    onDecrement: { if counter > 0 { counter -= 1 } },
                    onIncrement: { counter += 1 },
                    onSubmit: { onGesture(.submitNumber(number: "\(counter)")) }
                )
            } else {
                CartoonNumpadControl(value: $numText) { submitted in
                    onGesture(.submitNumber(number: submitted))
                }
            }
        }
        .padding(.bottom, 6)
    }
}

final class InputTextHandler: InteractionHandler {
    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let answers: [String]
    private let uiMode: String
    private let caseSensitive: Bool

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        if let arr = puzzle.answer.arrayValue {
            self.answers = arr.compactMap { $0.stringValue }
        } else if let s = puzzle.answer.stringValue {
            self.answers = [s]
        } else {
            self.answers = []
        }
        self.uiMode = puzzle.params["uiMode"]?.stringValue ?? "az_grid"
        self.caseSensitive = puzzle.params["caseSensitive"]?.boolValue ?? false
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        guard case .submitText(let text) = event else { return .progress() }
        let clean = text.trimmingCharacters(in: .whitespacesAndNewlines)
        let matched = answers.contains { ans in
            caseSensitive ? (clean == ans) : (clean.caseInsensitiveCompare(ans) == .orderedSame)
        }
        if matched {
            return .correct(message: puzzle.successMessage)
        }
        return .wrong(reason: "Not quite! Try again.")
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(InputTextSceneView(objects: objects, onGesture: onGesture))
    }
}

private struct InputTextSceneView: View {
    let objects: [SceneObject]
    let onGesture: (GestureEvent) -> Void
    @State private var text = ""

    var body: some View {
        VStack(spacing: 8) {
            if !objects.isEmpty {
                SceneObjectLayerView(objects: objects)
                    .frame(maxHeight: 160)
            } else {
                Spacer()
            }
            CartoonAlphabetControl(value: $text) { submitted in
                onGesture(.submitText(text: submitted))
            }
        }
        .padding(.bottom, 6)
    }
}

final class NoAnswerHandler: InteractionHandler {
    static let noDifferencesId = "no_differences"
    private let puzzle: Puzzle

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .tap(let id) where id == Self.noDifferencesId:
            return .correct(message: puzzle.successMessage)
        case .submitNumber(let num) where num.trimmingCharacters(in: .whitespacesAndNewlines) == "0":
            return .correct(message: puzzle.successMessage)
        default:
            return .wrong(reason: "Are you sure there's a difference?")
        }
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(NoAnswerSceneView(onGesture: onGesture))
    }
}

private struct NoAnswerSceneView: View {
    let onGesture: (GestureEvent) -> Void
    @State private var count = 0

    var body: some View {
        VStack(spacing: 16) {
            HStack(spacing: 12) {
                LighthousePaintingCard()
                LighthousePaintingCard()
            }
            .padding(.horizontal, 12)

            CartoonCounterControl(
                value: count,
                onDecrement: { if count > 0 { count -= 1 } },
                onIncrement: { count += 1 },
                onSubmit: { onGesture(.submitNumber(number: "\(count)")) }
            )
        }
    }
}

private struct LighthousePaintingCard: View {
    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let frame = Path(roundedRect: CGRect(x: 0, y: 0, width: w, height: h), cornerRadius: 12)
            context.fill(frame, with: .color(Color(hex: 0x8D6E63)))
            let sky = Path(roundedRect: CGRect(x: 8, y: 8, width: w - 16, height: h - 16), cornerRadius: 8)
            context.fill(sky, with: .color(Color(hex: 0xB3E5FC)))
            let sea = Path(CGRect(x: 8, y: h * 0.68, width: w - 16, height: h * 0.24))
            context.fill(sea, with: .color(Color(hex: 0x29B6F6)))
            let tower = Path(CGRect(x: w * 0.42, y: h * 0.28, width: w * 0.16, height: h * 0.44))
            context.fill(tower, with: .color(.white))
            context.stroke(tower, with: .color(MindTwistColors.inkDoodle), lineWidth: 2)
            context.fill(Path(ellipseIn: CGRect(x: w * 0.70, y: h * 0.16, width: 22, height: 22)), with: .color(MindTwistColors.sunnyYellow))
            context.stroke(frame, with: .color(MindTwistColors.inkDoodle), lineWidth: 2.5)
        }
        .frame(height: 170)
    }
}

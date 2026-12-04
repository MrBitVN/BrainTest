// Mirrors: DragDropHandler.kt, DragRevealHandler.kt, MergeHandler.kt, ColorMixHandler.kt, DragTextHandler.kt
import SwiftUI

final class DragDropHandler: InteractionHandler {
    private struct StepRule {
        let action: String
        let id: String?
        let item: String?
        let to: String?
        let showIds: [String]
        let hideIds: [String]
        let hideItemOnDrop: Bool
        let minDistance: CGFloat
    }

    private let puzzle: Puzzle
    private let initialObjects: [SceneObject]
    private var currentObjects: [SceneObject]
    private let homePositions: [String: (CGFloat, CGFloat)]
    private let steps: [StepRule]
    private var stepIndex = 0
    private var draggingId: String?

    private let draggableIds: Set<String>
    private let slideTargetId: String?
    private let slideThreshold: CGFloat
    private let targetZoneId: String
    private let targetItemId: String

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.initialObjects = SceneObject.fromAssets(puzzle.assets)
        self.currentObjects = self.initialObjects
        self.homePositions = Dictionary(uniqueKeysWithValues: initialObjects.map { ($0.id, ($0.x, $0.y)) })
        self.steps = Self.parseSteps(puzzle.params)
        self.draggableIds = Self.parseDraggableIds(puzzle: puzzle, objects: initialObjects)
        self.slideTargetId = puzzle.params["slideTarget"]?.stringValue
        self.slideThreshold = puzzle.params["slideThreshold"]?.floatValue ?? 0.30
        self.targetZoneId = puzzle.params["targetZone"]?.stringValue
            ?? puzzle.answer.objectValue?["to"]?.stringValue
            ?? ""
        self.targetItemId = puzzle.params["targetItem"]?.stringValue
            ?? puzzle.answer.stringValue
            ?? puzzle.answer.objectValue?["item"]?.stringValue
            ?? ""
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .dragStart(let id, _, _):
            draggingId = id
            return .progress(state: snapshot())
        case .dragMove(let id, let nx, let ny):
            updatePosition(id, nx: nx, ny: ny)
            return .progress(state: snapshot())
        case .dragEnd(let id, let nx, let ny):
            draggingId = nil
            return handleDrop(itemId: id, nx: nx, ny: ny)
        case .tap(let targetId):
            return handleTap(targetId)
        case .tapAt(let nx, let ny):
            if let hit = SceneObject.hitTest(currentObjects, nx: nx, ny: ny) {
                return handleTap(hit.id)
            }
            return .progress(state: snapshot())
        default:
            return .progress(state: snapshot())
        }
    }

    private func handleTap(_ targetId: String) -> PuzzleResult {
        guard !steps.isEmpty, stepIndex < steps.count else { return .progress(state: snapshot()) }
        let step = steps[stepIndex]
        if step.action == "tap" && step.id == targetId {
            applyVisibility(show: step.showIds, hide: step.hideIds)
            stepIndex += 1
            if stepIndex >= steps.count {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: snapshot())
        }
        return .wrong(reason: "Try another step first!")
    }

    private func handleDrop(itemId: String, nx: CGFloat, ny: CGFloat) -> PuzzleResult {
        if let slideId = slideTargetId, itemId == slideId {
            if nx <= slideThreshold {
                return .correct(message: puzzle.successMessage)
            }
            snapBack(itemId)
            return .progress(state: snapshot())
        }

        let dropTarget = DragEngine.findDropTarget(objects: currentObjects, draggedId: itemId, nx: nx, ny: ny)
        if !steps.isEmpty, stepIndex < steps.count {
            let step = steps[stepIndex]
            if step.action == "drag_away" && step.item == itemId {
                let home = homePositions[itemId] ?? (nx, ny)
                if DragEngine.distance(home.0, home.1, nx, ny) >= step.minDistance {
                    updatePosition(itemId, nx: nx, ny: ny)
                    applyVisibility(show: step.showIds, hide: step.hideIds)
                    stepIndex += 1
                    return stepIndex >= steps.count ? .correct(message: puzzle.successMessage) : .progress(state: snapshot())
                }
                snapBack(itemId)
                return .progress(state: snapshot())
            }
            if step.action == "drag" && step.item == itemId && dropTarget?.id == step.to {
                if step.hideItemOnDrop {
                    setVisibility(itemId, visible: false)
                } else if let dt = dropTarget {
                    updatePosition(itemId, nx: dt.x, ny: dt.y)
                }
                applyVisibility(show: step.showIds, hide: step.hideIds)
                stepIndex += 1
                return stepIndex >= steps.count ? .correct(message: puzzle.successMessage) : .progress(state: snapshot())
            }
            snapBack(itemId)
            return dropTarget != nil ? .wrong(reason: "Not right now!") : .progress(state: snapshot())
        }

        if let dt = dropTarget, itemId == targetItemId, dt.id == targetZoneId {
            updatePosition(itemId, nx: dt.x, ny: dt.y)
            return .correct(message: puzzle.successMessage)
        }

        snapBack(itemId)
        return dropTarget != nil ? .wrong(reason: "Wrong spot!") : .progress(state: snapshot())
    }

    private func updatePosition(_ id: String, nx: CGFloat, ny: CGFloat) {
        if let idx = currentObjects.firstIndex(where: { $0.id == id }) {
            let (cx, cy) = DragEngine.clampPosition(obj: currentObjects[idx], nx: nx, ny: ny)
            currentObjects[idx].x = cx
            currentObjects[idx].y = cy
        }
    }

    private func snapBack(_ id: String) {
        guard let home = homePositions[id], let idx = currentObjects.firstIndex(where: { $0.id == id }) else { return }
        currentObjects[idx].x = home.0
        currentObjects[idx].y = home.1
    }

    private func setVisibility(_ id: String, visible: Bool) {
        if let idx = currentObjects.firstIndex(where: { $0.id == id }) {
            currentObjects[idx].visible = visible
        }
    }

    private func applyVisibility(show: [String], hide: [String]) {
        show.forEach { setVisibility($0, visible: true) }
        hide.forEach { setVisibility($0, visible: false) }
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "draggingId": draggingId as Any, "stepIndex": stepIndex]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let dragging = progressState["draggingId"] as? String
        return AnyView(
            DraggableSceneLayerView(
                objects: objs,
                draggableIds: draggableIds,
                draggingId: dragging,
                onDragStart: { id, nx, ny in onGesture(.dragStart(itemId: id, nx: nx, ny: ny)) },
                onDragMove: { id, nx, ny in onGesture(.dragMove(itemId: id, nx: nx, ny: ny)) },
                onDragEnd: { id, nx, ny in onGesture(.dragEnd(itemId: id, nx: nx, ny: ny)) },
                onTap: { id, _, _ in onGesture(.tap(targetId: id)) }
            )
        )
    }

    private static func parseSteps(_ params: [String: JSONValue]) -> [StepRule] {
        guard let arr = params["steps"]?.arrayValue else { return [] }
        return arr.compactMap { el in
            guard let o = el.objectValue, let action = o["action"]?.stringValue else { return nil }
            return StepRule(
                action: action,
                id: o["id"]?.stringValue,
                item: o["item"]?.stringValue,
                to: o["to"]?.stringValue,
                showIds: o["show"]?.arrayValue?.compactMap { $0.stringValue } ?? [],
                hideIds: o["hide"]?.arrayValue?.compactMap { $0.stringValue } ?? [],
                hideItemOnDrop: o["hideItemOnDrop"]?.boolValue ?? false,
                minDistance: o["minDistance"]?.floatValue ?? 0.15
            )
        }
    }

    private static func parseDraggableIds(puzzle: Puzzle, objects: [SceneObject]) -> Set<String> {
        if let arr = puzzle.params["draggableIds"]?.arrayValue {
            let set = Set(arr.compactMap { $0.stringValue })
            if !set.isEmpty { return set }
        }
        return Set(objects.filter { $0.shape != "box" && $0.shape != "rect" }.map { $0.id })
    }
}

final class DragRevealHandler: InteractionHandler {
    private let puzzle: Puzzle
    private var currentObjects: [SceneObject]
    private let homePositions: [String: (CGFloat, CGFloat)]
    private let revealDistance: CGFloat
    private let autoWinOnReveal: Bool
    private let requireAllBlockers: Bool
    private let hideIdOnReveal: String?
    private let targetId: String
    private let draggableIds: Set<String>
    private var draggingId: String?

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        let objs = SceneObject.fromAssets(puzzle.assets)
        self.currentObjects = objs
        self.homePositions = Dictionary(uniqueKeysWithValues: objs.map { ($0.id, ($0.x, $0.y)) })
        self.revealDistance = puzzle.params["revealDistance"]?.floatValue ?? 0.14
        self.autoWinOnReveal = puzzle.params["autoWinOnReveal"]?.boolValue ?? false
        self.requireAllBlockers = puzzle.params["requireAllBlockers"]?.boolValue ?? false
        self.hideIdOnReveal = puzzle.params["hideOnReveal"]?.stringValue
        let target = puzzle.answer.stringValue ?? ""
        self.targetId = target
        if let arr = puzzle.params["blockerIds"]?.arrayValue {
            self.draggableIds = Set(arr.compactMap { $0.stringValue })
        } else {
            self.draggableIds = Set(objs.filter { $0.visible && $0.id != target }.map { $0.id })
        }
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
        case .dragStart(let id, _, _):
            draggingId = id
            return .progress(state: snapshot())
        case .dragMove(let id, let nx, let ny):
            if let idx = currentObjects.firstIndex(where: { $0.id == id }) {
                let (cx, cy) = DragEngine.clampPosition(obj: currentObjects[idx], nx: nx, ny: ny)
                currentObjects[idx].x = cx
                currentObjects[idx].y = cy
                checkReveal(blockerId: id, nx: cx, ny: cy)
            }
            return .progress(state: snapshot())
        case .dragEnd(let id, _, _):
            draggingId = nil
            if let obj = currentObjects.first(where: { $0.id == id }) {
                checkReveal(blockerId: id, nx: obj.x, ny: obj.y)
            }
            if autoWinOnReveal && currentObjects.contains(where: { $0.id == targetId && $0.visible }) {
                return .correct(message: puzzle.successMessage)
            }
            return .progress(state: snapshot())
        case .tap(let id):
            return handleTap(id)
        case .tapAt(let nx, let ny):
            if let hit = SceneObject.hitTest(currentObjects, nx: nx, ny: ny) {
                return handleTap(hit.id)
            }
            return .progress(state: snapshot())
        default:
            return .progress(state: snapshot())
        }
    }

    private func checkReveal(blockerId: String, nx: CGFloat, ny: CGFloat) {
        if requireAllBlockers {
            let allMoved = draggableIds.allSatisfy { id in
                guard let home = homePositions[id], let cur = currentObjects.first(where: { $0.id == id }) else { return true }
                return DragEngine.distance(home.0, home.1, cur.x, cur.y) >= revealDistance
            }
            if allMoved {
                for i in currentObjects.indices {
                    if !currentObjects[i].visible && currentObjects[i].revealedBy != nil {
                        currentObjects[i].visible = true
                    } else if let hideId = hideIdOnReveal, currentObjects[i].id == hideId {
                        currentObjects[i].visible = false
                    }
                }
            }
            return
        }
        guard let home = homePositions[blockerId] else { return }
        if DragEngine.distance(home.0, home.1, nx, ny) >= revealDistance {
            for i in currentObjects.indices {
                if !currentObjects[i].visible && currentObjects[i].revealedBy == blockerId {
                    currentObjects[i].visible = true
                } else if let hideId = hideIdOnReveal, currentObjects[i].id == hideId {
                    currentObjects[i].visible = false
                }
            }
        }
    }

    private func handleTap(_ tappedId: String) -> PuzzleResult {
        guard let obj = currentObjects.first(where: { $0.id == tappedId }), obj.visible else {
            return .progress(state: snapshot())
        }
        return tappedId == targetId ? .correct(message: puzzle.successMessage) : .wrong(reason: "Keep looking!")
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "draggingId": draggingId as Any]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let dragging = progressState["draggingId"] as? String
        return AnyView(
            DraggableSceneLayerView(
                objects: objs,
                draggableIds: draggableIds,
                draggingId: dragging,
                onDragStart: { id, nx, ny in onGesture(.dragStart(itemId: id, nx: nx, ny: ny)) },
                onDragMove: { id, nx, ny in onGesture(.dragMove(itemId: id, nx: nx, ny: ny)) },
                onDragEnd: { id, nx, ny in onGesture(.dragEnd(itemId: id, nx: nx, ny: ny)) },
                onTap: { id, _, _ in onGesture(.tap(targetId: id)) }
            )
        )
    }
}

final class MergeHandler: InteractionHandler {
    private struct Recipe {
        let a: String
        let b: String
        let resultId: String
        let label: String
        let shape: String
        let colorHex: String?
    }

    private let puzzle: Puzzle
    private var currentObjects: [SceneObject]
    private var homePositions: [String: (CGFloat, CGFloat)]
    private let recipes: [Recipe]
    private let answerId: String
    private var draggingId: String?

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        let objs = SceneObject.fromAssets(puzzle.assets)
        self.currentObjects = objs
        self.homePositions = Dictionary(uniqueKeysWithValues: objs.map { ($0.id, ($0.x, $0.y)) })
        self.answerId = puzzle.answer.stringValue ?? ""
        self.recipes = puzzle.params["recipes"]?.arrayValue?.compactMap { el in
            guard let o = el.objectValue,
                  let a = o["a"]?.stringValue,
                  let b = o["b"]?.stringValue,
                  let res = o["result"]?.stringValue else { return nil }
            return Recipe(
                a: a, b: b, resultId: res,
                label: o["label"]?.stringValue ?? res,
                shape: o["shape"]?.stringValue ?? "circle",
                colorHex: o["colorHex"]?.stringValue
            )
        } ?? []
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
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
        case .dragEnd(let id, let nx, let ny):
            draggingId = nil
            return handleMerge(itemId: id, nx: nx, ny: ny)
        default:
            return .progress(state: snapshot())
        }
    }

    private func handleMerge(itemId: String, nx: CGFloat, ny: CGFloat) -> PuzzleResult {
        guard let target = DragEngine.findDropTarget(objects: currentObjects, draggedId: itemId, nx: nx, ny: ny) else {
            snapBack(itemId)
            return .progress(state: snapshot())
        }
        guard let recipe = recipes.first(where: { ($0.a == itemId && $0.b == target.id) || ($0.b == itemId && $0.a == target.id) }) else {
            snapBack(itemId)
            return .wrong(reason: "Those two don't combine!")
        }
        setVisibility(itemId, visible: false)
        setVisibility(target.id, visible: false)
        if let idx = currentObjects.firstIndex(where: { $0.id == recipe.resultId }) {
            currentObjects[idx].x = target.x
            currentObjects[idx].y = target.y
            currentObjects[idx].visible = true
        } else {
            currentObjects.append(SceneObject(
                id: recipe.resultId, x: target.x, y: target.y,
                width: 0.24, height: 0.20, shape: recipe.shape,
                label: recipe.label, colorHex: recipe.colorHex,
                visible: true, enabled: true, zOrder: 0, revealedBy: nil
            ))
        }
        homePositions[recipe.resultId] = (target.x, target.y)
        if recipe.resultId == answerId {
            return .correct(message: puzzle.successMessage)
        }
        return .progress(state: snapshot())
    }

    private func snapBack(_ id: String) {
        guard let home = homePositions[id], let idx = currentObjects.firstIndex(where: { $0.id == id }) else { return }
        currentObjects[idx].x = home.0
        currentObjects[idx].y = home.1
    }

    private func setVisibility(_ id: String, visible: Bool) {
        if let idx = currentObjects.firstIndex(where: { $0.id == id }) {
            currentObjects[idx].visible = visible
        }
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "draggingId": draggingId as Any]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let dragging = progressState["draggingId"] as? String
        let draggables = Set(objs.filter { $0.visible }.map { $0.id })
        return AnyView(
            DraggableSceneLayerView(
                objects: objs,
                draggableIds: draggables,
                draggingId: dragging,
                onDragStart: { id, nx, ny in onGesture(.dragStart(itemId: id, nx: nx, ny: ny)) },
                onDragMove: { id, nx, ny in onGesture(.dragMove(itemId: id, nx: nx, ny: ny)) },
                onDragEnd: { id, nx, ny in onGesture(.dragEnd(itemId: id, nx: nx, ny: ny)) }
            )
        )
    }
}

final class ColorMixHandler: InteractionHandler {
    private let puzzle: Puzzle
    private var currentObjects: [SceneObject]
    private let homePositions: [String: (CGFloat, CGFloat)]
    private let expectedColor: String
    private var draggingId: String?

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        let objs = SceneObject.fromAssets(puzzle.assets)
        self.currentObjects = objs
        self.homePositions = Dictionary(uniqueKeysWithValues: objs.map { ($0.id, ($0.x, $0.y)) })
        self.expectedColor = (puzzle.answer.stringValue ?? "").lowercased()
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        switch event {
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
        case .dragEnd(let id, let nx, let ny):
            draggingId = nil
            return handleColorDrop(itemId: id, nx: nx, ny: ny)
        default:
            return .progress(state: snapshot())
        }
    }

    private func handleColorDrop(itemId: String, nx: CGFloat, ny: CGFloat) -> PuzzleResult {
        guard let target = DragEngine.findDropTarget(objects: currentObjects, draggedId: itemId, nx: nx, ny: ny) else {
            snapBack(itemId)
            return .progress(state: snapshot())
        }
        guard let mixed = mixColors(itemId, target.id) else {
            snapBack(itemId)
            return .wrong(reason: "Try mixing two different colors!")
        }
        if mixed.0 == expectedColor {
            if let i = currentObjects.firstIndex(where: { $0.id == itemId }) { currentObjects[i].visible = false }
            if let j = currentObjects.firstIndex(where: { $0.id == target.id }) {
                currentObjects[j].label = mixed.0.capitalized
                currentObjects[j].colorHex = mixed.1
            }
            return .correct(message: puzzle.successMessage)
        }
        snapBack(itemId)
        return .wrong(reason: "That makes \(mixed.0), not \(expectedColor)!")
    }

    private func mixColors(_ c1: String, _ c2: String) -> (String, String)? {
        let pair = Set([c1.lowercased(), c2.lowercased()])
        switch pair {
        case Set(["red", "blue"]): return ("purple", "#AB47BC")
        case Set(["blue", "yellow"]): return ("green", "#66BB6A")
        case Set(["red", "yellow"]): return ("orange", "#FFA726")
        case Set(["red", "white"]): return ("pink", "#F48FB1")
        case Set(["black", "white"]): return ("gray", "#90A4AE")
        default: return nil
        }
    }

    private func snapBack(_ id: String) {
        guard let home = homePositions[id], let idx = currentObjects.firstIndex(where: { $0.id == id }) else { return }
        currentObjects[idx].x = home.0
        currentObjects[idx].y = home.1
    }

    private func snapshot() -> [String: Any] {
        ["objects": currentObjects, "draggingId": draggingId as Any]
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        let objs = progressState["objects"] as? [SceneObject] ?? currentObjects
        let dragging = progressState["draggingId"] as? String
        let draggables = Set(objs.filter { $0.visible }.map { $0.id })
        return AnyView(
            DraggableSceneLayerView(
                objects: objs,
                draggableIds: draggables,
                draggingId: dragging,
                onDragStart: { id, nx, ny in onGesture(.dragStart(itemId: id, nx: nx, ny: ny)) },
                onDragMove: { id, nx, ny in onGesture(.dragMove(itemId: id, nx: nx, ny: ny)) },
                onDragEnd: { id, nx, ny in onGesture(.dragEnd(itemId: id, nx: nx, ny: ny)) }
            )
        )
    }
}

final class DragTextHandler: InteractionHandler {
    var handlesQuestionHeader: Bool { true }

    private let puzzle: Puzzle
    private let objects: [SceneObject]
    private let mode: String
    private let draggableWords: Set<String>
    private let effectWord: String
    private let effectTarget: String

    init(puzzle: Puzzle) {
        self.puzzle = puzzle
        self.objects = SceneObject.fromAssets(puzzle.assets)
        self.mode = puzzle.params["mode"]?.stringValue ?? "word_to_object"
        self.draggableWords = Set(puzzle.params["draggableWords"]?.arrayValue?.compactMap { $0.stringValue?.lowercased() } ?? [])
        self.effectWord = puzzle.params["effect"]?.objectValue?["word"]?.stringValue ?? ""
        self.effectTarget = puzzle.params["effect"]?.objectValue?["target"]?.stringValue
            ?? puzzle.answer.stringValue
            ?? ""
    }

    private func matchesTarget(_ id: String) -> Bool {
        if effectTarget.hasSuffix("*") {
            return id.lowercased().hasPrefix(String(effectTarget.dropLast()).lowercased())
        }
        return id.caseInsensitiveCompare(effectTarget) == .orderedSame
    }

    func onGesture(_ event: GestureEvent) -> PuzzleResult {
        if mode == "object_to_word" {
            if case .dragTextDrop(let word, _, _) = event {
                return matchesTarget(word.trimmingCharacters(in: .whitespaces))
                    ? .correct(message: puzzle.successMessage)
                    : .wrong(reason: "Feed the cat with the right food!")
            }
            return .progress()
        }

        guard case .dragTextDrop(let word, let nx, let ny) = event else { return .progress() }
        guard let hit = SceneObject.hitTest(objects, nx: nx, ny: ny) else { return .progress() }
        let clean = word.trimmingCharacters(in: CharacterSet.whitespacesAndNewlines.union(.punctuationCharacters))
        if clean.caseInsensitiveCompare(effectWord) == .orderedSame && matchesTarget(hit.id) {
            return .correct(message: puzzle.successMessage)
        }
        return .wrong(reason: "That word doesn't do anything there!")
    }

    @MainActor
    func renderScene(puzzle: Puzzle, progressState: [String: Any], onGesture: @escaping (GestureEvent) -> Void) -> AnyView {
        AnyView(
            DragTextSceneView(
                puzzle: puzzle,
                objects: objects,
                mode: mode,
                draggableWords: draggableWords,
                onGesture: onGesture
            )
        )
    }
}

private struct DragTextSceneView: View {
    let puzzle: Puzzle
    let objects: [SceneObject]
    let mode: String
    let draggableWords: Set<String>
    let onGesture: (GestureEvent) -> Void

    @State private var draggedWord: String? = nil
    @State private var dragLocation: CGPoint = .zero
    @State private var sceneFrame: CGRect = .zero

    var body: some View {
        let tokens = puzzle.question.split(separator: " ").map(String.init)
        ZStack {
            VStack(spacing: 12) {
                // Question header with draggable word chips
                HStack(spacing: 6) {
                    ForEach(Array(tokens.enumerated()), id: \.offset) { _, token in
                        let clean = token.trimmingCharacters(in: .punctuationCharacters).lowercased()
                        let isChip = (mode != "object_to_word") && draggableWords.contains(clean)
                        if isChip {
                            Text(token)
                                .font(MindTwistFonts.body(20, weight: .bold))
                                .foregroundColor(MindTwistColors.inkDark)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(MindTwistColors.twistOrange.opacity(0.2))
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                                .overlay(RoundedRectangle(cornerRadius: 8).stroke(MindTwistColors.twistOrange, lineWidth: 1.5))
                                .gesture(
                                    DragGesture(coordinateSpace: .named("drag_text_root"))
                                        .onChanged { val in
                                            draggedWord = token
                                            dragLocation = val.location
                                        }
                                        .onEnded { val in
                                            let nx = min(max((val.location.x - sceneFrame.minX) / max(sceneFrame.width, 1), 0), 1)
                                            let ny = min(max((val.location.y - sceneFrame.minY) / max(sceneFrame.height, 1), 0), 1)
                                            let w = draggedWord ?? token
                                            draggedWord = nil
                                            onGesture(.dragTextDrop(word: w, nx: nx, ny: ny))
                                        }
                                )
                        } else {
                            Text(token)
                                .font(MindTwistFonts.body(20, weight: .bold))
                                .foregroundColor(MindTwistColors.inkDark)
                        }
                    }
                }
                .padding(12)
                .frame(maxWidth: .infinity)
                .background(MindTwistColors.sunnyYellow.opacity(0.24))
                .clipShape(RoundedRectangle(cornerRadius: 18))

                GeometryReader { geo in
                    Group {
                        if mode == "object_to_word" {
                            DraggableSceneLayerView(
                                objects: objects,
                                draggableIds: Set(objects.map { $0.id }),
                                onDragStart: { _, _, _ in },
                                onDragMove: { _, _, _ in },
                                onDragEnd: { id, nx, ny in
                                    if ny <= 0.16 {
                                        onGesture(.dragTextDrop(word: id, nx: nx, ny: ny))
                                    }
                                }
                            )
                        } else {
                            SceneObjectLayerView(objects: objects)
                        }
                    }
                    .onAppear { sceneFrame = geo.frame(in: .named("drag_text_root")) }
                    .onChange(of: geo.size) { _ in sceneFrame = geo.frame(in: .named("drag_text_root")) }
                }
            }

            if let word = draggedWord {
                Text(word)
                    .font(MindTwistFonts.heading(18))
                    .foregroundColor(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(MindTwistColors.twistOrange)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                    .position(dragLocation)
            }
        }
        .coordinateSpace(name: "drag_text_root")
    }
}

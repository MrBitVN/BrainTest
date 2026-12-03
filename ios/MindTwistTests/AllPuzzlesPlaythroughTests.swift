// Mirrors: app/src/test/java/com/mindtwist/game/All69PuzzlesPlaythroughTest.kt
import XCTest
@testable import MindTwist

final class AllPuzzlesPlaythroughTests: XCTestCase {
    func testAll60PuzzlesLoadAndSolveEndToEnd() throws {
        let repo = PuzzleRepository(bundle: Bundle(for: AllPuzzlesPlaythroughTests.self))
        let puzzles: [Puzzle]
        if let loaded = try? repo.getPuzzles() {
            puzzles = loaded
        } else {
            puzzles = try PuzzleRepository(bundle: .main).getPuzzles()
        }

        XCTAssertEqual(puzzles.count, 60)
        let registry = HandlerRegistry()

        for puzzle in puzzles {
            let result = solve(puzzle: puzzle, registry: registry)
            if case .correct = result {
                continue
            } else {
                XCTFail("Puzzle \(puzzle.id) (\(puzzle.type.rawValue)) failed to solve: \(result)")
            }
        }
    }

    private func solve(puzzle: Puzzle, registry: HandlerRegistry) -> PuzzleResult {
        let handler = registry.createHandler(for: puzzle)
        let objs = SceneObject.fromAssets(puzzle.assets)

        switch puzzle.type {
        case .choice:
            return handler.onGesture(.selectOption(option: puzzle.answer.stringValue ?? ""))
        case .inputNumber:
            return handler.onGesture(.submitNumber(number: puzzle.answer.stringValue ?? ""))
        case .inputText:
            let ans = puzzle.answer.stringValue ?? puzzle.answer.arrayValue?.first?.stringValue ?? ""
            return handler.onGesture(.submitText(text: ans))
        case .tap:
            return handler.onGesture(.tap(targetId: puzzle.answer.stringValue ?? ""))
        case .multiTap:
            let target = puzzle.answer.stringValue ?? ""
            let taps = puzzle.params["taps"]?.intValue ?? 5
            var res: PuzzleResult = .progress()
            for _ in 0..<taps { res = handler.onGesture(.tap(targetId: target)) }
            return res
        case .orderedTap, .memorySequence:
            let order = puzzle.params["order"]?.arrayValue?.compactMap { $0.stringValue } ?? []
            var res: PuzzleResult = .progress()
            for id in order { res = handler.onGesture(.tap(targetId: id)) }
            return res
        case .longPress:
            let target = puzzle.answer.stringValue ?? ""
            let ms = Int64(puzzle.params["holdMs"]?.intValue ?? 1500)
            _ = handler.onGesture(.longPressStart(targetId: target))
            return handler.onGesture(.longPressTick(targetId: target, elapsedMs: ms))
        case .noAnswer:
            return handler.onGesture(.tap(targetId: NoAnswerHandler.noDifferencesId))
        case .dragDrop:
            if let slide = puzzle.params["slideTarget"]?.stringValue {
                return handler.onGesture(.dragEnd(itemId: slide, nx: 0.1, ny: 0.5))
            }
            if let steps = puzzle.params["steps"]?.arrayValue {
                var res: PuzzleResult = .progress()
                for s in steps {
                    guard let o = s.objectValue, let action = o["action"]?.stringValue else { continue }
                    if action == "tap", let id = o["id"]?.stringValue {
                        res = handler.onGesture(.tap(targetId: id))
                    } else if action == "drag_away", let item = o["item"]?.stringValue {
                        res = handler.onGesture(.dragEnd(itemId: item, nx: 0.1, ny: 0.1))
                    } else if action == "drag", let item = o["item"]?.stringValue, let toId = o["to"]?.stringValue,
                              let toObj = objs.first(where: { $0.id == toId }) {
                        res = handler.onGesture(.dragEnd(itemId: item, nx: toObj.x, ny: toObj.y))
                    }
                }
                return res
            }
            let item = puzzle.params["targetItem"]?.stringValue ?? ""
            let zoneId = puzzle.params["targetZone"]?.stringValue ?? ""
            let zone = objs.first { $0.id == zoneId }
            return handler.onGesture(.dragEnd(itemId: item, nx: zone?.x ?? 0.5, ny: zone?.y ?? 0.5))
        case .dragReveal:
            let target = puzzle.answer.stringValue ?? ""
            let requireAll = puzzle.params["requireAllBlockers"]?.boolValue ?? false
            let blockers = puzzle.params["blockerIds"]?.arrayValue?.compactMap { $0.stringValue } ?? []
            var endRes: PuzzleResult = .progress()
            if requireAll && !blockers.isEmpty {
                for b in blockers {
                    _ = handler.onGesture(.dragMove(itemId: b, nx: 0.9, ny: 0.9))
                    endRes = handler.onGesture(.dragEnd(itemId: b, nx: 0.9, ny: 0.9))
                }
            } else if let tObj = objs.first(where: { $0.id == target }), let b = tObj.revealedBy {
                _ = handler.onGesture(.dragMove(itemId: b, nx: 0.9, ny: 0.9))
                endRes = handler.onGesture(.dragEnd(itemId: b, nx: 0.9, ny: 0.9))
            }
            let autoWin = puzzle.params["autoWinOnReveal"]?.boolValue ?? false
            return autoWin ? endRes : handler.onGesture(.tap(targetId: target))
        case .merge:
            let first = objs[0]
            let second = objs[1]
            var res = handler.onGesture(.dragEnd(itemId: first.id, nx: second.x, ny: second.y))
            if case .correct = res { return res }
            if objs.count >= 3 {
                res = handler.onGesture(.dragEnd(itemId: objs[2].id, nx: second.x, ny: second.y))
            }
            return res
        case .dragText:
            let mode = puzzle.params["mode"]?.stringValue ?? "word_to_object"
            let word = puzzle.params["effect"]?.objectValue?["word"]?.stringValue ?? ""
            let pattern = puzzle.params["effect"]?.objectValue?["target"]?.stringValue ?? ""
            if mode == "object_to_word" {
                let sample = pattern.hasSuffix("*") ? String(pattern.dropLast()) + "_1" : pattern
                return handler.onGesture(.dragTextDrop(word: sample, nx: 0.5, ny: 0.0))
            }
            let tObj = objs.first { pattern.hasSuffix("*") ? $0.id.hasPrefix(String(pattern.dropLast())) : $0.id == pattern }
            return handler.onGesture(.dragTextDrop(word: word, nx: tObj?.x ?? 0.5, ny: tObj?.y ?? 0.5))
        case .colorMix:
            let a = puzzle.params["mixA"]?.stringValue ?? (puzzle.answer.stringValue?.lowercased() == "green" ? "yellow" : "red")
            let b = puzzle.params["mixB"]?.stringValue ?? "blue"
            let bObj = objs.first { $0.id == b }
            return handler.onGesture(.dragEnd(itemId: a, nx: bObj?.x ?? 0.5, ny: bObj?.y ?? 0.5))
        case .darkness:
            let target = puzzle.answer.stringValue ?? ""
            let tObj = objs.first { $0.id == target }
            _ = handler.onGesture(.lightMove(nx: tObj?.x ?? 0.5, ny: tObj?.y ?? 0.5))
            return handler.onGesture(.tapAt(nx: tObj?.x ?? 0.5, ny: tObj?.y ?? 0.5))
        case .twoFinger:
            let mode = puzzle.params["mode"]?.stringValue ?? "spread"
            return handler.onGesture(.twoFingerZoom(scale: mode == "pinch" ? 0.5 : 2.0))
        case .shake:
            return handler.onGesture(.tap(targetId: ShakeHandler.fallbackShakeId))
        case .tiltFlip:
            return handler.onGesture(.tap(targetId: TiltFlipHandler.fallbackTiltId))
        case .realtimeCatch:
            let count = puzzle.params["targetCount"]?.intValue ?? 5
            var res: PuzzleResult = .progress()
            for _ in 0..<count { res = handler.onGesture(.tap(targetId: "apple")) }
            return res
        case .timerTrap:
            let timerId = puzzle.params["timerId"]?.stringValue ?? "timer"
            _ = handler.onGesture(.tap(targetId: timerId))
            return handler.onGesture(.tap(targetId: puzzle.answer.stringValue ?? ""))
        }
    }
}

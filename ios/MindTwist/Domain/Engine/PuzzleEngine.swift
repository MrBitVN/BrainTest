// Mirrors: app/src/main/java/com/mindtwist/game/domain/engine/{GestureEvent.kt,PuzzleResult.kt,InteractionHandler.kt,HandlerRegistry.kt}
import Foundation
import SwiftUI

enum GestureEvent {
    case tap(targetId: String)
    case tapAt(nx: CGFloat, ny: CGFloat)
    case selectOption(option: String)
    case submitText(text: String)
    case submitNumber(number: String)
    case longPressStart(targetId: String)
    case longPressTick(targetId: String, elapsedMs: Int64)
    case longPressCancel(targetId: String)
    case dragStart(itemId: String, nx: CGFloat, ny: CGFloat)
    case dragMove(itemId: String, nx: CGFloat, ny: CGFloat)
    case dragEnd(itemId: String, nx: CGFloat, ny: CGFloat)
    case dragTextDrop(word: String, nx: CGFloat, ny: CGFloat)
    case lightMove(nx: CGFloat, ny: CGFloat)
    case twoFingerZoom(scale: CGFloat)
    case shakeDetected(magnitude: Float)
    case tiltChanged(x: Float, y: Float, z: Float)
    case basketMove(nx: CGFloat)
    case frameTick(dtSec: Float)
}

enum PuzzleResult {
    case progress(state: [String: Any] = [:])
    case wrong(reason: String)
    case correct(message: String)
}

protocol InteractionHandler: AnyObject {
    var handlesQuestionHeader: Bool { get }
    func onGesture(_ event: GestureEvent) -> PuzzleResult
    @MainActor func renderScene(
        puzzle: Puzzle,
        progressState: [String: Any],
        onGesture: @escaping (GestureEvent) -> Void
    ) -> AnyView
}

extension InteractionHandler {
    var handlesQuestionHeader: Bool { false }
}

final class HandlerRegistry {
    func createHandler(for puzzle: Puzzle) -> InteractionHandler {
        switch puzzle.type {
        case .choice: return ChoiceHandler(puzzle: puzzle)
        case .tap: return TapHandler(puzzle: puzzle)
        case .multiTap: return MultiTapHandler(puzzle: puzzle)
        case .orderedTap: return OrderedTapHandler(puzzle: puzzle)
        case .inputNumber: return InputNumberHandler(puzzle: puzzle)
        case .inputText: return InputTextHandler(puzzle: puzzle)
        case .longPress: return LongPressHandler(puzzle: puzzle)
        case .dragDrop: return DragDropHandler(puzzle: puzzle)
        case .dragReveal: return DragRevealHandler(puzzle: puzzle)
        case .merge: return MergeHandler(puzzle: puzzle)
        case .dragText: return DragTextHandler(puzzle: puzzle)
        case .colorMix: return ColorMixHandler(puzzle: puzzle)
        case .darkness: return DarknessHandler(puzzle: puzzle)
        case .twoFinger: return TwoFingerHandler(puzzle: puzzle)
        case .shake: return ShakeHandler(puzzle: puzzle)
        case .tiltFlip: return TiltFlipHandler(puzzle: puzzle)
        case .realtimeCatch: return RealtimeCatchHandler(puzzle: puzzle)
        case .memorySequence: return MemorySequenceHandler(puzzle: puzzle)
        case .timerTrap: return TimerTrapHandler(puzzle: puzzle)
        case .noAnswer: return NoAnswerHandler(puzzle: puzzle)
        }
    }
}

// Mirrors: app/src/main/java/com/mindtwist/game/data/model/{PuzzleType.kt,TrickType.kt}
import Foundation

enum PuzzleType: String, Codable, CaseIterable {
    case choice = "CHOICE"
    case inputText = "INPUT_TEXT"
    case inputNumber = "INPUT_NUMBER"
    case tap = "TAP"
    case multiTap = "MULTI_TAP"
    case orderedTap = "ORDERED_TAP"
    case longPress = "LONG_PRESS"
    case dragDrop = "DRAG_DROP"
    case dragReveal = "DRAG_REVEAL"
    case merge = "MERGE"
    case dragText = "DRAG_TEXT"
    case colorMix = "COLOR_MIX"
    case darkness = "DARKNESS"
    case twoFinger = "TWO_FINGER"
    case shake = "SHAKE"
    case tiltFlip = "TILT_FLIP"
    case realtimeCatch = "REALTIME_CATCH"
    case memorySequence = "MEMORY_SEQUENCE"
    case timerTrap = "TIMER_TRAP"
    case noAnswer = "NO_ANSWER"
}

enum TrickType: String, Codable, CaseIterable {
    case wordplay = "WORDPLAY"
    case textAsObject = "TEXT_AS_OBJECT"
    case sensor = "SENSOR"
    case misdirection = "MISDIRECTION"
    case memory = "MEMORY"
    case realtime = "REALTIME"
    case gesture = "GESTURE"
}

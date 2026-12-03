// Mirrors: app/src/main/java/com/mindtwist/game/data/model/Puzzle.kt
import Foundation

struct Puzzle: Codable, Identifiable, Equatable {
    let id: Int
    let type: PuzzleType
    let trickType: TrickType
    let question: String
    let options: [String]
    let answer: JSONValue
    let hint1: String
    let hint2: String
    let successMessage: String
    let assets: [String: JSONValue]
    let params: [String: JSONValue]

    init(
        id: Int,
        type: PuzzleType,
        trickType: TrickType,
        question: String,
        options: [String] = [],
        answer: JSONValue,
        hint1: String,
        hint2: String,
        successMessage: String,
        assets: [String: JSONValue] = [:],
        params: [String: JSONValue] = [:]
    ) {
        self.id = id
        self.type = type
        self.trickType = trickType
        self.question = question
        self.options = options
        self.answer = answer
        self.hint1 = hint1
        self.hint2 = hint2
        self.successMessage = successMessage
        self.assets = assets
        self.params = params
    }
}

// Mirrors: app/src/main/java/com/mindtwist/game/data/repository/PuzzleRepository.kt
import Foundation

enum PuzzleRepositoryError: Error, LocalizedError {
    case missingResource
    case emptyPuzzles
    case invalidId(Int)
    case duplicateId(Int)
    case blankQuestion(Int)
    case emptyAnswer(Int)

    var errorDescription: String? {
        switch self {
        case .missingResource: return "puzzles_en.json not found in bundle."
        case .emptyPuzzles: return "puzzles_en.json must contain at least one puzzle."
        case .invalidId(let id): return "Puzzle id must be positive, got \(id)."
        case .duplicateId(let id): return "Duplicate puzzle id detected: \(id)."
        case .blankQuestion(let id): return "Puzzle \(id) has a blank question."
        case .emptyAnswer(let id): return "Puzzle \(id) has an empty answer."
        }
    }
}

final class PuzzleRepository {
    private let jsonDataProvider: () throws -> Data
    private var cachedPuzzles: [Puzzle]?

    init(jsonDataProvider: @escaping () throws -> Data) {
        self.jsonDataProvider = jsonDataProvider
    }

    convenience init(bundle: Bundle = .main) {
        self.init {
            guard let url = bundle.url(forResource: "puzzles_en", withExtension: "json") else {
                throw PuzzleRepositoryError.missingResource
            }
            return try Data(contentsOf: url)
        }
    }

    func getPuzzles() throws -> [Puzzle] {
        if let cached = cachedPuzzles { return cached }
        let data = try jsonDataProvider()
        let parsed = try parseAndValidate(data)
        cachedPuzzles = parsed
        return parsed
    }

    func getPuzzle(byId id: Int) throws -> Puzzle? {
        try getPuzzles().first { $0.id == id }
    }

    func parseAndValidate(_ data: Data) throws -> [Puzzle] {
        let puzzles = try JSONDecoder().decode([Puzzle].self, from: data)
        guard !puzzles.isEmpty else { throw PuzzleRepositoryError.emptyPuzzles }

        var seen = Set<Int>()
        for puzzle in puzzles {
            guard puzzle.id > 0 else { throw PuzzleRepositoryError.invalidId(puzzle.id) }
            guard seen.insert(puzzle.id).inserted else { throw PuzzleRepositoryError.duplicateId(puzzle.id) }
            guard !puzzle.question.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                throw PuzzleRepositoryError.blankQuestion(puzzle.id)
            }
            guard !puzzle.answer.isEmptyValue else { throw PuzzleRepositoryError.emptyAnswer(puzzle.id) }
        }
        return puzzles.sorted { $0.id < $1.id }
    }
}

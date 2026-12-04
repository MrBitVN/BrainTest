// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/levels/LevelSelectScreen.kt
import SwiftUI

struct LevelSelectView: View {
    let puzzles: [Puzzle]
    @ObservedObject var progressRepository: UserDefaultsProgressRepository
    let onSelectLevel: (Int) -> Void
    let onBack: () -> Void

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 10), count: 4)

    var body: some View {
        let progress = progressRepository.progress
        NotebookPageContainer {
            VStack(spacing: 12) {
                HStack {
                    Button(action: onBack) {
                        Image(systemName: "arrow.left")
                            .font(.system(size: 20, weight: .bold))
                            .foregroundColor(MindTwistColors.inkDark)
                            .frame(width: 48, height: 48)
                            .background(MindTwistColors.sunnyYellow)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                    }
                    Spacer()
                    Text("LEVELS")
                        .font(MindTwistFonts.heading(24))
                        .foregroundColor(MindTwistColors.inkDark)
                    Spacer()
                    Text("\(progress.solvedLevelIds.count)/\(puzzles.count)")
                        .font(MindTwistFonts.heading(15))
                        .foregroundColor(MindTwistColors.inkDark)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .background(Color.white)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
                }
                .padding(.horizontal, 12)

                NotebookHeaderDivider()

                ScrollView {
                    LazyVGrid(columns: columns, spacing: 10) {
                        ForEach(puzzles) { puzzle in
                            let unlocked = progress.isLevelUnlocked(puzzle.id)
                            let solved = progress.solvedLevelIds.contains(puzzle.id)
                            let isCurrent = puzzle.id == progress.currentLevelId

                            let bg: Color = solved
                                ? MindTwistColors.limeGreenButton
                                : (isCurrent ? MindTwistColors.sunnyYellow : .white)

                            Button {
                                if unlocked { onSelectLevel(puzzle.id) }
                            } label: {
                                ZStack(alignment: .bottomTrailing) {
                                    Text("\(puzzle.id)")
                                        .font(MindTwistFonts.heading(22))
                                        .foregroundColor(unlocked ? MindTwistColors.inkDark : .gray)
                                        .frame(maxWidth: .infinity)
                                        .aspectRatio(1, contentMode: .fit)
                                        .background(bg)
                                        .clipShape(RoundedRectangle(cornerRadius: 16))
                                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(MindTwistColors.inkDark, lineWidth: 2.2))

                                    if solved {
                                        Image(systemName: "checkmark.circle.fill")
                                            .foregroundColor(MindTwistColors.mintGreen)
                                            .background(Circle().fill(Color.white))
                                            .offset(x: 4, y: 4)
                                    } else if !unlocked {
                                        Image(systemName: "lock.fill")
                                            .font(.system(size: 13))
                                            .foregroundColor(MindTwistColors.inkDark)
                                            .padding(4)
                                            .background(Color.white)
                                            .clipShape(Circle())
                                            .offset(x: 4, y: 4)
                                    }
                                }
                            }
                            .disabled(!unlocked)
                        }
                    }
                    .padding(14)
                }
            }
        }
        .navigationBarHidden(true)
    }
}

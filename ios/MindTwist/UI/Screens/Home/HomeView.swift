// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/home/HomeScreen.kt
import SwiftUI

struct HomeView: View {
    @ObservedObject var progressRepository: UserDefaultsProgressRepository
    let onPlayClick: () -> Void
    let onLevelsClick: () -> Void
    let onSettingsClick: () -> Void

    var body: some View {
        let currentLevelId = progressRepository.progress.currentLevelId
        let bulbs = progressRepository.progress.bulbs
        NotebookPageContainer {
            VStack(spacing: 16) {
                // Top Bar: Settings, Levels, Bulbs
                HStack {
                    HStack(spacing: 10) {
                        Button(action: onSettingsClick) {
                            Image(systemName: "gearshape.fill")
                                .font(.system(size: 20, weight: .bold))
                                .foregroundColor(MindTwistColors.inkDark)
                                .frame(width: 48, height: 48)
                                .background(MindTwistColors.sunnyYellow)
                                .clipShape(Circle())
                                .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                        }

                        Button(action: onLevelsClick) {
                            Image(systemName: "line.3.horizontal")
                                .font(.system(size: 20, weight: .bold))
                                .foregroundColor(MindTwistColors.inkDark)
                                .frame(width: 48, height: 48)
                                .background(MindTwistColors.sunnyYellow)
                                .clipShape(Circle())
                                .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                        }
                    }

                    Spacer()

                    HStack(spacing: 6) {
                        Text("\(bulbs)")
                            .font(MindTwistFonts.heading(17))
                            .foregroundColor(MindTwistColors.inkDark)
                        LightBulbIconView()
                            .frame(width: 22, height: 22)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 8)
                    .background(Color.white)
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                }
                .padding(.horizontal, 12)

                NotebookHeaderDivider()

                Spacer()

                Text("Mind Twist")
                    .font(MindTwistFonts.heading(42))
                    .foregroundColor(MindTwistColors.inkDark)

                Text("Tricky Brain Puzzles")
                    .font(MindTwistFonts.body(20, weight: .bold))
                    .foregroundColor(MindTwistColors.twistOrange)

                BrainMascotView()
                    .frame(width: 150, height: 150)
                    .padding(.vertical, 8)

                Button(action: onPlayClick) {
                    Text("LEVEL \(currentLevelId)")
                        .font(MindTwistFonts.heading(28))
                        .foregroundColor(MindTwistColors.inkDark)
                        .frame(maxWidth: 260, minHeight: 64)
                        .background(MindTwistColors.limeGreenButton)
                        .clipShape(RoundedRectangle(cornerRadius: 28))
                        .overlay(RoundedRectangle(cornerRadius: 28).stroke(MindTwistColors.inkDark, lineWidth: 3))
                        .shadow(color: .black.opacity(0.14), radius: 6, y: 4)
                }

                Spacer()
            }
            .padding(.vertical, 6)
        }
    }
}

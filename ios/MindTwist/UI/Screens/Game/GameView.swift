// Mirrors: app/src/main/java/com/mindtwist/game/ui/screens/game/GameScreen.kt
import SwiftUI

struct GameView: View {
    @StateObject var viewModel: GameViewModel
    let onNavigateHome: () -> Void
    let onNavigateLevels: () -> Void
    let onNavigateSettings: () -> Void
    let onNavigateStore: () -> Void

    @StateObject private var motionManager = MotionSensorManager()

    var body: some View {
        NotebookPageContainer {
            if viewModel.uiState.isLoading {
                ProgressView("Loading...")
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if let puzzle = viewModel.uiState.puzzle {
                ZStack {
                    VStack(spacing: 8) {
                        // Top Bar
                        HStack {
                            HStack(spacing: 8) {
                                Button(action: onNavigateSettings) {
                                    Image(systemName: "gearshape.fill")
                                        .font(.system(size: 18, weight: .bold))
                                        .foregroundColor(MindTwistColors.inkDark)
                                        .frame(width: 44, height: 44)
                                        .background(MindTwistColors.sunnyYellow)
                                        .clipShape(Circle())
                                        .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2))
                                }
                                Button(action: onNavigateLevels) {
                                    Image(systemName: "line.3.horizontal")
                                        .font(.system(size: 18, weight: .bold))
                                        .foregroundColor(MindTwistColors.inkDark)
                                        .frame(width: 44, height: 44)
                                        .background(MindTwistColors.sunnyYellow)
                                        .clipShape(Circle())
                                        .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2))
                                }
                            }

                            Spacer()

                            Text("LEVEL \(puzzle.id)")
                                .font(MindTwistFonts.heading(22))
                                .foregroundColor(MindTwistColors.inkDark)

                            Spacer()

                            Button {
                                viewModel.setHintDialogVisible(true)
                            } label: {
                                HStack(spacing: 5) {
                                    Text("\(viewModel.uiState.bulbs)")
                                        .font(MindTwistFonts.heading(16))
                                        .foregroundColor(MindTwistColors.inkDark)
                                    LightBulbIconView()
                                        .frame(width: 20, height: 20)
                                }
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(Color.white)
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
                            }
                        }
                        .padding(.horizontal, 12)

                        NotebookHeaderDivider()

                        // Question Header
                        if viewModel.activeHandler?.handlesQuestionHeader != true {
                            Text(puzzle.question)
                                .font(MindTwistFonts.body(22, weight: .bold))
                                .foregroundColor(MindTwistColors.inkDark)
                                .multilineTextAlignment(.center)
                                .padding(.horizontal, 12)
                        }

                        if let wrong = viewModel.uiState.wrongMessage {
                            Text(wrong)
                                .font(MindTwistFonts.body(16, weight: .bold))
                                .foregroundColor(.red)
                                .multilineTextAlignment(.center)
                        }

                        // Play Area (~70%)
                        if let handler = viewModel.activeHandler {
                            handler.renderScene(
                                puzzle: puzzle,
                                progressState: viewModel.uiState.progressState,
                                onGesture: { viewModel.onGesture($0) }
                            )
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                        }

                        // Bottom Bar: Hint, Restart, Levels, Watch Ad
                        HStack(spacing: 14) {
                            Button {
                                viewModel.setHintDialogVisible(true)
                            } label: {
                                Image(systemName: "magnifyingglass")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(MindTwistColors.inkDark)
                                    .frame(width: 50, height: 50)
                                    .background(Color(hex: 0xB3E5FC))
                                    .clipShape(Circle())
                                    .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                            }

                            Button(action: viewModel.restartLevel) {
                                Image(systemName: "arrow.counterclockwise")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(MindTwistColors.inkDark)
                                    .frame(width: 50, height: 50)
                                    .background(Color.white)
                                    .clipShape(Circle())
                                    .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                            }

                            Button(action: onNavigateLevels) {
                                Image(systemName: "calendar")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(MindTwistColors.inkDark)
                                    .frame(width: 50, height: 50)
                                    .background(Color(hex: 0xE1BEE7))
                                    .clipShape(Circle())
                                    .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                            }

                            Button(action: viewModel.watchRewardedAdForBulb) {
                                Image(systemName: "play.rectangle.fill")
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(MindTwistColors.inkDark)
                                    .frame(width: 50, height: 50)
                                    .background(MindTwistColors.sunnyYellow)
                                    .clipShape(Circle())
                                    .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 2.2))
                            }
                        }
                        .padding(.bottom, 6)
                    }

                    if viewModel.uiState.isSolved && !viewModel.uiState.showVictoryOverlay {
                        GreenCheckPopOverlay()
                    }

                    if viewModel.uiState.showVictoryOverlay {
                        VictoryScreenOverlay(
                            levelId: puzzle.id,
                            punchline: viewModel.uiState.successMessage,
                            onNextClick: viewModel.nextLevel,
                            onWatchAdClick: viewModel.watchRewardedAdForBulb
                        )
                    }
                }
                .sheet(isPresented: Binding(
                    get: { viewModel.uiState.showHintDialog },
                    set: { viewModel.setHintDialogVisible($0) }
                )) {
                    HintSheetView(
                        puzzle: puzzle,
                        hintTier: viewModel.uiState.hintTier,
                        bulbs: viewModel.uiState.bulbs,
                        statusMessage: viewModel.uiState.hintStatusMessage,
                        onUnlockHint1: { viewModel.unlockHint(tier: 1) },
                        onUnlockHint2: { viewModel.unlockHint(tier: 2) },
                        onSkipLevel: viewModel.skipCurrentLevel,
                        onWatchAd: viewModel.watchRewardedAdForBulb,
                        onOpenStore: {
                            viewModel.setHintDialogVisible(false)
                            onNavigateStore()
                        }
                    )
                    .presentationDetents([.medium])
                }
                .alert("Congratulations!", isPresented: .constant(viewModel.uiState.isCampaignComplete)) {
                    Button("Back to Home", action: onNavigateHome)
                } message: {
                    Text("You solved all \(viewModel.uiState.totalLevels) levels of Mind Twist!")
                }
                .onAppear {
                    if puzzle.type == .shake || puzzle.type == .tiltFlip {
                        motionManager.onShake = { viewModel.onGesture(.shakeDetected(magnitude: 2.5)) }
                        motionManager.onTiltFlip = { x, y, z in
                            viewModel.onGesture(.tiltChanged(x: Float(x), y: Float(y), z: Float(z)))
                        }
                        motionManager.start()
                    }
                }
                .onDisappear { motionManager.stop() }
            }
        }
        .navigationBarHidden(true)
    }
}

private struct HintSheetView: View {
    let puzzle: Puzzle
    let hintTier: Int
    let bulbs: Int
    let statusMessage: String?
    let onUnlockHint1: () -> Void
    let onUnlockHint2: () -> Void
    let onSkipLevel: () -> Void
    let onWatchAd: () -> Void
    let onOpenStore: () -> Void

    var body: some View {
        VStack(spacing: 14) {
            Text("Hints (Bulbs: \(bulbs))")
                .font(MindTwistFonts.heading(22))
                .foregroundColor(MindTwistColors.inkDark)

            if let msg = statusMessage {
                Text(msg)
                    .font(MindTwistFonts.body(15, weight: .bold))
                    .foregroundColor(MindTwistColors.twistOrange)
            }

            if hintTier >= 1 {
                Text("Hint 1: \(puzzle.hint1)")
                    .font(MindTwistFonts.body(17))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(10)
                    .background(MindTwistColors.sunnyYellow.opacity(0.2))
                    .clipShape(RoundedRectangle(cornerRadius: 12))
            } else {
                Button("Unlock Hint 1 (1 Bulb)", action: onUnlockHint1)
                    .buttonStyle(.borderedProminent)
            }

            if hintTier >= 2 {
                Text("Hint 2: \(puzzle.hint2)")
                    .font(MindTwistFonts.body(17))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(10)
                    .background(MindTwistColors.mintGreen.opacity(0.2))
                    .clipShape(RoundedRectangle(cornerRadius: 12))
            } else {
                Button("Unlock Solution (1 Bulb)", action: onUnlockHint2)
                    .buttonStyle(.bordered)
            }

            HStack(spacing: 12) {
                Button("Skip Level (1 Bulb)", action: onSkipLevel)
                    .buttonStyle(.bordered)
                Button("+1 Bulb (Ad)", action: onWatchAd)
                    .buttonStyle(.bordered)
                Button("Store", action: onOpenStore)
                    .buttonStyle(.bordered)
            }
        }
        .padding(20)
    }
}

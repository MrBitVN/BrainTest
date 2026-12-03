// Mirrors: app/src/main/java/com/mindtwist/game/ui/components/{VictoryOverlay.kt,ConfettiOverlay.kt}
import SwiftUI

struct GreenCheckPopOverlay: View {
    @State private var scale: CGFloat = 0.2

    var body: some View {
        ZStack {
            Circle()
                .fill(MindTwistColors.limeGreenButton)
                .frame(width: 112, height: 112)
                .overlay(Circle().stroke(MindTwistColors.inkDoodle, lineWidth: 4))
                .shadow(color: .black.opacity(0.2), radius: 8, y: 4)

            Image(systemName: "checkmark")
                .font(.system(size: 56, weight: .black))
                .foregroundColor(.white)
        }
        .scaleEffect(scale)
        .onAppear {
            withAnimation(.spring(response: 0.35, dampingFraction: 0.5)) {
                scale = 1.0
            }
        }
    }
}

struct ConfettiView: View {
    private struct Particle: Identifiable {
        let id: Int
        let xFraction: CGFloat
        let speed: CGFloat
        let size: CGFloat
        let color: Color
    }

    private let particles: [Particle] = (0..<36).map { idx in
        let palette: [Color] = [
            MindTwistColors.sunnyYellow,
            MindTwistColors.twistOrange,
            MindTwistColors.skyBlue,
            MindTwistColors.mintGreen,
            Color(hex: 0xEC407A)
        ]
        return Particle(
            id: idx,
            xFraction: CGFloat((idx * 29 + 7) % 100) / 100.0,
            speed: CGFloat(120 + (idx % 5) * 45),
            size: CGFloat(8 + (idx % 4) * 3),
            color: palette[idx % palette.count]
        )
    }

    var body: some View {
        TimelineView(.animation) { timeline in
            Canvas { context, size in
                let t = timeline.date.timeIntervalSinceReferenceDate
                for p in particles {
                    let y = CGFloat((t * Double(p.speed)).truncatingRemainder(dividingBy: Double(max(size.height, 400))))
                    let x = p.xFraction * size.width + sin(CGFloat(t) * 3 + CGFloat(p.id)) * 12
                    let rect = CGRect(x: x, y: y, width: p.size, height: p.size * 0.65)
                    context.fill(Path(roundedRect: rect, cornerRadius: 2), with: .color(p.color))
                }
            }
        }
        .allowsHitTesting(false)
    }
}

struct VictoryScreenOverlay: View {
    let levelId: Int
    let punchline: String
    let onNextClick: () -> Void
    let onWatchAdClick: () -> Void

    @State private var clapTilt: Double = -12

    var body: some View {
        ZStack {
            MindTwistColors.notebookPaper.opacity(0.96)
                .ignoresSafeArea()

            ConfettiView()

            VStack(spacing: 20) {
                Spacer()

                Text("LEVEL \(levelId) COMPLETE!")
                    .font(MindTwistFonts.heading(22))
                    .foregroundColor(MindTwistColors.mintGreen)

                Text(punchline)
                    .font(MindTwistFonts.heading(26))
                    .foregroundColor(MindTwistColors.inkDark)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 20)

                // Clapping cartoon arms
                HStack(spacing: 28) {
                    Text("👏")
                        .font(.system(size: 54))
                        .rotationEffect(.degrees(clapTilt))
                    BrainMascotView()
                        .frame(width: 84, height: 84)
                    Text("👏")
                        .font(.system(size: 54))
                        .rotationEffect(.degrees(-clapTilt))
                }
                .onAppear {
                    withAnimation(.easeInOut(duration: 0.28).repeatForever(autoreverses: true)) {
                        clapTilt = 12
                    }
                }

                Spacer()

                Button(action: onWatchAdClick) {
                    HStack(spacing: 8) {
                        Image(systemName: "play.rectangle.fill")
                        Text("+1 Bulb (Ad)")
                            .font(MindTwistFonts.heading(16))
                    }
                    .foregroundColor(MindTwistColors.inkDark)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 12)
                    .background(MindTwistColors.sunnyYellow)
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 2))
                }

                Button(action: onNextClick) {
                    HStack(spacing: 10) {
                        Text("NEXT")
                            .font(MindTwistFonts.heading(26))
                        Image(systemName: "arrow.right")
                            .font(.system(size: 22, weight: .black))
                    }
                    .foregroundColor(MindTwistColors.inkDark)
                    .frame(maxWidth: 260, minHeight: 62)
                    .background(MindTwistColors.limeGreenButton)
                    .clipShape(RoundedRectangle(cornerRadius: 28))
                    .overlay(RoundedRectangle(cornerRadius: 28).stroke(MindTwistColors.inkDark, lineWidth: 3))
                    .shadow(color: .black.opacity(0.16), radius: 6, y: 4)
                }
                .padding(.bottom, 24)
            }
            .padding(24)
        }
    }
}

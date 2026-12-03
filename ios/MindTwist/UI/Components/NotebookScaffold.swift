// Mirrors: app/src/main/java/com/mindtwist/game/ui/components/NotebookScaffold.kt
import SwiftUI

struct NotebookPageContainer<Content: View>: View {
    let content: () -> Content

    init(@ViewBuilder content: @escaping () -> Content) {
        self.content = content
    }

    var body: some View {
        ZStack {
            // Wood desk background with grain
            Canvas { context, size in
                context.fill(Path(CGRect(origin: .zero, size: size)), with: .color(MindTwistColors.woodDesk))
                var gx: CGFloat = 18
                while gx < size.width {
                    var path = Path()
                    path.move(to: CGPoint(x: gx, y: 0))
                    path.addLine(to: CGPoint(x: gx + 8, y: size.height))
                    context.stroke(path, with: .color(MindTwistColors.woodGrain), lineWidth: 2)
                    gx += 36
                }
            }
            .ignoresSafeArea()

            // Spiral notebook page
            VStack(spacing: 0) {
                ZStack(alignment: .top) {
                    RoundedRectangle(cornerRadius: 16)
                        .fill(MindTwistColors.notebookPaper)
                        .overlay(
                            RoundedRectangle(cornerRadius: 16)
                                .stroke(Color(hex: 0xDDD4C8), lineWidth: 1.5)
                        )
                        .shadow(color: .black.opacity(0.14), radius: 8, y: 4)

                    // Ruled horizontal lines & spiral holes
                    Canvas { context, size in
                        let holeRadius: CGFloat = 6.5
                        let holeY: CGFloat = 14
                        let count = max(Int(size.width / 30), 6)
                        let step = size.width / CGFloat(count + 1)
                        for i in 1...count {
                            let cx = step * CGFloat(i)
                            let holeRect = CGRect(x: cx - holeRadius, y: holeY - holeRadius, width: holeRadius * 2, height: holeRadius * 2)
                            context.fill(Path(ellipseIn: holeRect), with: .color(MindTwistColors.woodDesk))
                            context.stroke(Path(ellipseIn: holeRect), with: .color(Color(hex: 0xCBBAA6)), lineWidth: 1)
                        }

                        var y: CGFloat = 58
                        while y < size.height - 16 {
                            var line = Path()
                            line.move(to: CGPoint(x: 10, y: y))
                            line.addLine(to: CGPoint(x: size.width - 10, y: y))
                            context.stroke(line, with: .color(MindTwistColors.notebookLineBlue), lineWidth: 1.2)
                            y += 28
                        }
                    }

                    content()
                        .padding(.top, 28)
                        .padding(.horizontal, 6)
                        .padding(.bottom, 8)
                }
                .frame(maxWidth: 560, maxHeight: .infinity)
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
            }
        }
        .onAppear {
            SpriteAssetCache.preloadAllAsync()
        }
    }
}

struct NotebookHeaderDivider: View {
    var body: some View {
        Rectangle()
            .fill(MindTwistColors.notebookMarginRed)
            .frame(height: 2)
            .padding(.horizontal, 8)
    }
}

struct BrainMascotView: View {
    var body: some View {
        if let uiImage = SpriteAssetCache.image(named: "brain_mascot") {
            Image(uiImage: uiImage)
                .resizable()
                .scaledToFit()
        } else {
            Image(systemName: "brain.head.profile")
                .resizable()
                .scaledToFit()
                .foregroundColor(MindTwistColors.twistOrange)
        }
    }
}

struct LightBulbIconView: View {
    var body: some View {
        if let uiImage = SpriteAssetCache.image(named: "bulb") {
            Image(uiImage: uiImage)
                .resizable()
                .scaledToFit()
        } else {
            Image(systemName: "lightbulb.fill")
                .foregroundColor(MindTwistColors.sunnyYellow)
        }
    }
}

// Mirrors: app/src/main/java/com/mindtwist/game/ui/components/{CartoonSpriteCanvas.kt,SceneObjectRenderer.kt}
import SwiftUI
import UIKit

final class SpriteAssetCache {
    static let shared = SpriteAssetCache()
    private var cache: [String: UIImage] = [:]
    private let lock = NSLock()
    private var hasPreloaded = false

    static func preloadAllAsync() {
        shared.preloadAll()
    }

    static func image(named shape: String) -> UIImage? {
        shared.getOrLoad(named: shape)
    }

    private func preloadAll() {
        lock.lock()
        let shouldRun = !hasPreloaded
        hasPreloaded = true
        lock.unlock()
        guard shouldRun else { return }

        DispatchQueue.global(qos: .userInitiated).async {
            let urls = Bundle.main.urls(forResourcesWithExtension: "png", subdirectory: "Sprites")
                ?? Bundle.main.urls(forResourcesWithExtension: "png", subdirectory: nil)
                ?? []
            for url in urls {
                let key = url.deletingPathExtension().lastPathComponent.lowercased()
                _ = self.getOrLoad(named: key)
            }
        }
    }

    private func getOrLoad(named shape: String) -> UIImage? {
        let key = shape.lowercased()
        lock.lock()
        if let existing = cache[key] {
            lock.unlock()
            return existing
        }
        lock.unlock()

        let url = Bundle.main.url(forResource: key, withExtension: "png", subdirectory: "Sprites")
            ?? Bundle.main.url(forResource: key, withExtension: "png")
        guard let url, let img = UIImage(contentsOfFile: url.path) else {
            return nil
        }

        lock.lock()
        cache[key] = img
        lock.unlock()
        return img
    }
}

private let textShapeTypes: Set<String> = [
    "box", "rect", "button", "circle", "line_zone", "chalkboard", "slider_knob"
]

private let idleAnimatedShapes: Set<String> = [
    "lion", "cat", "dog", "owl", "ufo", "balloon", "sun", "flame", "bulb",
    "flower_bloom", "flower_bud", "frog", "rabbit", "fish", "sheep", "cow",
    "bull", "calves", "cloud", "mouse", "sloth", "zebra", "elephant", "brain_mascot"
]

func shouldRenderObjectLabel(_ shape: String) -> Bool {
    textShapeTypes.contains(shape.lowercased())
}

struct CartoonSpriteView: View {
    let obj: SceneObject
    var isHighlighted: Bool = false
    var ringProgress: CGFloat = 0

    @State private var bobbing = false

    var body: some View {
        let shapeKey = obj.shape.lowercased()
        let fill = Color(hexString: obj.colorHex) ?? MindTwistColors.sunnyYellow
        let strokeColor = isHighlighted ? MindTwistColors.twistOrange : MindTwistColors.inkDoodle
        let strokeWidth: CGFloat = isHighlighted ? 3.5 : 2.6

        Group {
            if let uiImage = SpriteAssetCache.image(named: shapeKey) {
                ZStack {
                    Ellipse()
                        .fill(Color.black.opacity(0.12))
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .scaleEffect(x: 0.68, y: 0.16, anchor: .bottom)
                    Image(uiImage: uiImage)
                        .resizable()
                        .scaledToFit()
                }
            } else {
                Canvas { context, size in
                    var ctx = context
                    let w = size.width
                    let h = size.height
                    let shadowRect = CGRect(x: w * 0.14, y: h * 0.84, width: w * 0.72, height: h * 0.14)
                    ctx.fill(Path(ellipseIn: shadowRect), with: .color(.black.opacity(0.12)))
                    drawVectorShape(context: &ctx, shape: shapeKey, label: obj.label, w: w, h: h, fill: fill, ink: strokeColor, sw: strokeWidth)
                }
            }
        }
        .overlay {
            if ringProgress > 0 {
                Circle()
                    .trim(from: 0, to: min(max(ringProgress, 0), 1))
                    .stroke(MindTwistColors.mintGreen, style: StrokeStyle(lineWidth: 6, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .padding(4)
            }
        }
        .offset(y: (idleAnimatedShapes.contains(shapeKey) && bobbing) ? -2.5 : 0)
        .scaleEffect((idleAnimatedShapes.contains(shapeKey) && bobbing) ? 1.02 : 1.0)
        .onAppear {
            if idleAnimatedShapes.contains(shapeKey) {
                withAnimation(.easeInOut(duration: 1.4).repeatForever(autoreverses: true)) {
                    bobbing = true
                }
            }
        }
    }

    private func drawVectorShape(
        context: inout GraphicsContext,
        shape: String,
        label: String?,
        w: CGFloat,
        h: CGFloat,
        fill: Color,
        ink: Color,
        sw: CGFloat
    ) {
        let stroke = StrokeStyle(lineWidth: sw, lineCap: .round, lineJoin: .round)
        switch shape {
        case "moon":
            var path = Path()
            path.move(to: CGPoint(x: w * 0.66, y: h * 0.14))
            path.addCurve(to: CGPoint(x: w * 0.66, y: h * 0.86), control1: CGPoint(x: w * 0.24, y: h * 0.16), control2: CGPoint(x: w * 0.24, y: h * 0.84))
            path.addCurve(to: CGPoint(x: w * 0.66, y: h * 0.14), control1: CGPoint(x: w * 0.44, y: h * 0.72), control2: CGPoint(x: w * 0.44, y: h * 0.28))
            context.fill(path, with: .color(Color(hex: 0xFFF176)))
            context.stroke(path, with: .color(ink), style: stroke)

        case "cookie":
            let r = min(w, h) * 0.42
            let rect = CGRect(x: w / 2 - r, y: h / 2 - r, width: r * 2, height: r * 2)
            context.fill(Path(ellipseIn: rect), with: .color(Color(hex: 0xD7A86E)))
            context.stroke(Path(ellipseIn: rect), with: .color(ink), style: stroke)
            for pt in [CGPoint(x: w * 0.36, y: h * 0.36), CGPoint(x: w * 0.62, y: h * 0.34), CGPoint(x: w * 0.48, y: h * 0.54), CGPoint(x: w * 0.34, y: h * 0.64), CGPoint(x: w * 0.64, y: h * 0.64)] {
                let cr = r * 0.13
                context.fill(Path(ellipseIn: CGRect(x: pt.x - cr, y: pt.y - cr, width: cr * 2, height: cr * 2)), with: .color(Color(hex: 0x4E342E)))
            }

        case "fence":
            for i in 0..<4 {
                let x = w * (0.12 + CGFloat(i) * 0.22)
                let post = Path(roundedRect: CGRect(x: x, y: h * 0.15, width: w * 0.10, height: h * 0.72), cornerRadius: 4)
                context.fill(post, with: .color(Color(hex: 0xBCAAA4)))
                context.stroke(post, with: .color(ink), style: stroke)
            }
            let bar1 = Path(CGRect(x: w * 0.06, y: h * 0.34, width: w * 0.88, height: h * 0.10))
            let bar2 = Path(CGRect(x: w * 0.06, y: h * 0.62, width: w * 0.88, height: h * 0.10))
            context.fill(bar1, with: .color(Color(hex: 0x90A4AE)))
            context.stroke(bar1, with: .color(ink), style: stroke)
            context.fill(bar2, with: .color(Color(hex: 0x90A4AE)))
            context.stroke(bar2, with: .color(ink), style: stroke)

        case "hand_six", "six_fingers":
            let palm = Path(roundedRect: CGRect(x: w * 0.26, y: h * 0.44, width: w * 0.48, height: h * 0.42), cornerRadius: 14)
            for i in 0..<6 {
                let fx = w * (0.20 + CGFloat(i) * 0.105)
                let finger = Path(roundedRect: CGRect(x: fx, y: h * 0.12, width: w * 0.085, height: h * 0.38), cornerRadius: 6)
                context.fill(finger, with: .color(Color(hex: 0xFFCC80)))
                context.stroke(finger, with: .color(ink), style: stroke)
            }
            context.fill(palm, with: .color(Color(hex: 0xFFCC80)))
            context.stroke(palm, with: .color(ink), style: stroke)

        case "bunting":
            var line = Path()
            line.move(to: CGPoint(x: 0, y: h * 0.22))
            line.addLine(to: CGPoint(x: w, y: h * 0.22))
            context.stroke(line, with: .color(ink), style: stroke)
            let palette: [Color] = [Color(hex: 0xEF5350), Color(hex: 0xFFD54F), Color(hex: 0x66BB6A), Color(hex: 0x42A5F5), Color(hex: 0xAB47BC)]
            let seg = w / 5.0
            for i in 0..<5 {
                var flag = Path()
                flag.move(to: CGPoint(x: CGFloat(i) * seg + 3, y: h * 0.22))
                flag.addLine(to: CGPoint(x: CGFloat(i + 1) * seg - 3, y: h * 0.22))
                flag.addLine(to: CGPoint(x: (CGFloat(i) + 0.5) * seg, y: h * 0.88))
                flag.closeSubpath()
                context.fill(flag, with: .color(palette[i]))
                context.stroke(flag, with: .color(ink), style: stroke)
            }

        case "dice_1", "dice_2":
            let box = Path(roundedRect: CGRect(x: w * 0.10, y: h * 0.10, width: w * 0.80, height: h * 0.80), cornerRadius: 14)
            context.fill(box, with: .color(.white))
            context.stroke(box, with: .color(ink), style: stroke)
            let r = min(w, h) * 0.09
            if shape == "dice_1" {
                context.fill(Path(ellipseIn: CGRect(x: w * 0.5 - r, y: h * 0.5 - r, width: r * 2, height: r * 2)), with: .color(Color(hex: 0xEF5350)))
            } else {
                context.fill(Path(ellipseIn: CGRect(x: w * 0.32 - r, y: h * 0.32 - r, width: r * 2, height: r * 2)), with: .color(ink))
                context.fill(Path(ellipseIn: CGRect(x: w * 0.68 - r, y: h * 0.68 - r, width: r * 2, height: r * 2)), with: .color(ink))
            }

        case "chalkboard":
            let frame = Path(roundedRect: CGRect(x: 0, y: 0, width: w, height: h), cornerRadius: 14)
            let board = Path(roundedRect: CGRect(x: w * 0.04, y: h * 0.08, width: w * 0.92, height: h * 0.84), cornerRadius: 10)
            context.fill(frame, with: .color(Color(hex: 0x8D6E63)))
            context.fill(board, with: .color(fill))
            context.stroke(frame, with: .color(ink), style: stroke)

        case "slider_knob":
            let bar = Path(roundedRect: CGRect(x: 0, y: 0, width: w, height: h), cornerRadius: h / 2)
            context.fill(bar, with: .color(fill))
            context.stroke(bar, with: .color(ink), style: stroke)

        case "box", "rect", "button", "line_zone", "curtain", "platform":
            let rr = Path(roundedRect: CGRect(x: 2, y: 2, width: max(w - 4, 2), height: max(h - 4, 2)), cornerRadius: 14)
            context.fill(rr, with: .color(fill))
            context.stroke(rr, with: .color(ink), style: stroke)

        case "rock", "stone":
            var p = Path()
            p.move(to: CGPoint(x: w * 0.14, y: h * 0.78))
            p.addLine(to: CGPoint(x: w * 0.22, y: h * 0.32))
            p.addLine(to: CGPoint(x: w * 0.56, y: h * 0.18))
            p.addLine(to: CGPoint(x: w * 0.88, y: h * 0.42))
            p.addLine(to: CGPoint(x: w * 0.84, y: h * 0.80))
            p.closeSubpath()
            context.fill(p, with: .color(Color(hex: 0x90A4AE)))
            context.stroke(p, with: .color(ink), style: stroke)

        case "sheep", "cow", "calf", "calves", "bull", "dog", "boy", "girl", "rabbit", "frog", "owl", "turtle", "ufo", "guard":
            let body = Path(roundedRect: CGRect(x: w * 0.16, y: h * 0.22, width: w * 0.68, height: h * 0.64), cornerRadius: min(w, h) * 0.28)
            context.fill(body, with: .color(fill))
            context.stroke(body, with: .color(ink), style: stroke)
            let er = min(w, h) * 0.055
            context.fill(Path(ellipseIn: CGRect(x: w * 0.36 - er, y: h * 0.44 - er, width: er * 2, height: er * 2)), with: .color(ink))
            context.fill(Path(ellipseIn: CGRect(x: w * 0.64 - er, y: h * 0.44 - er, width: er * 2, height: er * 2)), with: .color(ink))
            var smile = Path()
            smile.addArc(center: CGPoint(x: w * 0.50, y: h * 0.54), radius: min(w, h) * 0.12, startAngle: .degrees(20), endAngle: .degrees(160), clockwise: false)
            context.stroke(smile, with: .color(ink), style: stroke)

        default:
            let r = min(w, h) * 0.42
            let circle = Path(ellipseIn: CGRect(x: w / 2 - r, y: h / 2 - r, width: r * 2, height: r * 2))
            context.fill(circle, with: .color(fill))
            context.stroke(circle, with: .color(ink), style: stroke)
        }
    }
}

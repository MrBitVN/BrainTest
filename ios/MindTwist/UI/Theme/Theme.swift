// Mirrors: app/src/main/java/com/mindtwist/game/ui/theme/{Color.kt,Type.kt,Theme.kt}
import SwiftUI

enum MindTwistColors {
    static let sunnyYellow = Color(hex: 0xFFD54F)
    static let twistOrange = Color(hex: 0xFF7043)
    static let skyBlue = Color(hex: 0x29B6F6)
    static let mintGreen = Color(hex: 0x66BB6A)
    static let creamBackground = Color(hex: 0xFFFDF7)
    static let inkDark = Color(hex: 0x22223B)
    static let inkDoodle = Color(hex: 0x1E1B18)

    static let woodDesk = Color(hex: 0xE9C8A2)
    static let woodGrain = Color(hex: 0xDEB98E)
    static let notebookPaper = Color(hex: 0xFFFEFB)
    static let notebookLineBlue = Color(hex: 0xE3EEF8)
    static let notebookMarginRed = Color(hex: 0xE57373)
    static let limeGreenButton = Color(hex: 0xB2EA66)
}

enum MindTwistFonts {
    static func heading(_ size: CGFloat) -> Font {
        .custom("Fredoka-Bold", size: size)
    }

    static func body(_ size: CGFloat, weight: Font.Weight = .regular) -> Font {
        .custom("PatrickHand-Regular", size: size).weight(weight)
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }

    init?(hexString: String?) {
        guard var raw = hexString?.trimmingCharacters(in: .whitespacesAndNewlines), !raw.isEmpty else {
            return nil
        }
        if raw.hasPrefix("#") { raw.removeFirst() }
        if raw.count == 6, let val = UInt32(raw, radix: 16) {
            self.init(hex: val)
        } else if raw.count == 8, let val = UInt32(raw, radix: 16) {
            let a = Double((val >> 24) & 0xFF) / 255.0
            let r = Double((val >> 16) & 0xFF) / 255.0
            let g = Double((val >> 8) & 0xFF) / 255.0
            let b = Double(val & 0xFF) / 255.0
            self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
        } else {
            return nil
        }
    }
}

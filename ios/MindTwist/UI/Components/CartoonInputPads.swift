// Mirrors: app/src/main/java/com/mindtwist/game/ui/components/CartoonInputPads.kt
import SwiftUI

struct CartoonCounterControl: View {
    let value: Int
    let onDecrement: () -> Void
    let onIncrement: () -> Void
    let onSubmit: () -> Void

    var body: some View {
        VStack(spacing: 12) {
            HStack(spacing: 16) {
                Button(action: onDecrement) {
                    Text("-")
                        .font(MindTwistFonts.heading(26))
                        .foregroundColor(MindTwistColors.inkDark)
                        .frame(width: 54, height: 50)
                        .background(Color.white)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2.5))
                }

                Text("\(value)")
                    .font(MindTwistFonts.heading(30))
                    .foregroundColor(MindTwistColors.inkDark)
                    .frame(minWidth: 76, minHeight: 54)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(MindTwistColors.inkDark, lineWidth: 2.5))

                Button(action: onIncrement) {
                    Text("+")
                        .font(MindTwistFonts.heading(26))
                        .foregroundColor(MindTwistColors.inkDark)
                        .frame(width: 54, height: 50)
                        .background(Color.white)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2.5))
                }
            }

            Button(action: onSubmit) {
                Text("SUBMIT")
                    .font(MindTwistFonts.heading(20))
                    .foregroundColor(MindTwistColors.inkDark)
                    .frame(width: 190, height: 50)
                    .background(MindTwistColors.limeGreenButton)
                    .clipShape(RoundedRectangle(cornerRadius: 22))
                    .overlay(RoundedRectangle(cornerRadius: 22).stroke(MindTwistColors.inkDark, lineWidth: 2.5))
            }
        }
    }
}

struct CartoonNumpadControl: View {
    @Binding var value: String
    let onSubmit: (String) -> Void

    private let rows = [
        ["1", "2", "3"],
        ["4", "5", "6"],
        ["7", "8", "9"],
        ["X", "0", "✓"]
    ]

    var body: some View {
        VStack(spacing: 8) {
            Text(value.isEmpty ? " " : value)
                .font(MindTwistFonts.heading(28))
                .foregroundColor(MindTwistColors.inkDark)
                .frame(width: 180, height: 48)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2.5))

            ForEach(rows, id: \.self) { row in
                HStack(spacing: 10) {
                    ForEach(row, id: \.self) { key in
                        Button {
                            if key == "X" {
                                if !value.isEmpty { value.removeLast() }
                            } else if key == "✓" {
                                onSubmit(value)
                            } else if value.count < 8 {
                                value.append(key)
                            }
                        } label: {
                            let bg: Color = key == "X" ? Color(hex: 0xFF8A80)
                                : (key == "✓" ? MindTwistColors.limeGreenButton : .white)
                            Text(key)
                                .font(MindTwistFonts.heading(22))
                                .foregroundColor(MindTwistColors.inkDark)
                                .frame(width: 66, height: 46)
                                .background(bg)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2))
                        }
                    }
                }
            }
        }
    }
}

struct CartoonAlphabetControl: View {
    @Binding var value: String
    let onSubmit: (String) -> Void

    private let letters = Array("ABCDEFGHIJKLMNOPQRSTUVWXYZ").map { String($0) }

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 10) {
                Text(value.isEmpty ? " " : value)
                    .font(MindTwistFonts.heading(24))
                    .foregroundColor(MindTwistColors.inkDark)
                    .frame(minWidth: 140, minHeight: 46)
                    .padding(.horizontal, 12)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2.5))

                Button {
                    if !value.isEmpty { value.removeLast() }
                } label: {
                    Text("X")
                        .font(MindTwistFonts.heading(20))
                        .foregroundColor(MindTwistColors.inkDark)
                        .frame(width: 48, height: 46)
                        .background(Color(hex: 0xFF8A80))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2))
                }

                Button {
                    onSubmit(value)
                } label: {
                    Text("✓")
                        .font(MindTwistFonts.heading(22))
                        .foregroundColor(MindTwistColors.inkDark)
                        .frame(width: 56, height: 46)
                        .background(MindTwistColors.limeGreenButton)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(MindTwistColors.inkDark, lineWidth: 2))
                }
            }

            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: 7), spacing: 6) {
                ForEach(letters, id: \.self) { ch in
                    Button {
                        if value.count < 14 { value.append(ch) }
                    } label: {
                        Text(ch)
                            .font(MindTwistFonts.heading(16))
                            .foregroundColor(MindTwistColors.inkDark)
                            .frame(maxWidth: .infinity, minHeight: 36)
                            .background(Color.white)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(MindTwistColors.inkDark, lineWidth: 1.8))
                    }
                }
            }
        }
    }
}

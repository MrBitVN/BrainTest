// Mirrors: app/src/main/java/com/mindtwist/game/ui/components/DragEngine.kt
import SwiftUI

enum DragEngine {
    static func clampPosition(obj: SceneObject, nx: CGFloat, ny: CGFloat) -> (CGFloat, CGFloat) {
        let minX = min(max(obj.width / 2.0, 0.05), 0.45)
        let maxX = max(1.0 - minX, minX)
        let minY = min(max(obj.height / 2.0, 0.05), 0.45)
        let maxY = max(1.0 - minY, minY)
        return (min(max(nx, minX), maxX), min(max(ny, minY), maxY))
    }

    static func findDropTarget(
        objects: [SceneObject],
        draggedId: String,
        nx: CGFloat,
        ny: CGFloat,
        extraRadius: CGFloat = 0.05
    ) -> SceneObject? {
        objects
            .filter { $0.visible && $0.id != draggedId }
            .sorted { $0.zOrder > $1.zOrder }
            .first { target in
                let halfW = target.width / 2.0 + extraRadius
                let halfH = target.height / 2.0 + extraRadius
                return nx >= (target.x - halfW) && nx <= (target.x + halfW) &&
                    ny >= (target.y - halfH) && ny <= (target.y + halfH)
            }
    }

    static func distance(_ x1: CGFloat, _ y1: CGFloat, _ x2: CGFloat, _ y2: CGFloat) -> CGFloat {
        hypot(x1 - x2, y1 - y2)
    }
}

struct SceneObjectLayerView: View {
    let objects: [SceneObject]
    var highlightedIds: Set<String> = []
    var badges: [String: String] = [:]
    var ringProgress: [String: CGFloat] = [:]
    var onTapNormalized: ((CGFloat, CGFloat) -> Void)? = nil

    var body: some View {
        GeometryReader { geo in
            let w = max(geo.size.width, 1)
            let h = max(geo.size.height, 1)

            ZStack {
                Color.clear
                    .contentShape(Rectangle())
                    .onTapGesture { location in
                        onTapNormalized?(location.x / w, location.y / h)
                    }

                ForEach(objects.filter { $0.visible }.sorted { $0.zOrder < $1.zOrder }) { obj in
                    let objW = obj.width * w
                    let objH = obj.height * h
                    ZStack(alignment: .topTrailing) {
                        ZStack {
                            CartoonSpriteView(
                                obj: obj,
                                isHighlighted: highlightedIds.contains(obj.id),
                                ringProgress: ringProgress[obj.id] ?? 0
                            )
                            if let label = obj.label, !label.isEmpty, shouldRenderObjectLabel(obj.shape) {
                                Text(label)
                                    .font(MindTwistFonts.heading(15))
                                    .foregroundColor(MindTwistColors.inkDark)
                                    .multilineTextAlignment(.center)
                                    .padding(4)
                            }
                        }
                        .frame(width: objW, height: objH)

                        if let badge = badges[obj.id] {
                            Text(badge)
                                .font(MindTwistFonts.heading(12))
                                .foregroundColor(.white)
                                .padding(.horizontal, 6)
                                .padding(.vertical, 2)
                                .background(MindTwistColors.twistOrange)
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(MindTwistColors.inkDark, lineWidth: 1.5))
                                .offset(x: 4, y: -4)
                        }
                    }
                    .position(x: obj.x * w, y: obj.y * h)
                    .onTapGesture {
                        onTapNormalized?(obj.x, obj.y)
                    }
                }
            }
        }
    }
}

struct DraggableSceneLayerView: View {
    let objects: [SceneObject]
    let draggableIds: Set<String>
    var draggingId: String? = nil
    var highlightedIds: Set<String> = []
    let onDragStart: (String, CGFloat, CGFloat) -> Void
    let onDragMove: (String, CGFloat, CGFloat) -> Void
    let onDragEnd: (String, CGFloat, CGFloat) -> Void
    var onTap: ((String, CGFloat, CGFloat) -> Void)? = nil

    @State private var localDragId: String? = nil
    @State private var localDragOffset: CGSize = .zero

    var body: some View {
        GeometryReader { geo in
            let w = max(geo.size.width, 1)
            let h = max(geo.size.height, 1)

            ZStack {
                ForEach(objects.filter { $0.visible }.sorted { $0.zOrder < $1.zOrder }) { obj in
                    let isDragging = (localDragId == obj.id) || (draggingId == obj.id)
                    let objW = obj.width * w
                    let objH = obj.height * h
                    let isDraggable = draggableIds.contains(obj.id)

                    ZStack {
                        CartoonSpriteView(
                            obj: obj,
                            isHighlighted: highlightedIds.contains(obj.id) || isDragging,
                            ringProgress: 0
                        )
                        if let label = obj.label, !label.isEmpty, shouldRenderObjectLabel(obj.shape) {
                            Text(label)
                                .font(MindTwistFonts.heading(15))
                                .foregroundColor(MindTwistColors.inkDark)
                                .multilineTextAlignment(.center)
                                .padding(4)
                        }
                    }
                    .frame(width: objW, height: objH)
                    .scaleEffect(isDragging ? 1.08 : 1.0)
                    .offset(localDragId == obj.id ? localDragOffset : .zero)
                    .position(x: obj.x * w, y: obj.y * h)
                    .zIndex(isDragging ? 100 : Double(obj.zOrder))
                    .animation(.spring(response: 0.25, dampingFraction: 0.7), value: obj.x)
                    .animation(.spring(response: 0.25, dampingFraction: 0.7), value: obj.y)
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                let dist = hypot(value.translation.width, value.translation.height)
                                if !isDraggable { return }
                                if dist > 5 {
                                    if localDragId != obj.id {
                                        localDragId = obj.id
                                        onDragStart(obj.id, obj.x, obj.y)
                                    }
                                    let rawNx = obj.x + value.translation.width / w
                                    let rawNy = obj.y + value.translation.height / h
                                    let (cx, cy) = DragEngine.clampPosition(obj: obj, nx: rawNx, ny: rawNy)
                                    localDragOffset = CGSize(width: (cx - obj.x) * w, height: (cy - obj.y) * h)
                                }
                            }
                            .onEnded { value in
                                let dist = hypot(value.translation.width, value.translation.height)
                                if isDraggable && dist > 5 {
                                    let rawNx = obj.x + value.translation.width / w
                                    let rawNy = obj.y + value.translation.height / h
                                    let (cx, cy) = DragEngine.clampPosition(obj: obj, nx: rawNx, ny: rawNy)
                                    localDragId = nil
                                    localDragOffset = .zero
                                    onDragMove(obj.id, cx, cy)
                                    onDragEnd(obj.id, cx, cy)
                                } else {
                                    localDragId = nil
                                    localDragOffset = .zero
                                    onTap?(obj.id, obj.x, obj.y)
                                }
                            }
                    )
                }
            }
        }
    }
}

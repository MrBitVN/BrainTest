// Mirrors: app/src/main/java/com/mindtwist/game/data/model/SceneObject.kt
import Foundation
import CoreGraphics

struct SceneObject: Identifiable, Equatable {
    let id: String
    var x: CGFloat
    var y: CGFloat
    var width: CGFloat
    var height: CGFloat
    var shape: String
    var label: String?
    var colorHex: String?
    var visible: Bool
    var enabled: Bool
    var zOrder: Int
    var revealedBy: String?

    func containsNormalizedPoint(nx: CGFloat, ny: CGFloat) -> Bool {
        guard visible && enabled else { return false }
        let halfW = width / 2.0
        let halfH = height / 2.0
        return nx >= (x - halfW) && nx <= (x + halfW) && ny >= (y - halfH) && ny <= (y + halfH)
    }

    static func fromAssets(_ assets: [String: JSONValue]) -> [SceneObject] {
        guard let arr = assets["objects"]?.arrayValue else { return [] }
        return arr.compactMap { element in
            guard let obj = element.objectValue,
                  let id = obj["id"]?.stringValue else { return nil }
            return SceneObject(
                id: id,
                x: obj["x"]?.floatValue ?? 0.5,
                y: obj["y"]?.floatValue ?? 0.5,
                width: obj["width"]?.floatValue ?? 0.22,
                height: obj["height"]?.floatValue ?? 0.16,
                shape: obj["shape"]?.stringValue ?? "circle",
                label: obj["label"]?.stringValue,
                colorHex: obj["colorHex"]?.stringValue,
                visible: obj["visible"]?.boolValue ?? true,
                enabled: obj["enabled"]?.boolValue ?? true,
                zOrder: obj["zOrder"]?.intValue ?? 0,
                revealedBy: obj["revealedBy"]?.stringValue
            )
        }.sorted { $0.zOrder < $1.zOrder }
    }

    static func hitTest(_ objects: [SceneObject], nx: CGFloat, ny: CGFloat) -> SceneObject? {
        objects
            .sorted { $0.zOrder > $1.zOrder }
            .first { $0.containsNormalizedPoint(nx: nx, ny: ny) }
    }
}

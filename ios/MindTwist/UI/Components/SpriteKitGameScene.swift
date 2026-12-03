// Mirrors: app/src/main/java/com/mindtwist/game/domain/engine/handlers/RealtimeCatchHandler.kt (SpriteKit 60fps scene)
import SpriteKit
import SwiftUI

final class FallingApplesSKScene: SKScene {
    var onAppleTapped: (() -> Void)?
    private var lastSpawnTime: TimeInterval = 0
    private var spawnInterval: TimeInterval = 0.85

    override func didMove(to view: SKView) {
        backgroundColor = .clear
        scaleMode = .resizeFill
        physicsWorld.gravity = CGVector(dx: 0, dy: -2.4)
    }

    override func update(_ currentTime: TimeInterval) {
        if currentTime - lastSpawnTime >= spawnInterval {
            lastSpawnTime = currentTime
            spawnApple()
        }
        for node in children where node.name == "falling_apple" && node.position.y < -40 {
            node.removeFromParent()
        }
    }

    private func spawnApple() {
        let node: SKNode
        if let img = SpriteAssetCache.image(named: "apple") {
            let sprite = SKSpriteNode(texture: SKTexture(image: img))
            sprite.size = CGSize(width: 58, height: 58)
            node = sprite
        } else {
            let circle = SKShapeNode(circleOfRadius: 26)
            circle.fillColor = UIColor(red: 0.94, green: 0.33, blue: 0.31, alpha: 1)
            circle.strokeColor = UIColor(red: 0.12, green: 0.11, blue: 0.09, alpha: 1)
            circle.lineWidth = 3
            node = circle
        }
        node.name = "falling_apple"
        let margin: CGFloat = 42
        let maxX = max(size.width - margin, margin + 1)
        node.position = CGPoint(x: CGFloat.random(in: margin...maxX), y: size.height + 24)
        let body = SKPhysicsBody(circleOfRadius: 26)
        body.affectedByGravity = true
        body.angularVelocity = CGFloat.random(in: -1.6...1.6)
        node.physicsBody = body
        addChild(node)
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard let touch = touches.first else { return }
        let loc = touch.location(in: self)
        for hit in nodes(at: loc) where hit.name == "falling_apple" {
            hit.removeFromParent()
            onAppleTapped?()
            break
        }
    }
}

struct FallingApplesSpriteKitView: UIViewRepresentable {
    let onAppleTapped: () -> Void

    func makeUIView(context: Context) -> SKView {
        let skView = SKView()
        skView.allowsTransparency = true
        skView.backgroundColor = .clear
        let scene = FallingApplesSKScene(size: CGSize(width: 360, height: 480))
        scene.onAppleTapped = onAppleTapped
        skView.presentScene(scene)
        return skView
    }

    func updateUIView(_ uiView: SKView, context: Context) {
        (uiView.scene as? FallingApplesSKScene)?.onAppleTapped = onAppleTapped
    }
}

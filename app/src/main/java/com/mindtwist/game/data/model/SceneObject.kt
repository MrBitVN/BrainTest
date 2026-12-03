package com.mindtwist.game.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Shared declarative scene object used across handlers and SceneRenderer.
 * Coordinates [x], [y], [width], [height] are normalized in [0f..1f] relative to the scene area.
 */
@Serializable
data class SceneObject(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = 0.22f,
    val height: Float = 0.16f,
    val shape: String = "circle",
    val label: String? = null,
    val colorHex: String? = null,
    val visible: Boolean = true,
    val enabled: Boolean = true,
    val zOrder: Int = 0,
    val revealedBy: String? = null
) {
    fun containsNormalizedPoint(nx: Float, ny: Float): Boolean {
        if (!visible || !enabled) return false
        val halfW = width / 2f
        val halfH = height / 2f
        return nx in (x - halfW)..(x + halfW) && ny in (y - halfH)..(y + halfH)
    }

    companion object {
        fun fromAssets(assets: JsonObject): List<SceneObject> {
            val arr = assets["objects"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { element ->
                val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                SceneObject(
                    id = id,
                    x = obj["x"]?.jsonPrimitive?.floatOrNull ?: 0.5f,
                    y = obj["y"]?.jsonPrimitive?.floatOrNull ?: 0.5f,
                    width = obj["width"]?.jsonPrimitive?.floatOrNull ?: 0.22f,
                    height = obj["height"]?.jsonPrimitive?.floatOrNull ?: 0.16f,
                    shape = obj["shape"]?.jsonPrimitive?.contentOrNull ?: "circle",
                    label = obj["label"]?.jsonPrimitive?.contentOrNull,
                    colorHex = obj["colorHex"]?.jsonPrimitive?.contentOrNull,
                    visible = obj["visible"]?.jsonPrimitive?.booleanOrNull ?: true,
                    enabled = obj["enabled"]?.jsonPrimitive?.booleanOrNull ?: true,
                    zOrder = obj["zOrder"]?.jsonPrimitive?.intOrNull ?: 0,
                    revealedBy = obj["revealedBy"]?.jsonPrimitive?.contentOrNull
                )
            }.sortedBy { it.zOrder }
        }

        fun hitTest(objects: List<SceneObject>, nx: Float, ny: Float): SceneObject? {
            return objects
                .sortedByDescending { it.zOrder }
                .firstOrNull { it.containsNormalizedPoint(nx, ny) }
        }
    }
}

package com.mindtwist.game.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class Puzzle(
    val id: Int,
    val type: PuzzleType,
    val trickType: TrickType,
    val question: String,
    val options: List<String> = emptyList(),
    val answer: JsonElement,
    val hint1: String,
    val hint2: String,
    val successMessage: String,
    val assets: JsonObject = JsonObject(emptyMap()),
    val params: JsonObject = JsonObject(emptyMap())
)

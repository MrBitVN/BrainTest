package com.mindtwist.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TrickType {
    WORDPLAY,
    TEXT_AS_OBJECT,
    SENSOR,
    MISDIRECTION,
    MEMORY,
    REALTIME,
    GESTURE
}

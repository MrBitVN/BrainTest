package com.mindtwist.game.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PuzzleType {
    CHOICE,
    TAP,
    MULTI_TAP,
    ORDERED_TAP,
    INPUT_TEXT,
    INPUT_NUMBER,
    LONG_PRESS,
    DRAG_DROP,
    DRAG_REVEAL,
    MERGE,
    DRAG_TEXT,
    COLOR_MIX,
    DARKNESS,
    TWO_FINGER,
    SHAKE,
    TILT_FLIP,
    REALTIME_CATCH,
    MEMORY_SEQUENCE,
    TIMER_TRAP,
    NO_ANSWER
}

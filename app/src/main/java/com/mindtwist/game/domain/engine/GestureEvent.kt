package com.mindtwist.game.domain.engine

sealed interface GestureEvent {
    data class SelectOption(val option: String) : GestureEvent
    data class SubmitText(val text: String) : GestureEvent
    data class SubmitNumber(val rawNumber: String) : GestureEvent
    data class Tap(val targetId: String) : GestureEvent
    data class TapAt(val nx: Float, val ny: Float) : GestureEvent
    data class LongPressStart(val targetId: String) : GestureEvent
    data class LongPressTick(val targetId: String, val elapsedMs: Long) : GestureEvent
    data class LongPressEnd(val targetId: String) : GestureEvent
    data class DragStart(val itemId: String, val nx: Float, val ny: Float) : GestureEvent
    data class DragMove(val itemId: String, val nx: Float, val ny: Float) : GestureEvent
    data class DragEnd(val itemId: String, val nx: Float, val ny: Float) : GestureEvent
    data class DragTextDrop(val word: String, val nx: Float, val ny: Float) : GestureEvent
    data class LightMove(val nx: Float, val ny: Float) : GestureEvent
    data class TwoFingerZoom(val zoomFactor: Float) : GestureEvent
    data class ShakeSample(val ax: Float, val ay: Float, val az: Float, val timestampMs: Long) : GestureEvent
    data class TiltSample(val ax: Float, val ay: Float, val az: Float) : GestureEvent
    data class FrameTick(val dtSeconds: Float) : GestureEvent
    data class BasketMove(val nx: Float) : GestureEvent
}

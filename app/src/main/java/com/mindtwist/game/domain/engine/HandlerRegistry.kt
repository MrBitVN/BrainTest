package com.mindtwist.game.domain.engine

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.PuzzleType
import com.mindtwist.game.domain.engine.handlers.ChoiceHandler
import com.mindtwist.game.domain.engine.handlers.ColorMixHandler
import com.mindtwist.game.domain.engine.handlers.DarknessHandler
import com.mindtwist.game.domain.engine.handlers.DragDropHandler
import com.mindtwist.game.domain.engine.handlers.DragRevealHandler
import com.mindtwist.game.domain.engine.handlers.DragTextHandler
import com.mindtwist.game.domain.engine.handlers.InputNumberHandler
import com.mindtwist.game.domain.engine.handlers.InputTextHandler
import com.mindtwist.game.domain.engine.handlers.LongPressHandler
import com.mindtwist.game.domain.engine.handlers.MemorySequenceHandler
import com.mindtwist.game.domain.engine.handlers.MergeHandler
import com.mindtwist.game.domain.engine.handlers.MultiTapHandler
import com.mindtwist.game.domain.engine.handlers.NoAnswerHandler
import com.mindtwist.game.domain.engine.handlers.OrderedTapHandler
import com.mindtwist.game.domain.engine.handlers.RealtimeCatchHandler
import com.mindtwist.game.domain.engine.handlers.ShakeHandler
import com.mindtwist.game.domain.engine.handlers.TapHandler
import com.mindtwist.game.domain.engine.handlers.TiltFlipHandler
import com.mindtwist.game.domain.engine.handlers.TimerTrapHandler
import com.mindtwist.game.domain.engine.handlers.TwoFingerHandler

class HandlerRegistry(
    private val factories: Map<PuzzleType, (Puzzle) -> InteractionHandler> = defaultFactories()
) {
    fun createHandler(puzzle: Puzzle): InteractionHandler {
        val factory = factories[puzzle.type]
            ?: error("No InteractionHandler registered for PuzzleType: ${puzzle.type}")
        return factory(puzzle)
    }

    fun supportsAllTypes(): Boolean = PuzzleType.entries.all { factories.containsKey(it) }

    companion object {
        fun defaultFactories(): Map<PuzzleType, (Puzzle) -> InteractionHandler> = mapOf(
            PuzzleType.CHOICE to { puzzle -> ChoiceHandler(puzzle) },
            PuzzleType.INPUT_TEXT to { puzzle -> InputTextHandler(puzzle) },
            PuzzleType.INPUT_NUMBER to { puzzle -> InputNumberHandler(puzzle) },
            PuzzleType.TAP to { puzzle -> TapHandler(puzzle) },
            PuzzleType.MULTI_TAP to { puzzle -> MultiTapHandler(puzzle) },
            PuzzleType.ORDERED_TAP to { puzzle -> OrderedTapHandler(puzzle) },
            PuzzleType.LONG_PRESS to { puzzle -> LongPressHandler(puzzle) },
            PuzzleType.NO_ANSWER to { puzzle -> NoAnswerHandler(puzzle) },
            PuzzleType.DRAG_DROP to { puzzle -> DragDropHandler(puzzle) },
            PuzzleType.DRAG_REVEAL to { puzzle -> DragRevealHandler(puzzle) },
            PuzzleType.MERGE to { puzzle -> MergeHandler(puzzle) },
            PuzzleType.DRAG_TEXT to { puzzle -> DragTextHandler(puzzle) },
            PuzzleType.COLOR_MIX to { puzzle -> ColorMixHandler(puzzle) },
            PuzzleType.DARKNESS to { puzzle -> DarknessHandler(puzzle) },
            PuzzleType.TWO_FINGER to { puzzle -> TwoFingerHandler(puzzle) },
            PuzzleType.SHAKE to { puzzle -> ShakeHandler(puzzle) },
            PuzzleType.TILT_FLIP to { puzzle -> TiltFlipHandler(puzzle) },
            PuzzleType.REALTIME_CATCH to { puzzle -> RealtimeCatchHandler(puzzle) },
            PuzzleType.MEMORY_SEQUENCE to { puzzle -> MemorySequenceHandler(puzzle) },
            PuzzleType.TIMER_TRAP to { puzzle -> TimerTrapHandler(puzzle) }
        )
    }
}

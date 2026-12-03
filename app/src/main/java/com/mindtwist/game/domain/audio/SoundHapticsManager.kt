package com.mindtwist.game.domain.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.mindtwist.game.data.repository.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SoundHapticsManager(
    context: Context,
    progressRepository: ProgressRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    var soundEnabled: Boolean = true
        private set

    @Volatile
    var vibrationEnabled: Boolean = true
        private set

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val tapId: Int = loadSound(context, "sounds/tap.wav")
    private val correctId: Int = loadSound(context, "sounds/correct.wav")
    private val wrongId: Int = loadSound(context, "sounds/wrong.wav")
    private val winId: Int = loadSound(context, "sounds/win.wav")
    private val hintId: Int = loadSound(context, "sounds/hint.wav")

    init {
        scope.launch {
            progressRepository.progressFlow.collect { progress ->
                soundEnabled = progress.soundEnabled
                vibrationEnabled = progress.vibrationEnabled
            }
        }
    }

    private fun loadSound(context: Context, assetPath: String): Int =
        runCatching {
            context.assets.openFd(assetPath).use { afd ->
                soundPool.load(afd, 1)
            }
        }.getOrDefault(0)

    fun playTap() = play(tapId)
    fun playCorrect() = play(correctId)
    fun playWrong() = play(wrongId)
    fun playWin() = play(winId)
    fun playHint() = play(hintId)

    private fun play(soundId: Int) {
        if (!soundEnabled || soundId == 0) return
        soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
    }
}

package com.bonk.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.bonk.app.R

object BonkAudioPlayer {
    private const val TAG = "BonkAudioPlayer"

    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    private var isLoaded: Boolean = false

    fun init(context: Context) {
        if (soundPool != null) return

        try {
            val appContext = context.applicationContext
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            soundPool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(audioAttributes)
                .build().apply {
                    setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0 && sampleId == soundId) {
                            isLoaded = true
                            Log.d(TAG, "Bonk sound loaded successfully into SoundPool")
                        }
                    }
                    soundId = load(appContext, R.raw.bonk, 1)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize SoundPool: ${e.message}", e)
        }
    }

    fun play(context: Context) {
        val appContext = context.applicationContext
        if (soundPool == null || !isLoaded) {
            init(appContext)
        }

        val pool = soundPool
        if (pool != null && isLoaded && soundId != 0) {
            pool.play(soundId, 1f, 1f, 1, 0, 1f)
            Log.d(TAG, "Played bonk sound via SoundPool")
        } else {
            // Fallback to MediaPlayer
            try {
                MediaPlayer.create(appContext, R.raw.bonk)?.apply {
                    setOnCompletionListener { mp -> mp.release() }
                    start()
                }
                Log.d(TAG, "Played bonk sound via MediaPlayer fallback")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to play bonk sound fallback: ${e.message}", e)
            }
        }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        soundId = 0
        isLoaded = false
    }
}

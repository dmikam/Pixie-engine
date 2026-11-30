package com.pixie.android.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.util.Log
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.MusicTrack
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Standardized Android SoundPool + AudioTrack audio adapter for Pixie Engine.
 *
 * Provides ultra-low-latency audio playback for retro arcade sound effects
 * ([RetroAudioSynthesizer]) alongside seamless looping 8-bit chiptune background
 * music ([RetroChiptuneSynthesizer]).
 */
class AndroidSoundPoolAudioAdapter(val context: Context) : AudioPort {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(16)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundMap = ConcurrentHashMap<AudioEvent, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val musicLock = Any()

    @Volatile
    private var musicTrack: AudioTrack? = null

    @Volatile
    private var activeTrack: MusicTrack = MusicTrack.NONE

    @Volatile
    private var isMusicPaused: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    override var isMuted: Boolean = false
        set(value) {
            field = value
            updateMusicVolume()
        }

    var masterVolume: Float = 0.85f
    var musicVolume: Float = 0.32f
        set(value) {
            field = value.coerceIn(0f, 1f)
            updateMusicVolume()
        }

    var onSoundPlayed: ((AudioEvent) -> Unit)? = null

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            } else {
                Log.w("PixieAudio", "Failed to load sample ID: $sampleId status: $status")
            }
        }

        loadSounds()
    }

    private fun loadSounds() {
        try {
            val audioDir = File(context.cacheDir, "pixie_retro_sounds")
            val soundFiles = RetroAudioSynthesizer.generateAllSounds(audioDir)

            for ((event, file) in soundFiles) {
                val soundId = soundPool.load(file.absolutePath, 1)
                soundMap[event] = soundId
            }
        } catch (e: Exception) {
            Log.e("PixieAudio", "Error initializing procedural retro sounds", e)
        }
    }

    override fun playSound(event: AudioEvent) {
        onSoundPlayed?.invoke(event)
        if (isMuted) return

        val soundId = soundMap[event] ?: return

        // Pitch variations give natural arcade vitality
        val pitch = when (event) {
            AudioEvent.JUMP -> 1.0f + (Math.random().toFloat() * 0.1f - 0.05f)
            AudioEvent.DUCK -> 0.95f
            AudioEvent.COLLECT -> 1.0f + (Math.random().toFloat() * 0.08f)
            AudioEvent.HIT -> 0.9f + (Math.random().toFloat() * 0.2f)
            AudioEvent.SCORE_MILESTONE -> 1.0f
            AudioEvent.GAME_OVER -> 1.0f
            AudioEvent.BUTTON_CLICK -> 1.0f
            AudioEvent.DAY_NIGHT_SHIFT -> 1.0f
            AudioEvent.FIRE_PRIMARY -> 0.98f + (Math.random().toFloat() * 0.08f)
            AudioEvent.FIRE_MISSILE -> 0.95f + (Math.random().toFloat() * 0.1f)
            AudioEvent.EXPLOSION_SMALL -> 0.95f + (Math.random().toFloat() * 0.15f)
            AudioEvent.EXPLOSION_LARGE -> 0.90f + (Math.random().toFloat() * 0.15f)
            AudioEvent.SHIELD_HIT -> 1.0f + (Math.random().toFloat() * 0.1f)
            AudioEvent.POWERUP_PICKUP, AudioEvent.POWERUP_SPAWN -> 1.0f
            AudioEvent.PLATFORMER_JUMP, AudioEvent.PLATFORMER_JUMP_SUPER -> 1.0f + (Math.random().toFloat() * 0.08f - 0.04f)
            AudioEvent.COIN_DING, AudioEvent.POWERUP_COLLECT -> 1.0f + (Math.random().toFloat() * 0.06f)
            AudioEvent.BLOCK_BUMP, AudioEvent.BRICK_BREAK, AudioEvent.ENEMY_STOMP -> 0.95f + (Math.random().toFloat() * 0.15f)
            AudioEvent.CRATE_THROW -> 1.0f + (Math.random().toFloat() * 0.1f)
            AudioEvent.STAGE_CLEAR -> 1.0f
        }

        val volume = when (event) {
            AudioEvent.FIRE_PRIMARY -> masterVolume * 0.65f // softer to prevent ear fatigue during rapid fire
            AudioEvent.FIRE_MISSILE -> masterVolume * 0.85f
            AudioEvent.EXPLOSION_SMALL -> masterVolume * 0.80f
            AudioEvent.EXPLOSION_LARGE -> masterVolume * 1.0f
            AudioEvent.BUTTON_CLICK -> masterVolume * 0.5f
            else -> masterVolume
        }

        // Even if load listener hasn't finished (first few ms), soundPool.play handles gracefully
        soundPool.play(soundId, volume, volume, 1, 0, pitch)
    }

    override fun startMusic(track: MusicTrack) {
        if (isReleased) return
        if (track == MusicTrack.NONE) {
            stopMusic()
            return
        }

        synchronized(musicLock) {
            if (activeTrack == track && musicTrack != null) {
                isMusicPaused = false
                updateMusicVolume()
                try {
                    musicTrack?.play()
                } catch (e: Exception) {
                    Log.w("PixieAudio", "Unable to resume existing music track", e)
                }
                return
            }

            releaseMusicTrackLocked()
            activeTrack = track
            isMusicPaused = false
        }

        Thread({
            try {
                val sampleRate = RetroChiptuneSynthesizer.DEFAULT_SAMPLE_RATE
                val samples = RetroChiptuneSynthesizer.synthesizeTrack(track, sampleRate)
                if (samples.isEmpty() || isReleased || activeTrack != track) return@Thread

                val byteSize = samples.size * 2
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(samples, 0, samples.size)
                audioTrack.setLoopPoints(0, samples.size, -1)

                synchronized(musicLock) {
                    if (isReleased || activeTrack != track) {
                        audioTrack.release()
                        return@Thread
                    }
                    musicTrack = audioTrack
                    audioTrack.setVolume(if (isMuted) 0f else musicVolume)
                    if (!isMusicPaused) {
                        audioTrack.play()
                    }
                }
            } catch (t: Throwable) {
                Log.w("PixieAudio", "Unable to start chiptune background music", t)
            }
        }, "PixieChiptuneBuilder").apply {
            isDaemon = true
            start()
        }
    }

    override fun pauseMusic() {
        synchronized(musicLock) {
            isMusicPaused = true
            try {
                musicTrack?.pause()
            } catch (e: Exception) {
                Log.w("PixieAudio", "Error pausing music track", e)
            }
        }
    }

    override fun resumeMusic() {
        synchronized(musicLock) {
            if (isReleased || activeTrack == MusicTrack.NONE) return
            isMusicPaused = false
            updateMusicVolume()
            try {
                musicTrack?.play()
            } catch (e: Exception) {
                Log.w("PixieAudio", "Error resuming music track", e)
            }
        }
    }

    override fun stopMusic() {
        synchronized(musicLock) {
            activeTrack = MusicTrack.NONE
            isMusicPaused = false
            releaseMusicTrackLocked()
        }
    }

    private fun updateMusicVolume() {
        try {
            musicTrack?.setVolume(if (isMuted) 0f else musicVolume)
        } catch (e: Exception) {
            Log.w("PixieAudio", "Error updating music volume", e)
        }
    }

    private fun releaseMusicTrackLocked() {
        musicTrack?.let { track ->
            try {
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
        musicTrack = null
    }

    fun release() {
        isReleased = true
        stopMusic()
        soundPool.release()
    }
}

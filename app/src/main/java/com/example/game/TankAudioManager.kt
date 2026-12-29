package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Original procedurally synthesized underwater music & soft UI/tank sound effects.
 * 100% generated at runtime with pure math (no external audio files or third-party licenses needed;
 * free for commercial use with no attribution required).
 */
class TankAudioManager {

  enum class Sfx {
    BUBBLE,
    FEED,
    CLEAN,
    BUY,
    COIN,
    LEVEL_UP,
    HEART,
    GRUMPY,
  }

  private val sampleRate = 22_050
  private val sfxExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
    Thread(runnable, "tanktopia-sfx").apply { isDaemon = true }
  }

  @Volatile
  private var lastBubbleSfxMs = 0L

  @Volatile
  private var musicEnabled = true

  @Volatile
  private var soundEnabled = true

  @Volatile
  private var isForeground = false

  @Volatile
  private var released = false

  private var musicTrack: AudioTrack? = null
  private val musicLock = Any()
  private val sfxCache: MutableMap<Sfx, ShortArray> = mutableMapOf()
  private val activeSfxTracks = java.util.Collections.synchronizedSet(mutableSetOf<AudioTrack>())

  private val audioAttrs: AudioAttributes by lazy {
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_GAME)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
  }

  private val musicAttrs: AudioAttributes by lazy {
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_GAME)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()
  }

  fun configure(musicOn: Boolean, soundOn: Boolean) {
    musicEnabled = musicOn
    soundEnabled = soundOn
    syncMusicPlayback()
  }

  fun setForeground(foreground: Boolean) {
    isForeground = foreground
    syncMusicPlayback()
  }

  private fun syncMusicPlayback() {
    if (released) return
    val shouldPlay = isForeground && musicEnabled
    sfxExecutor.execute {
      if (released) return@execute
      synchronized(musicLock) {
        if (shouldPlay) {
          startMusicInternal()
        } else {
          pauseMusicInternal()
        }
      }
    }
  }

  private fun startMusicInternal() {
    runCatching {
      val existing = musicTrack
      if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
        if (existing.playState != AudioTrack.PLAYSTATE_PLAYING) {
          existing.play()
        }
        return
      }
      val pcm = buildMusicLoopPcm()
      val byteSize = pcm.size * 2
      val track = AudioTrack.Builder()
        .setAudioAttributes(musicAttrs)
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
        )
        .setBufferSizeInBytes(byteSize)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

      track.write(pcm, 0, pcm.size)
      track.setLoopPoints(0, pcm.size, -1)
      track.setVolume(0.24f)
      if (musicEnabled && isForeground && !released) {
        track.play()
      }
      musicTrack = track
    }
  }

  private fun pauseMusicInternal() {
    runCatching {
      musicTrack?.let { track ->
        if (track.state == AudioTrack.STATE_INITIALIZED && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
          track.pause()
        }
      }
    }
  }

  fun playSfx(sfx: Sfx) {
    if (released || !soundEnabled || !isForeground) return
    if (sfx == Sfx.BUBBLE) {
      val now = System.currentTimeMillis()
      if (now - lastBubbleSfxMs < 110L) return
      lastBubbleSfxMs = now
    }
    if (activeSfxTracks.size >= 6) return
    sfxExecutor.execute {
      if (released || !soundEnabled || !isForeground) return@execute
      runCatching {
        val pcm = sfxCache.getOrPut(sfx) { buildSfxPcm(sfx) }
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
          .setAudioAttributes(audioAttrs)
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(byteSize)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(pcm, 0, pcm.size)
        track.setVolume(when (sfx) {
          Sfx.BUBBLE -> 0.42f
          Sfx.FEED -> 0.48f
          Sfx.CLEAN -> 0.46f
          Sfx.BUY -> 0.52f
          Sfx.COIN -> 0.52f
          Sfx.LEVEL_UP -> 0.55f
          Sfx.HEART -> 0.36f
          Sfx.GRUMPY -> 0.34f
        })
        activeSfxTracks.add(track)
        track.play()
        val durationMs = ((pcm.size * 1000L) / sampleRate) + 45L
        sfxExecutor.schedule(
          {
            activeSfxTracks.remove(track)
            runCatching {
              if (track.state == AudioTrack.STATE_INITIALIZED) track.stop()
              track.release()
            }
          },
          durationMs.coerceAtMost(950L),
          TimeUnit.MILLISECONDS,
        )
      }
    }
  }

  fun release() {
    released = true
    isForeground = false
    runCatching {
      synchronized(musicLock) {
        musicTrack?.let { track ->
          if (track.state == AudioTrack.STATE_INITIALIZED) {
            track.stop()
          }
          track.release()
        }
        musicTrack = null
      }
      synchronized(activeSfxTracks) {
        activeSfxTracks.forEach { track ->
          runCatching {
            if (track.state == AudioTrack.STATE_INITIALIZED) track.stop()
            track.release()
          }
        }
        activeSfxTracks.clear()
      }
    }
    sfxExecutor.shutdownNow()
  }

  // ---- Original Procedural Music Loop (~16s seamless soothing aquarium lullaby) ----

  private fun buildMusicLoopPcm(): ShortArray {
    val durationSec = 16.0
    val totalSamples = (sampleRate * durationSec).toInt()
    val mix = DoubleArray(totalSamples)

    // Warm Cmaj9 -> Am9 -> Fmaj7 -> G6 chord progression (4 seconds each)
    val chords = listOf(
      0.0 to doubleArrayOf(130.81, 196.00, 246.94, 293.66), // C3 G3 B3 D4
      4.0 to doubleArrayOf(110.00, 164.81, 246.94, 261.63), // A2 E3 B3 C4
      8.0 to doubleArrayOf(174.61, 220.00, 261.63, 329.63), // F3 A3 C4 E4
      12.0 to doubleArrayOf(196.00, 246.94, 293.66, 329.63), // G3 B3 D4 E4
    )
    chords.forEach { (startSec, notes) ->
      notes.forEachIndexed { idx, freq ->
        addSoftPadNote(mix, startSec, 4.4, freq, 0.068 - idx * 0.006, wrapLoop = true)
      }
    }

    // Gentle marimba/bubble water droplets melody over the chords
    val melody = listOf(
      0.5 to 523.25, 1.5 to 659.25, 2.5 to 587.33, 3.25 to 783.99,
      4.5 to 659.25, 5.5 to 523.25, 6.5 to 493.88, 7.25 to 587.33,
      8.5 to 698.46, 9.5 to 659.25, 10.5 to 523.25, 11.25 to 659.25,
      12.5 to 783.99, 13.5 to 659.25, 14.5 to 587.33, 15.25 to 493.88,
    )
    melody.forEach { (startSec, freq) ->
      addBellPluck(mix, startSec, 1.6, freq, 0.095, wrapLoop = true)
    }

    return toShortArray(mix, gain = 0.85)
  }

  // ---- Original Procedural Sound Effects ----

  private fun buildSfxPcm(sfx: Sfx): ShortArray = when (sfx) {
    Sfx.BUBBLE -> {
      val mix = DoubleArray((sampleRate * 0.16).toInt())
      addChirp(mix, 0.0, 0.13, startHz = 320.0, endHz = 760.0, amp = 0.48)
      toShortArray(mix)
    }
    Sfx.FEED -> {
      val mix = DoubleArray((sampleRate * 0.34).toInt())
      addChirp(mix, 0.00, 0.09, startHz = 420.0, endHz = 690.0, amp = 0.34)
      addChirp(mix, 0.08, 0.09, startHz = 510.0, endHz = 820.0, amp = 0.28)
      addChirp(mix, 0.16, 0.10, startHz = 390.0, endHz = 660.0, amp = 0.30)
      toShortArray(mix)
    }
    Sfx.CLEAN -> {
      val mix = DoubleArray((sampleRate * 0.56).toInt())
      val freqs = doubleArrayOf(587.33, 783.99, 987.77, 1174.66, 1567.98)
      freqs.forEachIndexed { idx, f ->
        addBellPluck(mix, idx * 0.065, 0.28, f, 0.22, wrapLoop = false)
      }
      toShortArray(mix)
    }
    Sfx.BUY -> {
      val mix = DoubleArray((sampleRate * 0.36).toInt())
      addBellPluck(mix, 0.0, 0.22, 659.25, 0.32, wrapLoop = false)
      addBellPluck(mix, 0.075, 0.26, 987.77, 0.36, wrapLoop = false)
      toShortArray(mix)
    }
    Sfx.COIN -> {
      val mix = DoubleArray((sampleRate * 0.32).toInt())
      addBellPluck(mix, 0.0, 0.18, 987.77, 0.30, wrapLoop = false)
      addBellPluck(mix, 0.07, 0.23, 1318.51, 0.34, wrapLoop = false)
      toShortArray(mix)
    }
    Sfx.LEVEL_UP -> {
      val mix = DoubleArray((sampleRate * 0.85).toInt())
      val fanfare = listOf(
        0.00 to 523.25,
        0.10 to 659.25,
        0.20 to 783.99,
        0.30 to 1046.50,
        0.42 to 1174.66,
      )
      fanfare.forEachIndexed { idx, (t, f) ->
        addBellPluck(mix, t, 0.42, f, if (idx == fanfare.lastIndex) 0.34 else 0.24, wrapLoop = false)
      }
      toShortArray(mix)
    }
    Sfx.HEART -> {
      val mix = DoubleArray((sampleRate * 0.26).toInt())
      addBellPluck(mix, 0.0, 0.16, 783.99, 0.22, wrapLoop = false)
      addBellPluck(mix, 0.07, 0.18, 1046.50, 0.24, wrapLoop = false)
      toShortArray(mix)
    }
    Sfx.GRUMPY -> {
      val mix = DoubleArray((sampleRate * 0.24).toInt())
      addChirp(mix, 0.0, 0.20, startHz = 250.0, endHz = 155.0, amp = 0.32)
      toShortArray(mix)
    }
  }

  private fun addSoftPadNote(
    mix: DoubleArray,
    startSec: Double,
    durSec: Double,
    freq: Double,
    amp: Double,
    wrapLoop: Boolean,
  ) {
    val startIdx = (startSec * sampleRate).toInt()
    val len = (durSec * sampleRate).toInt()
    val n = mix.size
    for (i in 0 until len) {
      val idx = if (wrapLoop) (startIdx + i) % n else (startIdx + i)
      if (idx !in 0 until n) continue
      val t = i.toDouble() / sampleRate
      val progress = i.toDouble() / len.toDouble()
      val env = sin(progress * PI).let { it * it }
      val wave = sin(2.0 * PI * freq * t) * 0.78 +
        sin(2.0 * PI * (freq * 1.003) * t) * 0.22
      mix[idx] += wave * env * amp
    }
  }

  private fun addBellPluck(
    mix: DoubleArray,
    startSec: Double,
    durSec: Double,
    freq: Double,
    amp: Double,
    wrapLoop: Boolean,
  ) {
    val startIdx = (startSec * sampleRate).toInt()
    val len = (durSec * sampleRate).toInt()
    val n = mix.size
    for (i in 0 until len) {
      val idx = if (wrapLoop) (startIdx + i) % n else (startIdx + i)
      if (idx !in 0 until n) continue
      val t = i.toDouble() / sampleRate
      val attack = (t / 0.012).coerceAtMost(1.0)
      val decay = exp(-t * 4.5)
      val wave = sin(2.0 * PI * freq * t) * 0.80 +
        sin(2.0 * PI * freq * 2.0 * t) * 0.16 * exp(-t * 9.0) +
        sin(2.0 * PI * freq * 3.0 * t) * 0.04 * exp(-t * 14.0)
      mix[idx] += wave * attack * decay * amp
    }
  }

  private fun addChirp(
    mix: DoubleArray,
    startSec: Double,
    durSec: Double,
    startHz: Double,
    endHz: Double,
    amp: Double,
  ) {
    val startIdx = (startSec * sampleRate).toInt()
    val len = (durSec * sampleRate).toInt()
    var phase = 0.0
    for (i in 0 until len) {
      val idx = startIdx + i
      if (idx !in mix.indices) continue
      val p = i.toDouble() / len.toDouble()
      val hz = startHz + (endHz - startHz) * p * p
      phase += 2.0 * PI * hz / sampleRate
      val env = sin(p * PI)
      mix[idx] += sin(phase) * env * amp
    }
  }

  private fun toShortArray(mix: DoubleArray, gain: Double = 1.0): ShortArray {
    val out = ShortArray(mix.size)
    for (i in mix.indices) {
      val sample = (mix[i] * gain).coerceIn(-0.98, 0.98)
      out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }
}

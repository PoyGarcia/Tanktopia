package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.util.Calendar
import java.util.TimeZone

enum class DayPhase(val label: String) {
  DAWN("Dawn"),
  DAY("Day"),
  DUSK("Dusk"),
  NIGHT("Night"),
}

data class TankLightingPalette(
  val phase: DayPhase,
  val hourLabel: String,
  val topRimColor: Color,
  val waterTop: Color,
  val waterMid: Color,
  val waterDeep: Color,
  val waveColor: Color,
  val tintOverlay: Color,
  val rayAlpha: Float,
  val bedTop: Color,
  val bedDeep: Color,
  val isNight: Boolean,
  val nightStarAlpha: Float,
)

/**
 * Pure day/night cycle calculator using effective phone time (dawn 5-7, day 7-17, dusk 17-19, night 19-5).
 * Smoothly blends water and sky tints across dawn and dusk transitions.
 */
object DayNightEngine {

  fun phaseForHour(hourOfDay: Float): DayPhase = when {
    hourOfDay >= GameConfig.DAWN_START_HOUR && hourOfDay < GameConfig.DAY_START_HOUR -> DayPhase.DAWN
    hourOfDay >= GameConfig.DAY_START_HOUR && hourOfDay < GameConfig.DUSK_START_HOUR -> DayPhase.DAY
    hourOfDay >= GameConfig.DUSK_START_HOUR && hourOfDay < GameConfig.NIGHT_START_HOUR -> DayPhase.DUSK
    else -> DayPhase.NIGHT
  }

  fun fractionalHour(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Float {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = epochMs
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    return h + m / 60f
  }

  fun formatClockTime(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = epochMs
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    return String.format("%02d:%02d", h, m)
  }

  fun paletteForTime(
    effectiveNowMs: Long,
    lightOn: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): TankLightingPalette {
    val h = fractionalHour(effectiveNowMs, timeZone)
    val phase = phaseForHour(h)

    // Keyframe colors for natural (unlit) tank water
    val nightTop = Color(0xFF172D4A)
    val nightMid = Color(0xFF0E223D)
    val nightDeep = Color(0xFF071529)
    val nightRim = Color(0xFF0B1829)
    val nightWave = Color(0xFF426A8C)
    val nightTint = Color(0xFF070F24).copy(alpha = 0.34f)
    val nightBedTop = Color(0xFF12273D)
    val nightBedDeep = Color(0xFF091524)

    val dawnTop = Color(0xFF6DA6B8)
    val dawnMid = Color(0xFF3E7896)
    val dawnDeep = Color(0xFF204868)
    val dawnRim = Color(0xFF3A4B63)
    val dawnWave = Color(0xFFFFCBA4)
    val dawnTint = Color(0xFFFFA97A).copy(alpha = 0.14f)
    val dawnBedTop = Color(0xFF265266)
    val dawnBedDeep = Color(0xFF142E40)

    val dayTop = Color(0xFF3AB8CF)
    val dayMid = Color(0xFF1F7F9E)
    val dayDeep = Color(0xFF104B66)
    val dayRim = Color(0xFF1A5A70)
    val dayWave = Color(0xFF7BE8F0)
    val dayTint = Color.Transparent
    val dayBedTop = Color(0xFF1A596E)
    val dayBedDeep = Color(0xFF0D3547)

    val duskTop = Color(0xFF5D7FA3)
    val duskMid = Color(0xFF34567A)
    val duskDeep = Color(0xFF1B3052)
    val duskRim = Color(0xFF3B304D)
    val duskWave = Color(0xFFFFB27A)
    val duskTint = Color(0xFFCC5F4F).copy(alpha = 0.18f)
    val duskBedTop = Color(0xFF23415C)
    val duskBedDeep = Color(0xFF112136)

    // Smooth blend factor across dawn (5..7) and dusk (17..19)
    val (wTop, wMid, wDeep, rim, wave, tint, bedT, bedD, baseRay, starAlpha) = when {
      h >= 5f && h < 6f -> {
        val f = h - 5f
        Blend(
          lerp(nightTop, dawnTop, f),
          lerp(nightMid, dawnMid, f),
          lerp(nightDeep, dawnDeep, f),
          lerp(nightRim, dawnRim, f),
          lerp(nightWave, dawnWave, f),
          lerp(nightTint, dawnTint, f),
          lerp(nightBedTop, dawnBedTop, f),
          lerp(nightBedDeep, dawnBedDeep, f),
          0.02f + 0.03f * f,
          (1f - f) * 0.65f,
        )
      }
      h >= 6f && h < 7f -> {
        val f = h - 6f
        Blend(
          lerp(dawnTop, dayTop, f),
          lerp(dawnMid, dayMid, f),
          lerp(dawnDeep, dayDeep, f),
          lerp(dawnRim, dayRim, f),
          lerp(dawnWave, dayWave, f),
          lerp(dawnTint, dayTint, f),
          lerp(dawnBedTop, dayBedTop, f),
          lerp(dawnBedDeep, dayBedDeep, f),
          0.05f + 0.04f * f,
          0f,
        )
      }
      h >= 7f && h < 17f -> {
        Blend(dayTop, dayMid, dayDeep, dayRim, dayWave, dayTint, dayBedTop, dayBedDeep, 0.09f, 0f)
      }
      h >= 17f && h < 18f -> {
        val f = h - 17f
        Blend(
          lerp(dayTop, duskTop, f),
          lerp(dayMid, duskMid, f),
          lerp(dayDeep, duskDeep, f),
          lerp(dayRim, duskRim, f),
          lerp(dayWave, duskWave, f),
          lerp(dayTint, duskTint, f),
          lerp(dayBedTop, duskBedTop, f),
          lerp(dayBedDeep, duskBedDeep, f),
          0.09f - 0.04f * f,
          0f,
        )
      }
      h >= 18f && h < 19f -> {
        val f = h - 18f
        Blend(
          lerp(duskTop, nightTop, f),
          lerp(duskMid, nightMid, f),
          lerp(duskDeep, nightDeep, f),
          lerp(duskRim, nightRim, f),
          lerp(duskWave, nightWave, f),
          lerp(duskTint, nightTint, f),
          lerp(duskBedTop, nightBedTop, f),
          lerp(duskBedDeep, nightBedDeep, f),
          0.05f - 0.05f * f,
          f * 0.85f,
        )
      }
      else -> {
        Blend(nightTop, nightMid, nightDeep, nightRim, nightWave, nightTint, nightBedTop, nightBedDeep, 0.0f, 0.85f)
      }
    }

    // Tank overhead light warms/brightens dark hours comfortably; light OFF at night is dim but playable.
    val lightBoost = if (lightOn) {
      when (phase) {
        DayPhase.NIGHT -> 0.42f
        DayPhase.DUSK -> 0.28f
        DayPhase.DAWN -> 0.20f
        DayPhase.DAY -> 0.0f
      }
    } else {
      0f
    }

    val finalTop = if (lightOn) lerp(wTop, dayTop, lightBoost) else lerp(wTop, Color(0xFF0A1D2B), if (phase == DayPhase.NIGHT) 0.22f else 0.35f)
    val finalMid = if (lightOn) lerp(wMid, dayMid, lightBoost) else lerp(wMid, Color(0xFF071624), if (phase == DayPhase.NIGHT) 0.22f else 0.35f)
    val finalDeep = if (lightOn) lerp(wDeep, dayDeep, lightBoost) else lerp(wDeep, Color(0xFF040F1A), if (phase == DayPhase.NIGHT) 0.20f else 0.32f)
    val finalTint = if (lightOn) tint.copy(alpha = tint.alpha * 0.35f) else tint.copy(alpha = (tint.alpha + 0.08f).coerceAtMost(0.42f))
    val finalRay = if (lightOn) maxOf(baseRay, if (phase == DayPhase.NIGHT) 0.055f else baseRay) else baseRay * 0.25f

    return TankLightingPalette(
      phase = phase,
      hourLabel = formatClockTime(effectiveNowMs, timeZone),
      topRimColor = rim,
      waterTop = finalTop,
      waterMid = finalMid,
      waterDeep = finalDeep,
      waveColor = if (lightOn && phase == DayPhase.NIGHT) lerp(wave, dayWave, 0.45f) else wave,
      tintOverlay = finalTint,
      rayAlpha = finalRay,
      bedTop = if (lightOn) lerp(bedT, dayBedTop, lightBoost) else bedT,
      bedDeep = if (lightOn) lerp(bedD, dayBedDeep, lightBoost) else bedD,
      isNight = phase == DayPhase.NIGHT,
      nightStarAlpha = starAlpha,
    )
  }

  private data class Blend(
    val wTop: Color,
    val wMid: Color,
    val wDeep: Color,
    val rim: Color,
    val wave: Color,
    val tint: Color,
    val bedT: Color,
    val bedD: Color,
    val baseRay: Float,
    val starAlpha: Float,
  )
}

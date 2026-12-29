package com.example.game.sprites

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Vector-styled 64x48 fish sprites for all 15 species (4 swim frames + 2 sick frames each),
 * cached per (speciesId, colorVariant). Variant 0 uses the exact original PNG unchanged.
 * Sprites face RIGHT by default; flip horizontally (scaleX = -1f) when swimming LEFT.
 */
object FishSprites {
  data class SpriteSet(
    val frames: List<ImageBitmap>,
    val sickFrames: List<ImageBitmap>,
    val isHiRes: Boolean = true,
  ) {
    val frameA: ImageBitmap get() = frames[0]
    val frameB: ImageBitmap get() = frames[frames.size.coerceAtMost(2) - 1]
    val sickA: ImageBitmap get() = sickFrames[0]
    val sickB: ImageBitmap get() = sickFrames[sickFrames.lastIndex]
  }

  private val cache = mutableMapOf<String, SpriteSet>()

  fun get(speciesId: String, colorVariant: Int = 0): SpriteSet {
    val safeVariant = colorVariant.coerceIn(0, 2)
    val key = "${speciesId}_v$safeVariant"
    return cache.getOrPut(key) {
      if (safeVariant == 0) {
        buildBase(speciesId)
      } else {
        val base = get(speciesId, 0)
        SpriteSet(
          frames = base.frames.map { FishColorMorph.recolor(it, speciesId, safeVariant) },
          sickFrames = base.sickFrames.map { FishColorMorph.recolor(it, speciesId, safeVariant) },
          isHiRes = true,
        )
      }
    }
  }

  /**
   * Relative draw scale in the 640x360 tank canvas tuned so all 10 full-grown fish
   * fit comfortably on a 6.5-inch landscape screen without crowding or lag.
   */
  fun tankScale(speciesId: String): Float = when (speciesId) {
    "zebra_danio" -> 0.68f
    "platy" -> 0.72f
    "molly" -> 0.74f
    "clownfish" -> 0.74f
    "guppy" -> 0.76f
    "goldfish" -> 0.78f
    "pearl_gourami" -> 0.80f
    "ram_cichlid" -> 0.76f
    "betta" -> 0.82f
    "angelfish" -> 0.86f
    "discus" -> 0.86f
    "koi" -> 0.90f
    "flowerhorn" -> 0.88f
    "oscar" -> 0.90f
    "arowana" -> 0.98f
    else -> 0.76f
  }

  fun clearCache() {
    cache.clear()
  }

  private fun buildBase(speciesId: String): SpriteSet {
    val primary = loadSpeciesPngs(speciesId)
    if (primary != null) return primary
    return loadSpeciesPngs("guppy")
      ?: error("Missing fish sprite PNG assets for '$speciesId' and fallback 'guppy'")
  }

  private fun loadSpeciesPngs(speciesId: String): SpriteSet? {
    val pngFrames = (0..3).mapNotNull { idx ->
      SpriteDecoder.loadPngOrNull("fish_${speciesId}_$idx")
    }
    if (pngFrames.size != 4) return null
    val sick0 = SpriteDecoder.loadPngOrNull("fish_${speciesId}_sick_0") ?: pngFrames[0]
    val sick1 = SpriteDecoder.loadPngOrNull("fish_${speciesId}_sick_1") ?: sick0
    return SpriteSet(
      frames = pngFrames,
      sickFrames = listOf(sick0, sick1),
      isHiRes = true,
    )
  }
}

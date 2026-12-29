package com.example.game.sprites

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Vector-styled 64x48 fish sprites for all 10 species (4 swim frames + 2 sick frames each).
 * Sprites face RIGHT by default; flip horizontally (scaleX = -1f) when swimming LEFT.
 * Each asset lives in res/drawable-nodpi/fish_<speciesId>_<0..3>.png and
 * fish_<speciesId>_sick_<0..1>.png so individual fish can be replaced anytime.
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

  fun get(speciesId: String): SpriteSet =
    cache.getOrPut(speciesId) { build(speciesId) }

  /**
   * Relative draw scale in the 640x360 tank canvas so larger display species
   * (Betta, Angelfish, Discus, Arowana) read as majestically larger than tiny schooling fish.
   */
  fun tankScale(speciesId: String): Float = when (speciesId) {
    "zebra_danio" -> 0.80f
    "platy" -> 0.86f
    "molly" -> 0.88f
    "clownfish" -> 0.88f
    "guppy" -> 0.90f
    "goldfish" -> 0.92f
    "betta" -> 0.96f
    "angelfish" -> 1.02f
    "discus" -> 1.02f
    "arowana" -> 1.14f
    else -> 0.90f
  }

  fun clearCache() {
    cache.clear()
  }

  private fun build(speciesId: String): SpriteSet {
    val primary = loadSpeciesPngs(speciesId)
    if (primary != null) return primary
    // Safe fallback to the default starter species if an unknown speciesId is ever passed.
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

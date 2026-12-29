package com.example.game.sprites

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Defines 3 clearly distinct color variants per species.
 * Variant 0 ALWAYS returns the exact original PNG bitmap so existing player fish keep their look.
 */
object FishColorMorph {

  data class ColorVariant(
    val index: Int,
    val name: String,
    val swatchHex: Long,
    val accentHex: Long,
  )

  private sealed interface Morph {
    data object Original : Morph
    data class HueShift(
      val degrees: Float,
      val satMul: Float = 1.05f,
      val valMul: Float = 1.0f,
    ) : Morph
    data class TintBody(
      val targetR: Float,
      val targetG: Float,
      val targetB: Float,
      val strength: Float,
      val valMul: Float = 1.0f,
      val preserveWarmHue: Boolean = false,
    ) : Morph
    data class AccentAndShift(
      val shiftRedToDeg: Float,
      val shiftOtherDeg: Float,
      val satMul: Float = 1.08f,
      val valMul: Float = 1.0f,
    ) : Morph
    data class InvertLightness(
      val warmTintR: Float,
      val warmTintG: Float,
      val warmTintB: Float,
      val satBoost: Float = 0.25f,
    ) : Morph
  }

  private data class VariantEntry(
    val meta: ColorVariant,
    val morph: Morph,
  )

  private val CATALOG: Map<String, List<VariantEntry>> = mapOf(
    "guppy" to listOf(
      VariantEntry(ColorVariant(0, "Sunset Teal", 0xFF47D1D9, 0xFFFF9B42), Morph.Original),
      VariantEntry(ColorVariant(1, "Berry Violet", 0xFFA26BFF, 0xFFFF6E9C), Morph.HueShift(95f, 1.12f, 0.98f)),
      VariantEntry(ColorVariant(2, "Emerald Lime", 0xFF39D47A, 0xFF42A8FF), Morph.HueShift(205f, 1.10f, 1.02f)),
    ),
    "goldfish" to listOf(
      VariantEntry(ColorVariant(0, "Classic Gold", 0xFFFF8F24, 0xFFFFD447), Morph.Original),
      VariantEntry(ColorVariant(1, "Ruby Red", 0xFFE83A52, 0xFFFF7A6E), Morph.HueShift(-32f, 1.18f, 0.92f)),
      VariantEntry(ColorVariant(2, "Lemon Pearl", 0xFFF2D649, 0xFFFFF4A8), Morph.HueShift(28f, 0.92f, 1.08f)),
    ),
    "molly" to listOf(
      VariantEntry(ColorVariant(0, "Midnight", 0xFF384254, 0xFF6B7B94), Morph.Original),
      VariantEntry(ColorVariant(1, "Snow Pearl", 0xFFEDEFF5, 0xFFB8D4E6), Morph.InvertLightness(0.95f, 0.97f, 1.0f, 0.14f)),
      VariantEntry(ColorVariant(2, "Amber Sun", 0xFFF09832, 0xFFFFD56E), Morph.InvertLightness(1.0f, 0.68f, 0.28f, 0.65f)),
    ),
    "platy" to listOf(
      VariantEntry(ColorVariant(0, "Coral Sunset", 0xFFFF6B42, 0xFFFFC14D), Morph.Original),
      VariantEntry(ColorVariant(1, "Orchid Pink", 0xFFE854A8, 0xFFFF9BD6), Morph.HueShift(-45f, 1.15f, 1.0f)),
      VariantEntry(ColorVariant(2, "Ocean Blue", 0xFF32A2F0, 0xFF6EE2FF), Morph.HueShift(185f, 1.10f, 0.98f)),
    ),
    "zebra_danio" to listOf(
      VariantEntry(ColorVariant(0, "Silver Stripe", 0xFF42688F, 0xFFBFD4E6), Morph.Original),
      VariantEntry(ColorVariant(1, "Starlight Pink", 0xFFFF6BB5, 0xFFFFB8DE), Morph.TintBody(255f, 108f, 184f, 0.72f, 1.08f)),
      VariantEntry(ColorVariant(2, "Electric Gold", 0xFFF5D130, 0xFFFFF09C), Morph.TintBody(248f, 208f, 52f, 0.74f, 1.10f)),
    ),
    "betta" to listOf(
      VariantEntry(ColorVariant(0, "Royal Magenta", 0xFFD93B80, 0xFF8C52FF), Morph.Original),
      VariantEntry(ColorVariant(1, "Sapphire", 0xFF2876F0, 0xFF56D4FF), Morph.HueShift(-115f, 1.15f, 1.02f)),
      VariantEntry(ColorVariant(2, "Jade Dragon", 0xFF22C28E, 0xFFFFB84D), Morph.HueShift(165f, 1.12f, 1.02f)),
    ),
    "angelfish" to listOf(
      VariantEntry(ColorVariant(0, "Silver Sail", 0xFFB8CFD9, 0xFF2E3C47), Morph.Original),
      VariantEntry(ColorVariant(1, "Golden Marble", 0xFFF2C249, 0xFF6E5020), Morph.TintBody(248f, 198f, 74f, 0.62f, 1.04f)),
      VariantEntry(ColorVariant(2, "Twilight Blue", 0xFF4B8CE8, 0xFF1F2B47), Morph.TintBody(72f, 148f, 240f, 0.60f, 0.96f)),
    ),
    "pearl_gourami" to listOf(
      VariantEntry(ColorVariant(0, "Rose Pearl", 0xFFA6A0B0, 0xFFF57434), Morph.Original),
      VariantEntry(ColorVariant(1, "Honey Gold", 0xFFE8B848, 0xFFFF7A30), Morph.TintBody(240f, 190f, 70f, 0.58f, 1.05f, preserveWarmHue = true)),
      VariantEntry(ColorVariant(2, "Lagoon Opal", 0xFF52B8C9, 0xFF66E6D4), Morph.HueShift(165f, 1.05f, 1.02f)),
    ),
    "ram_cichlid" to listOf(
      VariantEntry(ColorVariant(0, "German Blue", 0xFF56B6E0, 0xFFF5C846), Morph.Original),
      VariantEntry(ColorVariant(1, "Electric Violet", 0xFF9C6BFF, 0xFF66E6FF), Morph.HueShift(75f, 1.15f, 1.02f)),
      VariantEntry(ColorVariant(2, "Sunset Gold", 0xFFFF9F38, 0xFFFF5E6B), Morph.HueShift(-52f, 1.18f, 1.04f)),
    ),
    "clownfish" to listOf(
      VariantEntry(ColorVariant(0, "Reef Orange", 0xFFFF7024, 0xFFFFFFFF), Morph.Original),
      VariantEntry(ColorVariant(1, "Crimson Maroon", 0xFFD93242, 0xFFFFD8D0), Morph.HueShift(-24f, 1.12f, 0.88f)),
      VariantEntry(ColorVariant(2, "Frost Storm", 0xFF4284E8, 0xFFF5FAFF), Morph.HueShift(192f, 1.05f, 1.02f)),
    ),
    "discus" to listOf(
      VariantEntry(ColorVariant(0, "Turquoise Jewel", 0xFF3BD1D9, 0xFFF5A842), Morph.Original),
      VariantEntry(ColorVariant(1, "Cobalt Blue", 0xFF366EF5, 0xFFFF7CA8), Morph.HueShift(48f, 1.16f, 0.98f)),
      VariantEntry(ColorVariant(2, "Fire Pigeon", 0xFFFF6842, 0xFFFFE066), Morph.HueShift(185f, 1.18f, 1.02f)),
    ),
    "koi" to listOf(
      VariantEntry(ColorVariant(0, "Kohaku Red", 0xFFEE4224, 0xFFFFF8F0), Morph.Original),
      VariantEntry(ColorVariant(1, "Yamabuki Gold", 0xFFF2BC24, 0xFFFFF6DE), Morph.AccentAndShift(42f, 35f, 1.06f, 1.02f)),
      VariantEntry(ColorVariant(2, "Azure Showa", 0xFF347AE8, 0xFFEBF4FF), Morph.AccentAndShift(212f, 200f, 1.02f, 1.0f)),
    ),
    "flowerhorn" to listOf(
      VariantEntry(ColorVariant(0, "Crimson Pearl", 0xFFF04E70, 0xFF3DB8CC), Morph.Original),
      VariantEntry(ColorVariant(1, "Royal Amethyst", 0xFFA252F0, 0xFF66F2FF), Morph.HueShift(-65f, 1.14f, 1.0f)),
      VariantEntry(ColorVariant(2, "Golden Base", 0xFFF2A428, 0xFF56E0C8), Morph.HueShift(38f, 1.12f, 1.03f)),
    ),
    "oscar" to listOf(
      VariantEntry(ColorVariant(0, "Tiger Oscar", 0xFF3A3438, 0xFFF46620), Morph.Original),
      VariantEntry(ColorVariant(1, "Albino Red", 0xFFF5E6D6, 0xFFFF5238), Morph.InvertLightness(1.0f, 0.88f, 0.78f, 0.28f)),
      VariantEntry(ColorVariant(2, "Copper Slate", 0xFF284858, 0xFFFFB830), Morph.HueShift(28f, 1.12f, 1.08f)),
    ),
    "arowana" to listOf(
      VariantEntry(ColorVariant(0, "Silver Dragon", 0xFFC2DDE6, 0xFF6294A8), Morph.Original),
      VariantEntry(ColorVariant(1, "24K Gold", 0xFFFFCC3D, 0xFFD98618), Morph.TintBody(255f, 198f, 52f, 0.72f, 1.04f)),
      VariantEntry(ColorVariant(2, "Super Red", 0xFFEA4638, 0xFFFF8F42), Morph.TintBody(242f, 68f, 50f, 0.72f, 0.96f)),
    ),
  )

  fun variantsFor(speciesId: String): List<ColorVariant> =
    (CATALOG[speciesId] ?: CATALOG.getValue("guppy")).map { it.meta }

  fun variantMeta(speciesId: String, variantIndex: Int): ColorVariant {
    val list = CATALOG[speciesId] ?: CATALOG.getValue("guppy")
    return list[variantIndex.coerceIn(0, list.lastIndex)].meta
  }

  fun recolor(source: ImageBitmap, speciesId: String, variantIndex: Int): ImageBitmap {
    val list = CATALOG[speciesId] ?: CATALOG.getValue("guppy")
    val entry = list[variantIndex.coerceIn(0, list.lastIndex)]
    if (entry.morph is Morph.Original) return source

    val srcBmp = source.asAndroidBitmap()
    val w = srcBmp.width
    val h = srcBmp.height
    val pixels = IntArray(w * h)
    srcBmp.getPixels(pixels, 0, w, 0, 0, w, h)
    val hsv = FloatArray(3)
    val out = IntArray(w * h)

    for (i in pixels.indices) {
      val px = pixels[i]
      val a = AndroidColor.alpha(px)
      if (a < 16) {
        out[i] = 0
        continue
      }
      val r = AndroidColor.red(px)
      val g = AndroidColor.green(px)
      val b = AndroidColor.blue(px)
      val maxC = max(r, max(g, b))
      val minC = min(r, min(g, b))
      val satRaw = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()

      // Preserve crisp dark outlines and tiny white eye speculars untouched
      val isDarkOutline = maxC < 40 && entry.morph !is Morph.InvertLightness
      val isPureSpecular = r > 240 && g > 240 && b > 240
      if (isDarkOutline || isPureSpecular) {
        out[i] = px
        continue
      }

      out[i] = when (val m = entry.morph) {
        Morph.Original -> px
        is Morph.HueShift -> {
          AndroidColor.RGBToHSV(r, g, b, hsv)
          if (hsv[1] < 0.08f) {
            px
          } else {
            hsv[0] = ((hsv[0] + m.degrees) % 360f + 360f) % 360f
            hsv[1] = (hsv[1] * m.satMul).coerceIn(0f, 1f)
            hsv[2] = (hsv[2] * m.valMul).coerceIn(0f, 1f)
            AndroidColor.HSVToColor(a, hsv)
          }
        }
        is Morph.TintBody -> {
          if (m.preserveWarmHue && r > b + 40 && r > g + 15) {
            px
          } else {
            val lum = (r * 0.299f + g * 0.587f + b * 0.114f) / 255f
            val nr = ((r * (1f - m.strength)) + (m.targetR * lum * m.strength)) * m.valMul
            val ng = ((g * (1f - m.strength)) + (m.targetG * lum * m.strength)) * m.valMul
            val nb = ((b * (1f - m.strength)) + (m.targetB * lum * m.strength)) * m.valMul
            AndroidColor.argb(a, nr.toInt().coerceIn(0, 255), ng.toInt().coerceIn(0, 255), nb.toInt().coerceIn(0, 255))
          }
        }
        is Morph.AccentAndShift -> {
          AndroidColor.RGBToHSV(r, g, b, hsv)
          if (satRaw < 0.18f || maxC < 52) {
            px
          } else {
            val shift = if (hsv[0] < 45f || hsv[0] > 320f) m.shiftRedToDeg else m.shiftOtherDeg
            hsv[0] = ((hsv[0] + shift) % 360f + 360f) % 360f
            hsv[1] = (hsv[1] * m.satMul).coerceIn(0f, 1f)
            hsv[2] = (hsv[2] * m.valMul).coerceIn(0f, 1f)
            AndroidColor.HSVToColor(a, hsv)
          }
        }
        is Morph.InvertLightness -> {
          // Keep true black outlines (< 28) dark; gently flip dark body fills to pearl/cream while keeping warm accents bright
          if (maxC < 28) {
            px
          } else if (r > g + 45 && r > b + 55) {
            // Preserve warm tiger/orange markings vividly!
            px
          } else {
            val lum = (r * 0.299f + g * 0.587f + b * 0.114f) / 255f
            val flipped = (1f - lum).coerceIn(0.18f, 0.96f)
            val tintMix = 0.22f + flipped * 0.72f
            val base = 255f * (flipped * 0.85f + 0.15f)
            val nr = base * (1f - m.satBoost) + (m.warmTintR * 255f) * tintMix * m.satBoost
            val ng = base * (1f - m.satBoost) + (m.warmTintG * 255f) * tintMix * m.satBoost
            val nb = base * (1f - m.satBoost) + (m.warmTintB * 255f) * tintMix * m.satBoost
            AndroidColor.argb(a, nr.toInt().coerceIn(0, 255), ng.toInt().coerceIn(0, 255), nb.toInt().coerceIn(0, 255))
          }
        }
      }
    }
    val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    outBmp.setPixels(out, 0, w, 0, 0, w, h)
    return outBmp.asImageBitmap()
  }
}

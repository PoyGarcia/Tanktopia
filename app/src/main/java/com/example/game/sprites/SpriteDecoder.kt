package com.example.game.sprites

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Decodes ASCII pixel art grids or drawable-nodpi PNG assets into sharp ARGB_8888 ImageBitmaps.
 * Always draw these with FilterQuality.None to preserve crisp nearest-neighbor pixels.
 */
object SpriteDecoder {
  private var appContext: Context? = null

  fun init(context: Context) {
    appContext = context.applicationContext
  }

  /**
   * Loads a PNG sprite by resource name from res/drawable-nodpi/ with scaling disabled.
   * Returns null if not yet replaced by a PNG file (allowing graceful fallback during staged rollout).
   */
  fun loadPngOrNull(resName: String): ImageBitmap? {
    val ctx = appContext ?: return null
    val resId = ctx.resources.getIdentifier(resName, "drawable", ctx.packageName)
    if (resId == 0) return null
    val opts = BitmapFactory.Options().apply {
      inScaled = false
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeResource(ctx.resources, resId, opts)?.asImageBitmap()
  }

  fun decode(
    rows: List<String>,
    palette: Map<Char, Int>,
  ): ImageBitmap {
    require(rows.isNotEmpty()) { "Sprite rows cannot be empty" }
    val height = rows.size
    val width = rows.maxOf { it.length }
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val row = rows[y]
      for (x in row.indices) {
        val ch = row[x]
        val argb = palette[ch] ?: 0x00000000
        pixels[y * width + x] = argb
      }
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
  }

  /** Helper to create a slightly muted/pale sick variant palette from a healthy one. */
  fun toSickPalette(palette: Map<Char, Int>): Map<Char, Int> =
    palette.mapValues { (ch, color) ->
      if (color == 0 || ch == 'o' || ch == 'e' || ch == 'w') {
        color
      } else {
        val a = (color ushr 24) and 0xFF
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        val lum = (r * 0.30 + g * 0.59 + b * 0.11).toInt()
        val nr = ((r * 0.35 + lum * 0.65) * 0.85).toInt().coerceIn(0, 255)
        val ng = ((g * 0.45 + lum * 0.55) * 0.96).toInt().coerceIn(0, 255)
        val nb = ((b * 0.40 + lum * 0.60) * 0.88).toInt().coerceIn(0, 255)
        (a shl 24) or (nr shl 16) or (ng shl 8) or nb
      }
    }
}

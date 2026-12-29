package com.example.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Remaining smooth vector Decor artwork (matching approved samples):
 * - Sands: sand_black, sand_rainbow (+ tank floor beds)
 * - Plants: plant_java_moss, plant_red_lotus
 * - Driftwood: wood_small_branch, wood_twisted_root
 * - Rocks: rock_river_pebbles, rock_slate_stack
 */

// ==================== SAND: BLACK SAND ====================

fun DrawScope.drawBlackSandTankBed(
  floorY: Float,
  sx: Float,
  sy: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val w = size.width
  val h = size.height
  val crestTop = Color(if (isNight) 0xFF424E61 else 0xFF5D6A80)
  val midSand = Color(if (isNight) 0xFF28303D else 0xFF343D4C)
  val deepSand = Color(if (isNight) 0xFF141821 else 0xFF1B2029)
  val outline = Color(0xFF0E121A)

  val backDune = Path().apply {
    moveTo(0f, h)
    lineTo(0f, floorY - 3f * sy)
    cubicTo(w * 0.24f, floorY - 15f * sy, w * 0.44f, floorY + 1f * sy, w * 0.64f, floorY - 10f * sy)
    cubicTo(w * 0.82f, floorY - 16f * sy, w * 0.92f, floorY - 4f * sy, w, floorY - 7f * sy)
    lineTo(w, h)
    close()
  }
  drawPath(
    backDune,
    brush = Brush.verticalGradient(listOf(lerp(crestTop, midSand, 0.5f), deepSand), floorY - 16f * sy, h),
  )

  val frontDune = Path().apply {
    moveTo(0f, h)
    lineTo(0f, floorY + 4f * sy)
    cubicTo(w * 0.20f, floorY - 6f * sy, w * 0.38f, floorY + 9f * sy, w * 0.58f, floorY + 1f * sy)
    cubicTo(w * 0.78f, floorY - 7f * sy, w * 0.91f, floorY + 5f * sy, w, floorY + 1f * sy)
    lineTo(w, h)
    close()
  }
  drawPath(
    frontDune,
    brush = Brush.verticalGradient(listOf(crestTop, midSand, deepSand), floorY - 8f * sy, h),
  )
  drawPath(frontDune, color = outline.copy(alpha = 0.65f), style = Stroke(width = (1.6f * sy).coerceAtLeast(1.2f)))

  clipPath(frontDune) {
    // Subtle shimmering volcanic obsidian mica specks & silver caustic ripples
    for (i in 0..4) {
      val drift = sin(timeSeconds * 0.6f + i * 1.3f) * 14f * sx
      drawOval(
        color = Color(0xFFB3D5F5).copy(alpha = if (isNight) 0.08f else 0.16f),
        topLeft = Offset((62f + i * 124f) * sx + drift, floorY + (11f + (i % 2) * 8f) * sy),
        size = Size(48f * sx, 5.5f * sy),
      )
    }
    val glints = listOf(0.14f to 0.42f, 0.33f to 0.60f, 0.52f to 0.36f, 0.72f to 0.56f, 0.88f to 0.44f)
    glints.forEachIndexed { idx, (px, py) ->
      val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(timeSeconds * 2.1f + idx * 1.7f))
      drawCircle(
        color = Color(0xFF9EE8FF).copy(alpha = tw * 0.42f),
        radius = (2.2f + (idx % 2) * 1.2f) * sy,
        center = Offset(w * px, floorY + (h - floorY) * py),
      )
    }
  }
}

internal fun DrawScope.drawBlackSandCardArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF0E131D)
  val mound = Path().apply {
    moveTo(box.x(0.05f), box.y(0.76f))
    cubicTo(box.x(0.09f), box.y(0.35f), box.x(0.34f), box.y(0.18f), box.x(0.50f), box.y(0.22f))
    cubicTo(box.x(0.71f), box.y(0.14f), box.x(0.92f), box.y(0.40f), box.x(0.95f), box.y(0.76f))
    cubicTo(box.x(0.86f), box.y(0.92f), box.x(0.14f), box.y(0.92f), box.x(0.05f), box.y(0.76f))
    close()
  }
  drawPath(
    mound,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF6B7A91), Color(0xFF394252), Color(0xFF1A1F29)),
      startY = box.y(0.18f),
      endY = box.y(0.90f),
    ),
  )
  clipPath(mound) {
    val ridge = Path().apply {
      moveTo(box.x(0.04f), box.y(0.60f))
      cubicTo(box.x(0.30f), box.y(0.36f), box.x(0.66f), box.y(0.64f), box.x(0.96f), box.y(0.44f))
      lineTo(box.x(0.98f), box.y(0.95f))
      lineTo(box.x(0.02f), box.y(0.95f))
      close()
    }
    drawPath(ridge, color = Color(0xFF12161F).copy(alpha = 0.50f))
    drawOval(
      color = Color(0xFFC4DAED).copy(alpha = 0.34f),
      topLeft = box.pt(0.24f, 0.27f),
      size = Size(box.sx(0.28f), box.sy(0.13f)),
    )
    listOf(Triple(0.28f, 0.70f, 0.052f), Triple(0.58f, 0.66f, 0.045f), Triple(0.74f, 0.74f, 0.050f)).forEach { (nx, ny, nr) ->
      drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFF7B8FA8), Color(0xFF202633)), box.y(ny - nr), box.y(ny + nr)),
        topLeft = box.pt(nx - nr, ny - nr * 0.6f),
        size = Size(box.sx(nr * 2f), box.sy(nr * 1.2f)),
      )
    }
    val tw = 0.5f + 0.5f * sin(timeSeconds * 2.4f)
    drawStarSparkle(box.pt(0.45f, 0.36f), box.unit * 0.085f * (0.7f + 0.3f * tw), Color(0xFFB5F0FF), 0.6f + 0.35f * tw)
    drawStarSparkle(box.pt(0.70f, 0.52f), box.unit * 0.06f * (0.7f + 0.3f * (1f - tw)), Color.White, 0.55f + 0.3f * (1f - tw))
  }
  drawChromaticOutline(mound, outline, box.stroke(0.036f))
  // Sleek obsidian pebble accent resting on top
  val gem = Path().apply {
    moveTo(box.x(0.60f), box.y(0.44f))
    quadraticTo(box.x(0.66f), box.y(0.26f), box.x(0.75f), box.y(0.32f))
    quadraticTo(box.x(0.79f), box.y(0.44f), box.x(0.68f), box.y(0.48f))
    close()
  }
  drawPath(gem, brush = Brush.verticalGradient(listOf(Color(0xFF8FB8D9), Color(0xFF2C3E57)), box.y(0.28f), box.y(0.48f)))
  drawChromaticOutline(gem, outline, box.stroke(0.022f))
}

// ==================== SAND: RAINBOW GRAVEL ====================

private val RAINBOW_PEBBLE_COLORS = listOf(
  Color(0xFFFF7A7A), Color(0xFFFFD166), Color(0xFF5CE08A),
  Color(0xFF52E0F2), Color(0xFF7CA4FF), Color(0xFFD094FF),
)

fun DrawScope.drawRainbowSandTankBed(
  floorY: Float,
  sx: Float,
  sy: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val w = size.width
  val h = size.height
  val bedH = (h - floorY).coerceAtLeast(1f)
  val dune = Path().apply {
    moveTo(0f, h)
    lineTo(0f, floorY + 2f * sy)
    cubicTo(w * 0.22f, floorY - 8f * sy, w * 0.44f, floorY + 7f * sy, w * 0.66f, floorY - 4f * sy)
    cubicTo(w * 0.84f, floorY - 9f * sy, w * 0.94f, floorY + 4f * sy, w, floorY)
    lineTo(w, h)
    close()
  }
  drawPath(
    dune,
    brush = Brush.verticalGradient(
      colors = listOf(Color(if (isNight) 0xFF26334A else 0xFF3E4B63), Color(if (isNight) 0xFF141A29 else 0xFF222938)),
      startY = floorY - 8f * sy,
      endY = h,
    ),
  )
  clipPath(dune) {
    // Smooth rounded overlapping jewel gravel pebbles instead of square blocks!
    val cols = 22
    for (r in 0..3) {
      val rowY = floorY + (r * 0.24f + 0.14f) * bedH
      for (c in 0..cols) {
        val stagger = if (r % 2 == 1) 0.48f else 0f
        val cx = (c + stagger) * (w / cols)
        val rx = (w / cols) * 0.54f
        val ry = bedH * 0.20f
        val baseCol = RAINBOW_PEBBLE_COLORS[(r * 3 + c) % RAINBOW_PEBBLE_COLORS.size]
        val col = if (isNight) lerp(baseCol, Color(0xFF18263D), 0.48f) else baseCol
        drawOval(
          brush = Brush.radialGradient(
            colors = listOf(lerp(col, Color.White, 0.42f), col, lerp(col, Color(0xFF1F2233), 0.42f)),
            center = Offset(cx - rx * 0.28f, rowY - ry * 0.28f),
            radius = rx * 1.4f,
          ),
          topLeft = Offset(cx - rx, rowY - ry),
          size = Size(rx * 2f, ry * 2f),
        )
        drawOval(
          color = Color(0xFF1E2236).copy(alpha = 0.35f),
          topLeft = Offset(cx - rx, rowY - ry),
          size = Size(rx * 2f, ry * 2f),
          style = Stroke(width = (1.1f * sy).coerceAtLeast(0.8f)),
        )
      }
    }
    // Gentle traveling shimmer across gravel
    val glintX = ((timeSeconds * 0.12f) % 1f) * w
    drawOval(
      color = Color.White.copy(alpha = if (isNight) 0.10f else 0.22f),
      topLeft = Offset(glintX - 48f * sx, floorY + 2f * sy),
      size = Size(96f * sx, bedH * 0.35f),
    )
  }
  drawPath(dune, color = Color(0xFF1F2438).copy(alpha = 0.55f), style = Stroke(width = (1.5f * sy).coerceAtLeast(1.1f)))
}

internal fun DrawScope.drawRainbowSandCardArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF28243D)
  val mound = Path().apply {
    moveTo(box.x(0.05f), box.y(0.76f))
    cubicTo(box.x(0.09f), box.y(0.35f), box.x(0.34f), box.y(0.18f), box.x(0.50f), box.y(0.22f))
    cubicTo(box.x(0.72f), box.y(0.14f), box.x(0.92f), box.y(0.40f), box.x(0.95f), box.y(0.76f))
    cubicTo(box.x(0.86f), box.y(0.92f), box.x(0.14f), box.y(0.92f), box.x(0.05f), box.y(0.76f))
    close()
  }
  drawPath(mound, brush = Brush.verticalGradient(listOf(Color(0xFF4F5D78), Color(0xFF272F42)), box.y(0.18f), box.y(0.92f)))
  clipPath(mound) {
    val gems = listOf(
      Triple(0.26f, 0.42f, 0.095f), Triple(0.46f, 0.34f, 0.098f), Triple(0.68f, 0.38f, 0.092f),
      Triple(0.18f, 0.62f, 0.092f), Triple(0.38f, 0.58f, 0.102f), Triple(0.58f, 0.56f, 0.098f), Triple(0.78f, 0.58f, 0.092f),
      Triple(0.28f, 0.78f, 0.096f), Triple(0.50f, 0.78f, 0.105f), Triple(0.71f, 0.77f, 0.095f),
    )
    gems.forEachIndexed { idx, (nx, ny, nr) ->
      val col = RAINBOW_PEBBLE_COLORS[idx % RAINBOW_PEBBLE_COLORS.size]
      val c = box.pt(nx, ny)
      val rx = box.sx(nr)
      val ry = box.sy(nr * 1.15f)
      drawOval(
        brush = Brush.radialGradient(
          listOf(lerp(col, Color.White, 0.55f), col, lerp(col, outline, 0.35f)),
          c - Offset(rx * 0.25f, ry * 0.25f),
          rx * 1.5f,
        ),
        topLeft = Offset(c.x - rx, c.y - ry),
        size = Size(rx * 2f, ry * 2f),
      )
      drawCircle(Color.White.copy(alpha = 0.65f), rx * 0.24f, c + Offset(-rx * 0.32f, -ry * 0.28f))
      drawOval(outline.copy(alpha = 0.55f), Offset(c.x - rx, c.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(box.stroke(0.020f)))
    }
    val tw = 0.5f + 0.5f * sin(timeSeconds * 2.8f)
    drawStarSparkle(box.pt(0.46f, 0.32f), box.unit * 0.09f * (0.7f + 0.3f * tw), Color.White, 0.7f + 0.3f * tw)
    drawStarSparkle(box.pt(0.70f, 0.42f), box.unit * 0.07f * (0.7f + 0.3f * (1f - tw)), Color(0xFFFFF8C4), 0.7f + 0.3f * (1f - tw))
  }
  drawChromaticOutline(mound, outline, box.stroke(0.036f))
}

// ==================== PLANT: JAVA MOSS ====================

internal fun DrawScope.drawJavaMossArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(if (isNight) 0xFF0E261A else 0xFF153E24)
  val hiMoss = Color(if (isNight) 0xFF4CA16E else 0xFF91EB78)
  val midMoss = Color(if (isNight) 0xFF286E48 else 0xFF3DA855)
  val deepMoss = Color(if (isNight) 0xFF17402A else 0xFF1B6935)

  // Shadow cushion underneath moss stone
  drawOval(Color(0xFF0C2618).copy(alpha = 0.26f), box.pt(0.10f, 0.78f), Size(box.sx(0.80f), box.sy(0.16f)))

  // Soft curved river stone base peeking below the plush moss
  val rock = Path().apply {
    moveTo(box.x(0.10f), box.y(0.80f))
    cubicTo(box.x(0.08f), box.y(0.56f), box.x(0.32f), box.y(0.44f), box.x(0.52f), box.y(0.46f))
    cubicTo(box.x(0.76f), box.y(0.44f), box.x(0.92f), box.y(0.60f), box.x(0.90f), box.y(0.80f))
    quadraticTo(box.x(0.50f), box.y(0.92f), box.x(0.10f), box.y(0.80f))
    close()
  }
  drawPath(rock, brush = Brush.verticalGradient(listOf(Color(0xFF7D8C9C), Color(0xFF3E4B59)), box.y(0.46f), box.y(0.88f)))
  drawChromaticOutline(rock, Color(0xFF1E2833), box.stroke(0.030f))

  // Plush multi-lobed billowing java moss dome
  val sway = sin(timeSeconds * 1.5f) * 0.015f
  val dome = Path().apply {
    moveTo(box.x(0.09f), box.y(0.68f))
    cubicTo(box.x(0.06f), box.y(0.42f), box.x(0.22f), box.y(0.28f), box.x(0.34f + sway * 0.6f), box.y(0.33f))
    cubicTo(box.x(0.38f + sway), box.y(0.14f), box.x(0.62f + sway), box.y(0.14f), box.x(0.66f + sway * 0.6f), box.y(0.32f))
    cubicTo(box.x(0.80f), box.y(0.26f), box.x(0.94f), box.y(0.44f), box.x(0.91f), box.y(0.68f))
    cubicTo(box.x(0.78f), box.y(0.78f), box.x(0.62f), box.y(0.68f), box.x(0.50f), box.y(0.75f))
    cubicTo(box.x(0.38f), box.y(0.68f), box.x(0.22f), box.y(0.78f), box.x(0.09f), box.y(0.68f))
    close()
  }
  drawPath(dome, brush = Brush.verticalGradient(listOf(hiMoss, midMoss, deepMoss), box.y(0.14f), box.y(0.76f)))

  // Delicate feathery fern fronds sprouting gently from crown
  listOf(Triple(0.32f, 0.34f, -0.09f), Triple(0.50f, 0.22f, 0.02f), Triple(0.68f, 0.32f, 0.09f)).forEachIndexed { idx, (bx, by, lean) ->
    val fSway = sin(timeSeconds * 1.9f + idx * 1.2f) * 0.025f
    val frond = Path().apply {
      moveTo(box.x(bx), box.y(by))
      quadraticTo(box.x(bx + lean * 0.5f + fSway * 0.5f), box.y(by - 0.14f), box.x(bx + lean + fSway), box.y(by - 0.20f))
    }
    drawPath(frond, color = outline, style = Stroke(box.stroke(0.046f), cap = StrokeCap.Round))
    drawPath(frond, color = hiMoss, style = Stroke(box.stroke(0.024f), cap = StrokeCap.Round))
  }

  // Soft glossy sunlit moss tufts
  drawOval(Color(0xFFE4FFCC).copy(alpha = 0.42f), box.pt(0.40f, 0.22f), Size(box.sx(0.20f), box.sy(0.12f)))
  drawOval(Color(0xFFE4FFCC).copy(alpha = 0.35f), box.pt(0.18f, 0.38f), Size(box.sx(0.15f), box.sy(0.10f)))
  drawChromaticOutline(dome, outline, box.stroke(0.032f))
}

// ==================== PLANT: RED LOTUS ====================

internal fun DrawScope.drawRedLotusArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val stemOutline = Color(0xFF1A3E2A)
  val petalOutline = Color(if (isNight) 0xFF3E1324 else 0xFF6B1431)
  val stemCol = Color(if (isNight) 0xFF286B4A else 0xFF3CAD62)
  val padHi = Color(if (isNight) 0xFF428A62 else 0xFF7BE082)
  val padDeep = Color(if (isNight) 0xFF1F4D37 else 0xFF287D45)

  val sway = sin(timeSeconds * 1.5f) * 0.022f

  // Soft base shadow
  drawOval(Color(0xFF0E2B1C).copy(alpha = 0.24f), box.pt(0.22f, 0.85f), Size(box.sx(0.56f), box.sy(0.11f)))

  // Graceful curving lotus stems
  listOf(
    Triple(0.48f, 0.88f, 0.22f + sway * 0.5f) to 0.54f,
    Triple(0.52f, 0.88f, 0.78f + sway * 0.5f) to 0.52f,
    Triple(0.50f, 0.88f, 0.50f + sway) to 0.30f,
  ).forEach { (pts, tipY) ->
    val sPath = Path().apply {
      moveTo(box.x(pts.first), box.y(pts.second))
      quadraticTo(box.x((pts.first + pts.third) * 0.5f), box.y(0.66f), box.x(pts.third), box.y(tipY))
    }
    drawPath(sPath, color = stemOutline, style = Stroke(box.stroke(0.056f), cap = StrokeCap.Round))
    drawPath(sPath, color = stemCol, style = Stroke(box.stroke(0.030f), cap = StrokeCap.Round))
  }

  // Two scalloped lily-pad leaves flanking the base
  fun drawLilyPad(cxN: Float, cyN: Float, rxN: Float, ryN: Float, flip: Float) {
    val c = box.pt(cxN + sway * 0.5f, cyN)
    val rx = box.sx(rxN)
    val ry = box.sy(ryN)
    val pad = Path().apply {
      moveTo(c.x, c.y)
      cubicTo(c.x - rx * 0.8f * flip, c.y - ry * 1.1f, c.x - rx * 1.1f * flip, c.y + ry * 0.7f, c.x, c.y + ry)
      cubicTo(c.x + rx * 1.1f * flip, c.y + ry * 0.9f, c.x + rx * 1.0f * flip, c.y - ry * 0.8f, c.x + rx * 0.32f * flip, c.y - ry * 0.35f)
      close()
    }
    drawPath(pad, brush = Brush.verticalGradient(listOf(padHi, padDeep), c.y - ry, c.y + ry))
    drawChromaticOutline(pad, stemOutline, box.stroke(0.028f))
  }
  drawLilyPad(0.24f, 0.60f, 0.17f, 0.13f, 1f)
  drawLilyPad(0.76f, 0.58f, 0.17f, 0.13f, -1f)

  // Lush blooming ruby-pink lotus flower at crown
  val fx = 0.50f + sway
  val fy = 0.36f
  val pHi = Color(if (isNight) 0xFFB86B86 else 0xFFFFB2CC)
  val pMid = Color(if (isNight) 0xFF8C3B59 else 0xFFF24472)
  val pDeep = Color(if (isNight) 0xFF591F38 else 0xFFA61B47)

  fun drawPetal(dxN: Float, dyN: Float, wN: Float, hN: Float, tilt: Float) {
    val px = box.x(fx + dxN)
    val py = box.y(fy + dyN)
    val hw = box.sx(wN)
    val hh = box.sy(hN)
    val p = Path().apply {
      moveTo(box.x(fx), box.y(fy + 0.08f))
      cubicTo(px - hw, py + hh * 0.25f, px - hw * 0.8f + box.sx(tilt), py - hh * 0.6f, px + box.sx(tilt), py - hh)
      cubicTo(px + hw * 0.8f + box.sx(tilt), py - hh * 0.6f, px + hw, py + hh * 0.25f, box.x(fx), box.y(fy + 0.08f))
      close()
    }
    drawPath(p, brush = Brush.verticalGradient(listOf(pHi, pMid, pDeep), py - hh, box.y(fy + 0.08f)))
    drawChromaticOutline(p, petalOutline, box.stroke(0.026f))
  }

  // Outer petals
  drawPetal(-0.20f, 0.02f, 0.11f, 0.19f, -0.09f)
  drawPetal(0.20f, 0.02f, 0.11f, 0.19f, 0.09f)
  // Mid petals
  drawPetal(-0.11f, -0.02f, 0.10f, 0.24f, -0.04f)
  drawPetal(0.11f, -0.02f, 0.10f, 0.24f, 0.04f)
  // Center jewel petal
  drawPetal(0.0f, -0.05f, 0.11f, 0.26f, 0.0f)

  // Glowing golden stamen heart peeking from the bloom
  drawOval(
    brush = Brush.radialGradient(listOf(Color(0xFFFFF8B5), Color(0xFFFFBE3D)), box.pt(fx, fy + 0.02f), box.unit * 0.10f),
    topLeft = box.pt(fx - 0.075f, fy - 0.01f),
    size = Size(box.sx(0.15f), box.sy(0.09f)),
  )
  val glow = 0.5f + 0.5f * sin(timeSeconds * 2.5f)
  drawStarSparkle(box.pt(fx + 0.14f, fy - 0.22f), box.unit * 0.07f * (0.65f + 0.35f * glow), Color(0xFFFFECF2), 0.65f + 0.35f * glow)
}

// ==================== DRIFTWOOD: SMALL BRANCH ====================

internal fun DrawScope.drawSmallBranchArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(0xFF361D10)
  val barkHi = Color(if (isNight) 0xFF9E7558 else 0xFFDBA16E)
  val barkMid = Color(if (isNight) 0xFF6B4A37 else 0xFF9E643B)
  val barkDeep = Color(if (isNight) 0xFF3D281D else 0xFF5E361E)

  drawOval(Color(0xFF1A1008).copy(alpha = 0.24f), box.pt(0.08f, 0.80f), Size(box.sx(0.84f), box.sy(0.14f)))

  val branch = Path().apply {
    moveTo(box.x(0.08f), box.y(0.82f))
    cubicTo(box.x(0.20f), box.y(0.64f), box.x(0.38f), box.y(0.56f), box.x(0.46f), box.y(0.44f))
    // Cute side twig sprouting left-up
    cubicTo(box.x(0.38f), box.y(0.38f), box.x(0.30f), box.y(0.30f), box.x(0.32f), box.y(0.24f))
    cubicTo(box.x(0.40f), box.y(0.28f), box.x(0.47f), box.y(0.34f), box.x(0.53f), box.y(0.40f))
    // Sweeping upper tip going right
    cubicTo(box.x(0.66f), box.y(0.30f), box.x(0.79f), box.y(0.20f), box.x(0.90f), box.y(0.24f))
    cubicTo(box.x(0.88f), box.y(0.35f), box.x(0.76f), box.y(0.42f), box.x(0.64f), box.y(0.54f))
    // Thick curved resting base curving to right root
    cubicTo(box.x(0.74f), box.y(0.62f), box.x(0.86f), box.y(0.72f), box.x(0.84f), box.y(0.82f))
    quadraticTo(box.x(0.62f), box.y(0.84f), box.x(0.50f), box.y(0.72f))
    quadraticTo(box.x(0.32f), box.y(0.88f), box.x(0.08f), box.y(0.82f))
    close()
  }
  drawPath(branch, brush = Brush.linearGradient(listOf(barkHi, barkMid, barkDeep), box.pt(0.20f, 0.24f), box.pt(0.72f, 0.84f)))
  // Flowing wood grain highlight
  val grain = Path().apply {
    moveTo(box.x(0.18f), box.y(0.76f))
    cubicTo(box.x(0.38f), box.y(0.60f), box.x(0.60f), box.y(0.42f), box.x(0.82f), box.y(0.28f))
  }
  drawPath(grain, color = barkHi.copy(alpha = 0.58f), style = Stroke(box.stroke(0.024f), cap = StrokeCap.Round))
  drawChromaticOutline(branch, outline, box.stroke(0.034f))

  // Two tiny bright emerald leaf buds sprouting from twig
  val leafSway = sin(timeSeconds * 1.8f) * 0.015f
  listOf(Offset(0.32f, 0.23f) to -0.06f, Offset(0.58f, 0.36f) to 0.06f).forEach { (pt, tilt) ->
    val lp = Path().apply {
      moveTo(box.x(pt.x), box.y(pt.y))
      quadraticTo(box.x(pt.x + tilt * 0.9f + leafSway), box.y(pt.y - 0.14f), box.x(pt.x + tilt * 1.7f + leafSway), box.y(pt.y - 0.10f))
      quadraticTo(box.x(pt.x + tilt * 0.6f), box.y(pt.y + 0.02f), box.x(pt.x), box.y(pt.y))
      close()
    }
    drawPath(lp, brush = Brush.verticalGradient(listOf(Color(0xFF9DF08A), Color(0xFF2FA14D)), box.y(pt.y - 0.14f), box.y(pt.y)))
    drawChromaticOutline(lp, Color(0xFF174525), box.stroke(0.020f))
  }
}

// ==================== DRIFTWOOD: TWISTED ROOT ====================

internal fun DrawScope.drawTwistedRootArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(0xFF2B170D)
  val barkHi = Color(if (isNight) 0xFF8C664D else 0xFFC98B5B)
  val barkMid = Color(if (isNight) 0xFF573B2B else 0xFF874E2A)
  val barkDeep = Color(if (isNight) 0xFF332016 else 0xFF4F2B17)

  drawOval(Color(0xFF140C06).copy(alpha = 0.28f), box.pt(0.06f, 0.82f), Size(box.sx(0.88f), box.sy(0.14f)))

  // Arching sculpted multi-root cave silhouette
  val root = Path().apply {
    moveTo(box.x(0.07f), box.y(0.84f))
    cubicTo(box.x(0.10f), box.y(0.56f), box.x(0.24f), box.y(0.38f), box.x(0.32f), box.y(0.16f))
    cubicTo(box.x(0.40f), box.y(0.20f), box.x(0.40f), box.y(0.36f), box.x(0.48f), box.y(0.40f))
    cubicTo(box.x(0.54f), box.y(0.28f), box.x(0.62f), box.y(0.14f), box.x(0.70f), box.y(0.16f))
    cubicTo(box.x(0.68f), box.y(0.32f), box.x(0.64f), box.y(0.42f), box.x(0.76f), box.y(0.48f))
    cubicTo(box.x(0.88f), box.y(0.54f), box.x(0.95f), box.y(0.70f), box.x(0.92f), box.y(0.84f))
    quadraticTo(box.x(0.80f), box.y(0.88f), box.x(0.72f), box.y(0.78f))
    // Curved hollow arch swim-through
    cubicTo(box.x(0.66f), box.y(0.58f), box.x(0.38f), box.y(0.58f), box.x(0.34f), box.y(0.78f))
    quadraticTo(box.x(0.22f), box.y(0.90f), box.x(0.07f), box.y(0.84f))
    close()
  }
  drawPath(root, brush = Brush.linearGradient(listOf(barkHi, barkMid, barkDeep), box.pt(0.25f, 0.16f), box.pt(0.75f, 0.86f)))

  // Twisting bark ridge highlights
  val ridge1 = Path().apply {
    moveTo(box.x(0.18f), box.y(0.76f))
    cubicTo(box.x(0.26f), box.y(0.54f), box.x(0.32f), box.y(0.36f), box.x(0.34f), box.y(0.22f))
  }
  val ridge2 = Path().apply {
    moveTo(box.x(0.46f), box.y(0.50f))
    cubicTo(box.x(0.56f), box.y(0.44f), box.x(0.64f), box.y(0.32f), box.x(0.66f), box.y(0.20f))
  }
  drawPath(ridge1, barkHi.copy(alpha = 0.56f), style = Stroke(box.stroke(0.024f), cap = StrokeCap.Round))
  drawPath(ridge2, barkHi.copy(alpha = 0.48f), style = Stroke(box.stroke(0.022f), cap = StrokeCap.Round))
  drawChromaticOutline(root, outline, box.stroke(0.032f))

  // Tiny soft moss patches clinging to the wood arch
  val sway = sin(timeSeconds * 1.4f) * 0.008f
  listOf(Offset(0.48f, 0.44f) to 0.11f, Offset(0.75f, 0.51f) to 0.085f).forEach { (pt, rx) ->
    drawOval(
      brush = Brush.verticalGradient(listOf(Color(0xFF9DF08A), Color(0xFF2E8B52)), box.y(pt.y - 0.06f), box.y(pt.y + 0.06f)),
      topLeft = box.pt(pt.x - rx + sway, pt.y - 0.055f),
      size = Size(box.sx(rx * 2f), box.sy(0.105f)),
    )
    drawOval(
      Color(0xFF174527),
      box.pt(pt.x - rx + sway, pt.y - 0.055f),
      Size(box.sx(rx * 2f), box.sy(0.105f)),
      style = Stroke(box.stroke(0.020f)),
    )
  }
}

// ==================== ROCK: RIVER PEBBLES ====================

internal fun DrawScope.drawRiverPebblesArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(0xFF222B36)
  drawOval(Color(0xFF0E1721).copy(alpha = 0.25f), box.pt(0.06f, 0.78f), Size(box.sx(0.88f), box.sy(0.16f)))

  fun drawPebble(cxN: Float, cyN: Float, rxN: Float, ryN: Float, hi: Color, mid: Color, deep: Color) {
    val cx = box.x(cxN)
    val cy = box.y(cyN)
    val rx = box.sx(rxN)
    val ry = box.sy(ryN)
    val p = Path().apply {
      moveTo(cx - rx, cy + ry * 0.25f)
      cubicTo(cx - rx * 1.05f, cy - ry * 0.85f, cx - rx * 0.25f, cy - ry * 1.08f, cx + rx * 0.20f, cy - ry * 0.92f)
      cubicTo(cx + rx * 0.85f, cy - ry * 0.72f, cx + rx * 1.08f, cy + ry * 0.05f, cx + rx * 0.88f, cy + ry * 0.62f)
      quadraticTo(cx, cy + ry * 1.05f, cx - rx, cy + ry * 0.25f)
      close()
    }
    drawPath(p, brush = Brush.radialGradient(listOf(hi, mid, deep), Offset(cx - rx * 0.30f, cy - ry * 0.36f), rx * 1.55f))
    drawOval(Color.White.copy(alpha = if (isNight) 0.16f else 0.36f), Offset(cx - rx * 0.52f, cy - ry * 0.62f), Size(rx * 0.58f, ry * 0.32f))
    drawChromaticOutline(p, outline, box.stroke(0.030f))
  }

  // Back cool-slate pebble
  drawPebble(0.64f, 0.54f, 0.24f, 0.22f, Color(0xFFB5C7D9), Color(0xFF75879C), Color(0xFF435061))
  // Left smooth warm-taupe pebble
  drawPebble(0.32f, 0.64f, 0.25f, 0.22f, Color(0xFFE0D9CC), Color(0xFF9EA4AD), Color(0xFF5D6570))
  // Front glossy teal-grey river stone
  drawPebble(0.60f, 0.73f, 0.20f, 0.16f, Color(0xFFC2D4E0), Color(0xFF7C92A3), Color(0xFF455766))
  // Tiny shimmer ripple
  val tw = 0.5f + 0.5f * sin(timeSeconds * 1.8f)
  drawCircle(Color.White.copy(alpha = 0.32f + 0.25f * tw), box.unit * 0.025f, box.pt(0.24f, 0.52f))
}

// ==================== ROCK: SLATE STACK ====================

internal fun DrawScope.drawSlateStackArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(0xFF191F29)
  val hi = Color(if (isNight) 0xFF6B7B94 else 0xFF9DB0C9)
  val mid = Color(if (isNight) 0xFF3E495C else 0xFF5D6D82)
  val deep = Color(if (isNight) 0xFF212836 else 0xFF343F4F)

  drawOval(Color(0xFF0E141E).copy(alpha = 0.28f), box.pt(0.06f, 0.80f), Size(box.sx(0.88f), box.sy(0.15f)))

  fun drawSlab(leftN: Float, rightN: Float, topN: Float, botN: Float, tiltN: Float) {
    val slab = Path().apply {
      moveTo(box.x(leftN), box.y(botN))
      cubicTo(box.x(leftN - 0.03f), box.y((topN + botN) * 0.5f), box.x(leftN + 0.04f + tiltN), box.y(topN + 0.01f), box.x((leftN + rightN) * 0.5f), box.y(topN))
      cubicTo(box.x(rightN - 0.05f), box.y(topN - 0.01f), box.x(rightN + 0.03f), box.y((topN + botN) * 0.5f), box.x(rightN), box.y(botN))
      quadraticTo(box.x((leftN + rightN) * 0.5f), box.y(botN + 0.06f), box.x(leftN), box.y(botN))
      close()
    }
    drawPath(slab, brush = Brush.verticalGradient(listOf(hi, mid, deep), box.y(topN), box.y(botN + 0.05f)))
    // Smooth sunlit top ledge bevel
    drawLine(
      color = lerp(hi, Color.White, 0.35f).copy(alpha = 0.50f),
      start = box.pt(leftN + 0.08f, topN + 0.03f),
      end = box.pt(rightN - 0.12f, topN + 0.025f),
      strokeWidth = box.stroke(0.024f),
      cap = StrokeCap.Round,
    )
    drawChromaticOutline(slab, outline, box.stroke(0.032f))
  }

  // Stacked natural zen slate slabs narrowing gracefully upward
  drawSlab(0.08f, 0.92f, 0.62f, 0.85f, 0.02f)
  drawSlab(0.18f, 0.82f, 0.42f, 0.64f, -0.02f)
  drawSlab(0.30f, 0.72f, 0.24f, 0.44f, 0.01f)

  // Tiny moss accent peeking along middle shelf
  val sway = sin(timeSeconds * 1.6f) * 0.008f
  drawOval(
    brush = Brush.verticalGradient(listOf(Color(0xFF91EB78), Color(0xFF287A48)), box.y(0.56f), box.y(0.65f)),
    topLeft = box.pt(0.70f + sway, 0.56f),
    size = Size(box.sx(0.14f), box.sy(0.085f)),
  )
  drawOval(Color(0xFF174527), box.pt(0.70f + sway, 0.56f), Size(box.sx(0.14f), box.sy(0.085f)), style = Stroke(box.stroke(0.020f)))
}

package com.example.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth curved vector art for v1.1 Phase 2 items:
 * - Backdrop: atlantis_ruins
 * - Foods: daphnia, royal_feast
 * - Sands: pink_coral_sand, golden_sand (+ tank floor beds)
 * - Oxygen: coral_bubbler, clam_bubbler
 */

// ==================== BACKDROP: ATLANTIS RUINS ====================

internal fun DrawScope.drawAtlantisRuinsScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  fun x(nx: Float) = left + nx * width
  fun y(ny: Float) = top + ny * height
  val u = minOf(width, height)

  val topCol = if (isNight) Color(0xFF0A223B) else Color(0xFF1F7FA3)
  val midCol = if (isNight) Color(0xFF0E3554) else Color(0xFF1A6288)
  val botCol = if (isNight) Color(0xFF071A2B) else Color(0xFF0F3B57)

  // Deep luminous ocean wash
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(topCol, midCol, botCol),
      startY = top,
      endY = top + height,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // Soft golden-aqua underwater light shafts fanning from above
  val shaftColor = if (isNight) Color(0xFF7FD0FF) else Color(0xFFBDFBFF)
  for (i in 0..3) {
    val sway = sin(timeSeconds * 0.45f + i * 1.4f) * width * 0.018f
    val sx = x(0.14f + i * 0.22f) + sway
    val shaft = Path().apply {
      moveTo(sx, top)
      lineTo(sx + width * 0.07f, top)
      lineTo(sx + width * 0.20f, y(0.88f))
      lineTo(sx + width * 0.02f, y(0.88f))
      close()
    }
    drawPath(
      shaft,
      brush = Brush.verticalGradient(
        colors = listOf(shaftColor.copy(alpha = if (isNight) 0.14f else 0.26f), Color.Transparent),
        startY = top,
        endY = y(0.88f),
      ),
    )
  }

  // Distant Atlantis domed temple silhouette
  val distantColor = if (isNight) Color(0xFF113551) else Color(0xFF1E5D7C)
  val dome = Path().apply {
    moveTo(x(0.32f), y(0.76f))
    lineTo(x(0.34f), y(0.49f))
    cubicTo(x(0.36f), y(0.28f), x(0.64f), y(0.28f), x(0.66f), y(0.49f))
    lineTo(x(0.68f), y(0.76f))
    close()
  }
  drawPath(dome, color = distantColor.copy(alpha = 0.72f))
  // Glowing teal spire crystal on top of the dome
  val spireGlow = 0.65f + 0.35f * sin(timeSeconds * 2.1f)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF8DF8FF).copy(alpha = 0.65f * spireGlow), Color.Transparent),
      center = Offset(x(0.50f), y(0.29f)),
      radius = u * 0.16f,
    ),
    radius = u * 0.16f,
    center = Offset(x(0.50f), y(0.29f)),
  )
  val spire = Path().apply {
    moveTo(x(0.50f), y(0.21f))
    lineTo(x(0.525f), y(0.31f))
    lineTo(x(0.50f), y(0.35f))
    lineTo(x(0.475f), y(0.31f))
    close()
  }
  drawPath(spire, color = Color(0xFF9DFCFF))
  drawChromaticOutline(spire, Color(0xFF14546B), u * 0.008f)

  // Curved rolling seabed hills
  val hillColor = if (isNight) Color(0xFF0C2A3E) else Color(0xFF285F75)
  val backHill = Path().apply {
    moveTo(left, top + height)
    lineTo(left, y(0.74f))
    cubicTo(x(0.22f), y(0.60f), x(0.44f), y(0.78f), x(0.66f), y(0.64f))
    cubicTo(x(0.84f), y(0.54f), x(0.94f), y(0.66f), left + width, y(0.68f))
    lineTo(left + width, top + height)
    close()
  }
  drawPath(backHill, color = hillColor)

  // Marble archway in midground (graceful curved vault, mossy tint)
  val stoneHi = if (isNight) Color(0xFF6B8A9B) else Color(0xFFE0E6D8)
  val stoneMid = if (isNight) Color(0xFF425E70) else Color(0xFFB5C4B4)
  val stoneDeep = if (isNight) Color(0xFF243A4A) else Color(0xFF6D867F)
  val stoneOutline = if (isNight) Color(0xFF13222E) else Color(0xFF314D4E)

  fun drawColumn(cxNorm: Float, topNorm: Float, botNorm: Float, wNorm: Float, tiltedDeg: Float = 0f) {
    val cx = x(cxNorm)
    val t = y(topNorm)
    val b = y(botNorm)
    val hw = width * wNorm * 0.5f
    rotate(degrees = tiltedDeg, pivot = Offset(cx, b)) {
      val shaft = Path().apply {
        moveTo(cx - hw, t + u * 0.02f)
        lineTo(cx + hw, t + u * 0.02f)
        lineTo(cx + hw * 1.06f, b)
        lineTo(cx - hw * 1.06f, b)
        close()
      }
      drawPath(
        shaft,
        brush = Brush.horizontalGradient(
          colors = listOf(stoneDeep, stoneHi, stoneMid, stoneDeep),
          startX = cx - hw,
          endX = cx + hw,
        ),
      )
      // Fluting lines
      for (f in -1..1) {
        drawLine(
          color = stoneDeep.copy(alpha = 0.45f),
          start = Offset(cx + hw * f * 0.42f, t + u * 0.05f),
          end = Offset(cx + hw * f * 0.45f, b - u * 0.03f),
          strokeWidth = (u * 0.006f).coerceAtLeast(0.8f),
        )
      }
      // Rounded Ionic capital
      val cap = Path().apply {
        moveTo(cx - hw * 1.38f, t)
        quadraticTo(cx, t - u * 0.025f, cx + hw * 1.38f, t)
        quadraticTo(cx + hw * 1.48f, t + u * 0.03f, cx + hw * 1.15f, t + u * 0.04f)
        lineTo(cx - hw * 1.15f, t + u * 0.04f)
        quadraticTo(cx - hw * 1.48f, t + u * 0.03f, cx - hw * 1.38f, t)
        close()
      }
      drawPath(cap, color = stoneHi)
      drawChromaticOutline(shaft, stoneOutline, (u * 0.008f).coerceAtLeast(0.9f))
      drawChromaticOutline(cap, stoneOutline, (u * 0.008f).coerceAtLeast(0.9f))
    }
  }

  // Soft arched temple bridge linking left & right columns
  val arch = Path().apply {
    moveTo(x(0.24f), y(0.47f))
    cubicTo(x(0.32f), y(0.30f), x(0.68f), y(0.30f), x(0.76f), y(0.47f))
    lineTo(x(0.69f), y(0.47f))
    cubicTo(x(0.63f), y(0.36f), x(0.37f), y(0.36f), x(0.31f), y(0.47f))
    close()
  }
  drawPath(arch, brush = Brush.verticalGradient(listOf(stoneHi, stoneMid, stoneDeep), startY = y(0.31f), endY = y(0.47f)))
  drawChromaticOutline(arch, stoneOutline, (u * 0.009f).coerceAtLeast(0.9f))

  // Columns standing gracefully on either side of the arch + a broken tilted pillar
  drawColumn(0.27f, 0.45f, 0.84f, 0.068f)
  drawColumn(0.73f, 0.45f, 0.84f, 0.068f)
  drawColumn(0.14f, 0.57f, 0.86f, 0.056f, tiltedDeg = -11f)
  drawColumn(0.86f, 0.54f, 0.86f, 0.056f, tiltedDeg = 9f)

  // Glowing ancient rune orbs floating inside the archway
  for (i in 0..2) {
    val bob = sin(timeSeconds * 1.9f + i * 2.1f) * u * 0.02f
    val rx = x(0.41f + i * 0.09f)
    val ry = y(0.56f + (if (i == 1) -0.05f else 0.02f)) + bob
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFF9DFCFF).copy(alpha = 0.72f), Color(0xFF2CC9E8).copy(alpha = 0.16f), Color.Transparent),
        center = Offset(rx, ry),
        radius = u * 0.075f,
      ),
      radius = u * 0.075f,
      center = Offset(rx, ry),
    )
    drawCircle(color = Color(0xFFE6FFFF), radius = u * 0.012f, center = Offset(rx, ry))
  }

  // Lush sandy ocean floor rim
  val sandTop = if (isNight) Color(0xFF2A4554) else Color(0xFFBFBE9D)
  val sandDeep = if (isNight) Color(0xFF132633) else Color(0xFF6B7B6F)
  val floorPath = Path().apply {
    moveTo(left, y(0.84f))
    cubicTo(x(0.26f), y(0.77f), x(0.56f), y(0.86f), x(0.82f), y(0.80f))
    quadraticTo(x(0.92f), y(0.78f), left + width, y(0.82f))
    lineTo(left + width, top + height)
    lineTo(left, top + height)
    close()
  }
  drawPath(floorPath, brush = Brush.verticalGradient(listOf(sandTop, sandDeep), startY = y(0.77f), endY = top + height))

  // Drifting golden moss/kelp ribbons along column bases
  val kelpColor = if (isNight) Color(0xFF1A4F48) else Color(0xFF39A37C)
  for (i in 0..4) {
    val kx = x(0.09f + i * 0.20f)
    val kh = u * (0.14f + (i % 2) * 0.06f)
    val sway = sin(timeSeconds * 1.5f + i * 1.2f) * u * 0.025f
    val kelp = Path().apply {
      moveTo(kx - u * 0.012f, y(0.86f))
      quadraticTo(kx - u * 0.02f + sway * 0.5f, y(0.86f) - kh * 0.5f, kx + sway, y(0.86f) - kh)
      quadraticTo(kx + u * 0.02f + sway * 0.5f, y(0.86f) - kh * 0.5f, kx + u * 0.012f, y(0.86f))
      close()
    }
    drawPath(kelp, color = kelpColor.copy(alpha = 0.85f))
  }
}

// ==================== FOODS: DAPHNIA & ROYAL FEAST ====================

internal fun DrawScope.drawDaphniaArt(box: ArtBox, timeSeconds: Float) {
  val u = box.unit
  // Warm glass jar / pouch shape with soft teal rim
  val dish = Path().apply {
    moveTo(box.x(0.14f), box.y(0.58f))
    cubicTo(box.x(0.16f), box.y(0.88f), box.x(0.84f), box.y(0.88f), box.x(0.86f), box.y(0.58f))
    cubicTo(box.x(0.80f), box.y(0.46f), box.x(0.20f), box.y(0.46f), box.x(0.14f), box.y(0.58f))
    close()
  }
  drawPath(
    dish,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFC4F5FA), Color(0xFF66C8D6), Color(0xFF2B8BA0)),
      startY = box.y(0.46f),
      endY = box.y(0.86f),
    ),
  )
  drawChromaticOutline(dish, Color(0xFF164D5E), box.stroke(0.035f))

  // Little bouncing golden-peach Daphnia water fleas
  val fleas = listOf(
    Triple(0.32f, 0.44f, 0.0f),
    Triple(0.50f, 0.36f, 1.3f),
    Triple(0.66f, 0.48f, 2.6f),
    Triple(0.42f, 0.60f, 3.8f),
    Triple(0.60f, 0.64f, 5.0f),
  )
  fleas.forEachIndexed { idx, (nx, ny, phase) ->
    val hop = sin(timeSeconds * 4.2f + phase) * u * 0.038f
    val c = Offset(box.x(nx), box.y(ny) + hop)
    val r = u * (0.095f + (idx % 2) * 0.015f)
    // Antennae
    val ant = Stroke(width = (r * 0.22f).coerceAtLeast(1f), cap = StrokeCap.Round)
    drawLine(Color(0xFF7D4316), c + Offset(r * 0.45f, -r * 0.55f), c + Offset(r * 1.1f, -r * 1.15f), strokeWidth = ant.width)
    drawLine(Color(0xFF7D4316), c + Offset(r * 0.30f, -r * 0.65f), c + Offset(r * 0.65f, -r * 1.35f), strokeWidth = ant.width)
    // Plump oval translucent body
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFF0C7), Color(0xFFFFAE6B), Color(0xFFD96F32)),
        center = c + Offset(-r * 0.25f, -r * 0.25f),
        radius = r * 1.35f,
      ),
      radius = r,
      center = c,
    )
    drawCircle(color = Color(0xFF6E3512), radius = r, center = c, style = Stroke(width = (r * 0.20f).coerceAtLeast(1f)))
    // Tiny cute dark eye & specular dot
    drawCircle(color = Color(0xFF2B1307), radius = (r * 0.24f).coerceAtLeast(1f), center = c + Offset(r * 0.36f, -r * 0.22f))
    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = (r * 0.22f).coerceAtLeast(0.8f), center = c + Offset(-r * 0.32f, -r * 0.32f))
  }
}

internal fun DrawScope.drawRoyalFeastArt(box: ArtBox, timeSeconds: Float) {
  val u = box.unit
  // Golden scalloped royal bowl
  val bowl = Path().apply {
    moveTo(box.x(0.12f), box.y(0.56f))
    cubicTo(box.x(0.16f), box.y(0.90f), box.x(0.84f), box.y(0.90f), box.x(0.88f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.46f), box.x(0.12f), box.y(0.56f))
    close()
  }
  drawPath(
    bowl,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF1A8), Color(0xFFF5B62E), Color(0xFFAD620B)),
      startY = box.y(0.48f),
      endY = box.y(0.88f),
    ),
  )
  drawChromaticOutline(bowl, Color(0xFF5C3107), box.stroke(0.038f))

  // Tiny crimson gem on the front of the bowl
  drawCircle(color = Color(0xFFE83A5E), radius = u * 0.055f, center = Offset(box.cx, box.y(0.73f)))
  drawCircle(color = Color(0xFF6B1026), radius = u * 0.055f, center = Offset(box.cx, box.y(0.73f)), style = Stroke(width = box.stroke(0.02f)))
  drawCircle(color = Color.White.copy(alpha = 0.9f), radius = u * 0.018f, center = Offset(box.cx - u * 0.018f, box.y(0.71f)))

  // Piled colorful feast: shimmering gold pearls, coral flakes, shrimp, ruby bloodworms
  val items = listOf(
    Offset(box.x(0.28f), box.y(0.49f)) to Color(0xFFFFC93C),
    Offset(box.x(0.42f), box.y(0.44f)) to Color(0xFFFF6E7F),
    Offset(box.x(0.56f), box.y(0.42f)) to Color(0xFF47DB9D),
    Offset(box.x(0.70f), box.y(0.49f)) to Color(0xFFFF9A4A),
    Offset(box.x(0.36f), box.y(0.52f)) to Color(0xFF9C7AFF),
    Offset(box.x(0.50f), box.y(0.51f)) to Color(0xFFFFE56B),
    Offset(box.x(0.63f), box.y(0.53f)) to Color(0xFFFF5C8A),
  )
  items.forEachIndexed { idx, (pos, col) ->
    val r = u * (0.072f + (idx % 2) * 0.016f)
    drawCircle(color = lerp(col, Color.Black, 0.45f), radius = r * 1.15f, center = pos)
    drawCircle(color = col, radius = r, center = pos)
    drawCircle(color = Color.White.copy(alpha = 0.72f), radius = r * 0.30f, center = pos + Offset(-r * 0.28f, -r * 0.28f))
  }

  // Sparkling gold stars hovering over the royal feast
  val sp = 0.65f + 0.35f * sin(timeSeconds * 3.8f)
  drawStarSparkle(Offset(box.x(0.50f), box.y(0.22f)), u * 0.13f * sp, Color(0xFFFFF4A3), alpha = 0.95f)
  drawStarSparkle(Offset(box.x(0.26f), box.y(0.30f)), u * 0.08f, Color(0xFFFFFFFF), alpha = 0.78f * sp)
  drawStarSparkle(Offset(box.x(0.74f), box.y(0.28f)), u * 0.09f, Color(0xFFFFD866), alpha = 0.88f)
}

// ==================== SANDS: PINK CORAL & GOLDEN SAND ====================

internal fun DrawScope.drawPinkCoralSandTankBed(
  floorY: Float,
  sx: Float,
  sy: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val topCol = if (isNight) Color(0xFF7D5361) else Color(0xFFFFC9CE)
  val midCol = if (isNight) Color(0xFF563442) else Color(0xFFF296A4)
  val deepCol = if (isNight) Color(0xFF2D1821) else Color(0xFFB85C72)
  val dune = Path().apply {
    moveTo(0f, floorY + 2f * sy)
    cubicTo(size.width * 0.20f, floorY - 7f * sy, size.width * 0.44f, floorY + 6f * sy, size.width * 0.68f, floorY - 5f * sy)
    quadraticTo(size.width * 0.86f, floorY - 8f * sy, size.width, floorY + 2f * sy)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
  }
  drawPath(dune, brush = Brush.verticalGradient(listOf(topCol, midCol, deepCol), startY = floorY - 8f * sy, endY = size.height))
  // Soft coral pebble flecks & pearlescent shimmer
  for (i in 0..24) {
    val px = ((i * 53 + 17) % 620 + 10) * sx
    val py = floorY + (6f + (i * 19 % 34)) * sy
    val pr = (2.1f + (i % 3) * 1.1f) * minOf(sx, sy)
    val c = when (i % 3) {
      0 -> if (isNight) Color(0xFF9C6979) else Color(0xFFFFE6E9)
      1 -> if (isNight) Color(0xFF6B3E4D) else Color(0xFFE0758B)
      else -> if (isNight) Color(0xFF8C6264) else Color(0xFFFFD6BF)
    }
    drawOval(c.copy(alpha = 0.78f), topLeft = Offset(px - pr, py - pr * 0.65f), size = Size(pr * 2f, pr * 1.3f))
  }
}

internal fun DrawScope.drawPinkCoralSandCardArt(box: ArtBox, timeSeconds: Float) {
  val mound = Path().apply {
    moveTo(box.x(0.06f), box.y(0.76f))
    cubicTo(box.x(0.22f), box.y(0.32f), box.x(0.56f), box.y(0.26f), box.x(0.94f), box.y(0.76f))
    cubicTo(box.x(0.70f), box.y(0.92f), box.x(0.30f), box.y(0.92f), box.x(0.06f), box.y(0.76f))
    close()
  }
  drawPath(
    mound,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFE3E6), Color(0xFFF59AAA), Color(0xFFC4647B)),
      startY = box.y(0.28f),
      endY = box.y(0.90f),
    ),
  )
  drawChromaticOutline(mound, Color(0xFF6E2C3E), box.stroke(0.042f))
  // Tiny pearly coral shells resting on the mound
  listOf(Offset(0.36f, 0.56f), Offset(0.58f, 0.48f), Offset(0.46f, 0.70f), Offset(0.70f, 0.67f)).forEachIndexed { idx, p ->
    val c = box.pt(p.x, p.y)
    val r = box.unit * (0.06f + (idx % 2) * 0.018f)
    drawCircle(if (idx % 2 == 0) Color(0xFFFFF0F3) else Color(0xFFFFCAB8), radius = r, center = c)
    drawCircle(Color(0xFF8C4154), radius = r, center = c, style = Stroke(width = box.stroke(0.018f)))
  }
  val sp = 0.6f + 0.4f * sin(timeSeconds * 3.0f)
  drawStarSparkle(box.pt(0.64f, 0.34f), box.unit * 0.11f * sp, Color(0xFFFFF7F8), alpha = 0.9f)
}

internal fun DrawScope.drawGoldenSandTankBed(
  floorY: Float,
  sx: Float,
  sy: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val topCol = if (isNight) Color(0xFF7D6530) else Color(0xFFFFEC9E)
  val midCol = if (isNight) Color(0xFF57441A) else Color(0xFFF2BE46)
  val deepCol = if (isNight) Color(0xFF2B200B) else Color(0xFFB57B14)
  val dune = Path().apply {
    moveTo(0f, floorY + 2f * sy)
    cubicTo(size.width * 0.24f, floorY - 8f * sy, size.width * 0.52f, floorY + 6f * sy, size.width * 0.78f, floorY - 5f * sy)
    quadraticTo(size.width * 0.90f, floorY - 6f * sy, size.width, floorY + 2f * sy)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
  }
  drawPath(dune, brush = Brush.verticalGradient(listOf(topCol, midCol, deepCol), startY = floorY - 8f * sy, endY = size.height))
  // Twinkling golden glints across the sand bed
  for (i in 0..10) {
    val gx = ((i * 61 + 29) % 600 + 20) * sx
    val gy = floorY + (6f + (i * 17 % 26)) * sy
    val twinkle = (0.35f + 0.65f * sin(timeSeconds * 2.6f + i * 1.1f)).coerceIn(0.2f, 1f)
    drawStarSparkle(Offset(gx, gy), (4.2f * minOf(sx, sy)).coerceAtLeast(2.6f) * twinkle, Color(0xFFFFFEF0), alpha = twinkle * (if (isNight) 0.55f else 0.9f))
  }
}

internal fun DrawScope.drawGoldenSandCardArt(box: ArtBox, timeSeconds: Float) {
  val mound = Path().apply {
    moveTo(box.x(0.06f), box.y(0.76f))
    cubicTo(box.x(0.26f), box.y(0.28f), box.x(0.62f), box.y(0.26f), box.x(0.94f), box.y(0.76f))
    cubicTo(box.x(0.70f), box.y(0.92f), box.x(0.30f), box.y(0.92f), box.x(0.06f), box.y(0.76f))
    close()
  }
  drawPath(
    mound,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF8C2), Color(0xFFFFCC42), Color(0xFFC27F10)),
      startY = box.y(0.28f),
      endY = box.y(0.90f),
    ),
  )
  drawChromaticOutline(mound, Color(0xFF6B4308), box.stroke(0.042f))
  val sp1 = 0.65f + 0.35f * sin(timeSeconds * 3.4f)
  val sp2 = 0.65f + 0.35f * cos(timeSeconds * 2.6f)
  drawStarSparkle(box.pt(0.42f, 0.48f), box.unit * 0.13f * sp1, Color(0xFFFFFFFF), alpha = 0.95f)
  drawStarSparkle(box.pt(0.68f, 0.60f), box.unit * 0.10f * sp2, Color(0xFFFFF4A8), alpha = 0.9f)
}

// ==================== OXYGEN: CORAL BUBBLER & CLAM BUBBLER ====================

internal fun DrawScope.drawCoralBubblerArt(box: ArtBox, timeSeconds: Float) {
  val u = box.unit
  val outline = Color(0xFF6B1E2E)
  // Soft sandy base rock
  val rock = Path().apply {
    moveTo(box.x(0.14f), box.y(0.84f))
    cubicTo(box.x(0.18f), box.y(0.66f), box.x(0.82f), box.y(0.66f), box.x(0.86f), box.y(0.84f))
    quadraticTo(box.x(0.50f), box.y(0.94f), box.x(0.14f), box.y(0.84f))
    close()
  }
  drawPath(rock, brush = Brush.verticalGradient(listOf(Color(0xFF9EAAB5), Color(0xFF5D6A78)), startY = box.y(0.66f), endY = box.y(0.92f)))
  drawChromaticOutline(rock, Color(0xFF283340), box.stroke(0.035f))

  // Sculpted coral branches with rounded tips
  val coral = Path().apply {
    moveTo(box.x(0.32f), box.y(0.76f))
    cubicTo(box.x(0.20f), box.y(0.56f), box.x(0.18f), box.y(0.36f), box.x(0.28f), box.y(0.32f))
    cubicTo(box.x(0.35f), box.y(0.30f), box.x(0.36f), box.y(0.46f), box.x(0.40f), box.y(0.52f))
    cubicTo(box.x(0.40f), box.y(0.28f), box.x(0.45f), box.y(0.18f), box.x(0.52f), box.y(0.20f))
    cubicTo(box.x(0.59f), box.y(0.22f), box.x(0.58f), box.y(0.42f), box.x(0.60f), box.y(0.54f))
    cubicTo(box.x(0.66f), box.y(0.40f), box.x(0.72f), box.y(0.30f), box.x(0.79f), box.y(0.36f))
    cubicTo(box.x(0.84f), box.y(0.42f), box.x(0.74f), box.y(0.64f), box.x(0.66f), box.y(0.76f))
    close()
  }
  drawPath(
    coral,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFB2A6), Color(0xFFFF6D75), Color(0xFFC93855)),
      startY = box.y(0.20f),
      endY = box.y(0.78f),
    ),
  )
  drawChromaticOutline(coral, outline, box.stroke(0.036f))

  // Bubbling stream rising gently from the coral vents
  for (i in 0..3) {
    val rise = ((timeSeconds * 0.65f + i * 0.25f) % 1f)
    val bx = box.x(0.40f + (i % 3) * 0.12f) + sin(rise * 6f + i) * u * 0.04f
    val by = box.y(0.50f - rise * 0.44f)
    drawGlossBubble(Offset(bx, by), radius = u * (0.048f + (i % 2) * 0.02f), alpha = (1f - rise * 0.6f))
  }
}

internal fun DrawScope.drawClamBubblerArt(box: ArtBox, timeSeconds: Float) {
  val u = box.unit
  val openAmount = 0.06f * sin(timeSeconds * 1.4f)
  val outline = Color(0xFF3D2E5E)

  // Bottom scalloped shell valve
  val lower = Path().apply {
    moveTo(box.x(0.14f), box.y(0.64f))
    cubicTo(box.x(0.18f), box.y(0.92f), box.x(0.82f), box.y(0.92f), box.x(0.86f), box.y(0.64f))
    quadraticTo(box.x(0.50f), box.y(0.72f), box.x(0.14f), box.y(0.64f))
    close()
  }
  drawPath(
    lower,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFF3DCF9), Color(0xFFC99CE0), Color(0xFF7B57A8)),
      startY = box.y(0.64f),
      endY = box.y(0.92f),
    ),
  )
  drawChromaticOutline(lower, outline, box.stroke(0.036f))

  // Glowing opalescent pearl nested inside
  val pearlR = u * 0.135f
  val pearlCenter = Offset(box.cx, box.y(0.58f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBF8FF), Color(0xFFE5B8FF), Color(0xFF9C86C9)),
      center = pearlCenter + Offset(-pearlR * 0.30f, -pearlR * 0.32f),
      radius = pearlR * 1.35f,
    ),
    radius = pearlR,
    center = pearlCenter,
  )
  drawCircle(color = outline.copy(alpha = 0.7f), radius = pearlR, center = pearlCenter, style = Stroke(width = box.stroke(0.025f)))
  drawCircle(color = Color.White, radius = pearlR * 0.28f, center = pearlCenter + Offset(-pearlR * 0.30f, -pearlR * 0.32f))

  // Upper hinged scalloped shell lid gently breathing open & closed
  val topY = box.y(0.24f - openAmount)
  val upper = Path().apply {
    moveTo(box.x(0.14f), box.y(0.64f))
    cubicTo(box.x(0.16f), topY, box.x(0.84f), topY, box.x(0.86f), box.y(0.64f))
    quadraticTo(box.x(0.50f), box.y(0.52f), box.x(0.14f), box.y(0.64f))
    close()
  }
  drawPath(
    upper,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFAF0FF), Color(0xFFD9AEF0), Color(0xFF8B64B8)),
      startY = topY,
      endY = box.y(0.64f),
    ),
  )
  // Soft shell ribs
  for (i in -2..2) {
    drawLine(
      color = Color(0xFF7B57A8).copy(alpha = 0.42f),
      start = Offset(box.cx + i * u * 0.08f, box.y(0.58f)),
      end = Offset(box.cx + i * u * 0.14f, topY + u * 0.09f),
      strokeWidth = box.stroke(0.018f),
      cap = StrokeCap.Round,
    )
  }
  drawChromaticOutline(upper, outline, box.stroke(0.036f))

  // Shimmering bubbles lifting from the pearl
  for (i in 0..2) {
    val rise = ((timeSeconds * 0.55f + i * 0.33f) % 1f)
    val bx = box.cx + sin(rise * 6f + i * 2f) * u * 0.07f
    val by = box.y(0.50f - rise * 0.42f)
    drawGlossBubble(Offset(bx, by), radius = u * (0.044f + (i % 2) * 0.016f), alpha = (1f - rise * 0.65f))
  }
}

// ==================== MEDICINE DROPPER BOTTLE ====================

internal fun DrawScope.drawMedicineArt(box: ArtBox, timeSeconds: Float) {
  val u = box.unit
  val outline = Color(0xFF144B4E)

  // Rounded rubber dropper bulb on top
  val bulb = Path().apply {
    moveTo(box.x(0.39f), box.y(0.24f))
    cubicTo(box.x(0.37f), box.y(0.06f), box.x(0.63f), box.y(0.06f), box.x(0.61f), box.y(0.24f))
    close()
  }
  drawPath(
    bulb,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFA69E), Color(0xFFE85D66)),
      startY = box.y(0.07f),
      endY = box.y(0.24f),
    ),
  )
  drawChromaticOutline(bulb, Color(0xFF6E2028), box.stroke(0.036f))

  // Clean white collar ring
  val collar = Path().apply {
    addRoundRect(
      androidx.compose.ui.geometry.RoundRect(
        rect = Rect(box.x(0.32f), box.y(0.22f), box.x(0.68f), box.y(0.32f)),
        radiusX = u * 0.05f,
        radiusY = u * 0.05f,
      ),
    )
  }
  drawPath(collar, brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD9EEF2)), startY = box.y(0.22f), endY = box.y(0.32f)))
  drawChromaticOutline(collar, outline, box.stroke(0.034f))

  // Plump glossy aqua-mint glass bottle
  val bottle = Path().apply {
    moveTo(box.x(0.35f), box.y(0.32f))
    lineTo(box.x(0.65f), box.y(0.32f))
    cubicTo(box.x(0.84f), box.y(0.38f), box.x(0.84f), box.y(0.86f), box.x(0.70f), box.y(0.90f))
    quadraticTo(box.x(0.50f), box.y(0.94f), box.x(0.30f), box.y(0.90f))
    cubicTo(box.x(0.16f), box.y(0.86f), box.x(0.16f), box.y(0.38f), box.x(0.35f), box.y(0.32f))
    close()
  }
  drawPath(
    bottle,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFB5FFF0), Color(0xFF42D6B8), Color(0xFF198F82)),
      startY = box.y(0.32f),
      endY = box.y(0.92f),
    ),
  )
  drawChromaticOutline(bottle, outline, box.stroke(0.038f))

  // Crisp coral circle badge with white medical cross
  val badgeCenter = Offset(box.cx, box.y(0.63f))
  val badgeR = u * 0.21f
  drawCircle(color = Color.White, radius = badgeR, center = badgeCenter)
  drawCircle(color = outline.copy(alpha = 0.55f), radius = badgeR, center = badgeCenter, style = Stroke(width = box.stroke(0.025f)))

  val crossW = badgeR * 0.42f
  val crossL = badgeR * 0.64f
  drawRoundRect(
    color = Color(0xFFE84F5E),
    topLeft = Offset(badgeCenter.x - crossW * 0.5f, badgeCenter.y - crossL),
    size = Size(crossW, crossL * 2f),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(crossW * 0.3f, crossW * 0.3f),
  )
  drawRoundRect(
    color = Color(0xFFE84F5E),
    topLeft = Offset(badgeCenter.x - crossL, badgeCenter.y - crossW * 0.5f),
    size = Size(crossL * 2f, crossW),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(crossW * 0.3f, crossW * 0.3f),
  )

  // Glossy left bottle highlight
  drawRoundRect(
    color = Color.White.copy(alpha = 0.68f),
    topLeft = Offset(box.x(0.24f), box.y(0.43f)),
    size = Size(u * 0.065f, box.sy(0.26f)),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.04f, u * 0.04f),
  )

  // Twinkling healing sparkle
  val sp = 0.55f + 0.45f * sin(timeSeconds * 3.4f)
  drawStarSparkle(Offset(box.x(0.76f), box.y(0.24f)), u * 0.11f * sp, Color(0xFFD8FFF5), alpha = 0.92f)
}


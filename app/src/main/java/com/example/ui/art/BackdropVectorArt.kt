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
import kotlin.math.sin

/**
 * Remaining layered underwater Backdrop scenes (matching the approved Coral Reef style):
 * - blue_lagoon
 * - gravel_garden
 * - sunken_ship
 * - moonlit_pond
 */

// ==================== BLUE LAGOON ====================

fun DrawScope.drawBlueLagoonScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val box = ArtBox(left, top, width, height)

  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF143554 else 0xFF6EF2FA),
        Color(if (isNight) 0xFF0E2942 else 0xFF22B5D9),
        Color(if (isNight) 0xFF091B2E else 0xFF11648F),
      ),
      startY = box.top,
      endY = box.bottom,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // Surface caustic ribbons
  val causticAlpha = if (isNight) 0.14f else 0.36f
  for (i in 0..4) {
    val cx = box.x(0.08f + i * 0.22f + sin(timeSeconds * 0.65f + i * 1.1f) * 0.024f)
    drawOval(Color(0xFFE3FFFF).copy(alpha = causticAlpha), Offset(cx - box.sx(0.11f), box.y(0.02f + (i % 2) * 0.02f)), Size(box.sx(0.22f), box.sy(0.05f)))
  }

  // Sunlit diagonal lagoon beams
  val beamAlpha = if (isNight) 0.04f else 0.15f
  for (i in 0..2) {
    val bx = box.x(0.14f + i * 0.30f + sin(timeSeconds * 0.38f + i) * 0.02f)
    val beam = Path().apply {
      moveTo(bx, box.top)
      lineTo(bx + box.sx(0.12f), box.top)
      lineTo(bx + box.sx(0.26f), box.y(0.86f))
      lineTo(bx + box.sx(0.06f), box.y(0.86f))
      close()
    }
    drawPath(beam, brush = Brush.verticalGradient(listOf(Color(0xFFE8FFFF).copy(alpha = beamAlpha), Color.Transparent), box.top, box.y(0.86f)))
  }

  // Far misty curved hills
  val farHill = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.68f))
    cubicTo(box.x(0.18f), box.y(0.50f), box.x(0.36f), box.y(0.70f), box.x(0.54f), box.y(0.60f))
    cubicTo(box.x(0.74f), box.y(0.48f), box.x(0.88f), box.y(0.68f), box.right, box.y(0.56f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(farHill, Color(if (isNight) 0xFF0E2A45 else 0xFF14779E).copy(alpha = 0.65f))

  // Sculpted natural stone arch peeking on left horizon
  val arch = Path().apply {
    moveTo(box.x(0.14f), box.y(0.80f))
    cubicTo(box.x(0.14f), box.y(0.52f), box.x(0.38f), box.y(0.52f), box.x(0.38f), box.y(0.80f))
  }
  drawPath(arch, Color(if (isNight) 0xFF1C4763 else 0xFF3E9AB8).copy(alpha = 0.62f), style = Stroke(box.unit * 0.065f, cap = StrokeCap.Round))

  // Foreground scalloped aqua-blue rock mounds
  val midRidge = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.72f))
    cubicTo(box.x(0.18f), box.y(0.63f), box.x(0.38f), box.y(0.82f), box.x(0.58f), box.y(0.74f))
    cubicTo(box.x(0.76f), box.y(0.64f), box.x(0.88f), box.y(0.72f), box.right, box.y(0.66f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(midRidge, brush = Brush.verticalGradient(listOf(Color(if (isNight) 0xFF18425E else 0xFF1C87A6), Color(if (isNight) 0xFF0E2538 else 0xFF0E4D6B)), box.y(0.64f), box.bottom))

  // Delicate coral-pink & mint lagoon seagrass tufts
  drawLagoonSeagrass(box, 0.08f, 0.85f, timeSeconds, isNight, Color(0xFFFF827A))
  drawLagoonSeagrass(box, 0.90f, 0.84f, timeSeconds + 1.4f, isNight, Color(0xFF4CD9B0))

  // Bright pale sunlit lagoon sand bed with rounded pebbles
  val sand = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.85f))
    cubicTo(box.x(0.28f), box.y(0.79f), box.x(0.52f), box.y(0.88f), box.x(0.78f), box.y(0.81f))
    quadraticTo(box.x(0.90f), box.y(0.79f), box.right, box.y(0.84f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(sand, brush = Brush.verticalGradient(listOf(Color(if (isNight) 0xFF5D7B8A else 0xFFE3FBF7), Color(if (isNight) 0xFF344B59 else 0xFF9AD4DB), Color(if (isNight) 0xFF1F303D else 0xFF5B9BAE)), box.y(0.80f), box.bottom))
  drawPath(sand, Color(if (isNight) 0xFF192C3A else 0xFF286E82).copy(alpha = 0.45f), style = Stroke(box.stroke(0.010f)))

  // Cute starfish accent on right foreground sand
  val sxC = box.pt(0.76f, 0.90f)
  drawStarSparkle(sxC, box.unit * 0.036f, Color(if (isNight) 0xFF8C493F else 0xFFFF7A59), 0.92f)
}

private fun DrawScope.drawLagoonSeagrass(
  box: ArtBox,
  cxN: Float,
  baseY: Float,
  timeSeconds: Float,
  isNight: Boolean,
  color: Color,
) {
  val col = if (isNight) color.copy(alpha = 0.45f) else color
  val bw = box.unit * 0.028f
  for (i in -1..1) {
    val sway = sin(timeSeconds * 1.5f + i * 0.9f) * 0.022f
    val path = Path().apply {
      moveTo(box.x(cxN), box.y(baseY))
      quadraticTo(box.x(cxN + i * 0.03f), box.y(baseY - 0.14f), box.x(cxN + i * 0.065f + sway), box.y(baseY - (0.24f - kotlin.math.abs(i) * 0.04f)))
    }
    drawPath(path, col, style = Stroke(bw, cap = StrokeCap.Round))
  }
}

// ==================== GRAVEL GARDEN ====================

fun DrawScope.drawGravelGardenScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val box = ArtBox(left, top, width, height)
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF143A3A else 0xFF75EBBE),
        Color(if (isNight) 0xFF0E292B else 0xFF2FA382),
        Color(if (isNight) 0xFF081B1D else 0xFF16574C),
      ),
      startY = box.top,
      endY = box.bottom,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // Soft golden sun shafts filtering through emerald water
  val rayAlpha = if (isNight) 0.04f else 0.14f
  for (i in 0..2) {
    val bx = box.x(0.20f + i * 0.24f + sin(timeSeconds * 0.4f + i) * 0.015f)
    val ray = Path().apply {
      moveTo(bx, box.top)
      lineTo(bx + box.sx(0.10f), box.top)
      lineTo(bx + box.sx(0.22f), box.y(0.84f))
      lineTo(bx + box.sx(0.05f), box.y(0.84f))
      close()
    }
    drawPath(ray, brush = Brush.verticalGradient(listOf(Color(0xFFEFFFF0).copy(alpha = rayAlpha), Color.Transparent), box.top, box.y(0.84f)))
  }

  // Far misty planted hills
  val farHill = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.64f))
    cubicTo(box.x(0.22f), box.y(0.46f), box.x(0.45f), box.y(0.68f), box.x(0.68f), box.y(0.54f))
    cubicTo(box.x(0.84f), box.y(0.44f), box.x(0.94f), box.y(0.60f), box.right, box.y(0.52f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(farHill, Color(if (isNight) 0xFF123633 else 0xFF1E755F).copy(alpha = 0.68f))

  // Tall swaying garden kelp ribbons
  listOf(0.10f, 0.22f, 0.36f, 0.66f, 0.78f, 0.90f).forEachIndexed { idx, kx ->
    val h = 0.34f + (idx % 3) * 0.11f
    val sway = sin(timeSeconds * 1.4f + idx * 1.1f) * 0.028f
    val kelp = Path().apply {
      moveTo(box.x(kx), box.y(0.84f))
      cubicTo(box.x(kx - 0.03f), box.y(0.84f - h * 0.4f), box.x(kx + 0.04f + sway * 0.5f), box.y(0.84f - h * 0.7f), box.x(kx + sway), box.y(0.84f - h))
    }
    drawPath(kelp, Color(if (isNight) 0xFF1C5440 else 0xFF39B570).copy(alpha = 0.72f), style = Stroke(box.unit * 0.048f, cap = StrokeCap.Round))
    drawPath(kelp, Color(if (isNight) 0xFF33785B else 0xFF9DF08A).copy(alpha = 0.35f), style = Stroke(box.unit * 0.016f, cap = StrokeCap.Round))
  }

  // Rolling mossy garden gravel foreground terrace
  val bed = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.82f))
    cubicTo(box.x(0.24f), box.y(0.76f), box.x(0.48f), box.y(0.86f), box.x(0.74f), box.y(0.79f))
    quadraticTo(box.x(0.88f), box.y(0.75f), box.right, box.y(0.82f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(bed, brush = Brush.verticalGradient(listOf(Color(if (isNight) 0xFF47665B else 0xFFA2D6A4), Color(if (isNight) 0xFF283D36 else 0xFF538F6D), Color(if (isNight) 0xFF162420 else 0xFF2B5443)), box.y(0.76f), box.bottom))
  // Scattered smooth garden stones along gravel bed
  listOf(0.14f to 0.87f, 0.32f to 0.90f, 0.56f to 0.88f, 0.82f to 0.86f).forEachIndexed { i, (px, py) ->
    val r = box.unit * (0.036f + (i % 2) * 0.016f)
    drawOval(
      brush = Brush.verticalGradient(listOf(Color(0xFFD6E0D3), Color(0xFF5B6E64)), box.y(py) - r, box.y(py) + r),
      topLeft = Offset(box.x(px) - r * 1.4f, box.y(py) - r * 0.65f),
      size = Size(r * 2.8f, r * 1.3f),
    )
  }
  drawPath(bed, Color(0xFF173D32).copy(alpha = 0.45f), style = Stroke(box.stroke(0.010f)))
}

// ==================== SUNKEN SHIP ====================

fun DrawScope.drawSunkenShipScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val box = ArtBox(left, top, width, height)
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF102838 else 0xFF4BA8BF),
        Color(if (isNight) 0xFF0A1D2B else 0xFF1E6B82),
        Color(if (isNight) 0xFF06131E else 0xFF0E374A),
      ),
      startY = box.top,
      endY = box.bottom,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // Eerie soft sun shafts drifting past the mast
  val rayAlpha = if (isNight) 0.04f else 0.13f
  for (i in 0..2) {
    val bx = box.x(0.18f + i * 0.25f + sin(timeSeconds * 0.35f + i) * 0.016f)
    val beam = Path().apply {
      moveTo(bx, box.top)
      lineTo(bx + box.sx(0.09f), box.top)
      lineTo(bx + box.sx(0.24f), box.y(0.86f))
      lineTo(bx + box.sx(0.06f), box.y(0.86f))
      close()
    }
    drawPath(beam, brush = Brush.verticalGradient(listOf(Color(0xFFC2F5FF).copy(alpha = rayAlpha), Color.Transparent), box.top, box.y(0.86f)))
  }

  // Far misty seabed mounds
  val farMound = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.72f))
    cubicTo(box.x(0.26f), box.y(0.56f), box.x(0.62f), box.y(0.74f), box.right, box.y(0.60f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(farMound, Color(if (isNight) 0xFF0C2230 else 0xFF13485C).copy(alpha = 0.72f))

  // Tilted sunken wooden galleon silhouette with curved mast & billowing tattered sail
  val woodOutline = Color(0xFF21130C)
  val mast = Path().apply {
    moveTo(box.x(0.47f), box.y(0.66f))
    lineTo(box.x(0.43f), box.y(0.22f))
  }
  drawPath(mast, woodOutline, style = Stroke(box.unit * 0.048f, cap = StrokeCap.Round))
  drawPath(mast, Color(if (isNight) 0xFF3E2D24 else 0xFF6B4834), style = Stroke(box.unit * 0.030f, cap = StrokeCap.Round))

  // Billowing tattered sea-misted sail
  val sway = sin(timeSeconds * 0.9f) * 0.014f
  val sail = Path().apply {
    moveTo(box.x(0.32f), box.y(0.28f))
    quadraticTo(box.x(0.46f), box.y(0.26f), box.x(0.60f), box.y(0.32f))
    cubicTo(box.x(0.56f + sway), box.y(0.44f), box.x(0.58f + sway), box.y(0.50f), box.x(0.52f), box.y(0.54f))
    quadraticTo(box.x(0.42f), box.y(0.48f), box.x(0.34f + sway), box.y(0.54f))
    quadraticTo(box.x(0.32f), box.y(0.42f), box.x(0.32f), box.y(0.28f))
    close()
  }
  drawPath(sail, Color(if (isNight) 0xFF42596B else 0xFF9AC2CC).copy(alpha = 0.56f))
  drawChromaticOutline(sail, Color(0xFF1F3F52).copy(alpha = 0.45f), box.stroke(0.012f))

  // Curved wooden hull settled into the sand
  val hull = Path().apply {
    moveTo(box.x(0.18f), box.y(0.64f))
    cubicTo(box.x(0.22f), box.y(0.84f), box.x(0.54f), box.y(0.88f), box.x(0.76f), box.y(0.72f))
    lineTo(box.x(0.80f), box.y(0.54f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.18f), box.y(0.64f))
    close()
  }
  drawPath(hull, brush = Brush.verticalGradient(listOf(Color(if (isNight) 0xFF4A3124 else 0xFF8C5A3B), Color(if (isNight) 0xFF2B1C14 else 0xFF4A2C1B)), box.y(0.54f), box.y(0.86f)))
  // Round brass portholes glowing softly
  listOf(0.34f to 0.72f, 0.48f to 0.73f, 0.62f to 0.69f).forEach { (px, py) ->
    drawCircle(Color(0xFF1A2933), box.unit * 0.036f, box.pt(px, py))
    drawCircle(Color(0xFFFFD86B).copy(alpha = if (isNight) 0.55f else 0.78f), box.unit * 0.024f, box.pt(px, py))
  }
  drawChromaticOutline(hull, woodOutline, box.stroke(0.016f))

  // Rolling warm deep-sea sand dune partially burying the hull
  val sand = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.83f))
    cubicTo(box.x(0.26f), box.y(0.76f), box.x(0.56f), box.y(0.86f), box.x(0.82f), box.y(0.78f))
    quadraticTo(box.x(0.92f), box.y(0.75f), box.right, box.y(0.80f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(sand, brush = Brush.verticalGradient(listOf(Color(if (isNight) 0xFF525E66 else 0xFFE6D0A3), Color(if (isNight) 0xFF2E373D else 0xFFA68658), Color(if (isNight) 0xFF1B2126 else 0xFF6B5334)), box.y(0.76f), box.bottom))
  drawPath(sand, Color(0xFF2B2218).copy(alpha = 0.45f), style = Stroke(box.stroke(0.010f)))

  // Glinting gold coin hint tucked beside the hull
  val tw = 0.5f + 0.5f * sin(timeSeconds * 3.0f)
  drawStarSparkle(box.pt(0.74f, 0.80f), box.unit * 0.034f * (0.65f + 0.35f * tw), Color(0xFFFFE57F), 0.7f + 0.3f * tw)
}

// ==================== MOONLIT POND ====================

fun DrawScope.drawMoonlitPondScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val box = ArtBox(left, top, width, height)
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(0xFF20386B),
        Color(0xFF14244A),
        Color(0xFF0A132B),
      ),
      startY = box.top,
      endY = box.bottom,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // Glowing full moon reflected softly through shimmering pond surface
  val moonC = box.pt(0.74f, 0.24f)
  val moonR = box.unit * 0.14f
  val pulse = 0.85f + 0.15f * sin(timeSeconds * 1.4f)
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFBFD9FF).copy(alpha = 0.36f * pulse), Color.Transparent), moonC, moonR * 3.2f),
    radius = moonR * 3.2f,
    center = moonC,
  )
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFFFBE0), Color(0xFFDDE8FF)), moonC - Offset(moonR * 0.2f, moonR * 0.2f), moonR * 1.3f),
    radius = moonR,
    center = moonC,
  )

  // Shimmering vertical moon reflection ribbons across the water
  for (i in 0..3) {
    val sway = sin(timeSeconds * 1.2f + i * 1.1f) * 0.025f
    val rw = 0.16f - i * 0.022f
    drawOval(
      color = Color(0xFFE0EDFF).copy(alpha = 0.16f - i * 0.03f),
      topLeft = box.pt(0.74f - rw * 0.5f + sway, 0.44f + i * 0.08f),
      size = Size(box.sx(rw), box.sy(0.032f)),
    )
  }

  // Twinkling firefly/starlight motes floating in the tranquil pond
  val motes = listOf(0.14f to 0.26f, 0.28f to 0.42f, 0.46f to 0.22f, 0.58f to 0.50f, 0.86f to 0.46f, 0.36f to 0.62f)
  motes.forEachIndexed { idx, (mx, my) ->
    val tw = 0.5f + 0.5f * sin(timeSeconds * 2.2f + idx * 1.5f)
    drawStarSparkle(box.pt(mx, my + sin(timeSeconds * 0.8f + idx) * 0.01f), box.unit * (0.018f + (idx % 2) * 0.012f) * (0.65f + 0.35f * tw), Color(0xFFFFF8CC), 0.45f + 0.48f * tw)
  }

  // Distant curved lotus silhouettes & tranquil indigo hills
  val farHill = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.68f))
    cubicTo(box.x(0.24f), box.y(0.54f), box.x(0.52f), box.y(0.72f), box.x(0.78f), box.y(0.58f))
    quadraticTo(box.x(0.90f), box.y(0.52f), box.right, box.y(0.62f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(farHill, Color(0xFF14274A).copy(alpha = 0.82f))

  // Graceful floating lily-pad shadows along upper left & right rim
  listOf(0.16f to 0.08f, 0.29f to 0.07f, 0.88f to 0.09f).forEach { (lx, rx) ->
    drawOval(Color(0xFF184A52).copy(alpha = 0.65f), box.pt(lx - rx, 0.03f), Size(box.sx(rx * 2f), box.sy(0.06f)))
  }

  // Midnight velvet pond bed with glowing pearl pebbles
  val bed = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.84f))
    cubicTo(box.x(0.26f), box.y(0.78f), box.x(0.56f), box.y(0.88f), box.x(0.82f), box.y(0.80f))
    quadraticTo(box.x(0.92f), box.y(0.78f), box.right, box.y(0.83f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(bed, brush = Brush.verticalGradient(listOf(Color(0xFF334C78), Color(0xFF1B2B4A), Color(0xFF0E172B)), box.y(0.78f), box.bottom))
  listOf(0.18f to 0.89f, 0.42f to 0.91f, 0.68f to 0.88f, 0.86f to 0.90f).forEach { (px, py) ->
    drawOval(
      brush = Brush.verticalGradient(listOf(Color(0xFF8CA8DB), Color(0xFF2B3D63)), box.y(py - 0.03f), box.y(py + 0.03f)),
      topLeft = box.pt(px - 0.045f, py - 0.025f),
      size = Size(box.sx(0.09f), box.sy(0.05f)),
    )
  }
  drawPath(bed, Color(0xFF0D1426).copy(alpha = 0.60f), style = Stroke(box.stroke(0.010f)))
}

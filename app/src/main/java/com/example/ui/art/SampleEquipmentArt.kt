package com.example.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sample Equipment & Food vector artwork (1 per group):
 * - Oxygen: Turbo Pump (turbo_pump)
 * - Filter: Hang-on (hangon_filter)
 * - Light: Sunlight Lamp (sunlight_lamp)
 * - Food: Gourmet Mix (gourmet_mix)
 */

// ==================== OXYGEN: TURBO PUMP ====================

internal fun DrawScope.drawTurboPumpArt(
  box: ArtBox,
  timeSeconds: Float,
) {
  val outline = Color(0xFF103745)
  val brassOutline = Color(0xFF5C3A0B)

  // Soft ground shadow
  drawOval(
    color = Color(0xFF0A2430).copy(alpha = 0.28f),
    topLeft = box.pt(0.10f, 0.85f),
    size = Size(box.sx(0.80f), box.sy(0.12f)),
  )

  // Curved brass diffuser nozzle emerging at top-right
  val nozzle = Path().apply {
    moveTo(box.x(0.68f), box.y(0.32f))
    cubicTo(box.x(0.76f), box.y(0.24f), box.x(0.82f), box.y(0.26f), box.x(0.86f), box.y(0.32f))
    cubicTo(box.x(0.88f), box.y(0.38f), box.x(0.82f), box.y(0.46f), box.x(0.74f), box.y(0.44f))
    close()
  }
  drawPath(
    nozzle,
    brush = Brush.verticalGradient(listOf(Color(0xFFFFF0A3), Color(0xFFF0B332), Color(0xFFA66611)), box.y(0.24f), box.y(0.46f)),
  )
  drawChromaticOutline(nozzle, brassOutline, box.stroke(0.032f))

  // Animated sparkling micro-bubbles rising from nozzle
  for (i in 0..2) {
    val cycle = ((timeSeconds * 0.45f + i * 0.33f) % 1f)
    val bx = box.x(0.81f + sin(timeSeconds * 2.2f + i * 1.8f) * 0.045f + (i - 1) * 0.035f)
    val by = box.y(0.26f - cycle * 0.22f)
    val br = box.unit * (0.045f - cycle * 0.015f).coerceAtLeast(0.02f)
    drawGlossBubble(Offset(bx, by), br, alpha = (1f - cycle * 0.7f))
  }

  // Rubber suction-cup feet curving underneath
  listOf(0.26f, 0.74f).forEach { fx ->
    val foot = Path().apply {
      moveTo(box.x(fx - 0.10f), box.y(0.86f))
      quadraticTo(box.x(fx), box.y(0.74f), box.x(fx + 0.10f), box.y(0.86f))
      quadraticTo(box.x(fx), box.y(0.92f), box.x(fx - 0.10f), box.y(0.86f))
      close()
    }
    drawPath(foot, brush = Brush.verticalGradient(listOf(Color(0xFF425D6E), Color(0xFF1F3340)), box.y(0.74f), box.y(0.91f)))
    drawChromaticOutline(foot, outline, box.stroke(0.028f))
  }

  // Sculpted rounded dome turbine capsule
  val body = Path().apply {
    moveTo(box.x(0.12f), box.y(0.74f))
    cubicTo(box.x(0.08f), box.y(0.46f), box.x(0.22f), box.y(0.26f), box.x(0.48f), box.y(0.26f))
    cubicTo(box.x(0.74f), box.y(0.26f), box.x(0.84f), box.y(0.48f), box.x(0.80f), box.y(0.74f))
    quadraticTo(box.x(0.46f), box.y(0.88f), box.x(0.12f), box.y(0.74f))
    close()
  }
  drawPath(
    body,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF7AF2F2), Color(0xFF2CBCC7), Color(0xFF167285)),
      startY = box.y(0.26f),
      endY = box.y(0.84f),
    ),
  )

  // Glossy curved crown highlight
  drawOval(
    color = Color.White.copy(alpha = 0.42f),
    topLeft = box.pt(0.20f, 0.31f),
    size = Size(box.sx(0.32f), box.sy(0.13f)),
  )

  // Curved coral power ring band across bottom belly
  clipPath(body) {
    val stripe = Path().apply {
      moveTo(box.x(0.08f), box.y(0.68f))
      quadraticTo(box.x(0.46f), box.y(0.80f), box.x(0.84f), box.y(0.68f))
      lineTo(box.x(0.84f), box.y(0.88f))
      lineTo(box.x(0.08f), box.y(0.88f))
      close()
    }
    drawPath(stripe, brush = Brush.verticalGradient(listOf(Color(0xFF1A5A6E), Color(0xFF0E3E4F)), box.y(0.68f), box.y(0.88f)))
  }
  drawChromaticOutline(body, outline, box.stroke(0.036f))

  // Top brass air-cap dome
  val cap = Path().apply {
    moveTo(box.x(0.36f), box.y(0.28f))
    cubicTo(box.x(0.37f), box.y(0.16f), box.x(0.59f), box.y(0.16f), box.x(0.60f), box.y(0.28f))
    quadraticTo(box.x(0.48f), box.y(0.33f), box.x(0.36f), box.y(0.28f))
    close()
  }
  drawPath(cap, brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A8), Color(0xFFE8A425)), box.y(0.17f), box.y(0.32f)))
  drawChromaticOutline(cap, brassOutline, box.stroke(0.028f))

  // Glossy analog pressure gauge dial in front with gently vibrating needle
  val gc = box.pt(0.46f, 0.56f)
  val gr = box.unit * 0.165f
  drawCircle(
    brush = Brush.verticalGradient(listOf(Color(0xFFFFEE9C), Color(0xFFD9951E)), gc.y - gr * 1.2f, gc.y + gr * 1.2f),
    radius = gr * 1.22f,
    center = gc,
  )
  drawCircle(color = brassOutline, radius = gr * 1.22f, center = gc, style = Stroke(box.stroke(0.028f)))
  drawCircle(color = Color(0xFFF4FCFF), radius = gr, center = gc)
  // Teal-to-coral zone arc
  val needleAngle = -140f + 95f * (0.55f + 0.16f * sin(timeSeconds * 4.5f))
  val rad = Math.toRadians(needleAngle.toDouble())
  drawLine(
    color = Color(0xFFFF5E5B),
    start = gc,
    end = Offset(gc.x + cos(rad).toFloat() * gr * 0.72f, gc.y + sin(rad).toFloat() * gr * 0.72f),
    strokeWidth = box.stroke(0.028f),
    cap = StrokeCap.Round,
  )
  drawCircle(color = outline, radius = gr * 0.19f, center = gc)
}

// ==================== FILTER: HANG-ON ====================

internal fun DrawScope.drawHangOnFilterArt(
  box: ArtBox,
  timeSeconds: Float,
) {
  val outline = Color(0xFF14293D)

  // Graceful J-curved intake tube curving down on the right
  val tube = Path().apply {
    moveTo(box.x(0.66f), box.y(0.46f))
    cubicTo(box.x(0.84f), box.y(0.46f), box.x(0.84f), box.y(0.62f), box.x(0.82f), box.y(0.80f))
  }
  drawPath(tube, color = outline, style = Stroke(box.stroke(0.145f), cap = StrokeCap.Round))
  drawPath(tube, color = Color(0xFF6DA8C4), style = Stroke(box.stroke(0.092f), cap = StrokeCap.Round))
  drawPath(tube, color = Color(0xFFC2EEFF).copy(alpha = 0.65f), style = Stroke(box.stroke(0.028f), cap = StrokeCap.Round))

  // Rounded strainer cage at bottom of intake
  val basket = Path().apply {
    moveTo(box.x(0.75f), box.y(0.76f))
    cubicTo(box.x(0.74f), box.y(0.92f), box.x(0.90f), box.y(0.92f), box.x(0.89f), box.y(0.76f))
    quadraticTo(box.x(0.82f), box.y(0.72f), box.x(0.75f), box.y(0.76f))
    close()
  }
  drawPath(basket, brush = Brush.verticalGradient(listOf(Color(0xFF3E5E75), Color(0xFF1E3245)), box.y(0.73f), box.y(0.92f)))
  for (i in 0..2) {
    val sy = box.y(0.79f + i * 0.042f)
    drawLine(Color(0xFF91D9F0).copy(alpha = 0.65f), Offset(box.x(0.78f), sy), Offset(box.x(0.86f), sy), box.stroke(0.016f), cap = StrokeCap.Round)
  }
  drawChromaticOutline(basket, outline, box.stroke(0.030f))

  // Rounded sculpted backpack filter housing
  val chamber = Path().apply {
    moveTo(box.x(0.14f), box.y(0.24f))
    cubicTo(box.x(0.10f), box.y(0.46f), box.x(0.12f), box.y(0.68f), box.x(0.20f), box.y(0.76f))
    quadraticTo(box.x(0.44f), box.y(0.84f), box.x(0.64f), box.y(0.74f))
    cubicTo(box.x(0.70f), box.y(0.66f), box.x(0.71f), box.y(0.44f), box.x(0.68f), box.y(0.24f))
    close()
  }
  drawPath(
    chamber,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF6B9BB5), Color(0xFF355973), Color(0xFF1E374D)),
      startY = box.y(0.24f),
      endY = box.y(0.80f),
    ),
  )

  // Translucent curved inner glowing aqua water window
  val win = Path().apply {
    addRoundRect(
      androidx.compose.ui.geometry.RoundRect(
        left = box.x(0.22f), top = box.y(0.32f),
        right = box.x(0.60f), bottom = box.y(0.66f),
        cornerRadius = CornerRadius(box.unit * 0.10f, box.unit * 0.10f),
      ),
    )
  }
  drawPath(
    win,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF9DF7FF), Color(0xFF36BFD4), Color(0xFF1A6D8A)),
      startY = box.y(0.32f),
      endY = box.y(0.66f),
    ),
  )
  // Animated rising clean bubbles inside chamber
  clipPath(win) {
    val flowOffset = (timeSeconds * 0.55f) % 1f
    for (i in 0..3) {
      val by = box.y(0.66f - ((flowOffset + i * 0.27f) % 1f) * 0.34f)
      val bx = box.x(0.29f + (i % 3) * 0.12f)
      drawCircle(Color.White.copy(alpha = 0.65f), box.unit * 0.032f, Offset(bx, by))
    }
    // Curved blue filter sponge cartridge silhouette
    drawOval(
      color = Color(0xFF1F4E66).copy(alpha = 0.45f),
      topLeft = box.pt(0.24f, 0.44f),
      size = Size(box.sx(0.34f), box.sy(0.26f)),
    )
  }
  drawChromaticOutline(win, Color(0xFF153D54), box.stroke(0.024f))
  drawChromaticOutline(chamber, outline, box.stroke(0.034f))

  // Curved cascading waterfall spout pouring out left side
  val spill = Path().apply {
    moveTo(box.x(0.16f), box.y(0.30f))
    cubicTo(box.x(0.06f), box.y(0.36f), box.x(0.04f), box.y(0.56f), box.x(0.11f), box.y(0.76f))
    quadraticTo(box.x(0.17f), box.y(0.80f), box.x(0.20f), box.y(0.72f))
    cubicTo(box.x(0.14f), box.y(0.54f), box.x(0.15f), box.y(0.42f), box.x(0.22f), box.y(0.32f))
    close()
  }
  val pulse = 0.72f + 0.20f * sin(timeSeconds * 4f)
  drawPath(
    spill,
    brush = Brush.verticalGradient(
      listOf(Color(0xFFE3FFFF).copy(alpha = pulse), Color(0xFF5CE1F5).copy(alpha = pulse * 0.85f), Color.Transparent),
      startY = box.y(0.30f),
      endY = box.y(0.78f),
    ),
  )

  // Sleek curved overhanging lid
  val lid = Path().apply {
    moveTo(box.x(0.11f), box.y(0.26f))
    cubicTo(box.x(0.12f), box.y(0.12f), box.x(0.68f), box.y(0.12f), box.x(0.71f), box.y(0.26f))
    quadraticTo(box.x(0.42f), box.y(0.33f), box.x(0.11f), box.y(0.26f))
    close()
  }
  drawPath(
    lid,
    brush = Brush.verticalGradient(listOf(Color(0xFF9AC2D9), Color(0xFF4C728C)), box.y(0.13f), box.y(0.31f)),
  )
  drawOval(
    color = Color.White.copy(alpha = 0.45f),
    topLeft = box.pt(0.24f, 0.16f),
    size = Size(box.sx(0.28f), box.sy(0.06f)),
  )
  drawChromaticOutline(lid, outline, box.stroke(0.034f))
}

// ==================== LIGHT: SUNLIGHT LAMP ====================

internal fun DrawScope.drawSunlightLampArt(
  box: ArtBox,
  timeSeconds: Float,
  lightOn: Boolean = true,
) {
  val outline = Color(0xFF332D24)
  val pulse = 0.80f + 0.20f * sin(timeSeconds * 2.2f)

  // Warm glowing curved under-halo when powered on
  if (lightOn) {
    val halo = Path().apply {
      moveTo(box.x(0.16f), box.y(0.62f))
      quadraticTo(box.x(0.50f), box.y(1.06f), box.x(0.84f), box.y(0.62f))
      close()
    }
    drawPath(
      halo,
      brush = Brush.verticalGradient(
        listOf(Color(0xFFFFEA94).copy(alpha = 0.50f * pulse), Color.Transparent),
        startY = box.y(0.60f),
        endY = box.y(1.0f),
      ),
    )
  }

  // Graceful curved side mounting brackets
  listOf(0.10f to -1f, 0.90f to 1f).forEach { (bxN, dir) ->
    val arm = Path().apply {
      moveTo(box.x(bxN), box.y(0.46f))
      cubicTo(box.x(bxN + dir * 0.05f), box.y(0.30f), box.x(bxN + dir * 0.08f), box.y(0.56f), box.x(bxN + dir * 0.05f), box.y(0.76f))
    }
    drawPath(arm, color = outline, style = Stroke(box.stroke(0.068f), cap = StrokeCap.Round))
    drawPath(arm, color = Color(0xFFD9C598), style = Stroke(box.stroke(0.036f), cap = StrokeCap.Round))
  }

  // Glowing curved glass diffuser dome along underside
  val lens = Path().apply {
    moveTo(box.x(0.17f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.80f), box.x(0.83f), box.y(0.56f))
    close()
  }
  drawPath(
    lens,
    brush = Brush.verticalGradient(
      colors = if (lightOn) {
        listOf(Color(0xFFFFFEF0), Color(0xFFFFE57F), Color(0xFFFFBF3D))
      } else {
        listOf(Color(0xFFD4CFC4), Color(0xFF9C968B))
      },
      startY = box.y(0.54f),
      endY = box.y(0.78f),
    ),
  )
  drawChromaticOutline(lens, if (lightOn) Color(0xFFA66E12) else outline, box.stroke(0.028f))

  // Sleek aerodynamic brushed-champagne canopy hood
  val hood = Path().apply {
    moveTo(box.x(0.09f), box.y(0.54f))
    cubicTo(box.x(0.10f), box.y(0.20f), box.x(0.30f), box.y(0.16f), box.x(0.50f), box.y(0.16f))
    cubicTo(box.x(0.70f), box.y(0.16f), box.x(0.90f), box.y(0.20f), box.x(0.91f), box.y(0.54f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.09f), box.y(0.54f))
    close()
  }
  drawPath(
    hood,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF7DE), Color(0xFFD4B57B), Color(0xFF8C734B)),
      startY = box.y(0.16f),
      endY = box.y(0.62f),
    ),
  )

  // Golden sun-crest accent along hood center
  val crest = Path().apply {
    moveTo(box.x(0.26f), box.y(0.25f))
    quadraticTo(box.x(0.50f), box.y(0.21f), box.x(0.74f), box.y(0.25f))
  }
  drawPath(crest, color = Color.White.copy(alpha = 0.68f), style = Stroke(box.stroke(0.042f), cap = StrokeCap.Round))
  drawChromaticOutline(hood, outline, box.stroke(0.036f))

  // Subtle sunlit sparkle emblem when on
  if (lightOn) {
    drawStarSparkle(box.pt(0.50f, 0.72f), box.unit * 0.14f * (0.75f + 0.25f * pulse), Color(0xFFFFFEF0), 0.75f + 0.25f * pulse)
  }
}

// ==================== FOOD: GOURMET MIX ====================

internal fun DrawScope.drawGourmetMixArt(
  box: ArtBox,
  timeSeconds: Float,
) {
  val bowlOutline = Color(0xFF194254)

  // Soft shadow under curved scalloped dish
  drawOval(
    color = Color(0xFF0B2836).copy(alpha = 0.25f),
    topLeft = box.pt(0.12f, 0.80f),
    size = Size(box.sx(0.76f), box.sy(0.14f)),
  )

  // Mound of colorful gourmet delicacies nestled in the dish
  // Golden & coral curled flakes
  val flakes = listOf(
    Triple(0.32f, 0.42f, Color(0xFFFF7A59)),
    Triple(0.52f, 0.34f, Color(0xFFFFD166)),
    Triple(0.68f, 0.44f, Color(0xFF53D687)),
    Triple(0.42f, 0.50f, Color(0xFFFFA84D)),
  )
  flakes.forEach { (fx, fy, col) ->
    val p = Path().apply {
      moveTo(box.x(fx - 0.12f), box.y(fy + 0.04f))
      cubicTo(box.x(fx - 0.08f), box.y(fy - 0.12f), box.x(fx + 0.10f), box.y(fy - 0.10f), box.x(fx + 0.13f), box.y(fy + 0.03f))
      quadraticTo(box.x(fx), box.y(fy + 0.12f), box.x(fx - 0.12f), box.y(fy + 0.04f))
      close()
    }
    drawPath(p, brush = Brush.verticalGradient(listOf(Color(0xFFFFF8DF).copy(alpha = 0.9f), col), box.y(fy - 0.12f), box.y(fy + 0.10f)))
    drawChromaticOutline(p, bowlOutline.copy(alpha = 0.72f), box.stroke(0.024f))
  }

  // Cute curved coral brine shrimp sitting proudly on top-right
  val shrimp = Path().apply {
    moveTo(box.x(0.50f), box.y(0.32f))
    cubicTo(box.x(0.56f), box.y(0.14f), box.x(0.76f), box.y(0.18f), box.x(0.74f), box.y(0.36f))
    cubicTo(box.x(0.70f), box.y(0.42f), box.x(0.60f), box.y(0.30f), box.x(0.54f), box.y(0.36f))
    close()
  }
  drawPath(shrimp, brush = Brush.verticalGradient(listOf(Color(0xFFFFB2A6), Color(0xFFFF6857)), box.y(0.16f), box.y(0.40f)))
  drawCircle(Color(0xFF331814), box.unit * 0.022f, box.pt(0.68f, 0.25f))
  drawChromaticOutline(shrimp, Color(0xFF6B241E), box.stroke(0.024f))

  // Rich ruby curled bloodworm peeking on left
  val worm = Path().apply {
    moveTo(box.x(0.24f), box.y(0.46f))
    cubicTo(box.x(0.22f), box.y(0.28f), box.x(0.42f), box.y(0.22f), box.x(0.44f), box.y(0.38f))
  }
  drawPath(worm, color = Color(0xFF520E19), style = Stroke(box.stroke(0.072f), cap = StrokeCap.Round))
  drawPath(worm, color = Color(0xFFEC4050), style = Stroke(box.stroke(0.042f), cap = StrokeCap.Round))

  // Glossy honey pellets clustered across front rim
  listOf(
    Offset(0.30f, 0.56f), Offset(0.44f, 0.54f), Offset(0.58f, 0.56f), Offset(0.70f, 0.55f),
  ).forEach { pt ->
    val c = box.pt(pt.x, pt.y)
    val r = box.unit * 0.068f
    drawCircle(
      brush = Brush.radialGradient(listOf(Color(0xFFFFE59E), Color(0xFFC47A2D), Color(0xFF7D4514)), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f),
      radius = r,
      center = c,
    )
    drawCircle(Color(0xFF472508), r, c, style = Stroke(box.stroke(0.022f)))
  }

  // Sleek scalloped seafoam-and-gold ceramic bowl front
  val bowl = Path().apply {
    moveTo(box.x(0.10f), box.y(0.56f))
    cubicTo(box.x(0.14f), box.y(0.88f), box.x(0.34f), box.y(0.90f), box.x(0.50f), box.y(0.90f))
    cubicTo(box.x(0.66f), box.y(0.90f), box.x(0.86f), box.y(0.88f), box.x(0.90f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.10f), box.y(0.56f))
    close()
  }
  drawPath(
    bowl,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFE3FFF9), Color(0xFF74DBD3), Color(0xFF289699)),
      startY = box.y(0.56f),
      endY = box.y(0.90f),
    ),
  )
  // Decorative golden scalloped rim curve
  val rim = Path().apply {
    moveTo(box.x(0.10f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.90f), box.y(0.56f))
  }
  drawPath(rim, color = Color(0xFFFFD866), style = Stroke(box.stroke(0.056f), cap = StrokeCap.Round))
  drawChromaticOutline(bowl, bowlOutline, box.stroke(0.034f))

  // Glossy left ceramic highlight
  drawOval(
    color = Color.White.copy(alpha = 0.45f),
    topLeft = box.pt(0.20f, 0.65f),
    size = Size(box.sx(0.16f), box.sy(0.10f)),
  )

  // Gourmet sparkles twinkling above the dish
  val g = 0.5f + 0.5f * sin(timeSeconds * 3.0f)
  drawStarSparkle(box.pt(0.22f, 0.22f), box.unit * 0.085f * (0.65f + 0.35f * g), Color(0xFFFFF5AD), 0.7f + 0.3f * g)
  drawStarSparkle(box.pt(0.82f, 0.20f), box.unit * 0.075f * (0.65f + 0.35f * (1f - g)), Color.White, 0.7f + 0.3f * (1f - g))
}

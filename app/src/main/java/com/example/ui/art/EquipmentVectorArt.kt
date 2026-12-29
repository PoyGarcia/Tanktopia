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
import kotlin.math.sin

/**
 * Remaining smooth vector Equipment artwork (matching approved samples):
 * - Oxygen: air_stone, bubble_bar
 * - Filters: sponge_filter, canister_filter
 * - Lights: led_strip, moonlight_lamp
 */

// ==================== OXYGEN: AIR STONE ====================

internal fun DrawScope.drawAirStoneArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF1B3F52)
  drawOval(Color(0xFF0A2430).copy(alpha = 0.25f), box.pt(0.14f, 0.78f), Size(box.sx(0.72f), box.sy(0.14f)))

  // Rising micro bubbles
  for (i in 0..3) {
    val cycle = (timeSeconds * 0.42f + i * 0.26f) % 1f
    val bx = box.x(0.32f + i * 0.13f + sin(timeSeconds * 2.5f + i * 1.4f) * 0.03f)
    val by = box.y(0.46f - cycle * 0.38f)
    drawGlossBubble(Offset(bx, by), box.unit * (0.045f - cycle * 0.015f).coerceAtLeast(0.02f), alpha = 1f - cycle * 0.65f)
  }

  // Smooth porous dome stone
  val stone = Path().apply {
    moveTo(box.x(0.18f), box.y(0.74f))
    cubicTo(box.x(0.16f), box.y(0.46f), box.x(0.34f), box.y(0.40f), box.x(0.50f), box.y(0.40f))
    cubicTo(box.x(0.66f), box.y(0.40f), box.x(0.84f), box.y(0.46f), box.x(0.82f), box.y(0.74f))
    quadraticTo(box.x(0.50f), box.y(0.88f), box.x(0.18f), box.y(0.74f))
    close()
  }
  drawPath(stone, brush = Brush.verticalGradient(listOf(Color(0xFFD6F7FF), Color(0xFF7EC5D9), Color(0xFF427E94)), box.y(0.40f), box.y(0.84f)))
  // Delicate aerated stone pores
  listOf(Offset(0.34f, 0.56f), Offset(0.50f, 0.52f), Offset(0.66f, 0.58f), Offset(0.42f, 0.67f), Offset(0.60f, 0.69f)).forEach { pt ->
    drawCircle(Color(0xFF285F73).copy(alpha = 0.50f), box.unit * 0.028f, box.pt(pt.x, pt.y))
    drawCircle(Color.White.copy(alpha = 0.55f), box.unit * 0.014f, box.pt(pt.x - 0.01f, pt.y - 0.012f))
  }
  drawOval(Color.White.copy(alpha = 0.45f), box.pt(0.28f, 0.44f), Size(box.sx(0.24f), box.sy(0.08f)))
  drawChromaticOutline(stone, outline, box.stroke(0.036f))

  // Little rounded brass air-line collar on the side
  val nozzle = Path().apply {
    moveTo(box.x(0.78f), box.y(0.62f))
    quadraticTo(box.x(0.92f), box.y(0.60f), box.x(0.92f), box.y(0.68f))
    quadraticTo(box.x(0.92f), box.y(0.74f), box.x(0.78f), box.y(0.72f))
    close()
  }
  drawPath(nozzle, brush = Brush.verticalGradient(listOf(Color(0xFFFFEE99), Color(0xFFD4921E)), box.y(0.60f), box.y(0.74f)))
  drawChromaticOutline(nozzle, Color(0xFF5C3B0E), box.stroke(0.024f))
}

// ==================== OXYGEN: BUBBLE BAR ====================

internal fun DrawScope.drawBubbleBarArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF144257)
  drawOval(Color(0xFF0A2430).copy(alpha = 0.24f), box.pt(0.06f, 0.76f), Size(box.sx(0.88f), box.sy(0.16f)))

  // Curtain of animated sparkling bubbles rising cleanly across the bar
  for (i in 0..5) {
    val cycle = (timeSeconds * 0.48f + i * 0.19f) % 1f
    val bx = box.x(0.17f + i * 0.132f + sin(timeSeconds * 2.1f + i) * 0.018f)
    val by = box.y(0.54f - cycle * 0.44f)
    drawGlossBubble(Offset(bx, by), box.unit * (0.048f - cycle * 0.012f).coerceAtLeast(0.024f), alpha = 1f - cycle * 0.65f)
  }

  // Sleek rounded capsule diffuser bar
  val bar = Path().apply {
    addRoundRect(
      androidx.compose.ui.geometry.RoundRect(
        left = box.x(0.06f), top = box.y(0.54f),
        right = box.x(0.94f), bottom = box.y(0.78f),
        cornerRadius = CornerRadius(box.sy(0.12f), box.sy(0.12f)),
      ),
    )
  }
  drawPath(bar, brush = Brush.verticalGradient(listOf(Color(0xFFBEF9FF), Color(0xFF42C7DE), Color(0xFF1C7691)), box.y(0.54f), box.y(0.78f)))
  // Diffuser slot dots along crest
  for (i in 0..5) {
    drawCircle(Color.White.copy(alpha = 0.78f), box.sy(0.032f), box.pt(0.17f + i * 0.132f, 0.61f))
  }
  drawChromaticOutline(bar, outline, box.stroke(0.034f))

  // Rounded navy end caps
  listOf(0.05f to 0.14f, 0.86f to 0.95f).forEach { (l, r) ->
    val cap = Path().apply {
      addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
          left = box.x(l), top = box.y(0.52f),
          right = box.x(r), bottom = box.y(0.80f),
          cornerRadius = CornerRadius(box.sy(0.08f), box.sy(0.08f)),
        ),
      )
    }
    drawPath(cap, brush = Brush.verticalGradient(listOf(Color(0xFF537B96), Color(0xFF1E3A4D)), box.y(0.52f), box.y(0.80f)))
    drawChromaticOutline(cap, outline, box.stroke(0.028f))
  }
}

// ==================== FILTER: SPONGE ====================

internal fun DrawScope.drawSpongeFilterArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF1B2B36)
  drawOval(Color(0xFF0A1D29).copy(alpha = 0.28f), box.pt(0.18f, 0.84f), Size(box.sx(0.64f), box.sy(0.12f)))

  // Rising lift tube with smooth bubbles
  val tube = Path().apply {
    addRoundRect(
      androidx.compose.ui.geometry.RoundRect(
        left = box.x(0.41f), top = box.y(0.12f),
        right = box.x(0.59f), bottom = box.y(0.44f),
        cornerRadius = CornerRadius(box.sx(0.06f), box.sx(0.06f)),
      ),
    )
  }
  drawPath(tube, brush = Brush.horizontalGradient(listOf(Color(0xFF8DBED4), Color(0xFFE0F7FF), Color(0xFF4F7B94)), box.x(0.41f), box.x(0.59f)))
  clipPath(tube) {
    val cycle = (timeSeconds * 0.65f) % 1f
    drawCircle(Color.White.copy(alpha = 0.8f), box.unit * 0.036f, box.pt(0.50f, 0.42f - cycle * 0.28f))
  }
  drawChromaticOutline(tube, outline, box.stroke(0.030f))
  // Outflow bubble ring
  drawGlossBubble(box.pt(0.50f + sin(timeSeconds * 2.4f) * 0.04f, 0.08f), box.unit * 0.048f)

  // Weighted rounded stone base plate
  val base = Path().apply {
    moveTo(box.x(0.20f), box.y(0.84f))
    quadraticTo(box.x(0.50f), box.y(0.72f), box.x(0.80f), box.y(0.84f))
    quadraticTo(box.x(0.50f), box.y(0.94f), box.x(0.20f), box.y(0.84f))
    close()
  }
  drawPath(base, brush = Brush.verticalGradient(listOf(Color(0xFF6B7F8F), Color(0xFF2D3C47)), box.y(0.74f), box.y(0.92f)))
  drawChromaticOutline(base, outline, box.stroke(0.030f))

  // Plush sculpted bio-sponge cylinder
  val sponge = Path().apply {
    moveTo(box.x(0.22f), box.y(0.44f))
    cubicTo(box.x(0.22f), box.y(0.32f), box.x(0.78f), box.y(0.32f), box.x(0.78f), box.y(0.44f))
    lineTo(box.x(0.78f), box.y(0.78f))
    quadraticTo(box.x(0.50f), box.y(0.88f), box.x(0.22f), box.y(0.78f))
    close()
  }
  drawPath(sponge, brush = Brush.horizontalGradient(listOf(Color(0xFF5D7385), Color(0xFF3E5263), Color(0xFF263542)), box.x(0.22f), box.x(0.78f)))
  // Rounded tactile sponge pores
  listOf(
    Offset(0.34f, 0.52f), Offset(0.50f, 0.48f), Offset(0.66f, 0.54f),
    Offset(0.32f, 0.66f), Offset(0.48f, 0.63f), Offset(0.64f, 0.69f),
  ).forEach { pt ->
    drawCircle(Color(0xFF1A2630).copy(alpha = 0.65f), box.unit * 0.042f, box.pt(pt.x, pt.y))
    drawCircle(Color(0xFF7B9EB8).copy(alpha = 0.25f), box.unit * 0.020f, box.pt(pt.x - 0.01f, pt.y - 0.01f))
  }
  drawChromaticOutline(sponge, outline, box.stroke(0.034f))
}

// ==================== FILTER: CANISTER ====================

internal fun DrawScope.drawCanisterFilterArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF142636)
  drawOval(Color(0xFF0A1D29).copy(alpha = 0.28f), box.pt(0.18f, 0.84f), Size(box.sx(0.64f), box.sy(0.12f)))

  // Dual graceful curving intake/outflow hoses
  listOf(0.36f to -0.10f, 0.64f to 0.10f).forEach { (hx, dir) ->
    val hose = Path().apply {
      moveTo(box.x(hx), box.y(0.30f))
      cubicTo(box.x(hx), box.y(0.12f), box.x(hx + dir * 1.4f), box.y(0.12f), box.x(hx + dir * 1.8f), box.y(0.24f))
    }
    drawPath(hose, outline, style = Stroke(box.stroke(0.085f), cap = StrokeCap.Round))
    drawPath(hose, Color(0xFF5DC7DB), style = Stroke(box.stroke(0.044f), cap = StrokeCap.Round))
  }

  // Sleek rounded pressurized canister barrel
  val body = Path().apply {
    moveTo(box.x(0.22f), box.y(0.38f))
    lineTo(box.x(0.22f), box.y(0.76f))
    cubicTo(box.x(0.22f), box.y(0.92f), box.x(0.78f), box.y(0.92f), box.x(0.78f), box.y(0.76f))
    lineTo(box.x(0.78f), box.y(0.38f))
    close()
  }
  drawPath(body, brush = Brush.horizontalGradient(listOf(Color(0xFF6B8DA6), Color(0xFF3E5F78), Color(0xFF21374A)), box.x(0.22f), box.x(0.78f)))
  // Clear glowing teal side flow gauge
  val pulse = 0.72f + 0.28f * sin(timeSeconds * 3.5f)
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFF9DF7FF), Color(0xFF2CC4CF)), box.y(0.48f), box.y(0.74f)),
    topLeft = box.pt(0.44f, 0.48f),
    size = Size(box.sx(0.12f), box.sy(0.26f)),
    cornerRadius = CornerRadius(box.unit * 0.06f, box.unit * 0.06f),
  )
  drawCircle(Color(0xFF5CE68E).copy(alpha = pulse), box.unit * 0.048f, box.pt(0.66f, 0.56f))
  drawChromaticOutline(body, outline, box.stroke(0.034f))

  // Sculpted dome head with warm coral locking latches
  val head = Path().apply {
    moveTo(box.x(0.18f), box.y(0.42f))
    cubicTo(box.x(0.18f), box.y(0.22f), box.x(0.82f), box.y(0.22f), box.x(0.82f), box.y(0.42f))
    quadraticTo(box.x(0.50f), box.y(0.50f), box.x(0.18f), box.y(0.42f))
    close()
  }
  drawPath(head, brush = Brush.verticalGradient(listOf(Color(0xFFB3D0E0), Color(0xFF5A7F99)), box.y(0.22f), box.y(0.48f)))
  drawOval(Color.White.copy(alpha = 0.45f), box.pt(0.28f, 0.27f), Size(box.sx(0.24f), box.sy(0.06f)))
  drawChromaticOutline(head, outline, box.stroke(0.034f))

  // Coral locking clips
  listOf(0.17f, 0.76f).forEach { lx ->
    drawRoundRect(
      color = Color(0xFFFF7A59),
      topLeft = box.pt(lx, 0.36f),
      size = Size(box.sx(0.07f), box.sy(0.16f)),
      cornerRadius = CornerRadius(box.unit * 0.04f, box.unit * 0.04f),
    )
    drawRoundRect(
      color = Color(0xFF6B281B),
      topLeft = box.pt(lx, 0.36f),
      size = Size(box.sx(0.07f), box.sy(0.16f)),
      cornerRadius = CornerRadius(box.unit * 0.04f, box.unit * 0.04f),
      style = Stroke(box.stroke(0.022f)),
    )
  }
}

// ==================== LIGHT: LED STRIP ====================

internal fun DrawScope.drawLedStripArt(
  box: ArtBox,
  timeSeconds: Float,
  lightOn: Boolean = true,
) {
  val outline = Color(0xFF1A3040)
  val pulse = 0.80f + 0.20f * sin(timeSeconds * 2.5f)

  if (lightOn) {
    val glow = Path().apply {
      moveTo(box.x(0.12f), box.y(0.62f))
      quadraticTo(box.x(0.50f), box.y(1.04f), box.x(0.88f), box.y(0.62f))
      close()
    }
    drawPath(glow, brush = Brush.verticalGradient(listOf(Color(0xFFBDF9FF).copy(alpha = 0.45f * pulse), Color.Transparent), box.y(0.60f), box.y(1.0f)))
  }

  // Slim curved aqua-silver LED housing bar
  val bar = Path().apply {
    addRoundRect(
      androidx.compose.ui.geometry.RoundRect(
        left = box.x(0.06f), top = box.y(0.28f),
        right = box.x(0.94f), bottom = box.y(0.60f),
        cornerRadius = CornerRadius(box.sy(0.16f), box.sy(0.16f)),
      ),
    )
  }
  drawPath(bar, brush = Brush.verticalGradient(listOf(Color(0xFFD6E6F2), Color(0xFF6B8499), Color(0xFF324759)), box.y(0.28f), box.y(0.60f)))
  drawOval(Color.White.copy(alpha = 0.45f), box.pt(0.16f, 0.31f), Size(box.sx(0.42f), box.sy(0.07f)))
  drawChromaticOutline(bar, outline, box.stroke(0.036f))

  // Glowing rounded LED crystal beads underneath
  for (i in 0..4) {
    val cx = box.x(0.20f + i * 0.15f)
    val cy = box.y(0.60f)
    drawOval(
      color = if (lightOn) Color(0xFFE3FFFF) else Color(0xFF8AA0B0),
      topLeft = Offset(cx - box.sx(0.048f), cy - box.sy(0.065f)),
      size = Size(box.sx(0.096f), box.sy(0.13f)),
    )
    if (lightOn) {
      drawCircle(Color.White.copy(alpha = 0.9f * pulse), box.sy(0.045f), Offset(cx, cy + box.sy(0.02f)))
    }
  }
}

// ==================== LIGHT: MOONLIGHT LAMP ====================

internal fun DrawScope.drawMoonlightLampArt(
  box: ArtBox,
  timeSeconds: Float,
  lightOn: Boolean = true,
) {
  val outline = Color(0xFF192242)
  val pulse = 0.78f + 0.22f * sin(timeSeconds * 1.9f)

  if (lightOn) {
    val halo = Path().apply {
      moveTo(box.x(0.14f), box.y(0.62f))
      quadraticTo(box.x(0.50f), box.y(1.06f), box.x(0.86f), box.y(0.62f))
      close()
    }
    drawPath(halo, brush = Brush.verticalGradient(listOf(Color(0xFF9AC4FF).copy(alpha = 0.50f * pulse), Color.Transparent), box.y(0.60f), box.y(1.0f)))
  }

  // Curved starlight mounting arms
  listOf(0.10f to -1f, 0.90f to 1f).forEach { (bxN, dir) ->
    val arm = Path().apply {
      moveTo(box.x(bxN), box.y(0.46f))
      cubicTo(box.x(bxN + dir * 0.05f), box.y(0.30f), box.x(bxN + dir * 0.08f), box.y(0.56f), box.x(bxN + dir * 0.05f), box.y(0.76f))
    }
    drawPath(arm, outline, style = Stroke(box.stroke(0.068f), cap = StrokeCap.Round))
    drawPath(arm, Color(0xFF9DB5F2), style = Stroke(box.stroke(0.036f), cap = StrokeCap.Round))
  }

  // Curved luminous indigo-blue moon glass lens
  val lens = Path().apply {
    moveTo(box.x(0.17f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.80f), box.x(0.83f), box.y(0.56f))
    close()
  }
  drawPath(
    lens,
    brush = Brush.verticalGradient(
      colors = if (lightOn) listOf(Color(0xFFF0F5FF), Color(0xFF9EC2FF), Color(0xFF5A80E8)) else listOf(Color(0xFF8C97B5), Color(0xFF525B75)),
      startY = box.y(0.54f),
      endY = box.y(0.78f),
    ),
  )
  drawChromaticOutline(lens, if (lightOn) Color(0xFF28428F) else outline, box.stroke(0.028f))

  // Midnight sapphire curved hood
  val hood = Path().apply {
    moveTo(box.x(0.09f), box.y(0.54f))
    cubicTo(box.x(0.10f), box.y(0.20f), box.x(0.30f), box.y(0.16f), box.x(0.50f), box.y(0.16f))
    cubicTo(box.x(0.70f), box.y(0.16f), box.x(0.90f), box.y(0.20f), box.x(0.91f), box.y(0.54f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.09f), box.y(0.54f))
    close()
  }
  drawPath(hood, brush = Brush.verticalGradient(listOf(Color(0xFF6B85C9), Color(0xFF2F4075), Color(0xFF1A244A)), box.y(0.16f), box.y(0.62f)))
  // Crescent moon emblem on hood
  drawCircle(Color(0xFFFFF3B8), box.sy(0.12f), box.pt(0.50f, 0.36f))
  drawCircle(Color(0xFF2F4075), box.sy(0.10f), box.pt(0.535f, 0.34f))
  drawChromaticOutline(hood, outline, box.stroke(0.036f))

  if (lightOn) {
    drawStarSparkle(box.pt(0.36f, 0.72f), box.unit * 0.11f * (0.7f + 0.3f * pulse), Color(0xFFEBF2FF), 0.75f + 0.25f * pulse)
    drawStarSparkle(box.pt(0.64f, 0.74f), box.unit * 0.085f * (0.7f + 0.3f * (1f - pulse)), Color(0xFFFFF6CC), 0.75f + 0.25f * (1f - pulse))
  }
}

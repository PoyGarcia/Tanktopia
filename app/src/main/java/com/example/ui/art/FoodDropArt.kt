package com.example.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin

/**
 * Smooth curved vector falling food particles for the tank (matches fish & FoodVectorArt style):
 * - pellets: glossy small round brown balls
 * - flakes: thin colorful flakes that flutter down
 * - brine_shrimp: tiny curled pink-orange shrimp that wiggle
 * - bloodworms: thin red worms that squirm
 * - gourmet_mix: colorful mix of different shapes
 */
fun DrawScope.drawFallingFoodParticle(
  foodId: String,
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val effectiveKind = when (foodId) {
    "gourmet_mix" -> when (seed % 4) {
      0 -> "pellets"
      1 -> "flakes"
      2 -> "brine_shrimp"
      else -> "bloodworms"
    }
    "royal_feast" -> when (seed % 5) {
      0 -> "royal_gold"
      1 -> "flakes"
      2 -> "brine_shrimp"
      3 -> "bloodworms"
      else -> "daphnia"
    }
    else -> foodId
  }

  when (effectiveKind) {
    "flakes" -> drawFallingFlake(center, unit, alpha, timeSeconds, seed)
    "brine_shrimp" -> drawFallingBrineShrimp(center, unit, alpha, timeSeconds, seed)
    "bloodworms" -> drawFallingBloodworm(center, unit, alpha, timeSeconds, seed)
    "daphnia" -> drawFallingDaphnia(center, unit, alpha, timeSeconds, seed)
    "medicine" -> drawFallingMedicineDrop(center, unit, alpha, timeSeconds, seed)
    "royal_gold" -> {
      drawFallingPellet(
        center = center,
        radius = (4.2f * unit).coerceAtLeast(3.0f),
        alpha = alpha,
        isGoldGourmet = true,
      )
      drawStarSparkle(center - Offset(3.5f * unit, 3.5f * unit), (2.8f * unit).coerceAtLeast(2.0f), Color(0xFFFFF8C4), alpha = alpha * 0.9f)
    }
    else -> drawFallingPellet(
      center = center,
      radius = (3.8f * unit).coerceAtLeast(2.8f),
      alpha = alpha,
      isGoldGourmet = foodId == "gourmet_mix",
    )
  }
}

private fun DrawScope.drawFallingMedicineDrop(
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val r = (5.4f * unit).coerceAtLeast(3.8f)
  val sway = sin(timeSeconds * 6f + seed * 1.1f) * (1.6f * unit)
  val pos = center + Offset(sway, 0f)
  // Soft mint healing glow
  drawCircle(
    color = Color(0xFF9EFFEB).copy(alpha = alpha * 0.38f),
    radius = r * 1.65f,
    center = pos,
  )
  // Glossy teardrop droplet
  val drop = Path().apply {
    moveTo(pos.x, pos.y - r * 1.25f)
    cubicTo(pos.x + r * 1.0f, pos.y - r * 0.1f, pos.x + r * 1.05f, pos.y + r * 0.95f, pos.x, pos.y + r * 0.95f)
    cubicTo(pos.x - r * 1.05f, pos.y + r * 0.95f, pos.x - r * 1.0f, pos.y - r * 0.1f, pos.x, pos.y - r * 1.25f)
    close()
  }
  drawPath(
    drop,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFD1FFF4).copy(alpha = alpha), Color(0xFF2EC4B6).copy(alpha = alpha)),
      startY = pos.y - r,
      endY = pos.y + r,
    ),
  )
  drawPath(
    drop,
    color = Color(0xFF135C54).copy(alpha = alpha),
    style = Stroke(width = (1.1f * unit).coerceAtLeast(0.8f), cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawCircle(color = Color.White.copy(alpha = alpha * 0.9f), radius = r * 0.25f, center = pos + Offset(-r * 0.25f, r * 0.1f))
}

private fun DrawScope.drawFallingDaphnia(
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val r = (4.2f * unit).coerceAtLeast(3.0f)
  val hop = sin(timeSeconds * 10f + seed * 1.5f) * (2.2f * unit)
  val pos = center + Offset(0f, hop)
  // Tiny delicate antennae
  drawLine(
    color = Color(0xFF7D4316).copy(alpha = alpha),
    start = pos + Offset(r * 0.4f, -r * 0.5f),
    end = pos + Offset(r * 1.1f, -r * 1.15f),
    strokeWidth = (1.0f * unit).coerceAtLeast(0.8f),
    cap = StrokeCap.Round,
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF0C7).copy(alpha = alpha), Color(0xFFFF9E54).copy(alpha = alpha)),
      center = pos - Offset(r * 0.25f, r * 0.25f),
      radius = r * 1.3f,
    ),
    radius = r,
    center = pos,
  )
  drawCircle(
    color = Color(0xFF6E3512).copy(alpha = alpha),
    radius = r,
    center = pos,
    style = Stroke(width = (0.95f * unit).coerceAtLeast(0.7f)),
  )
  drawCircle(color = Color(0xFF2B1307).copy(alpha = alpha), radius = (0.9f * unit).coerceAtLeast(0.7f), center = pos + Offset(r * 0.35f, -r * 0.2f))
}

private fun DrawScope.drawFallingPellet(
  center: Offset,
  radius: Float,
  alpha: Float,
  isGoldGourmet: Boolean,
) {
  val outline = if (isGoldGourmet) Color(0xFF5A3712) else Color(0xFF42220B)
  val hi = if (isGoldGourmet) Color(0xFFFFECA6) else Color(0xFFE0A45A)
  val mid = if (isGoldGourmet) Color(0xFFD99530) else Color(0xFFA8642B)
  drawCircle(color = outline.copy(alpha = alpha), radius = radius * 1.18f, center = center)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(hi.copy(alpha = alpha), mid.copy(alpha = alpha)),
      center = center - Offset(radius * 0.25f, radius * 0.25f),
      radius = radius * 1.35f,
    ),
    radius = radius * 0.88f,
    center = center,
  )
  drawCircle(
    color = Color(0xFFFFF4D6).copy(alpha = alpha * 0.85f),
    radius = radius * 0.28f,
    center = center - Offset(radius * 0.28f, radius * 0.28f),
  )
}

private fun DrawScope.drawFallingFlake(
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val palette = when (seed % 5) {
    0 -> Triple(Color(0xFFFFC1A6), Color(0xFFFF6B52), Color(0xFF8C2A1B)) // coral
    1 -> Triple(Color(0xFFB5FFCC), Color(0xFF47CC75), Color(0xFF1A6B38)) // green
    2 -> Triple(Color(0xFFFFF5BA), Color(0xFFFFC845), Color(0xFF8C5D0E)) // yellow
    3 -> Triple(Color(0xFFFFE59E), Color(0xFFFF9640), Color(0xFF8A410E)) // orange
    else -> Triple(Color(0xFFFFC9E0), Color(0xFFEC5E93), Color(0xFF7A1E43)) // pink
  }
  val (hi, mid, outline) = palette
  val angle = sin(timeSeconds * 3.8f + seed * 1.3f) * 38f
  val rx = (6.0f * unit).coerceAtLeast(4.2f)
  val ry = (3.4f * unit).coerceAtLeast(2.4f)

  rotate(degrees = angle, pivot = center) {
    val path = Path().apply {
      moveTo(center.x - rx, center.y + ry * 0.2f)
      cubicTo(center.x - rx * 0.7f, center.y - ry * 1.1f, center.x + rx * 0.4f, center.y - ry * 1.2f, center.x + rx, center.y - ry * 0.15f)
      cubicTo(center.x + rx * 0.7f, center.y + ry * 1.0f, center.x - rx * 0.3f, center.y + ry * 1.1f, center.x - rx, center.y + ry * 0.2f)
      close()
    }
    drawPath(
      path = path,
      brush = Brush.verticalGradient(
        colors = listOf(hi.copy(alpha = alpha), mid.copy(alpha = alpha)),
        startY = center.y - ry,
        endY = center.y + ry,
      ),
    )
    drawOval(
      color = Color.White.copy(alpha = alpha * 0.48f),
      topLeft = Offset(center.x - rx * 0.45f, center.y - ry * 0.55f),
      size = Size(rx * 0.55f, ry * 0.32f),
    )
    drawPath(
      path = path,
      color = outline.copy(alpha = alpha),
      style = Stroke(width = (1.1f * unit).coerceAtLeast(0.9f), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  }
}

private fun DrawScope.drawFallingBrineShrimp(
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val r = (5.4f * unit).coerceAtLeast(3.8f)
  val wiggle = sin(timeSeconds * 11f + seed * 1.7f) * 16f
  val dir = if (seed % 2 == 0) 1f else -1f
  val outline = Color(0xFF6B2219).copy(alpha = alpha)

  rotate(degrees = wiggle, pivot = center) {
    // Curled pink-orange shrimp body
    val body = Path().apply {
      moveTo(center.x - r * 0.9f * dir, center.y + r * 0.45f)
      cubicTo(
        center.x - r * 0.85f * dir, center.y - r * 0.72f,
        center.x + r * 0.55f * dir, center.y - r * 0.88f,
        center.x + r * 0.85f * dir, center.y - r * 0.15f,
      )
      cubicTo(
        center.x + r * 0.92f * dir, center.y + r * 0.30f,
        center.x + r * 0.35f * dir, center.y + r * 0.36f,
        center.x + r * 0.12f * dir, center.y - r * 0.05f,
      )
      cubicTo(
        center.x - r * 0.25f * dir, center.y - r * 0.18f,
        center.x - r * 0.48f * dir, center.y + r * 0.18f,
        center.x - r * 0.58f * dir, center.y + r * 0.55f,
      )
      close()
    }
    drawPath(
      path = body,
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFC9BF).copy(alpha = alpha), Color(0xFFFF7A66).copy(alpha = alpha)),
        start = center - Offset(r, r),
        end = center + Offset(r, r),
      ),
    )
    drawPath(
      path = body,
      color = outline,
      style = Stroke(width = (1.1f * unit).coerceAtLeast(0.9f), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Tiny glossy shrimp eye
    drawCircle(
      color = Color(0xFF2B1412).copy(alpha = alpha),
      radius = (1.05f * unit).coerceAtLeast(0.8f),
      center = Offset(center.x + r * 0.55f * dir, center.y - r * 0.16f),
    )
  }
}

private fun DrawScope.drawFallingBloodworm(
  center: Offset,
  unit: Float,
  alpha: Float,
  timeSeconds: Float,
  seed: Int,
) {
  val len = (6.6f * unit).coerceAtLeast(4.8f)
  val squirm = sin(timeSeconds * 12.5f + seed * 1.9f) * (3.2f * unit)
  val worm = Path().apply {
    moveTo(center.x - len, center.y + squirm * 0.4f)
    cubicTo(
      center.x - len * 0.35f, center.y - squirm,
      center.x + len * 0.35f, center.y + squirm,
      center.x + len, center.y - squirm * 0.35f,
    )
  }
  drawPath(
    path = worm,
    color = Color(0xFF470B14).copy(alpha = alpha),
    style = Stroke(width = (3.4f * unit).coerceAtLeast(2.4f), cap = StrokeCap.Round),
  )
  drawPath(
    path = worm,
    color = Color(0xFFE63042).copy(alpha = alpha),
    style = Stroke(width = (2.1f * unit).coerceAtLeast(1.5f), cap = StrokeCap.Round),
  )
  drawPath(
    path = worm,
    color = Color(0xFFFF8F9B).copy(alpha = alpha * 0.72f),
    style = Stroke(width = (0.85f * unit).coerceAtLeast(0.6f), cap = StrokeCap.Round),
  )
}

/** Small glossy white reaction bubble holding a heart (love) or grumpy mark (dislike). */
fun DrawScope.drawReactionBubble(
  center: Offset,
  radius: Float,
  isLove: Boolean,
  alpha: Float,
) {
  val outlineColor = if (isLove) Color(0xFF8C1D3E) else Color(0xFF5A2B2B)
  // Tiny tail dot beneath bubble
  drawCircle(
    color = Color.White.copy(alpha = alpha * 0.92f),
    radius = radius * 0.24f,
    center = Offset(center.x - radius * 0.16f, center.y + radius * 1.08f),
  )
  drawCircle(
    color = outlineColor.copy(alpha = alpha * 0.65f),
    radius = radius * 0.24f,
    center = Offset(center.x - radius * 0.16f, center.y + radius * 1.08f),
    style = Stroke(width = (radius * 0.11f).coerceAtLeast(0.8f)),
  )

  // Main bubble circle
  drawCircle(
    color = Color(0xFFFFFBF7).copy(alpha = alpha * 0.95f),
    radius = radius,
    center = center,
  )
  drawCircle(
    color = outlineColor.copy(alpha = alpha * 0.72f),
    radius = radius,
    center = center,
    style = Stroke(width = (radius * 0.13f).coerceAtLeast(0.9f)),
  )

  val innerR = radius * 0.54f
  if (isLove) {
    val heart = Path().apply {
      moveTo(center.x, center.y + innerR * 0.78f)
      cubicTo(
        center.x - innerR * 1.25f, center.y + innerR * 0.05f,
        center.x - innerR * 1.15f, center.y - innerR * 0.92f,
        center.x, center.y - innerR * 0.26f,
      )
      cubicTo(
        center.x + innerR * 1.15f, center.y - innerR * 0.92f,
        center.x + innerR * 1.25f, center.y + innerR * 0.05f,
        center.x, center.y + innerR * 0.78f,
      )
      close()
    }
    drawPath(heart, color = Color(0xFFFF4F79).copy(alpha = alpha))
    drawPath(
      heart,
      color = Color(0xFF8C1D3E).copy(alpha = alpha),
      style = Stroke(width = (radius * 0.10f).coerceAtLeast(0.75f), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
  } else {
    // Grumpy face / puff mark: furrowed coral brows & frown
    val faceStroke = Stroke(width = (radius * 0.14f).coerceAtLeast(1f), cap = StrokeCap.Round)
    val grumpyColor = Color(0xFFD64545).copy(alpha = alpha)
    val browPath = Path().apply {
      moveTo(center.x - innerR * 0.78f, center.y - innerR * 0.42f)
      lineTo(center.x - innerR * 0.18f, center.y - innerR * 0.08f)
      moveTo(center.x + innerR * 0.78f, center.y - innerR * 0.42f)
      lineTo(center.x + innerR * 0.18f, center.y - innerR * 0.08f)
    }
    drawPath(browPath, color = grumpyColor, style = faceStroke)
    val frown = Path().apply {
      moveTo(center.x - innerR * 0.56f, center.y + innerR * 0.55f)
      quadraticTo(center.x, center.y + innerR * 0.08f, center.x + innerR * 0.56f, center.y + innerR * 0.55f)
    }
    drawPath(frown, color = grumpyColor, style = faceStroke)
  }
}

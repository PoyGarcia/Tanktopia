package com.example.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin

/**
 * Remaining smooth vector Food artwork (matching approved Gourmet Mix sample):
 * - pellets
 * - flakes
 * - brine_shrimp
 * - bloodworms
 */

// ==================== PELLETS ====================

internal fun DrawScope.drawPelletsArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF42220B)
  drawOval(Color(0xFF1A0E06).copy(alpha = 0.22f), box.pt(0.14f, 0.76f), Size(box.sx(0.72f), box.sy(0.16f)))

  val pellets = listOf(
    Triple(0.34f, 0.64f, 0.14f),
    Triple(0.66f, 0.64f, 0.14f),
    Triple(0.50f, 0.68f, 0.15f),
    Triple(0.41f, 0.46f, 0.135f),
    Triple(0.60f, 0.47f, 0.13f),
    Triple(0.50f, 0.30f, 0.125f),
  )
  pellets.forEachIndexed { idx, (nx, ny, nr) ->
    val bob = sin(timeSeconds * 1.4f + idx * 0.6f) * 0.008f
    val c = box.pt(nx, ny + bob)
    val r = box.unit * nr
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFD89E), Color(0xFFC47A31), Color(0xFF7D4314)),
        center = c - Offset(r * 0.30f, r * 0.32f),
        radius = r * 1.45f,
      ),
      radius = r,
      center = c,
    )
    drawCircle(Color(0xFFFFF0C8).copy(alpha = 0.65f), r * 0.26f, c - Offset(r * 0.34f, r * 0.34f))
    drawCircle(outline, r, c, style = Stroke(box.stroke(0.030f)))
  }
}

// ==================== FLAKES ====================

internal fun DrawScope.drawFlakesArt(box: ArtBox, timeSeconds: Float) {
  val flakes = listOf(
    Triple(0.30f, 0.34f, -18f) to Triple(Color(0xFFFFC1A6), Color(0xFFFF6B52), Color(0xFF8C2A1B)),
    Triple(0.64f, 0.30f, 16f) to Triple(Color(0xFFB5FFCC), Color(0xFF47CC75), Color(0xFF1A6B38)),
    Triple(0.48f, 0.56f, -6f) to Triple(Color(0xFFFFF5BA), Color(0xFFFFC845), Color(0xFF8C5D0E)),
    Triple(0.28f, 0.68f, 22f) to Triple(Color(0xFFFFE59E), Color(0xFFFF9640), Color(0xFF8A410E)),
    Triple(0.70f, 0.64f, -20f) to Triple(Color(0xFFFFC9E0), Color(0xFFEC5E93), Color(0xFF7A1E43)),
  )
  flakes.forEachIndexed { idx, (geom, cols) ->
    val (nx, ny, angle) = geom
    val (hi, mid, out) = cols
    val floatY = sin(timeSeconds * 1.8f + idx * 1.1f) * 0.018f
    val c = box.pt(nx, ny + floatY)
    val rx = box.sx(0.18f)
    val ry = box.sy(0.13f)
    rotate(degrees = angle + sin(timeSeconds * 1.2f + idx) * 4f, pivot = c) {
      val path = Path().apply {
        moveTo(c.x - rx, c.y + ry * 0.25f)
        cubicTo(c.x - rx * 0.8f, c.y - ry * 0.9f, c.x + rx * 0.3f, c.y - ry * 1.1f, c.x + rx, c.y - ry * 0.2f)
        cubicTo(c.x + rx * 0.8f, c.y + ry * 0.9f, c.x - rx * 0.2f, c.y + ry * 1.1f, c.x - rx, c.y + ry * 0.25f)
        close()
      }
      drawPath(path, brush = Brush.verticalGradient(listOf(hi, mid), c.y - ry, c.y + ry))
      drawOval(Color.White.copy(alpha = 0.45f), Offset(c.x - rx * 0.45f, c.y - ry * 0.55f), Size(rx * 0.55f, ry * 0.28f))
      drawChromaticOutline(path, out, box.stroke(0.030f))
    }
  }
}

// ==================== BRINE SHRIMP ====================

internal fun DrawScope.drawBrineShrimpArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF6B2219)
  val sway = sin(timeSeconds * 2.2f) * 0.016f

  // Delicate curved feathery swimming legs underneath
  for (i in 0..3) {
    val lx = box.x(0.38f + i * 0.07f)
    val ly = box.y(0.56f)
    val leg = Path().apply {
      moveTo(lx, ly)
      quadraticTo(lx - box.sx(0.05f), ly + box.sy(0.11f), lx - box.sx(0.02f) + box.sx(sway * 1.5f), ly + box.sy(0.18f))
    }
    drawPath(leg, Color(0xFFFFA999), style = Stroke(box.stroke(0.026f), cap = StrokeCap.Round))
  }

  // Cute curved translucent peach-coral antennae
  listOf(-0.10f to -0.14f, -0.04f to -0.20f).forEach { (dx, dy) ->
    val ant = Path().apply {
      moveTo(box.x(0.68f), box.y(0.32f))
      quadraticTo(box.x(0.80f), box.y(0.26f + dy * 0.5f), box.x(0.88f + dx * 0.4f), box.y(0.24f + dy + sway))
    }
    drawPath(ant, outline.copy(alpha = 0.72f), style = Stroke(box.stroke(0.020f), cap = StrokeCap.Round))
  }

  // Plump curved shrimp body segments
  val body = Path().apply {
    moveTo(box.x(0.18f), box.y(0.66f + sway))
    cubicTo(box.x(0.20f), box.y(0.30f), box.x(0.50f), box.y(0.14f), box.x(0.76f), box.y(0.28f))
    cubicTo(box.x(0.84f), box.y(0.36f), box.x(0.74f), box.y(0.50f), box.x(0.62f), box.y(0.46f))
    cubicTo(box.x(0.48f), box.y(0.44f), box.x(0.36f), box.y(0.54f), box.x(0.30f), box.y(0.68f + sway))
    close()
  }
  drawPath(body, brush = Brush.linearGradient(listOf(Color(0xFFFFC9BF), Color(0xFFFF7A66), Color(0xFFE04838)), box.pt(0.25f, 0.20f), box.pt(0.78f, 0.58f)))

  // Delicate curved segment lines along back
  listOf(0.38f, 0.48f, 0.58f).forEach { sxN ->
    drawLine(outline.copy(alpha = 0.35f), box.pt(sxN, 0.26f), box.pt(sxN - 0.02f, 0.45f), box.stroke(0.018f), cap = StrokeCap.Round)
  }

  // Cute tiny fan tail
  val tail = Path().apply {
    moveTo(box.x(0.24f), box.y(0.66f + sway))
    quadraticTo(box.x(0.10f), box.y(0.72f + sway), box.x(0.14f), box.y(0.84f + sway))
    quadraticTo(box.x(0.26f), box.y(0.78f + sway), box.x(0.28f), box.y(0.66f + sway))
    close()
  }
  drawPath(tail, brush = Brush.verticalGradient(listOf(Color(0xFFFFB2A6), Color(0xFFEC5946)), box.y(0.66f), box.y(0.84f)))
  drawChromaticOutline(tail, outline, box.stroke(0.028f))
  drawChromaticOutline(body, outline, box.stroke(0.032f))

  // Expressive glossy shrimp eye
  drawCircle(Color(0xFF2B1412), box.unit * 0.044f, box.pt(0.70f, 0.34f))
  drawCircle(Color.White, box.unit * 0.018f, box.pt(0.688f, 0.326f))
}

// ==================== BLOODWORMS ====================

internal fun DrawScope.drawBloodwormsArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF470B14)
  val hiRed = Color(0xFFFF808C)
  val midRed = Color(0xFFE63042)
  val wiggle = sin(timeSeconds * 2.8f) * 0.026f

  drawOval(Color(0xFF1A0609).copy(alpha = 0.22f), box.pt(0.14f, 0.78f), Size(box.sx(0.72f), box.sy(0.14f)))

  val worms = listOf(
    Path().apply {
      moveTo(box.x(0.16f), box.y(0.66f))
      cubicTo(box.x(0.28f), box.y(0.24f + wiggle), box.x(0.56f), box.y(0.82f - wiggle), box.x(0.82f), box.y(0.38f))
    },
    Path().apply {
      moveTo(box.x(0.22f), box.y(0.34f))
      cubicTo(box.x(0.36f), box.y(0.74f - wiggle), box.x(0.62f), box.y(0.18f + wiggle), box.x(0.80f), box.y(0.64f))
    },
    Path().apply {
      moveTo(box.x(0.26f), box.y(0.54f))
      cubicTo(box.x(0.42f), box.y(0.36f + wiggle), box.x(0.58f), box.y(0.66f - wiggle), box.x(0.72f), box.y(0.48f))
    },
  )

  worms.forEach { w ->
    drawPath(w, outline, style = Stroke(box.stroke(0.115f), cap = StrokeCap.Round))
    drawPath(w, midRed, style = Stroke(box.stroke(0.072f), cap = StrokeCap.Round))
    drawPath(w, hiRed.copy(alpha = 0.65f), style = Stroke(box.stroke(0.026f), cap = StrokeCap.Round))
  }
}

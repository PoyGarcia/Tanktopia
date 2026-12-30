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
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.sin

/**
 * Draws a cute small corked glass message bottle with a rolled parchment fact scroll inside.
 */
fun DrawScope.drawMessageBottleArt(
  center: Offset,
  scaleSize: Float,
  timeSeconds: Float,
) {
  val bob = sin(timeSeconds * 2.6f) * scaleSize * 0.08f
  val tilt = sin(timeSeconds * 1.9f) * 14f - 22f
  val c = Offset(center.x, center.y + bob)

  // Soft warm aqua sparkle aura so players notice it drifting by
  val pulse = 0.72f + 0.28f * sin(timeSeconds * 3.8f)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        Color(0xFFFFF2B2).copy(alpha = 0.42f * pulse),
        Color(0xFF8EF4FF).copy(alpha = 0.18f * pulse),
        Color.Transparent,
      ),
      center = c,
      radius = scaleSize * 0.92f,
    ),
    radius = scaleSize * 0.92f,
    center = c,
  )

  withTransform({
    rotate(degrees = tilt, pivot = c)
  }) {
    val bw = scaleSize * 0.56f
    val bh = scaleSize * 0.80f
    val bodyTop = c.y - bh * 0.22f
    val bodyLeft = c.x - bw * 0.5f

    // Glass neck
    val nw = bw * 0.42f
    val nh = bh * 0.30f
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFB5F2F8), Color(0xFFE7FDFF), Color(0xFF7AD4DE)),
        startX = c.x - nw / 2f,
        endX = c.x + nw / 2f,
      ),
      topLeft = Offset(c.x - nw / 2f, bodyTop - nh * 0.84f),
      size = Size(nw, nh),
      cornerRadius = CornerRadius(nw * 0.22f, nw * 0.22f),
    )

    // Cork stopper
    val cw = nw * 0.86f
    val ch = nh * 0.58f
    drawRoundRect(
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFE2B17A), Color(0xFFA9703E)),
        startY = bodyTop - nh * 1.15f,
        endY = bodyTop - nh * 0.55f,
      ),
      topLeft = Offset(c.x - cw / 2f, bodyTop - nh * 1.15f),
      size = Size(cw, ch),
      cornerRadius = CornerRadius(cw * 0.20f, cw * 0.20f),
    )
    drawRoundRect(
      color = Color(0xFF5A391E),
      topLeft = Offset(c.x - cw / 2f, bodyTop - nh * 1.15f),
      size = Size(cw, ch),
      cornerRadius = CornerRadius(cw * 0.20f, cw * 0.20f),
      style = Stroke(width = (scaleSize * 0.04f).coerceAtLeast(1.2f)),
    )

    // Glass bottle shoulder + rounded body
    val bodyPath = Path().apply {
      moveTo(c.x - nw * 0.5f, bodyTop - nh * 0.1f)
      cubicTo(
        bodyLeft - bw * 0.06f, bodyTop + bh * 0.04f,
        bodyLeft, bodyTop + bh * 0.16f,
        bodyLeft, bodyTop + bh * 0.26f,
      )
      lineTo(bodyLeft, bodyTop + bh * 0.58f)
      cubicTo(
        bodyLeft, bodyTop + bh * 0.72f,
        c.x - bw * 0.34f, bodyTop + bh * 0.74f,
        c.x, bodyTop + bh * 0.74f,
      )
      cubicTo(
        c.x + bw * 0.34f, bodyTop + bh * 0.74f,
        bodyLeft + bw, bodyTop + bh * 0.72f,
        bodyLeft + bw, bodyTop + bh * 0.58f,
      )
      lineTo(bodyLeft + bw, bodyTop + bh * 0.26f)
      cubicTo(
        bodyLeft + bw, bodyTop + bh * 0.16f,
        bodyLeft + bw * 1.06f, bodyTop + bh * 0.04f,
        c.x + nw * 0.5f, bodyTop - nh * 0.1f,
      )
      close()
    }
    drawPath(
      path = bodyPath,
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xCC95E9F0), Color(0xDDEFFFFF), Color(0xCC67C2CF)),
        startX = bodyLeft,
        endX = bodyLeft + bw,
      ),
    )

    // Rolled parchment scroll inside the bottle
    val sw = bw * 0.56f
    val sh = bh * 0.44f
    val scrollLeft = c.x - sw * 0.5f
    val scrollTop = bodyTop + bh * 0.22f
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFF6E3B4), Color(0xFFFFF7DE), Color(0xFFE5C485)),
        startX = scrollLeft,
        endX = scrollLeft + sw,
      ),
      topLeft = Offset(scrollLeft, scrollTop),
      size = Size(sw, sh),
      cornerRadius = CornerRadius(sw * 0.2f, sw * 0.2f),
    )
    // Tiny coral ribbon tying the scroll
    drawLine(
      color = Color(0xFFE5645C),
      start = Offset(scrollLeft, scrollTop + sh * 0.50f),
      end = Offset(scrollLeft + sw, scrollTop + sh * 0.50f),
      strokeWidth = (scaleSize * 0.075f).coerceAtLeast(2f),
    )
    drawCircle(
      color = Color(0xFFE5645C),
      radius = (scaleSize * 0.06f).coerceAtLeast(2f),
      center = Offset(c.x, scrollTop + sh * 0.50f),
    )

    // Crisp glass outline
    drawPath(
      path = bodyPath,
      color = Color(0xFF1A5D6B),
      style = Stroke(width = (scaleSize * 0.055f).coerceAtLeast(1.6f), cap = StrokeCap.Round),
    )

    // Glass rim lip
    drawRoundRect(
      color = Color(0xFFE7FDFF),
      topLeft = Offset(c.x - nw * 0.62f, bodyTop - nh * 0.88f),
      size = Size(nw * 1.24f, nh * 0.26f),
      cornerRadius = CornerRadius(nw * 0.14f, nw * 0.14f),
    )
    drawRoundRect(
      color = Color(0xFF1A5D6B),
      topLeft = Offset(c.x - nw * 0.62f, bodyTop - nh * 0.88f),
      size = Size(nw * 1.24f, nh * 0.26f),
      cornerRadius = CornerRadius(nw * 0.14f, nw * 0.14f),
      style = Stroke(width = (scaleSize * 0.04f).coerceAtLeast(1.2f)),
    )

    // Specular shine streak
    drawLine(
      color = Color.White.copy(alpha = 0.88f),
      start = Offset(bodyLeft + bw * 0.22f, bodyTop + bh * 0.24f),
      end = Offset(bodyLeft + bw * 0.22f, bodyTop + bh * 0.52f),
      strokeWidth = (scaleSize * 0.05f).coerceAtLeast(1.6f),
      cap = StrokeCap.Round,
    )
  }

  // Little twinkling sparkle beside the bottle
  val spAlpha = (0.4f + 0.6f * sin(timeSeconds * 4.6f)).coerceIn(0f, 1f)
  drawStarSparkle(
    center = Offset(c.x + scaleSize * 0.44f, c.y - scaleSize * 0.34f),
    radius = (scaleSize * 0.16f).coerceAtLeast(4f),
    color = Color(0xFFFFF8C2),
    alpha = spAlpha,
  )
}

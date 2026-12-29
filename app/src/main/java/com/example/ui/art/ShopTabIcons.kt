package com.example.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.GameConfig

/**
 * Crisp vector icons for every right-rail Shop bubble tab.
 */
@Composable
fun ShopTabIcon(
  tab: GameConfig.ShopTab,
  tint: Color = Color.White,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val white = tint
    val softWhite = tint.copy(alpha = 0.84f)
    val strokeW = (w * 0.088f).coerceAtLeast(1.6f)
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (tab) {
      GameConfig.ShopTab.FISH -> {
        val tail = Path().apply {
          moveTo(w * 0.30f, h * 0.50f)
          lineTo(w * 0.12f, h * 0.30f)
          lineTo(w * 0.12f, h * 0.70f)
          close()
        }
        drawPath(tail, softWhite)
        val body = Path().apply {
          moveTo(w * 0.25f, h * 0.50f)
          cubicTo(w * 0.37f, h * 0.21f, w * 0.78f, h * 0.22f, w * 0.88f, h * 0.50f)
          cubicTo(w * 0.78f, h * 0.78f, w * 0.37f, h * 0.79f, w * 0.25f, h * 0.50f)
          close()
        }
        drawPath(body, white)
        drawCircle(Color(0x66062834), w * 0.068f, Offset(w * 0.69f, h * 0.45f))
      }

      GameConfig.ShopTab.BACKDROPS -> {
        drawRoundRect(
          color = white,
          topLeft = Offset(w * 0.12f, h * 0.18f),
          size = Size(w * 0.76f, h * 0.64f),
          cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
          style = stroke,
        )
        val hill = Path().apply {
          moveTo(w * 0.16f, h * 0.76f)
          quadraticTo(w * 0.36f, h * 0.44f, w * 0.56f, h * 0.66f)
          quadraticTo(w * 0.72f, h * 0.50f, w * 0.84f, h * 0.76f)
          close()
        }
        drawPath(hill, softWhite)
        drawCircle(white, w * 0.085f, Offset(w * 0.68f, h * 0.36f))
      }

      GameConfig.ShopTab.FOOD -> {
        drawRoundRect(
          color = white,
          topLeft = Offset(w * 0.24f, h * 0.30f),
          size = Size(w * 0.52f, h * 0.54f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawRoundRect(
          color = softWhite,
          topLeft = Offset(w * 0.29f, h * 0.46f),
          size = Size(w * 0.42f, h * 0.18f),
          cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        drawRoundRect(
          color = white,
          topLeft = Offset(w * 0.18f, h * 0.15f),
          size = Size(w * 0.64f, h * 0.15f),
          cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
        )
      }

      GameConfig.ShopTab.OXYGEN -> {
        drawWhiteBubbleDot(Offset(w * 0.35f, h * 0.63f), w * 0.19f, strokeW, white)
        drawWhiteBubbleDot(Offset(w * 0.67f, h * 0.34f), w * 0.15f, strokeW, white)
        drawWhiteBubbleDot(Offset(w * 0.39f, h * 0.23f), w * 0.095f, strokeW * 0.9f, white)
      }

      GameConfig.ShopTab.FILTERS -> {
        drawRoundRect(
          color = white,
          topLeft = Offset(w * 0.26f, h * 0.26f),
          size = Size(w * 0.48f, h * 0.58f),
          cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
          style = stroke,
        )
        drawLine(softWhite, Offset(w * 0.38f, h * 0.44f), Offset(w * 0.62f, h * 0.44f), strokeW * 0.85f, cap = StrokeCap.Round)
        drawLine(softWhite, Offset(w * 0.38f, h * 0.60f), Offset(w * 0.62f, h * 0.60f), strokeW * 0.85f, cap = StrokeCap.Round)
        drawRoundRect(
          color = white,
          topLeft = Offset(w * 0.20f, h * 0.15f),
          size = Size(w * 0.60f, h * 0.12f),
          cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
      }

      GameConfig.ShopTab.LIGHTS -> {
        val beam = Path().apply {
          moveTo(w * 0.32f, h * 0.52f)
          lineTo(w * 0.68f, h * 0.52f)
          lineTo(w * 0.84f, h * 0.85f)
          lineTo(w * 0.16f, h * 0.85f)
          close()
        }
        drawPath(beam, Color.White.copy(alpha = 0.32f))
        val hood = Path().apply {
          moveTo(w * 0.14f, h * 0.50f)
          cubicTo(w * 0.16f, h * 0.18f, w * 0.84f, h * 0.18f, w * 0.86f, h * 0.50f)
          close()
        }
        drawPath(hood, white)
        drawOval(softWhite, Offset(w * 0.35f, h * 0.49f), Size(w * 0.30f, h * 0.12f))
      }

      GameConfig.ShopTab.SAND -> {
        val dune = Path().apply {
          moveTo(w * 0.09f, h * 0.77f)
          cubicTo(w * 0.15f, h * 0.34f, w * 0.44f, h * 0.28f, w * 0.58f, h * 0.46f)
          cubicTo(w * 0.73f, h * 0.36f, w * 0.89f, h * 0.52f, w * 0.91f, h * 0.77f)
          close()
        }
        drawPath(dune, softWhite)
        drawCircle(Color(0x55062834), w * 0.055f, Offset(w * 0.34f, h * 0.63f))
        drawCircle(Color(0x55062834), w * 0.045f, Offset(w * 0.66f, h * 0.65f))
      }

      GameConfig.ShopTab.PLANTS -> {
        listOf(-0.24f to 0.34f, 0.24f to 0.34f, 0f to 0.16f).forEach { (dx, ty) ->
          val leaf = Path().apply {
            moveTo(w * 0.50f, h * 0.86f)
            quadraticTo(w * (0.50f + dx * 1.45f), h * 0.50f, w * (0.50f + dx), h * ty)
            quadraticTo(w * (0.50f + dx * 0.18f), h * 0.54f, w * 0.50f, h * 0.86f)
            close()
          }
          drawPath(leaf, if (dx == 0f) white else softWhite)
        }
      }

      GameConfig.ShopTab.DRIFTWOOD -> {
        val branch = Path().apply {
          moveTo(w * 0.15f, h * 0.78f)
          cubicTo(w * 0.35f, h * 0.52f, w * 0.62f, h * 0.36f, w * 0.85f, h * 0.26f)
        }
        drawPath(branch, white, style = Stroke(w * 0.13f, cap = StrokeCap.Round))
        val fork = Path().apply {
          moveTo(w * 0.45f, h * 0.52f)
          quadraticTo(w * 0.38f, h * 0.36f, w * 0.32f, h * 0.24f)
        }
        drawPath(fork, softWhite, style = Stroke(w * 0.095f, cap = StrokeCap.Round))
        val root = Path().apply {
          moveTo(w * 0.60f, h * 0.40f)
          lineTo(w * 0.76f, h * 0.56f)
        }
        drawPath(root, softWhite, style = Stroke(w * 0.08f, cap = StrokeCap.Round))
      }

      GameConfig.ShopTab.ROCKS -> {
        val rock = Path().apply {
          moveTo(w * 0.12f, h * 0.78f)
          cubicTo(w * 0.12f, h * 0.42f, w * 0.36f, h * 0.24f, w * 0.54f, h * 0.26f)
          cubicTo(w * 0.78f, h * 0.28f, w * 0.90f, h * 0.52f, w * 0.88f, h * 0.78f)
          close()
        }
        drawPath(rock, white)
        drawOval(Color(0x44062834), Offset(w * 0.26f, h * 0.36f), Size(w * 0.26f, h * 0.14f))
      }
    }
  }
}

private fun DrawScope.drawWhiteBubbleDot(center: Offset, radius: Float, strokeW: Float, color: Color = Color.White) {
  drawCircle(color.copy(alpha = 0.24f), radius, center)
  drawCircle(color, radius, center, style = Stroke(width = strokeW * 0.85f))
  drawCircle(Color.White.copy(alpha = 0.92f), radius * 0.26f, center + Offset(-radius * 0.34f, -radius * 0.34f))
}

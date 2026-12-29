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
 * Sample Backdrop layered underwater scene: CORAL REEF (coral_reef).
 * Drawn with smooth curved paths, atmospheric depth layering, soft chromatic outlines,
 * gentle caustic light ribbons, swaying anemones, staghorn corals, brain corals, and sandy bed.
 * Shared verbatim between the full Tank/Preview canvas and the Shop thumbnail card.
 */
fun DrawScope.drawCoralReefScene(
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val box = ArtBox(left, top, width, height)

  val skyTop = Color(if (isNight) 0xFF133354 else 0xFF5AE2F2)
  val waterMid = Color(if (isNight) 0xFF0E2947 else 0xFF1E9EC4)
  val waterDeep = Color(if (isNight) 0xFF091B33 else 0xFF125A82)

  // 1. Atmospheric ocean gradient
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(skyTop, waterMid, waterDeep),
      startY = box.top,
      endY = box.bottom,
    ),
    topLeft = Offset(left, top),
    size = Size(width, height),
  )

  // 2. Shimmering surface caustic waves
  val causticAlpha = if (isNight) 0.14f else 0.34f
  for (i in 0..4) {
    val cx = box.x(0.10f + i * 0.21f + sin(timeSeconds * 0.65f + i * 1.1f) * 0.025f)
    drawOval(
      color = Color(0xFFE3FFFF).copy(alpha = causticAlpha),
      topLeft = Offset(cx - box.sx(0.11f), box.y(0.02f + (i % 2) * 0.022f)),
      size = Size(box.sx(0.22f), box.sy(0.048f)),
    )
  }

  // 3. Soft diagonal reef sunbeams
  val beamAlpha = if (isNight) 0.04f else 0.13f
  for (i in 0..2) {
    val bx = box.x(0.16f + i * 0.28f + sin(timeSeconds * 0.4f + i) * 0.018f)
    val beam = Path().apply {
      moveTo(bx, box.top)
      lineTo(bx + box.sx(0.11f), box.top)
      lineTo(bx + box.sx(0.26f), box.y(0.86f))
      lineTo(bx + box.sx(0.08f), box.y(0.86f))
      close()
    }
    drawPath(
      beam,
      brush = Brush.verticalGradient(
        listOf(Color(0xFFE8FFFF).copy(alpha = beamAlpha), Color.Transparent),
        startY = box.top,
        endY = box.y(0.86f),
      ),
    )
  }

  // 4. Far distant reef ridge silhouette (atmospheric depth)
  val farRidge = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.66f))
    cubicTo(box.x(0.16f), box.y(0.48f), box.x(0.32f), box.y(0.68f), box.x(0.48f), box.y(0.56f))
    cubicTo(box.x(0.66f), box.y(0.44f), box.x(0.84f), box.y(0.66f), box.right, box.y(0.52f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(
    farRidge,
    color = Color(if (isNight) 0xFF102A4A else 0xFF176B94).copy(alpha = 0.72f),
  )

  // 5. Distant delicate lavender sea-fan silhouettes
  drawStaghornCoral(box, 0.27f, 0.69f, 0.14f, Color(if (isNight) 0xFF314D7A else 0xFF6B77B5).copy(alpha = 0.55f), Color.Transparent, 0f)
  drawStaghornCoral(box, 0.74f, 0.67f, 0.16f, Color(if (isNight) 0xFF394D7A else 0xFF7D6FB8).copy(alpha = 0.55f), Color.Transparent, 0f)

  // 6. Midground curving reef rock shelf
  val midShelf = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.73f))
    cubicTo(box.x(0.20f), box.y(0.64f), box.x(0.38f), box.y(0.80f), box.x(0.56f), box.y(0.72f))
    cubicTo(box.x(0.76f), box.y(0.63f), box.x(0.88f), box.y(0.76f), box.right, box.y(0.68f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(
    midShelf,
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF1D4463 else 0xFF287599),
        Color(if (isNight) 0xFF10263D else 0xFF164A66),
      ),
      startY = box.y(0.62f),
      endY = box.bottom,
    ),
  )

  // 7. Foreground layered corals (bright warm reef accents harmonizing with our fish!)
  // Left warm coral staghorn
  drawStaghornCoral(
    box = box,
    baseX = 0.10f,
    baseY = 0.85f,
    heightFrac = 0.30f,
    color = Color(if (isNight) 0xFF8C4952 else 0xFFFF7A6B),
    outline = Color(if (isNight) 0xFF381A24 else 0xFF8A2E2B),
    strokeFrac = 0.014f,
  )
  // Left-inner golden brain coral dome
  drawBrainCoral(
    box = box,
    centerX = 0.21f,
    bottomY = 0.87f,
    rxFrac = 0.075f,
    ryFrac = 0.10f,
    hi = Color(if (isNight) 0xFF9E824D else 0xFFFFDA75),
    deep = Color(if (isNight) 0xFF5C4525 else 0xFFE6912E),
    outline = Color(if (isNight) 0xFF362614 else 0xFF824912),
  )

  // Right berry-pink sea fan + violet coral
  drawStaghornCoral(
    box = box,
    baseX = 0.90f,
    baseY = 0.84f,
    heightFrac = 0.33f,
    color = Color(if (isNight) 0xFF7D4B80 else 0xFFEC6EB0),
    outline = Color(if (isNight) 0xFF331B3B else 0xFF7A285B),
    strokeFrac = 0.014f,
  )
  drawBrainCoral(
    box = box,
    centerX = 0.80f,
    bottomY = 0.88f,
    rxFrac = 0.072f,
    ryFrac = 0.095f,
    hi = Color(if (isNight) 0xFF4F8E99 else 0xFF6EF0E6),
    deep = Color(if (isNight) 0xFF285869 else 0xFF2091A6),
    outline = Color(if (isNight) 0xFF14303B else 0xFF124E5E),
  )

  // Gently swaying sea anemones flanking the sandy lagoon opening
  drawAnemoneCluster(box, 0.34f, 0.87f, timeSeconds, isNight, Color(0xFFFFA95E), Color(0xFFD65A38))
  drawAnemoneCluster(box, 0.67f, 0.88f, timeSeconds + 1.5f, isNight, Color(0xFFB388FF), Color(0xFF6A48B8))

  // 8. Foreground rolling sunlit coral sand floor
  val sand = Path().apply {
    moveTo(box.left, box.bottom)
    lineTo(box.left, box.y(0.86f))
    cubicTo(box.x(0.24f), box.y(0.80f), box.x(0.46f), box.y(0.89f), box.x(0.68f), box.y(0.83f))
    cubicTo(box.x(0.84f), box.y(0.79f), box.x(0.94f), box.y(0.86f), box.right, box.y(0.84f))
    lineTo(box.right, box.bottom)
    close()
  }
  drawPath(
    sand,
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF687A8A else 0xFFFFF0CF),
        Color(if (isNight) 0xFF455666 else 0xFFE8C996),
        Color(if (isNight) 0xFF2B3847 else 0xFFC99F66),
      ),
      startY = box.y(0.80f),
      endY = box.bottom,
    ),
  )
  drawPath(
    sand,
    color = Color(if (isNight) 0xFF1A2838 else 0xFF9E794B).copy(alpha = 0.45f),
    style = Stroke(width = box.stroke(0.010f)),
  )

  // Soft floating reef plankton motes
  val moteAlpha = if (isNight) 0.25f else 0.48f
  val motes = listOf(
    0.18f to 0.30f, 0.36f to 0.24f, 0.54f to 0.38f, 0.72f to 0.28f, 0.84f to 0.46f, 0.44f to 0.58f,
  )
  motes.forEachIndexed { idx, (mx, my) ->
    val driftY = sin(timeSeconds * 0.9f + idx * 1.3f) * 0.016f
    drawCircle(
      color = Color(0xFFFFFEF2).copy(alpha = moteAlpha),
      radius = box.unit * (0.008f + (idx % 2) * 0.005f),
      center = box.pt(mx, my + driftY),
    )
  }
}

private fun DrawScope.drawStaghornCoral(
  box: ArtBox,
  baseX: Float,
  baseY: Float,
  heightFrac: Float,
  color: Color,
  outline: Color,
  strokeFrac: Float,
) {
  val branches = listOf(
    Triple(-0.07f, 0.82f, -0.02f),
    Triple(-0.03f, 1.0f, -0.04f),
    Triple(0.02f, 0.94f, 0.02f),
    Triple(0.065f, 0.72f, 0.03f),
  )
  val bw = box.unit * (heightFrac * 0.14f)
  branches.forEach { (dx, lenScale, bend) ->
    val path = Path().apply {
      moveTo(box.x(baseX), box.y(baseY))
      quadraticTo(
        box.x(baseX + bend),
        box.y(baseY - heightFrac * lenScale * 0.5f),
        box.x(baseX + dx),
        box.y(baseY - heightFrac * lenScale),
      )
    }
    if (outline != Color.Transparent) {
      drawPath(path, color = outline, style = Stroke(bw + box.stroke(strokeFrac) * 1.8f, cap = StrokeCap.Round))
    }
    drawPath(path, color = color, style = Stroke(bw, cap = StrokeCap.Round))
    if (outline != Color.Transparent) {
      drawPath(path, color = Color.White.copy(alpha = 0.28f), style = Stroke(bw * 0.34f, cap = StrokeCap.Round))
    }
  }
}

private fun DrawScope.drawBrainCoral(
  box: ArtBox,
  centerX: Float,
  bottomY: Float,
  rxFrac: Float,
  ryFrac: Float,
  hi: Color,
  deep: Color,
  outline: Color,
) {
  val dome = Path().apply {
    moveTo(box.x(centerX - rxFrac), box.y(bottomY))
    cubicTo(
      box.x(centerX - rxFrac * 1.05f), box.y(bottomY - ryFrac * 1.15f),
      box.x(centerX + rxFrac * 1.05f), box.y(bottomY - ryFrac * 1.15f),
      box.x(centerX + rxFrac), box.y(bottomY),
    )
    close()
  }
  drawPath(dome, brush = Brush.verticalGradient(listOf(hi, deep), box.y(bottomY - ryFrac), box.y(bottomY)))
  clipPath(dome) {
    for (r in 0..2) {
      val wy = box.y(bottomY - ryFrac * (0.28f + r * 0.26f))
      val wave = Path().apply {
        moveTo(box.x(centerX - rxFrac), wy)
        quadraticTo(box.x(centerX - rxFrac * 0.35f), wy - box.sy(0.018f), box.x(centerX), wy)
        quadraticTo(box.x(centerX + rxFrac * 0.35f), wy + box.sy(0.018f), box.x(centerX + rxFrac), wy)
      }
      drawPath(wave, color = outline.copy(alpha = 0.36f), style = Stroke(box.stroke(0.012f), cap = StrokeCap.Round))
    }
  }
  drawChromaticOutline(dome, outline, box.stroke(0.012f))
}

private fun DrawScope.drawAnemoneCluster(
  box: ArtBox,
  cxN: Float,
  baseY: Float,
  timeSeconds: Float,
  isNight: Boolean,
  tipColor: Color,
  baseColor: Color,
) {
  val col = if (isNight) tipColor.copy(alpha = 0.55f) else tipColor
  val stemCol = if (isNight) baseColor.copy(alpha = 0.6f) else baseColor
  val tentacleW = box.unit * 0.022f
  for (i in -2..2) {
    val sway = sin(timeSeconds * 1.9f + i * 0.7f) * 0.012f
    val tipX = cxN + i * 0.018f + sway
    val tipY = baseY - (0.095f + (2 - kotlin.math.abs(i)) * 0.018f)
    val tPath = Path().apply {
      moveTo(box.x(cxN + i * 0.008f), box.y(baseY))
      quadraticTo(box.x(cxN + i * 0.012f), box.y(baseY - 0.05f), box.x(tipX), box.y(tipY))
    }
    drawPath(tPath, color = stemCol, style = Stroke(tentacleW, cap = StrokeCap.Round))
    drawCircle(color = col, radius = tentacleW * 0.65f, center = box.pt(tipX, tipY))
  }
}

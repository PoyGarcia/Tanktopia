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
 * Sample Decor vector artwork (1 per decor sub-group):
 * - Sand: White Sand (sand_white)
 * - Plant: Amazon Sword (plant_amazon_sword)
 * - Driftwood: Bonsai (wood_bonsai)
 * - Rock: Crystal Cave (rock_crystal_cave)
 */

// ==================== SAND: WHITE SAND ====================

/**
 * Full-width rolling White Sand bed used directly in the tank floor layer.
 */
fun DrawScope.drawWhiteSandTankBed(
  floorY: Float,
  sx: Float,
  sy: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val w = size.width
  val h = size.height
  val crestTop = Color(if (isNight) 0xFF9FB0BA else 0xFFFFF8E6)
  val midSand = Color(if (isNight) 0xFF7B8E9B else 0xFFF2E5C4)
  val deepSand = Color(if (isNight) 0xFF4A5B6B else 0xFFD4BF93)
  val outline = Color(if (isNight) 0xFF283747 else 0xFF8C734B)

  // Soft back dune layer
  val backDune = Path().apply {
    moveTo(0f, h)
    lineTo(0f, floorY - 2f * sy)
    cubicTo(w * 0.22f, floorY - 14f * sy, w * 0.42f, floorY + 2f * sy, w * 0.62f, floorY - 9f * sy)
    cubicTo(w * 0.80f, floorY - 17f * sy, w * 0.92f, floorY - 5f * sy, w, floorY - 8f * sy)
    lineTo(w, h)
    close()
  }
  drawPath(
    backDune,
    brush = Brush.verticalGradient(
      colors = listOf(lerp(crestTop, midSand, 0.45f), deepSand),
      startY = floorY - 18f * sy,
      endY = h,
    ),
  )

  // Foreground rolling dune
  val frontDune = Path().apply {
    moveTo(0f, h)
    lineTo(0f, floorY + 4f * sy)
    cubicTo(w * 0.18f, floorY - 8f * sy, w * 0.36f, floorY + 10f * sy, w * 0.56f, floorY + 2f * sy)
    cubicTo(w * 0.78f, floorY - 7f * sy, w * 0.90f, floorY + 6f * sy, w, floorY + 1f * sy)
    lineTo(w, h)
    close()
  }
  drawPath(
    frontDune,
    brush = Brush.verticalGradient(
      colors = listOf(crestTop, midSand, deepSand),
      startY = floorY - 8f * sy,
      endY = h,
    ),
  )
  drawPath(
    frontDune,
    color = outline.copy(alpha = 0.55f),
    style = Stroke(width = (1.6f * sy).coerceAtLeast(1.2f)),
  )

  // Gentle drifting caustic ribbons & pearl sparkles
  clipPath(frontDune) {
    val shimmerAlpha = if (isNight) 0.10f else 0.32f
    for (i in 0..4) {
      val drift = sin(timeSeconds * 0.7f + i * 1.4f) * 18f * sx
      val rx = (70f + i * 125f) * sx + drift
      val ry = floorY + (11f + (i % 2) * 8f) * sy
      drawOval(
        color = Color(0xFFFFFEF5).copy(alpha = shimmerAlpha),
        topLeft = Offset(rx, ry),
        size = Size(54f * sx, 6.5f * sy),
      )
    }

    // Tiny smooth embedded shell pebbles
    val pebbles = listOf(
      Triple(0.11f, 0.42f, 6.5f),
      Triple(0.29f, 0.62f, 5.0f),
      Triple(0.47f, 0.38f, 4.5f),
      Triple(0.68f, 0.58f, 6.8f),
      Triple(0.84f, 0.45f, 5.2f),
    )
    pebbles.forEach { (px, py, pr) ->
      val cx = w * px
      val cy = floorY + (h - floorY) * py
      drawOval(
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFFFFFBF0), Color(0xFFCBB68E)),
          startY = cy - pr * 0.5f * sy,
          endY = cy + pr * 0.5f * sy,
        ),
        topLeft = Offset(cx - pr * sx, cy - pr * 0.45f * sy),
        size = Size(pr * 2f * sx, pr * 0.9f * sy),
      )
    }
  }
}

/** Shop card thumbnail — sculpted curved mound of shimmering White Sand matching the tank bed. */
internal fun DrawScope.drawWhiteSandCardArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF7D6642)
  val mound = Path().apply {
    moveTo(box.x(0.05f), box.y(0.76f))
    cubicTo(box.x(0.08f), box.y(0.36f), box.x(0.34f), box.y(0.18f), box.x(0.50f), box.y(0.22f))
    cubicTo(box.x(0.72f), box.y(0.14f), box.x(0.92f), box.y(0.40f), box.x(0.95f), box.y(0.76f))
    cubicTo(box.x(0.86f), box.y(0.92f), box.x(0.14f), box.y(0.92f), box.x(0.05f), box.y(0.76f))
    close()
  }
  drawPath(
    mound,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFFCF0), Color(0xFFF3E6C6), Color(0xFFD5BE90)),
      startY = box.y(0.18f),
      endY = box.y(0.90f),
    ),
  )

  clipPath(mound) {
    // Soft sweeping dune ridge shadow
    val ridge = Path().apply {
      moveTo(box.x(0.04f), box.y(0.60f))
      cubicTo(box.x(0.30f), box.y(0.36f), box.x(0.66f), box.y(0.64f), box.x(0.96f), box.y(0.44f))
      lineTo(box.x(0.98f), box.y(0.95f))
      lineTo(box.x(0.02f), box.y(0.95f))
      close()
    }
    drawPath(ridge, color = Color(0xFFD6C093).copy(alpha = 0.55f))

    // Sunlit glossy arc highlight
    drawOval(
      color = Color.White.copy(alpha = 0.65f),
      topLeft = box.pt(0.24f, 0.27f),
      size = Size(box.sx(0.28f), box.sy(0.14f)),
    )

    // Smooth buried pearl pebbles
    val pebbles = listOf(
      Triple(0.26f, 0.72f, 0.058f),
      Triple(0.58f, 0.68f, 0.048f),
      Triple(0.74f, 0.74f, 0.054f),
    )
    pebbles.forEach { (nx, ny, nr) ->
      drawOval(
        brush = Brush.verticalGradient(
          listOf(Color.White, Color(0xFFBFA980)),
          startY = box.y(ny - nr * 0.6f),
          endY = box.y(ny + nr * 0.6f),
        ),
        topLeft = box.pt(nx - nr, ny - nr * 0.6f),
        size = Size(box.sx(nr * 2f), box.sy(nr * 1.2f)),
      )
    }

    // Gentle shimmering glint
    val g = 0.5f + 0.5f * sin(timeSeconds * 2.5f)
    drawStarSparkle(box.pt(0.46f, 0.34f), box.unit * 0.09f * (0.7f + 0.3f * g), Color.White, 0.6f + 0.35f * g)
    drawStarSparkle(box.pt(0.68f, 0.54f), box.unit * 0.06f * (0.7f + 0.3f * (1f - g)), Color(0xFFFFF8D6), 0.55f + 0.3f * (1f - g))
  }

  drawChromaticOutline(mound, outline, box.stroke(0.036f))

  // Cute tiny scalloped seashell resting on top
  val shell = Path().apply {
    moveTo(box.x(0.62f), box.y(0.46f))
    quadraticTo(box.x(0.58f), box.y(0.32f), box.x(0.68f), box.y(0.30f))
    quadraticTo(box.x(0.78f), box.y(0.32f), box.x(0.74f), box.y(0.46f))
    close()
  }
  drawPath(shell, brush = Brush.verticalGradient(listOf(Color(0xFFFFD8CC), Color(0xFFF29E8E)), box.y(0.30f), box.y(0.46f)))
  drawChromaticOutline(shell, Color(0xFF8C463B), box.stroke(0.022f))
}

// ==================== PLANT: AMAZON SWORD ====================

internal fun DrawScope.drawAmazonSwordArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val outline = Color(if (isNight) 0xFF0E2A1E else 0xFF164226)
  val hiLeaf = Color(if (isNight) 0xFF4CA872 else 0xFF9DF08A)
  val midLeaf = Color(if (isNight) 0xFF2B7A4F else 0xFF3FB85C)
  val deepLeaf = Color(if (isNight) 0xFF17452F else 0xFF1C753D)

  // Soft root-shadow cushion
  drawOval(
    color = Color(0xFF0E2B1C).copy(alpha = 0.25f),
    topLeft = box.pt(0.24f, 0.85f),
    size = Size(box.sx(0.52f), box.sy(0.11f)),
  )

  // (tipX, tipY, leanOffset, width, backLayer, phaseShift)
  data class LeafSpec(val tipX: Float, val tipY: Float, val curve: Float, val halfW: Float, val isBack: Boolean, val phase: Float)

  val leaves = listOf(
    LeafSpec(0.16f, 0.34f, -0.14f, 0.085f, true, 0.4f),
    LeafSpec(0.84f, 0.33f, 0.14f, 0.085f, true, 1.3f),
    LeafSpec(0.30f, 0.14f, -0.09f, 0.095f, true, 2.0f),
    LeafSpec(0.70f, 0.15f, 0.09f, 0.095f, true, 2.8f),
    LeafSpec(0.10f, 0.56f, -0.12f, 0.08f, false, 0.8f),
    LeafSpec(0.90f, 0.55f, 0.12f, 0.08f, false, 1.8f),
    LeafSpec(0.50f, 0.06f, 0.01f, 0.115f, false, 0.0f),
  )

  leaves.forEach { leaf ->
    val sway = sin(timeSeconds * 1.6f + leaf.phase) * 0.032f
    val tx = box.x(leaf.tipX + sway)
    val ty = box.y(leaf.tipY)
    val bx = box.x(0.50f + leaf.curve * 0.15f)
    val by = box.y(0.88f)
    val mx = (bx + tx) * 0.5f + box.sx(leaf.curve * 0.55f)
    val my = (by + ty) * 0.5f + box.sy(0.03f)
    val hw = box.sx(leaf.halfW)
    val nx = if (leaf.tipX < 0.45f) -0.35f else if (leaf.tipX > 0.55f) 0.35f else 0f

    val path = Path().apply {
      moveTo(bx, by)
      cubicTo(bx - hw * 0.25f, by - box.sy(0.18f), mx - hw, my - box.sy(0.04f), tx, ty)
      cubicTo(mx + hw, my - box.sy(0.04f), bx + hw * 0.25f, by - box.sy(0.18f), bx, by)
      close()
    }

    val topCol = if (leaf.isBack) lerp(hiLeaf, midLeaf, 0.45f) else hiLeaf
    val botCol = if (leaf.isBack) lerp(midLeaf, deepLeaf, 0.55f) else deepLeaf
    drawPath(
      path,
      brush = Brush.verticalGradient(
        colors = listOf(topCol, midLeaf, botCol),
        startY = ty,
        endY = by,
      ),
    )

    // Delicate glowing midrib vein
    val vein = Path().apply {
      moveTo(bx, by - box.sy(0.05f))
      quadraticTo(mx + box.sx(nx * 0.04f), my, tx * 0.90f + bx * 0.10f, ty * 0.90f + by * 0.10f)
    }
    drawPath(
      vein,
      color = (if (leaf.isBack) hiLeaf.copy(alpha = 0.42f) else Color(0xFFD8FFBF).copy(alpha = 0.65f)),
      style = Stroke(width = box.stroke(0.018f), cap = StrokeCap.Round),
    )

    // Glossy sunlit side highlight on foreground blades
    if (!leaf.isBack) {
      drawOval(
        color = Color(0xFFEFFFF0).copy(alpha = 0.24f),
        topLeft = Offset(mx - hw * 0.52f, my - box.sy(0.14f)),
        size = Size(hw * 0.45f, box.sy(0.20f)),
      )
    }

    drawChromaticOutline(path, outline, width = box.stroke(0.032f))
  }

  // Cozy mossy crown collar binding the blades
  val crown = Path().apply {
    moveTo(box.x(0.36f), box.y(0.87f))
    cubicTo(box.x(0.37f), box.y(0.76f), box.x(0.63f), box.y(0.76f), box.x(0.64f), box.y(0.87f))
    quadraticTo(box.x(0.50f), box.y(0.93f), box.x(0.36f), box.y(0.87f))
    close()
  }
  drawPath(
    crown,
    brush = Brush.verticalGradient(listOf(midLeaf, deepLeaf), box.y(0.76f), box.y(0.92f)),
  )
  drawChromaticOutline(crown, outline, width = box.stroke(0.032f))
}

// ==================== DRIFTWOOD: BONSAI ====================

internal fun DrawScope.drawBonsaiArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val barkOutline = Color(0xFF331B0E)
  val barkHi = Color(if (isNight) 0xFF8C664D else 0xFFD19562)
  val barkMid = Color(if (isNight) 0xFF5D4031 else 0xFF8F5832)
  val barkDeep = Color(if (isNight) 0xFF38241B else 0xFF56301A)

  val leafOutline = Color(if (isNight) 0xFF102A1E else 0xFF184A29)
  val leafHi = Color(if (isNight) 0xFF52A875 else 0xFFA2F28D)
  val leafMid = Color(if (isNight) 0xFF2B7B4F else 0xFF43BA63)
  val leafDeep = Color(if (isNight) 0xFF194A30 else 0xFF20763D)

  // Soft mossy stone mound underneath roots
  val shadow = Path().apply {
    moveTo(box.x(0.08f), box.y(0.89f))
    cubicTo(box.x(0.18f), box.y(0.77f), box.x(0.58f), box.y(0.76f), box.x(0.76f), box.y(0.89f))
    quadraticTo(box.x(0.42f), box.y(0.96f), box.x(0.08f), box.y(0.89f))
    close()
  }
  drawPath(
    shadow,
    brush = Brush.verticalGradient(listOf(Color(0xFF6B808C), Color(0xFF3A4954)), box.y(0.76f), box.y(0.95f)),
  )
  drawChromaticOutline(shadow, Color(0xFF1F2B33), box.stroke(0.028f))

  // Sculpted gnarly bonsai driftwood trunk sweeping left-to-right with reaching branches
  val trunk = Path().apply {
    // Left root flaring out
    moveTo(box.x(0.14f), box.y(0.88f))
    cubicTo(box.x(0.24f), box.y(0.78f), box.x(0.28f), box.y(0.66f), box.x(0.32f), box.y(0.54f))
    // Left lower canopy branch
    cubicTo(box.x(0.26f), box.y(0.50f), box.x(0.18f), box.y(0.48f), box.x(0.18f), box.y(0.42f))
    cubicTo(box.x(0.24f), box.y(0.44f), box.x(0.30f), box.y(0.45f), box.x(0.35f), box.y(0.46f))
    // Rising main curving S-trunk
    cubicTo(box.x(0.37f), box.y(0.36f), box.x(0.44f), box.y(0.26f), box.x(0.50f), box.y(0.22f))
    lineTo(box.x(0.57f), box.y(0.24f))
    // Upper trunk descending & splitting right
    cubicTo(box.x(0.53f), box.y(0.32f), box.x(0.51f), box.y(0.40f), box.x(0.55f), box.y(0.46f))
    // Long sweeping right branch
    cubicTo(box.x(0.63f), box.y(0.44f), box.x(0.72f), box.y(0.42f), box.x(0.79f), box.y(0.40f))
    cubicTo(box.x(0.76f), box.y(0.47f), box.x(0.66f), box.y(0.50f), box.x(0.55f), box.y(0.54f))
    // Lower trunk curving right onto rock
    cubicTo(box.x(0.50f), box.y(0.66f), box.x(0.54f), box.y(0.78f), box.x(0.68f), box.y(0.88f))
    quadraticTo(box.x(0.52f), box.y(0.90f), box.x(0.42f), box.y(0.80f))
    quadraticTo(box.x(0.32f), box.y(0.92f), box.x(0.14f), box.y(0.88f))
    close()
  }
  drawPath(
    trunk,
    brush = Brush.linearGradient(
      colors = listOf(barkHi, barkMid, barkDeep),
      start = box.pt(0.22f, 0.30f),
      end = box.pt(0.66f, 0.88f),
    ),
  )

  // Flowing organic bark grain highlight lines
  val grain = Path().apply {
    moveTo(box.x(0.27f), box.y(0.80f))
    cubicTo(box.x(0.36f), box.y(0.68f), box.x(0.40f), box.y(0.46f), box.x(0.48f), box.y(0.30f))
  }
  drawPath(grain, color = barkHi.copy(alpha = 0.55f), style = Stroke(box.stroke(0.024f), cap = StrokeCap.Round))
  drawChromaticOutline(trunk, barkOutline, box.stroke(0.032f))

  // Three lush scalloped cloud-moss canopy pads (with subtle gentle sway)
  fun drawMossPad(cxN: Float, cyN: Float, rxN: Float, ryN: Float, phase: Float) {
    val sway = sin(timeSeconds * 1.3f + phase) * 0.012f
    val cx = box.x(cxN + sway)
    val cy = box.y(cyN)
    val rx = box.sx(rxN)
    val ry = box.sy(ryN)

    val pad = Path().apply {
      moveTo(cx - rx * 0.88f, cy + ry * 0.34f)
      cubicTo(cx - rx * 1.08f, cy - ry * 0.25f, cx - rx * 0.65f, cy - ry * 0.85f, cx - rx * 0.30f, cy - ry * 0.68f)
      cubicTo(cx - rx * 0.14f, cy - ry * 1.15f, cx + rx * 0.32f, cy - ry * 1.12f, cx + rx * 0.42f, cy - ry * 0.64f)
      cubicTo(cx + rx * 0.85f, cy - ry * 0.72f, cx + rx * 1.10f, cy - ry * 0.15f, cx + rx * 0.88f, cy + ry * 0.36f)
      quadraticTo(cx, cy + ry * 0.66f, cx - rx * 0.88f, cy + ry * 0.34f)
      close()
    }
    drawPath(
      pad,
      brush = Brush.verticalGradient(
        colors = listOf(leafHi, leafMid, leafDeep),
        startY = cy - ry,
        endY = cy + ry * 0.65f,
      ),
    )
    // Glossy soft leaf puffs
    drawOval(
      color = Color(0xFFE7FFCE).copy(alpha = 0.45f),
      topLeft = Offset(cx - rx * 0.34f, cy - ry * 0.82f),
      size = Size(rx * 0.46f, ry * 0.34f),
    )
    drawOval(
      color = Color(0xFFE7FFCE).copy(alpha = 0.34f),
      topLeft = Offset(cx - rx * 0.76f, cy - ry * 0.36f),
      size = Size(rx * 0.32f, ry * 0.26f),
    )
    drawChromaticOutline(pad, leafOutline, box.stroke(0.030f))
  }

  drawMossPad(0.19f, 0.37f, 0.16f, 0.12f, 0.4f)
  drawMossPad(0.79f, 0.34f, 0.18f, 0.13f, 1.5f)
  drawMossPad(0.51f, 0.18f, 0.24f, 0.16f, 0.0f)
}

// ==================== ROCK: CRYSTAL CAVE ====================

internal fun DrawScope.drawCrystalCaveArt(
  box: ArtBox,
  timeSeconds: Float,
  isNight: Boolean,
) {
  val stoneOutline = Color(0xFF1D1C30)
  val crystalOutline = Color(0xFF17455C)
  val pulse = 0.55f + 0.45f * sin(timeSeconds * 2.1f)

  // Subtle ambient crystal aura glowing behind cave
  drawOval(
    brush = Brush.radialGradient(
      colors = listOf(
        Color(0xFF5CF2FF).copy(alpha = (if (isNight) 0.38f else 0.24f) * (0.8f + 0.2f * pulse)),
        Color.Transparent,
      ),
      center = box.pt(0.50f, 0.40f),
      radius = box.unit * 0.52f,
    ),
    topLeft = box.pt(0.06f, 0.02f),
    size = Size(box.sx(0.88f), box.sy(0.80f)),
  )

  // Glowing crystal spires rising from the curved stone crown
  fun drawCrystalSpire(
    baseX: Float, baseY: Float, tipX: Float, tipY: Float,
    halfW: Float, tilt: Float, bright: Boolean,
  ) {
    val bx = box.x(baseX)
    val by = box.y(baseY)
    val tx = box.x(tipX)
    val ty = box.y(tipY)
    val hw = box.sx(halfW)
    val shX = box.sx(tilt)

    val spire = Path().apply {
      moveTo(bx - hw, by)
      lineTo(bx - hw * 0.85f + shX * 0.5f, by - (by - ty) * 0.72f)
      lineTo(tx, ty)
      lineTo(bx + hw * 0.85f + shX * 0.5f, by - (by - ty) * 0.72f)
      lineTo(bx + hw, by)
      close()
    }
    drawPath(
      spire,
      brush = Brush.verticalGradient(
        colors = if (bright) {
          listOf(Color(0xFFE6FFFF), Color(0xFF6EF2FF), Color(0xFF28A4C4))
        } else {
          listOf(Color(0xFFB5F9FF), Color(0xFF3FD4E8), Color(0xFF1D6E96))
        },
        startY = ty,
        endY = by,
      ),
    )
    // Bright crisp specular facet down left edge
    val facet = Path().apply {
      moveTo(bx - hw * 0.12f, by)
      lineTo(bx - hw * 0.78f + shX * 0.5f, by - (by - ty) * 0.72f)
      lineTo(tx, ty)
      lineTo(bx + hw * 0.08f + shX * 0.25f, by - (by - ty) * 0.55f)
      close()
    }
    drawPath(facet, color = Color.White.copy(alpha = if (bright) 0.48f else 0.30f))
    drawChromaticOutline(spire, crystalOutline, box.stroke(0.026f))
  }

  drawCrystalSpire(0.35f, 0.46f, 0.22f, 0.18f, 0.068f, -0.05f, false)
  drawCrystalSpire(0.68f, 0.48f, 0.80f, 0.22f, 0.064f, 0.05f, false)
  drawCrystalSpire(0.49f, 0.44f, 0.49f, 0.06f, 0.092f, 0.0f, true)
  drawCrystalSpire(0.60f, 0.46f, 0.65f, 0.16f, 0.058f, 0.03f, true)

  // Sculpted organic stone cave arch
  val arch = Path().apply {
    moveTo(box.x(0.07f), box.y(0.88f))
    cubicTo(box.x(0.04f), box.y(0.56f), box.x(0.20f), box.y(0.32f), box.x(0.49f), box.y(0.32f))
    cubicTo(box.x(0.79f), box.y(0.32f), box.x(0.95f), box.y(0.56f), box.x(0.93f), box.y(0.88f))
    quadraticTo(box.x(0.80f), box.y(0.94f), box.x(0.68f), box.y(0.90f))
    // Curved cavern doorway
    cubicTo(box.x(0.69f), box.y(0.54f), box.x(0.31f), box.y(0.54f), box.x(0.32f), box.y(0.90f))
    quadraticTo(box.x(0.20f), box.y(0.94f), box.x(0.07f), box.y(0.88f))
    close()
  }

  // Deep mystical interior cavern shadow
  val cavernBg = Path().apply {
    moveTo(box.x(0.28f), box.y(0.90f))
    cubicTo(box.x(0.28f), box.y(0.48f), box.x(0.72f), box.y(0.48f), box.x(0.72f), box.y(0.90f))
    close()
  }
  drawPath(
    cavernBg,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF1A223B), Color(0xFF0E1324)),
      startY = box.y(0.48f),
      endY = box.y(0.90f),
    ),
  )

  // Soft glowing mini crystal peeking inside the dark cave
  drawCrystalSpire(0.44f, 0.89f, 0.42f, 0.72f, 0.036f, -0.01f, true)

  drawPath(
    arch,
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(if (isNight) 0xFF666B8A else 0xFF9499BD),
        Color(if (isNight) 0xFF3E425C else 0xFF5A5E7F),
        Color(if (isNight) 0xFF232538 else 0xFF343752),
      ),
      startY = box.y(0.32f),
      endY = box.y(0.92f),
    ),
  )
  // Smooth sunlit top boulder bevel
  val bevel = Path().apply {
    moveTo(box.x(0.18f), box.y(0.55f))
    cubicTo(box.x(0.26f), box.y(0.39f), box.x(0.52f), box.y(0.35f), box.x(0.74f), box.y(0.44f))
  }
  drawPath(bevel, color = Color(0xFFC4C8EB).copy(alpha = 0.42f), style = Stroke(box.stroke(0.038f), cap = StrokeCap.Round))
  drawChromaticOutline(arch, stoneOutline, box.stroke(0.034f))

  // Animated crystal sparkles
  drawStarSparkle(box.pt(0.49f, 0.09f), box.unit * 0.08f * (0.65f + 0.35f * pulse), Color.White, 0.7f + 0.3f * pulse)
  drawStarSparkle(box.pt(0.25f, 0.24f), box.unit * 0.055f * (0.65f + 0.35f * (1f - pulse)), Color(0xFFBDFBFF), 0.65f + 0.3f * (1f - pulse))
  drawStarSparkle(box.pt(0.78f, 0.28f), box.unit * 0.055f * (0.6f + 0.4f * pulse), Color(0xFFBDFBFF), 0.65f + 0.3f * pulse)
}

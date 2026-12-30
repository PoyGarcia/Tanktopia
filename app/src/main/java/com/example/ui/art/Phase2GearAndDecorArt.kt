package com.example.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth curved vector art for v1.1 Phase 2 gear & decor:
 * - Filters: wet_dry_filter, smart_filter
 * - Lights: coral_glow, aurora
 * - Plants: anubias, blossom_moss_tree
 * - Driftwood: spider_wood, hollow_log
 * - Rocks: dragon_stone, amethyst_geode
 */

// ==================== FILTERS: WET-DRY & SMART FILTER ====================

internal fun DrawScope.drawWetDryFilterArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF173D4D)
  // Rounded translucent sump chamber
  val body = Path().apply {
    moveTo(box.x(0.22f), box.y(0.20f))
    quadraticTo(box.x(0.50f), box.y(0.14f), box.x(0.78f), box.y(0.20f))
    cubicTo(box.x(0.84f), box.y(0.32f), box.x(0.84f), box.y(0.76f), box.x(0.76f), box.y(0.88f))
    quadraticTo(box.x(0.50f), box.y(0.95f), box.x(0.24f), box.y(0.88f))
    cubicTo(box.x(0.16f), box.y(0.76f), box.x(0.16f), box.y(0.32f), box.x(0.22f), box.y(0.20f))
    close()
  }
  drawPath(
    body,
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFF3A7B94), Color(0xFFB5EDF7), Color(0xFF5CA6C2), Color(0xFF285F78)),
      startX = box.x(0.16f),
      endX = box.x(0.84f),
    ),
  )
  // Trickle bio-media beads inside upper tray
  for (row in 0..1) {
    for (col in 0..2) {
      val c = Offset(box.x(0.32f + col * 0.18f), box.y(0.38f + row * 0.13f))
      drawCircle(Color(0xFF1F4E63), radius = box.unit * 0.055f, center = c)
      drawCircle(Color(0xFF5AD0DE), radius = box.unit * 0.036f, center = c)
    }
  }
  // Swirling clean water chamber at bottom
  val waveShift = sin(timeSeconds * 3.0f) * box.sy(0.02f)
  val water = Path().apply {
    moveTo(box.x(0.22f), box.y(0.62f) + waveShift)
    quadraticTo(box.x(0.50f), box.y(0.56f) - waveShift, box.x(0.78f), box.y(0.62f) + waveShift)
    lineTo(box.x(0.74f), box.y(0.84f))
    quadraticTo(box.x(0.50f), box.y(0.90f), box.x(0.26f), box.y(0.84f))
    close()
  }
  drawPath(water, color = Color(0xFF33BBD6).copy(alpha = 0.72f))
  // Top cap with curved spout
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFF4F7B8F), Color(0xFF25485A)), startY = box.y(0.10f), endY = box.y(0.24f)),
    topLeft = Offset(box.x(0.18f), box.y(0.12f)),
    size = Size(box.sx(0.64f), box.sy(0.12f)),
    cornerRadius = CornerRadius(box.unit * 0.08f, box.unit * 0.08f),
  )
  drawChromaticOutline(body, outline, box.stroke(0.038f))
  // Soft specular highlight along glass side
  drawLine(
    color = Color.White.copy(alpha = 0.65f),
    start = box.pt(0.27f, 0.30f),
    end = box.pt(0.27f, 0.74f),
    strokeWidth = box.stroke(0.035f),
    cap = StrokeCap.Round,
  )
}

internal fun DrawScope.drawSmartFilterArt(box: ArtBox, timeSeconds: Float) {
  val outline = Color(0xFF142736)
  // Sleek tapered ceramic-white & ocean-teal pod body
  val pod = Path().apply {
    moveTo(box.x(0.24f), box.y(0.18f))
    cubicTo(box.x(0.32f), box.y(0.10f), box.x(0.68f), box.y(0.10f), box.x(0.76f), box.y(0.18f))
    cubicTo(box.x(0.86f), box.y(0.36f), box.x(0.84f), box.y(0.78f), box.x(0.72f), box.y(0.89f))
    quadraticTo(box.x(0.50f), box.y(0.95f), box.x(0.28f), box.y(0.89f))
    cubicTo(box.x(0.16f), box.y(0.78f), box.x(0.14f), box.y(0.36f), box.x(0.24f), box.y(0.18f))
    close()
  }
  drawPath(
    pod,
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFFB3C7D4), Color(0xFFF5FBFF), Color(0xFFD0E3ED), Color(0xFF7B98AB)),
      startX = box.x(0.16f),
      endX = box.x(0.84f),
    ),
  )
  drawChromaticOutline(pod, outline, box.stroke(0.038f))

  // Glowing curved glass status screen on front
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFF0E2C3E), Color(0xFF164A61)), startY = box.y(0.26f), endY = box.y(0.58f)),
    topLeft = Offset(box.x(0.27f), box.y(0.28f)),
    size = Size(box.sx(0.46f), box.sy(0.28f)),
    cornerRadius = CornerRadius(box.unit * 0.08f, box.unit * 0.08f),
  )
  // Animated clean-water pulse sine wave on screen
  val wave = Path().apply {
    moveTo(box.x(0.31f), box.y(0.42f))
    for (i in 1..10) {
      val frac = i / 10f
      val wy = box.y(0.42f) + sin(timeSeconds * 4.2f + frac * 7f) * box.sy(0.055f)
      lineTo(box.x(0.31f + frac * 0.38f), wy)
    }
  }
  drawPath(wave, color = Color(0xFF5CF2E8), style = Stroke(width = box.stroke(0.032f), cap = StrokeCap.Round))

  // Glowing cyan halo status ring near base
  val pulse = 0.6f + 0.4f * sin(timeSeconds * 2.8f)
  drawCircle(color = Color(0xFF42F5D4).copy(alpha = pulse * 0.9f), radius = box.unit * 0.052f, center = box.pt(0.50f, 0.72f))
  drawCircle(color = Color.White, radius = box.unit * 0.022f, center = box.pt(0.50f, 0.72f))
}

// ==================== LIGHTS: CORAL GLOW & AURORA ====================

internal fun DrawScope.drawCoralGlowArt(box: ArtBox, timeSeconds: Float, lightOn: Boolean) {
  val outline = Color(0xFF4A1E2F)
  val pulse = 0.78f + 0.22f * sin(timeSeconds * 2.4f)
  if (lightOn) {
    drawOval(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFB2A6).copy(alpha = 0.70f * pulse), Color(0xFFFF6E8A).copy(alpha = 0.22f), Color.Transparent),
        center = Offset(box.cx, box.y(0.68f)),
        radius = box.width * 0.52f,
      ),
      topLeft = Offset(box.x(0.02f), box.y(0.34f)),
      size = Size(box.sx(0.96f), box.sy(0.68f)),
    )
  }
  // Curved rosy-gold lamp hood
  val hood = Path().apply {
    moveTo(box.x(0.08f), box.y(0.56f))
    cubicTo(box.x(0.14f), box.y(0.16f), box.x(0.86f), box.y(0.16f), box.x(0.92f), box.y(0.56f))
    quadraticTo(box.x(0.50f), box.y(0.68f), box.x(0.08f), box.y(0.56f))
    close()
  }
  drawPath(
    hood,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFCFC4), Color(0xFFD9727E), Color(0xFF7D344C)),
      startY = box.y(0.18f),
      endY = box.y(0.62f),
    ),
  )
  drawChromaticOutline(hood, outline, box.stroke(0.055f))
  // Glowing coral bulb bar beneath hood
  drawOval(
    color = if (lightOn) Color(0xFFFFEAE4) else Color(0xFF8C6B73),
    topLeft = Offset(box.x(0.18f), box.y(0.49f)),
    size = Size(box.sx(0.64f), box.sy(0.18f)),
  )
}

internal fun DrawScope.drawAuroraLightArt(box: ArtBox, timeSeconds: Float, lightOn: Boolean) {
  val outline = Color(0xFF1A2847)
  if (lightOn) {
    // Shimmering teal-to-violet aurora ribbon glow
    val shift = sin(timeSeconds * 1.9f) * 0.08f
    drawOval(
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color(0xFF42F5D4).copy(alpha = 0.55f),
          Color(0xFF6BA6FF).copy(alpha = 0.55f),
          Color(0xFFC26BFF).copy(alpha = 0.55f),
        ),
        startX = box.x(0.04f + shift),
        endX = box.x(0.96f + shift),
      ),
      topLeft = Offset(box.x(0.04f), box.y(0.42f)),
      size = Size(box.sx(0.92f), box.sy(0.52f)),
    )
  }
  val hood = Path().apply {
    moveTo(box.x(0.06f), box.y(0.50f))
    cubicTo(box.x(0.18f), box.y(0.16f), box.x(0.82f), box.y(0.16f), box.x(0.94f), box.y(0.50f))
    quadraticTo(box.x(0.50f), box.y(0.64f), box.x(0.06f), box.y(0.50f))
    close()
  }
  drawPath(
    hood,
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFF2B6F87), Color(0xFF7CE8E8), Color(0xFFA799FF), Color(0xFF5D3A8C)),
      startX = box.x(0.06f),
      endX = box.x(0.94f),
    ),
  )
  drawChromaticOutline(hood, outline, box.stroke(0.055f))
  if (lightOn) {
    drawOval(
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF9DFCE8), Color(0xFFFFFFFF), Color(0xFFE7C7FF)),
        startX = box.x(0.18f),
        endX = box.x(0.82f),
      ),
      topLeft = Offset(box.x(0.16f), box.y(0.47f)),
      size = Size(box.sx(0.68f), box.sy(0.16f)),
    )
  }
}

// ==================== PLANTS: ANUBIAS & BLOSSOM MOSS TREE ====================

internal fun DrawScope.drawAnubiasArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val leafDeep = if (isNight) Color(0xFF164030) else Color(0xFF1F6E43)
  val leafMid = if (isNight) Color(0xFF245E44) else Color(0xFF39A35B)
  val leafHi = if (isNight) Color(0xFF3C8262) else Color(0xFF83DE88)
  val outline = if (isNight) Color(0xFF0A241A) else Color(0xFF113D25)

  // Anchoring root stone
  val rock = Path().apply {
    moveTo(box.x(0.22f), box.y(0.88f))
    cubicTo(box.x(0.20f), box.y(0.68f), box.x(0.80f), box.y(0.68f), box.x(0.78f), box.y(0.88f))
    close()
  }
  drawPath(rock, color = if (isNight) Color(0xFF31404A) else Color(0xFF6B7B85))
  drawChromaticOutline(rock, Color(0xFF222D36), box.stroke(0.032f))

  // Broad glossy heart-shaped Anubias leaves swaying gently
  val leaves = listOf(
    Triple(0.28f, 0.44f, -0.42f),
    Triple(0.70f, 0.46f, 0.42f),
    Triple(0.40f, 0.30f, -0.18f),
    Triple(0.59f, 0.32f, 0.22f),
    Triple(0.50f, 0.20f, 0.0f),
  )
  leaves.forEachIndexed { idx, (tx, ty, lean) ->
    val sway = sin(timeSeconds * 1.4f + idx * 0.9f) * box.sx(0.025f)
    val base = box.pt(0.50f + lean * 0.16f, 0.72f)
    val tip = Offset(box.x(tx) + sway, box.y(ty))
    drawLine(leafDeep, base, tip, strokeWidth = box.stroke(0.036f), cap = StrokeCap.Round)
    val w = box.sx(0.16f)
    val h = box.sy(0.24f)
    val leaf = Path().apply {
      moveTo(tip.x, tip.y - h * 0.48f)
      cubicTo(tip.x + w, tip.y - h * 0.20f, tip.x + w * 0.85f, tip.y + h * 0.72f, tip.x, tip.y + h * 0.72f)
      cubicTo(tip.x - w * 0.85f, tip.y + h * 0.72f, tip.x - w, tip.y - h * 0.20f, tip.x, tip.y - h * 0.48f)
      close()
    }
    drawPath(leaf, brush = Brush.verticalGradient(listOf(leafHi, leafMid, leafDeep), startY = tip.y - h * 0.48f, endY = tip.y + h * 0.72f))
    drawLine(leafHi.copy(alpha = 0.65f), Offset(tip.x, tip.y - h * 0.28f), Offset(tip.x, tip.y + h * 0.56f), strokeWidth = box.stroke(0.018f))
    drawChromaticOutline(leaf, outline, box.stroke(0.028f))
  }
}

internal fun DrawScope.drawBlossomMossTreeArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val barkHi = if (isNight) Color(0xFF574036) else Color(0xFF9E6E4E)
  val barkDeep = if (isNight) Color(0xFF2B1C16) else Color(0xFF593723)
  val outline = Color(0xFF331B12)

  // Graceful curved bonsai-style trunk
  val trunk = Path().apply {
    moveTo(box.x(0.38f), box.y(0.90f))
    cubicTo(box.x(0.42f), box.y(0.70f), box.x(0.56f), box.y(0.62f), box.x(0.48f), box.y(0.42f))
    lineTo(box.x(0.56f), box.y(0.42f))
    cubicTo(box.x(0.64f), box.y(0.62f), box.x(0.56f), box.y(0.74f), box.x(0.64f), box.y(0.90f))
    close()
  }
  drawPath(trunk, brush = Brush.horizontalGradient(listOf(barkDeep, barkHi, barkDeep), startX = box.x(0.38f), endX = box.x(0.64f)))
  drawChromaticOutline(trunk, outline, box.stroke(0.032f))

  // Lush moss & cherry-blossom clouds gently bobbing
  val mossTop = if (isNight) Color(0xFF7B4B6B) else Color(0xFFFFC7D9)
  val mossMid = if (isNight) Color(0xFF593352) else Color(0xFFF58AB0)
  val mossGreen = if (isNight) Color(0xFF245242) else Color(0xFF5EC47F)
  val sway = sin(timeSeconds * 1.2f) * box.sx(0.02f)
  val puffs = listOf(
    Triple(0.30f, 0.42f, 0.22f),
    Triple(0.70f, 0.44f, 0.21f),
    Triple(0.48f, 0.26f, 0.26f),
    Triple(0.38f, 0.34f, 0.19f),
    Triple(0.62f, 0.33f, 0.19f),
  )
  puffs.forEachIndexed { idx, (nx, ny, nr) ->
    val c = Offset(box.x(nx) + sway * (if (idx == 2) 1.2f else 0.7f), box.y(ny))
    val r = box.unit * nr
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(mossTop, mossMid, if (idx % 3 == 0) mossGreen else lerp(mossMid, Color(0xFF8C3658), 0.35f)),
        center = c + Offset(-r * 0.25f, -r * 0.3f),
        radius = r * 1.4f,
      ),
      radius = r,
      center = c,
    )
    drawCircle(Color(0xFF6B2846), radius = r, center = c, style = Stroke(width = box.stroke(0.026f)))
    // Cute tiny petal highlight dots
    drawCircle(Color(0xFFFFF5F8).copy(alpha = 0.85f), radius = r * 0.16f, center = c + Offset(-r * 0.25f, -r * 0.26f))
  }
}

// ==================== DRIFTWOOD: SPIDER WOOD & HOLLOW LOG ====================

internal fun DrawScope.drawSpiderWoodArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val hi = if (isNight) Color(0xFF6B503E) else Color(0xFFD69F6E)
  val mid = if (isNight) Color(0xFF473123) else Color(0xFF9C6639)
  val deep = if (isNight) Color(0xFF261810) else Color(0xFF573318)
  val outline = Color(0xFF2E190C)

  val strokes = listOf(
    Path().apply {
      moveTo(box.x(0.42f), box.y(0.86f))
      cubicTo(box.x(0.44f), box.y(0.62f), box.x(0.28f), box.y(0.44f), box.x(0.10f), box.y(0.30f))
    } to 0.085f,
    Path().apply {
      moveTo(box.x(0.48f), box.y(0.76f))
      cubicTo(box.x(0.56f), box.y(0.56f), box.x(0.70f), box.y(0.38f), box.x(0.88f), box.y(0.22f))
    } to 0.078f,
    Path().apply {
      moveTo(box.x(0.44f), box.y(0.62f))
      cubicTo(box.x(0.38f), box.y(0.38f), box.x(0.46f), box.y(0.24f), box.x(0.38f), box.y(0.12f))
    } to 0.056f,
    Path().apply {
      moveTo(box.x(0.52f), box.y(0.66f))
      cubicTo(box.x(0.68f), box.y(0.62f), box.x(0.80f), box.y(0.70f), box.x(0.90f), box.y(0.82f))
    } to 0.062f,
    Path().apply {
      moveTo(box.x(0.40f), box.y(0.74f))
      cubicTo(box.x(0.26f), box.y(0.72f), box.x(0.18f), box.y(0.78f), box.x(0.12f), box.y(0.88f))
    } to 0.062f,
  )
  strokes.forEach { (p, w) ->
    drawPath(p, color = outline, style = Stroke(width = box.unit * (w + 0.046f), cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
  strokes.forEach { (p, w) ->
    drawPath(p, color = mid, style = Stroke(width = box.unit * w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(p, color = hi.copy(alpha = 0.55f), style = Stroke(width = box.unit * (w * 0.36f), cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
  // Small moss tuft clinging gently near branch fork
  val mossSway = sin(timeSeconds * 1.4f) * box.sx(0.01f)
  drawCircle(if (isNight) Color(0xFF1F4D36) else Color(0xFF47B368), radius = box.unit * 0.075f, center = Offset(box.x(0.46f) + mossSway, box.y(0.58f)))
  drawCircle(deep.copy(alpha = 0.25f), radius = box.unit * 0.055f, center = box.pt(0.44f, 0.80f))
}

internal fun DrawScope.drawHollowLogArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val barkHi = if (isNight) Color(0xFF6B5240) else Color(0xFFC28E61)
  val barkMid = if (isNight) Color(0xFF473326) else Color(0xFF8C5D35)
  val barkDeep = if (isNight) Color(0xFF241810) else Color(0xFF4F3017)
  val outline = Color(0xFF29170B)

  // Arched hollow log silhouette spanning tank floor
  val log = Path().apply {
    moveTo(box.x(0.08f), box.y(0.84f))
    cubicTo(box.x(0.14f), box.y(0.28f), box.x(0.86f), box.y(0.28f), box.x(0.92f), box.y(0.84f))
    quadraticTo(box.x(0.80f), box.y(0.90f), box.x(0.66f), box.y(0.84f))
    cubicTo(box.x(0.62f), box.y(0.54f), box.x(0.38f), box.y(0.54f), box.x(0.34f), box.y(0.84f))
    quadraticTo(box.x(0.20f), box.y(0.90f), box.x(0.08f), box.y(0.84f))
    close()
  }
  drawPath(log, brush = Brush.verticalGradient(listOf(barkHi, barkMid, barkDeep), startY = box.y(0.30f), endY = box.y(0.88f)))
  drawChromaticOutline(log, outline, box.stroke(0.038f))

  // Dark cozy tunnel interior arch
  val hollow = Path().apply {
    moveTo(box.x(0.34f), box.y(0.84f))
    cubicTo(box.x(0.38f), box.y(0.54f), box.x(0.62f), box.y(0.54f), box.x(0.66f), box.y(0.84f))
    close()
  }
  drawPath(hollow, color = Color(0xFF14242E).copy(alpha = 0.85f))

  // Curved bark grain lines
  drawArc(
    color = barkDeep.copy(alpha = 0.45f),
    startAngle = 200f,
    sweepAngle = 140f,
    useCenter = false,
    topLeft = Offset(box.x(0.18f), box.y(0.40f)),
    size = Size(box.sx(0.64f), box.sy(0.38f)),
    style = Stroke(width = box.stroke(0.025f), cap = StrokeCap.Round),
  )

  // Velvet moss cushions sprouting on the top ridge
  val moss = if (isNight) Color(0xFF1F543D) else Color(0xFF53C476)
  val sway = sin(timeSeconds * 1.3f) * box.sx(0.01f)
  listOf(0.30f to 0.40f, 0.44f to 0.34f, 0.58f to 0.36f, 0.70f to 0.42f).forEachIndexed { idx, (nx, ny) ->
    drawCircle(moss, radius = box.unit * (0.085f + (idx % 2) * 0.02f), center = Offset(box.x(nx) + sway, box.y(ny)))
    drawCircle(Color(0xFF164A2B), radius = box.unit * (0.085f + (idx % 2) * 0.02f), center = Offset(box.x(nx) + sway, box.y(ny)), style = Stroke(width = box.stroke(0.02f)))
  }
}

// ==================== ROCKS: DRAGON STONE & AMETHYST GEODE ====================

internal fun DrawScope.drawDragonStoneArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val hi = if (isNight) Color(0xFF6B5B4A) else Color(0xFFC9A682)
  val mid = if (isNight) Color(0xFF473B2E) else Color(0xFF8C6B4B)
  val deep = if (isNight) Color(0xFF241D16) else Color(0xFF4D3624)
  val outline = Color(0xFF2B1E14)

  // Sweeping jagged-yet-smooth dragon peak
  val spire = Path().apply {
    moveTo(box.x(0.10f), box.y(0.86f))
    cubicTo(box.x(0.16f), box.y(0.56f), box.x(0.28f), box.y(0.32f), box.x(0.46f), box.y(0.14f))
    cubicTo(box.x(0.58f), box.y(0.28f), box.x(0.64f), box.y(0.42f), box.x(0.76f), box.y(0.34f))
    cubicTo(box.x(0.86f), box.y(0.48f), box.x(0.92f), box.y(0.68f), box.x(0.90f), box.y(0.86f))
    quadraticTo(box.x(0.50f), box.y(0.94f), box.x(0.10f), box.y(0.86f))
    close()
  }
  drawPath(spire, brush = Brush.linearGradient(listOf(hi, mid, deep), start = box.pt(0.2f, 0.14f), end = box.pt(0.88f, 0.88f)))
  drawChromaticOutline(spire, outline, box.stroke(0.036f))

  // Sculpted dragon-scale erosion dimples
  val dimples = listOf(
    Offset(0.34f, 0.50f), Offset(0.48f, 0.42f), Offset(0.58f, 0.58f),
    Offset(0.42f, 0.68f), Offset(0.74f, 0.62f), Offset(0.26f, 0.72f),
  )
  dimples.forEachIndexed { idx, p ->
    val w = box.sx(0.10f + (idx % 2) * 0.03f)
    val h = box.sy(0.07f)
    drawOval(deep.copy(alpha = 0.72f), topLeft = Offset(box.x(p.x) - w / 2f, box.y(p.y) - h / 2f), size = Size(w, h))
  }
  // Tiny subtle moss accent
  val moss = if (isNight) Color(0xFF21573D) else Color(0xFF4BB86C)
  val sway = sin(timeSeconds * 1.1f) * box.sx(0.01f)
  drawOval(moss, topLeft = Offset(box.x(0.44f) + sway, box.y(0.30f)), size = Size(box.sx(0.14f), box.sy(0.08f)))
}

internal fun DrawScope.drawAmethystGeodeArt(box: ArtBox, timeSeconds: Float, isNight: Boolean) {
  val shellHi = if (isNight) Color(0xFF56586B) else Color(0xFF9EA0B0)
  val shellDeep = if (isNight) Color(0xFF262836) else Color(0xFF4E5066)
  val outline = Color(0xFF26183B)

  // Rounded outer geode rock cradle
  val outer = Path().apply {
    moveTo(box.x(0.10f), box.y(0.76f))
    cubicTo(box.x(0.06f), box.y(0.36f), box.x(0.34f), box.y(0.10f), box.x(0.68f), box.y(0.18f))
    cubicTo(box.x(0.94f), box.y(0.26f), box.x(0.96f), box.y(0.74f), box.x(0.78f), box.y(0.88f))
    quadraticTo(box.x(0.40f), box.y(0.96f), box.x(0.10f), box.y(0.76f))
    close()
  }
  drawPath(outer, brush = Brush.verticalGradient(listOf(shellHi, shellDeep), startY = box.y(0.14f), endY = box.y(0.92f)))
  drawChromaticOutline(outer, outline, box.stroke(0.036f))

  // Glowing purple crystalline cavity inside
  val cavity = Path().apply {
    moveTo(box.x(0.22f), box.y(0.70f))
    cubicTo(box.x(0.18f), box.y(0.38f), box.x(0.40f), box.y(0.22f), box.x(0.64f), box.y(0.28f))
    cubicTo(box.x(0.84f), box.y(0.34f), box.x(0.84f), box.y(0.70f), box.x(0.66f), box.y(0.80f))
    quadraticTo(box.x(0.40f), box.y(0.86f), box.x(0.22f), box.y(0.70f))
    close()
  }
  drawPath(
    cavity,
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF471A75), Color(0xFF280D47)),
      center = box.pt(0.50f, 0.56f),
      radius = box.unit * 0.42f,
    ),
  )

  // Pointed glossy amethyst crystal facets sprouting inside the cavity
  val crystals = listOf(
    Triple(0.36f, 0.68f, 0.34f to 0.42f),
    Triple(0.50f, 0.72f, 0.50f to 0.30f),
    Triple(0.64f, 0.68f, 0.66f to 0.40f),
    Triple(0.42f, 0.74f, 0.44f to 0.50f),
    Triple(0.58f, 0.74f, 0.56f to 0.48f),
  )
  crystals.forEachIndexed { idx, (bx, by, tip) ->
    val w = box.sx(0.10f)
    val cPath = Path().apply {
      moveTo(box.x(bx) - w * 0.6f, box.y(by))
      lineTo(box.x(tip.first), box.y(tip.second))
      lineTo(box.x(bx) + w * 0.6f, box.y(by))
      close()
    }
    val hi = if (isNight) Color(0xFFDFB8FF) else Color(0xFFF3DBFF)
    val mid = if (isNight) Color(0xFF9F5CE6) else Color(0xFFB566FF)
    val deep = if (isNight) Color(0xFF561D96) else Color(0xFF6B28B8)
    drawPath(cPath, brush = Brush.linearGradient(listOf(hi, mid, deep), start = box.pt(tip.first, tip.second), end = box.pt(bx, by)))
    drawChromaticOutline(cPath, outline, box.stroke(0.022f))
  }
  val sp = 0.55f + 0.45f * sin(timeSeconds * 3.2f)
  drawStarSparkle(box.pt(0.50f, 0.32f), box.unit * 0.12f * sp, Color(0xFFFFFAFF), alpha = 0.92f)
}

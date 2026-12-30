package com.example.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared vector-art foundation for Tanktopia items.
 * Matches the Guppy & fish aesthetic: smooth Bezier curves, soft chromatic outlines,
 * multi-stop gradients, crescent specular highlights, and gentle ambient motion.
 *
 * Sample batch IDs live here so tank, shop, and preview share ONE drawing per item.
 */
object SampleArtRegistry {
  val BACKDROP_IDS: Set<String> = setOf(
    "blue_lagoon",
    "gravel_garden",
    "coral_reef",
    "sunken_ship",
    "moonlit_pond",
    "atlantis_ruins",
  )

  val SAMPLE_ITEM_IDS: Set<String> = BACKDROP_IDS + setOf(
    // Sands
    "sand_white", "sand_black", "pink_coral_sand", "golden_sand",
    // Plants
    "plant_java_moss", "plant_amazon_sword", "plant_red_lotus", "anubias", "blossom_moss_tree",
    // Driftwood
    "wood_small_branch", "wood_twisted_root", "wood_bonsai", "spider_wood", "hollow_log",
    // Rocks
    "rock_river_pebbles", "rock_slate_stack", "rock_crystal_cave", "dragon_stone", "amethyst_geode",
    // Oxygen
    "air_stone", "bubble_bar", "turbo_pump", "coral_bubbler", "clam_bubbler",
    // Filters
    "sponge_filter", "hangon_filter", "canister_filter", "wet_dry_filter", "smart_filter",
    // Lights
    "led_strip", "sunlight_lamp", "moonlight_lamp", "coral_glow", "aurora",
    // Foods & Medicine
    "pellets", "flakes", "brine_shrimp", "bloodworms", "gourmet_mix", "daphnia", "royal_feast", "medicine",
  )

  fun hasVectorArt(itemId: String?): Boolean = itemId != null && itemId in SAMPLE_ITEM_IDS

  fun isBackdrop(itemId: String?): Boolean = itemId != null && itemId in BACKDROP_IDS

  /**
   * Natural width / height aspect ratio so every item stays proportionally balanced
   * across shop thumbnails, previews, and tank placement.
   */
  fun aspectRatio(itemId: String): Float = when (itemId) {
    "blue_lagoon", "gravel_garden", "coral_reef", "sunken_ship", "moonlit_pond", "atlantis_ruins" -> 16f / 9f
    "sand_white", "sand_black", "pink_coral_sand", "golden_sand" -> 1.8f
    "plant_java_moss" -> 1.32f
    "plant_amazon_sword" -> 1.05f
    "plant_red_lotus" -> 1.08f
    "anubias" -> 1.18f
    "blossom_moss_tree" -> 1.12f
    "wood_small_branch" -> 1.48f
    "wood_twisted_root" -> 1.25f
    "wood_bonsai" -> 1.25f
    "spider_wood" -> 1.36f
    "hollow_log" -> 1.52f
    "rock_river_pebbles" -> 1.45f
    "rock_slate_stack" -> 1.38f
    "rock_crystal_cave" -> 1.32f
    "dragon_stone" -> 1.22f
    "amethyst_geode" -> 1.18f
    "air_stone" -> 1.20f
    "bubble_bar" -> 2.05f
    "turbo_pump" -> 1.12f
    "coral_bubbler" -> 1.12f
    "clam_bubbler" -> 1.28f
    "sponge_filter" -> 0.88f
    "hangon_filter" -> 1.0f
    "canister_filter" -> 0.88f
    "wet_dry_filter" -> 0.90f
    "smart_filter" -> 0.88f
    "led_strip" -> 2.35f
    "sunlight_lamp" -> 2.15f
    "moonlight_lamp" -> 2.15f
    "coral_glow" -> 2.15f
    "aurora" -> 2.25f
    "pellets" -> 1.20f
    "flakes" -> 1.22f
    "brine_shrimp" -> 1.28f
    "bloodworms" -> 1.22f
    "gourmet_mix" -> 1.20f
    "daphnia" -> 1.22f
    "royal_feast" -> 1.20f
    "medicine" -> 0.85f
    else -> 1f
  }
}

/** Smooth normalized coordinate mapper into a DrawScope Rect. */
internal class ArtBox(
  val left: Float,
  val top: Float,
  val width: Float,
  val height: Float,
) {
  val right: Float get() = left + width
  val bottom: Float get() = top + height
  val cx: Float get() = left + width * 0.5f
  val cy: Float get() = top + height * 0.5f
  val unit: Float get() = minOf(width, height)

  fun x(nx: Float): Float = left + nx * width
  fun y(ny: Float): Float = top + ny * height
  fun pt(nx: Float, ny: Float): Offset = Offset(x(nx), y(ny))
  fun sx(nw: Float): Float = nw * width
  fun sy(nh: Float): Float = nh * height
  fun stroke(frac: Float): Float = (frac * unit).coerceAtLeast(1.1f)
}

internal fun fitCenteredBox(
  containerW: Float,
  containerH: Float,
  aspect: Float,
  paddingFraction: Float = 0.06f,
): ArtBox {
  val padX = containerW * paddingFraction
  val padY = containerH * paddingFraction
  val availW = (containerW - padX * 2f).coerceAtLeast(1f)
  val availH = (containerH - padY * 2f).coerceAtLeast(1f)
  val w: Float
  val h: Float
  if (availW / availH > aspect) {
    h = availH
    w = h * aspect
  } else {
    w = availW
    h = w / aspect
  }
  return ArtBox(
    left = (containerW - w) * 0.5f,
    top = (containerH - h) * 0.5f,
    width = w,
    height = h,
  )
}

internal fun DrawScope.drawChromaticOutline(
  path: Path,
  color: Color,
  width: Float,
) {
  drawPath(
    path = path,
    color = color,
    style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
}

internal fun DrawScope.drawStarSparkle(
  center: Offset,
  radius: Float,
  color: Color,
  alpha: Float = 1f,
) {
  val inner = radius * 0.28f
  val star = Path().apply {
    moveTo(center.x, center.y - radius)
    quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
    quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
    quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
    quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
    close()
  }
  drawPath(star, color = color.copy(alpha = alpha))
}

internal fun DrawScope.drawGlossBubble(
  center: Offset,
  radius: Float,
  alpha: Float = 0.85f,
) {
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFEFFFFF).copy(alpha = alpha * 0.22f), Color(0xFF7BE8F5).copy(alpha = alpha * 0.55f)),
      center = center + Offset(-radius * 0.2f, -radius * 0.2f),
      radius = radius * 1.1f,
    ),
    radius = radius,
    center = center,
  )
  drawCircle(
    color = Color(0xFF1A5B73).copy(alpha = alpha * 0.42f),
    radius = radius,
    center = center,
    style = Stroke(width = (radius * 0.16f).coerceAtLeast(0.8f)),
  )
  drawCircle(
    color = Color.White.copy(alpha = alpha * 0.95f),
    radius = (radius * 0.27f).coerceAtLeast(0.7f),
    center = center + Offset(-radius * 0.34f, -radius * 0.34f),
  )
}

/** Shared full-scene layered backdrop renderer for tank, preview, and shop cards. */
fun DrawScope.drawBackdropById(
  backdropId: String,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean,
) {
  when (backdropId) {
    "blue_lagoon" -> drawBlueLagoonScene(left, top, width, height, timeSeconds, isNight)
    "gravel_garden" -> drawGravelGardenScene(left, top, width, height, timeSeconds, isNight)
    "coral_reef" -> drawCoralReefScene(left, top, width, height, timeSeconds, isNight)
    "sunken_ship" -> drawSunkenShipScene(left, top, width, height, timeSeconds, isNight)
    "moonlit_pond" -> drawMoonlitPondScene(left, top, width, height, timeSeconds, isNight)
    "atlantis_ruins" -> drawAtlantisRuinsScene(left, top, width, height, timeSeconds, isNight)
  }
}

/** Unified dispatcher for ALL shop/tank item artwork (single drawing source per item). */
fun DrawScope.drawSampleItemInRect(
  itemId: String,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  timeSeconds: Float,
  isNight: Boolean = false,
  lightOn: Boolean = true,
) {
  val box = ArtBox(left, top, width, height)
  when (itemId) {
    // Backdrops
    "blue_lagoon", "gravel_garden", "coral_reef", "sunken_ship", "moonlit_pond", "atlantis_ruins" ->
      drawBackdropById(itemId, left, top, width, height, timeSeconds, isNight)
    // Sands
    "sand_white" -> drawWhiteSandCardArt(box, timeSeconds)
    "sand_black" -> drawBlackSandCardArt(box, timeSeconds)
    "pink_coral_sand" -> drawPinkCoralSandCardArt(box, timeSeconds)
    "golden_sand" -> drawGoldenSandCardArt(box, timeSeconds)
    // Plants
    "plant_java_moss" -> drawJavaMossArt(box, timeSeconds, isNight)
    "plant_amazon_sword" -> drawAmazonSwordArt(box, timeSeconds, isNight)
    "plant_red_lotus" -> drawRedLotusArt(box, timeSeconds, isNight)
    "anubias" -> drawAnubiasArt(box, timeSeconds, isNight)
    "blossom_moss_tree" -> drawBlossomMossTreeArt(box, timeSeconds, isNight)
    // Driftwood
    "wood_small_branch" -> drawSmallBranchArt(box, timeSeconds, isNight)
    "wood_twisted_root" -> drawTwistedRootArt(box, timeSeconds, isNight)
    "wood_bonsai" -> drawBonsaiArt(box, timeSeconds, isNight)
    "spider_wood" -> drawSpiderWoodArt(box, timeSeconds, isNight)
    "hollow_log" -> drawHollowLogArt(box, timeSeconds, isNight)
    // Rocks
    "rock_river_pebbles" -> drawRiverPebblesArt(box, timeSeconds, isNight)
    "rock_slate_stack" -> drawSlateStackArt(box, timeSeconds, isNight)
    "rock_crystal_cave" -> drawCrystalCaveArt(box, timeSeconds, isNight)
    "dragon_stone" -> drawDragonStoneArt(box, timeSeconds, isNight)
    "amethyst_geode" -> drawAmethystGeodeArt(box, timeSeconds, isNight)
    // Oxygen
    "air_stone" -> drawAirStoneArt(box, timeSeconds)
    "bubble_bar" -> drawBubbleBarArt(box, timeSeconds)
    "turbo_pump" -> drawTurboPumpArt(box, timeSeconds)
    "coral_bubbler" -> drawCoralBubblerArt(box, timeSeconds)
    "clam_bubbler" -> drawClamBubblerArt(box, timeSeconds)
    // Filters
    "sponge_filter" -> drawSpongeFilterArt(box, timeSeconds)
    "hangon_filter" -> drawHangOnFilterArt(box, timeSeconds)
    "canister_filter" -> drawCanisterFilterArt(box, timeSeconds)
    "wet_dry_filter" -> drawWetDryFilterArt(box, timeSeconds)
    "smart_filter" -> drawSmartFilterArt(box, timeSeconds)
    // Lights
    "led_strip" -> drawLedStripArt(box, timeSeconds, lightOn)
    "sunlight_lamp" -> drawSunlightLampArt(box, timeSeconds, lightOn)
    "moonlight_lamp" -> drawMoonlightLampArt(box, timeSeconds, lightOn)
    "coral_glow" -> drawCoralGlowArt(box, timeSeconds, lightOn)
    "aurora" -> drawAuroraLightArt(box, timeSeconds, lightOn)
    // Foods
    "pellets" -> drawPelletsArt(box, timeSeconds)
    "flakes" -> drawFlakesArt(box, timeSeconds)
    "brine_shrimp" -> drawBrineShrimpArt(box, timeSeconds)
    "bloodworms" -> drawBloodwormsArt(box, timeSeconds)
    "gourmet_mix" -> drawGourmetMixArt(box, timeSeconds)
    "daphnia" -> drawDaphniaArt(box, timeSeconds)
    "royal_feast" -> drawRoyalFeastArt(box, timeSeconds)
    "medicine" -> drawMedicineArt(box, timeSeconds)
  }
}

/**
 * Centered, proportional Compose Canvas for any shop item inside the Shop or previews.
 */
@Composable
fun SampleItemArtCanvas(
  itemId: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  animate: Boolean = true,
) {
  val timeSeconds = if (animate) {
    val inf = rememberInfiniteTransition(label = "item_art_$itemId")
    val t by inf.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
      label = "item_art_t",
    )
    t
  } else {
    0.8f
  }

  val semMod = if (contentDescription != null) {
    modifier.semantics { this.contentDescription = contentDescription }
  } else {
    modifier
  }

  Canvas(modifier = semMod.fillMaxSize()) {
    val isBackdrop = SampleArtRegistry.isBackdrop(itemId)
    val aspect = SampleArtRegistry.aspectRatio(itemId)
    val box = fitCenteredBox(
      containerW = size.width,
      containerH = size.height,
      aspect = aspect,
      paddingFraction = if (isBackdrop) 0.02f else 0.05f,
    )
    if (isBackdrop) {
      val clip = Path().apply {
        addRoundRect(
          androidx.compose.ui.geometry.RoundRect(
            rect = Rect(box.left, box.top, box.right, box.bottom),
            radiusX = box.unit * 0.14f,
            radiusY = box.unit * 0.14f,
          ),
        )
      }
      clipPath(clip) {
        drawBackdropById(itemId, box.left, box.top, box.width, box.height, timeSeconds, isNight = false)
      }
      drawChromaticOutline(clip, Color(0xFF164A5E), width = (box.unit * 0.032f).coerceAtLeast(1.2f))
    } else {
      drawSampleItemInRect(
        itemId = itemId,
        left = box.left,
        top = box.top,
        width = box.width,
        height = box.height,
        timeSeconds = timeSeconds,
      )
    }
  }
}

// ==================== COIN (SINGLE SHARED DRAWING) ====================

/**
 * Glossy beveled golden fish coin — shared between Shop, ShellCoinBadge, Reward Toast & Level Up.
 */
fun DrawScope.drawCoinArt(
  center: Offset,
  radius: Float,
  timeSeconds: Float = 0f,
) {
  val outlineColor = Color(0xFF6B3D0A)
  val rimDark = Color(0xFFC97B12)
  val rimMid = Color(0xFFF5B22A)
  val faceLight = Color(0xFFFFF3A3)
  val faceMid = Color(0xFFFFD147)
  val faceDeep = Color(0xFFE09119)

  // Slight tilted 3D edge offset underneath
  drawCircle(color = rimDark, radius = radius, center = center + Offset(0f, radius * 0.09f))
  drawCircle(
    color = outlineColor,
    radius = radius,
    center = center + Offset(0f, radius * 0.09f),
    style = Stroke(width = (radius * 0.15f).coerceAtLeast(0.9f)),
  )

  // Outer golden bevel
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFE98A), rimMid, rimDark),
      center = center + Offset(-radius * 0.28f, -radius * 0.30f),
      radius = radius * 1.45f,
    ),
    radius = radius,
    center = center,
  )

  // Recessed sunny coin face
  val innerR = radius * 0.78f
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(faceLight, faceMid, faceDeep),
      center = center + Offset(-innerR * 0.26f, -innerR * 0.28f),
      radius = innerR * 1.38f,
    ),
    radius = innerR,
    center = center,
  )
  drawCircle(
    color = Color(0xFFA6600B).copy(alpha = 0.55f),
    radius = innerR,
    center = center,
    style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.7f)),
  )

  // Embossed tiny swimming fish silhouette inside coin face (echoing the Guppy!)
  val fx = center.x
  val fy = center.y
  val emboss = Color(0xFFB86A0B).copy(alpha = 0.72f)
  val embossHi = Color(0xFFFFF8CA).copy(alpha = 0.65f)
  val fishBody = Path().apply {
    moveTo(fx - innerR * 0.18f, fy + innerR * 0.02f)
    cubicTo(fx - innerR * 0.05f, fy - innerR * 0.34f, fx + innerR * 0.38f, fy - innerR * 0.28f, fx + innerR * 0.46f, fy + innerR * 0.02f)
    cubicTo(fx + innerR * 0.38f, fy + innerR * 0.32f, fx - innerR * 0.05f, fy + innerR * 0.38f, fx - innerR * 0.18f, fy + innerR * 0.02f)
    close()
  }
  val fishTail = Path().apply {
    moveTo(fx - innerR * 0.12f, fy + innerR * 0.02f)
    quadraticTo(fx - innerR * 0.36f, fy - innerR * 0.28f, fx - innerR * 0.48f, fy - innerR * 0.22f)
    quadraticTo(fx - innerR * 0.36f, fy + innerR * 0.02f, fx - innerR * 0.48f, fy + innerR * 0.26f)
    quadraticTo(fx - innerR * 0.36f, fy + innerR * 0.30f, fx - innerR * 0.12f, fy + innerR * 0.02f)
    close()
  }
  withTransform({ translate(left = 0f, top = -radius * 0.04f) }) {
    drawPath(fishTail, color = embossHi)
    drawPath(fishBody, color = embossHi)
  }
  drawPath(fishTail, color = emboss)
  drawPath(fishBody, color = emboss)

  // Crescent specular gleam sweeping subtly
  val gleamAlpha = (0.58f + 0.22f * sin(timeSeconds * 1.6f)).coerceIn(0.38f, 0.85f)
  val gleam = Path().apply {
    addArc(
      oval = Rect(center - Offset(radius * 0.68f, radius * 0.68f), Size(radius * 1.36f, radius * 1.36f)),
      startAngleDegrees = 205f,
      sweepAngleDegrees = 68f,
    )
  }
  drawPath(
    gleam,
    color = Color.White.copy(alpha = gleamAlpha),
    style = Stroke(width = (radius * 0.14f).coerceAtLeast(1f), cap = StrokeCap.Round),
  )

  // Soft outer chromatic outline
  drawCircle(
    color = outlineColor,
    radius = radius,
    center = center,
    style = Stroke(width = (radius * 0.15f).coerceAtLeast(0.9f)),
  )

  // Delicate sparkle glint at upper-right rim
  val glint = 0.55f + 0.45f * sin(timeSeconds * 2.4f)
  if (radius >= 8f) {
    drawStarSparkle(
      center = center + Offset(radius * 0.58f, -radius * 0.58f),
      radius = radius * 0.30f * (0.75f + 0.25f * glint),
      color = Color(0xFFFFFEF0),
      alpha = 0.72f + 0.26f * glint,
    )
  }
}

@Composable
fun CoinArt(
  modifier: Modifier = Modifier,
  animate: Boolean = false,
) {
  val phase = if (animate) {
    val inf = rememberInfiniteTransition(label = "coin_gleam")
    val p by inf.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
      label = "coin_gleam_p",
    )
    p
  } else {
    0.5f
  }
  Canvas(modifier = modifier) {
    val r = minOf(size.width, size.height) * 0.43f
    drawCoinArt(center = center, radius = r, timeSeconds = phase)
  }
}

// ==================== LUCKY POOP (SINGLE SHARED DRAWING) ====================

/**
 * Adorable glossy golden swirl Lucky Poop with soft shadow, chromatic bronze outline,
 * twin crescent highlights, and orbiting twinkling sparkles.
 */
fun DrawScope.drawLuckyPoopArt(
  centerX: Float,
  bottomY: Float,
  scaleSize: Float,
  timeSeconds: Float,
) {
  val s = scaleSize
  val outline = Color(0xFF5C3508)
  val hiGold = Color(0xFFFFF5AD)
  val midGold = Color(0xFFFFCC3D)
  val deepGold = Color(0xFFD68914)
  val shadowGold = Color(0xFFA85E09)

  val bob = sin(timeSeconds * 2.8f) * s * 0.025f
  val baseY = bottomY + bob

  // Soft warm ground halo & shadow
  drawOval(
    color = Color(0xFFFFD84D).copy(alpha = (0.28f + 0.16f * sin(timeSeconds * 4f)).coerceIn(0.16f, 0.48f)),
    topLeft = Offset(centerX - s * 0.62f, baseY - s * 0.42f),
    size = Size(s * 1.24f, s * 0.60f),
  )
  drawOval(
    color = Color(0xFF2B1B05).copy(alpha = 0.28f),
    topLeft = Offset(centerX - s * 0.44f, bottomY - s * 0.06f),
    size = Size(s * 0.88f, s * 0.16f),
  )

  fun drawSwirlTier(tierPath: Path, yTop: Float, yBot: Float) {
    drawPath(
      path = tierPath,
      brush = Brush.verticalGradient(
        colors = listOf(hiGold, midGold, deepGold, shadowGold),
        startY = yTop,
        endY = yBot,
      ),
    )
    drawChromaticOutline(tierPath, outline, width = (s * 0.048f).coerceAtLeast(1.3f))
  }

  // Bottom lush rounded coil
  val bot = Path().apply {
    moveTo(centerX - s * 0.40f, baseY - s * 0.05f)
    cubicTo(centerX - s * 0.48f, baseY - s * 0.24f, centerX - s * 0.28f, baseY - s * 0.34f, centerX, baseY - s * 0.34f)
    cubicTo(centerX + s * 0.28f, baseY - s * 0.34f, centerX + s * 0.48f, baseY - s * 0.24f, centerX + s * 0.40f, baseY - s * 0.05f)
    quadraticTo(centerX, baseY + s * 0.06f, centerX - s * 0.40f, baseY - s * 0.05f)
    close()
  }
  drawSwirlTier(bot, baseY - s * 0.34f, baseY + s * 0.04f)

  // Middle plump coil
  val mid = Path().apply {
    moveTo(centerX - s * 0.29f, baseY - s * 0.25f)
    cubicTo(centerX - s * 0.35f, baseY - s * 0.44f, centerX - s * 0.18f, baseY - s * 0.54f, centerX, baseY - s * 0.54f)
    cubicTo(centerX + s * 0.18f, baseY - s * 0.54f, centerX + s * 0.35f, baseY - s * 0.44f, centerX + s * 0.29f, baseY - s * 0.25f)
    quadraticTo(centerX, baseY - s * 0.17f, centerX - s * 0.29f, baseY - s * 0.25f)
    close()
  }
  drawSwirlTier(mid, baseY - s * 0.54f, baseY - s * 0.18f)

  // Top charming curled tip
  val topSwirl = Path().apply {
    moveTo(centerX - s * 0.17f, baseY - s * 0.45f)
    cubicTo(centerX - s * 0.19f, baseY - s * 0.62f, centerX - s * 0.04f, baseY - s * 0.69f, centerX + s * 0.04f, baseY - s * 0.80f)
    cubicTo(centerX + s * 0.12f, baseY - s * 0.69f, centerX + s * 0.20f, baseY - s * 0.59f, centerX + s * 0.17f, baseY - s * 0.45f)
    quadraticTo(centerX, baseY - s * 0.39f, centerX - s * 0.17f, baseY - s * 0.45f)
    close()
  }
  drawSwirlTier(topSwirl, baseY - s * 0.80f, baseY - s * 0.40f)

  // Glossy curved highlights echoing fish specular spots
  drawOval(
    color = Color(0xFFFFFEF0).copy(alpha = 0.88f),
    topLeft = Offset(centerX - s * 0.26f, baseY - s * 0.27f),
    size = Size(s * 0.18f, s * 0.09f),
  )
  drawOval(
    color = Color(0xFFFFFEF0).copy(alpha = 0.88f),
    topLeft = Offset(centerX - s * 0.17f, baseY - s * 0.48f),
    size = Size(s * 0.13f, s * 0.08f),
  )
  drawCircle(
    color = Color.White.copy(alpha = 0.92f),
    radius = s * 0.042f,
    center = Offset(centerX - s * 0.03f, baseY - s * 0.64f),
  )

  // Twinkling orbiting sparkles
  val sp1 = 0.5f + 0.5f * sin(timeSeconds * 4.2f)
  val sp2 = 0.5f + 0.5f * cos(timeSeconds * 3.4f + 1.1f)
  drawStarSparkle(
    center = Offset(centerX + s * 0.34f, baseY - s * 0.68f + sin(timeSeconds * 2.5f) * s * 0.03f),
    radius = s * 0.16f * (0.65f + 0.35f * sp1),
    color = Color(0xFFFFFEF2),
    alpha = 0.65f + 0.35f * sp1,
  )
  drawStarSparkle(
    center = Offset(centerX - s * 0.40f, baseY - s * 0.48f + cos(timeSeconds * 2.1f) * s * 0.03f),
    radius = s * 0.12f * (0.65f + 0.35f * sp2),
    color = Color(0xFFFFE98A),
    alpha = 0.6f + 0.4f * sp2,
  )
}

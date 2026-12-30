package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.game.FactBottleState
import com.example.game.FishReaction
import com.example.game.GameConfig
import com.example.game.LuckyPoopItem
import com.example.game.TankEffectEvent
import com.example.game.TankLightingPalette
import com.example.game.data.FishEntity
import com.example.game.sprites.FishSprites
import com.example.ui.art.SampleArtRegistry
import com.example.ui.art.drawBackdropById
import com.example.ui.art.drawBlackSandTankBed
import com.example.ui.art.drawFallingFoodParticle
import com.example.ui.art.drawGoldenSandTankBed
import com.example.ui.art.drawLuckyPoopArt
import com.example.ui.art.drawMessageBottleArt
import com.example.ui.art.drawPinkCoralSandTankBed
import com.example.ui.art.drawReactionBubble
import com.example.ui.art.drawSampleItemInRect
import com.example.ui.art.drawStarSparkle
import com.example.ui.art.drawWhiteSandTankBed
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Individual placeable plant/driftwood/rock piece rendered in the tank. */
data class PlacedDecorItem(
  val instanceId: Long,
  val itemId: String,
  val category: GameConfig.ShopCategory,
  val posX: Float,
  val isPreview: Boolean = false,
)

/** Resolved visual items displayed in the tank (merges equipped items with optional preview override). */
data class TankVisualLoadout(
  val backdropId: String? = null,
  val oxygenId: String? = null,
  val filterId: String? = null,
  val lightId: String? = null,
  val sandId: String? = null,
  val placedDecor: List<PlacedDecorItem> = emptyList(),
  val isPreviewMode: Boolean = false,
)

private class SwimmingFishState(
  val fishId: Long,
  val speciesId: String,
  var colorVariant: Int = 0,
  var name: String,
  var x: Float,
  var y: Float,
  var targetX: Float,
  var targetY: Float,
  var speed: Float,
  var facingRight: Boolean,
  var turnScaleX: Float = 1f,
  var tiltDegrees: Float = 0f,
  var bobSeed: Float,
  var pauseTimer: Float = 0f,
  var frameOffsetMs: Long = 0L,
  var hidingBehindDecor: Boolean = false,
  var tapInterestTimer: Float = 0f,
  var reaction: FishReaction? = null,
  var reactionTimer: Float = 0f,
)

private class TapRipple(
  val x: Float,
  val y: Float,
  var age: Float = 0f,
  val maxAge: Float = 0.72f,
)

private class BubbleParticle(
  var x: Float,
  var y: Float,
  var speedY: Float,
  var swaySeed: Float,
  var radius: Float,
  val fromOxygen: Boolean = false,
)

private class EffectParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var life: Float,
  var maxLife: Float,
  val kind: Kind,
  val foodId: String = GameConfig.FOOD_PELLETS_ID,
  val seed: Int = 0,
  var eaten: Boolean = false,
) {
  enum class Kind { PELLET, SPARKLE, HEART }
}

private class DirtSpeck(
  val x: Float,
  val y: Float,
  val threshold: Float,
  val size: Float,
)

private data class SwayPlantDef(
  val baseX: Float,
  val height: Float,
  val width: Float,
  val phase: Float,
  val colorHex: Long,
  val bladeCount: Int,
)

private val AMBIENT_PLANTS = listOf(
  SwayPlantDef(36f, 88f, 9f, 0.2f, 0xFF1F7A6A, 3),
  SwayPlantDef(72f, 66f, 7f, 1.1f, 0xFF2B9678, 2),
  SwayPlantDef(568f, 72f, 8f, 2.0f, 0xFF268773, 2),
  SwayPlantDef(606f, 96f, 9f, 0.7f, 0xFF1A6E62, 3),
)

@Composable
fun TankCanvas(
  fishList: List<FishEntity>,
  loadout: TankVisualLoadout,
  luckyPoops: List<LuckyPoopItem>,
  cleanliness: Double,
  isSick: Boolean,
  fishMoods: Map<Long, Double> = emptyMap(),
  lightEffectivelyOn: Boolean,
  lighting: TankLightingPalette,
  showFishLabels: Boolean,
  effectsFlow: SharedFlow<TankEffectEvent>,
  onFishTapped: (FishEntity) -> Unit,
  onWaterTapped: () -> Unit = {},
  onLuckyPoopTapped: (Long) -> Unit,
  onDecorDragged: (instanceId: Long, newPosX: Float) -> Unit,
  contentDescriptionText: String,
  modifier: Modifier = Modifier,
  topOverlayBottomPx: Float = 0f,
  coinBadgeBottomPx: Float = 0f,
  rightInsetPx: Float = 0f,
  blockedLeftRectPx: Rect? = null,
  oxygenPosX: Float = GameConfig.DEFAULT_OXYGEN_POS_X,
  onOxygenDragged: (newPosX: Float) -> Unit = {},
  activeFactBottle: FactBottleState? = null,
  onFactBottleTapped: () -> Unit = {},
  onFactBottleExpired: () -> Unit = {},
  isAllDead: Boolean = false,
  fishGrowthScales: Map<Long, Float> = emptyMap(),
  sickFishIds: Set<Long> = emptySet(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val densityPx = LocalDensity.current.density
  val currentFishList by rememberUpdatedState(fishList)
  val currentFishMoods by rememberUpdatedState(fishMoods)
  val currentLuckyPoops by rememberUpdatedState(luckyPoops)
  val currentOnFishTapped by rememberUpdatedState(onFishTapped)
  val currentOnWaterTapped by rememberUpdatedState(onWaterTapped)
  val currentOnLuckyPoopTapped by rememberUpdatedState(onLuckyPoopTapped)
  val currentOnDecorDragged by rememberUpdatedState(onDecorDragged)
  val currentIsSick by rememberUpdatedState(isSick)
  val currentIsAllDead by rememberUpdatedState(isAllDead)
  val currentGrowthScales by rememberUpdatedState(fishGrowthScales)
  val currentSickFishIds by rememberUpdatedState(sickFishIds)
  val currentLoadout by rememberUpdatedState(loadout)
  val currentShowLabels by rememberUpdatedState(showFishLabels)
  val currentTopOverlayBottomPx by rememberUpdatedState(topOverlayBottomPx)
  val currentCoinBadgeBottomPx by rememberUpdatedState(coinBadgeBottomPx)
  val currentRightInsetPx by rememberUpdatedState(rightInsetPx)
  val currentBlockedLeftPx by rememberUpdatedState(blockedLeftRectPx)
  val currentOxygenPosX by rememberUpdatedState(oxygenPosX)
  val currentOnOxygenDragged by rememberUpdatedState(onOxygenDragged)
  val currentActiveBottle by rememberUpdatedState(activeFactBottle)
  val currentOnFactBottleTapped by rememberUpdatedState(onFactBottleTapped)
  val currentOnFactBottleExpired by rememberUpdatedState(onFactBottleExpired)
  var canvasWidthPx by remember { mutableFloatStateOf(GameConfig.BASE_WIDTH.toFloat()) }
  var canvasHeightPx by remember { mutableFloatStateOf(GameConfig.BASE_HEIGHT.toFloat()) }
  var bottleElapsedSec by remember { mutableFloatStateOf(0f) }
  var bottleLastId by remember { mutableLongStateOf(-1L) }
  var bottleXVirtual by remember { mutableFloatStateOf(-100f) }
  var bottleYVirtual by remember { mutableFloatStateOf(160f) }

  val bodyTypeface = remember(context) {
    ResourcesCompat.getFont(context, R.font.nunito) ?: Typeface.DEFAULT_BOLD
  }

  val labelPaint = remember(bodyTypeface) {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
      color = android.graphics.Color.parseColor("#FFF8EB")
      textAlign = Paint.Align.CENTER
    }
  }
  val labelShadowPaint = remember(bodyTypeface) {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
      color = android.graphics.Color.parseColor("#AA071B25")
      textAlign = Paint.Align.CENTER
    }
  }

  val swimStates = remember { mutableStateListOf<SwimmingFishState>() }
  LaunchedEffect(fishList) {
    val existingIds = swimStates.map { it.fishId }.toSet()
    val newIds = fishList.map { it.id }.toSet()
    swimStates.removeAll { it.fishId !in newIds }
    fishList.forEach { entity ->
      val existing = swimStates.firstOrNull { it.fishId == entity.id }
      if (existing != null) {
        existing.name = entity.name
        existing.colorVariant = entity.colorVariant
      } else if (entity.id !in existingIds) {
        val species = GameConfig.findSpecies(entity.speciesId)
        val startX = entity.posX.coerceIn(GameConfig.TANK_LEFT_X + 48f, GameConfig.TANK_RIGHT_X - 48f)
        val startY = entity.posY.coerceIn(GameConfig.TANK_WATER_TOP_Y + 46f, GameConfig.TANK_FLOOR_Y - 46f)
        val initialTargetX = Random.nextFloat() * (GameConfig.TANK_RIGHT_X - GameConfig.TANK_LEFT_X - 110f) + GameConfig.TANK_LEFT_X + 55f
        val facingRight = initialTargetX >= startX
        swimStates.add(
          SwimmingFishState(
            fishId = entity.id,
            speciesId = entity.speciesId,
            colorVariant = entity.colorVariant,
            name = entity.name,
            x = startX,
            y = startY,
            targetX = initialTargetX,
            targetY = (startY + (Random.nextFloat() - 0.5f) * 70f).coerceIn(
              GameConfig.TANK_WATER_TOP_Y + 50f,
              GameConfig.TANK_FLOOR_Y - 52f,
            ),
            speed = species.swimSpeedMin + Random.nextFloat() * (species.swimSpeedMax - species.swimSpeedMin),
            facingRight = facingRight,
            turnScaleX = if (facingRight) 1f else -1f,
            bobSeed = Random.nextFloat() * 6.28318f,
            frameOffsetMs = (Random.nextFloat() * 600f).toLong(),
          ),
        )
      }
    }
  }

  var lastBubbleOxygenX by remember { mutableFloatStateOf(oxygenPosX) }
  val bubbles = remember {
    mutableStateListOf<BubbleParticle>().apply {
      repeat(18) { i ->
        add(
          BubbleParticle(
            x = 40f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 80f),
            y = GameConfig.TANK_WATER_TOP_Y + Random.nextFloat() * (GameConfig.TANK_FLOOR_Y - GameConfig.TANK_WATER_TOP_Y),
            speedY = 20f + Random.nextFloat() * 24f,
            swaySeed = i * 0.85f,
            radius = if (i % 4 == 0) 4.2f else if (i % 2 == 0) 2.8f else 2.0f,
            fromOxygen = false,
          ),
        )
      }
      repeat(14) { i ->
        add(
          BubbleParticle(
            x = oxygenPosX + (Random.nextFloat() - 0.5f) * 28f,
            y = GameConfig.TANK_WATER_TOP_Y + Random.nextFloat() * (GameConfig.TANK_FLOOR_Y - GameConfig.TANK_WATER_TOP_Y),
            speedY = 38f + Random.nextFloat() * 28f,
            swaySeed = i * 0.6f,
            radius = if (i % 3 == 0) 4.5f else 2.6f,
            fromOxygen = true,
          ),
        )
      }
    }
  }
  LaunchedEffect(oxygenPosX) {
    val delta = oxygenPosX - lastBubbleOxygenX
    if (abs(delta) > 0.01f) {
      bubbles.forEach { b ->
        if (b.fromOxygen) b.x += delta
      }
      lastBubbleOxygenX = oxygenPosX
    }
  }

  val dirtSpecks = remember {
    val rng = Random(42)
    List(110) { idx ->
      DirtSpeck(
        x = rng.nextFloat() * (GameConfig.BASE_WIDTH - 16f) + 8f,
        y = GameConfig.TANK_WATER_TOP_Y + 12f + rng.nextFloat() * (GameConfig.TANK_FLOOR_Y - GameConfig.TANK_WATER_TOP_Y - 22f),
        threshold = idx / 110f,
        size = if (idx % 5 == 0) 4.5f else 3f,
      )
    }
  }

  val particles = remember { mutableStateListOf<EffectParticle>() }
  val tapRipples = remember { mutableStateListOf<TapRipple>() }

  LaunchedEffect(effectsFlow) {
    effectsFlow.collect { event ->
      when (event) {
        is TankEffectEvent.Pellets -> {
          val baseVy = when (event.foodId) {
            "flakes" -> 16f
            "brine_shrimp" -> 21f
            "bloodworms" -> 24f
            "gourmet_mix" -> 21f
            "daphnia" -> 19f
            "royal_feast" -> 20f
            "medicine" -> 24f
            else -> 30f
          }
          repeat(16) { idx ->
            val maxLife = if (event.foodId == "flakes" || event.foodId == "daphnia") 5.2f else 4.2f
            particles.add(
              EffectParticle(
                x = 120f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 240f),
                y = GameConfig.TANK_WATER_TOP_Y + 28f + Random.nextFloat() * 14f,
                vx = (Random.nextFloat() - 0.5f) * (if (event.foodId == "flakes") 26f else 16f),
                vy = baseVy + Random.nextFloat() * 14f,
                life = 0f,
                maxLife = maxLife + Random.nextFloat() * 1.4f,
                kind = EffectParticle.Kind.PELLET,
                foodId = event.foodId,
                seed = idx + (event.id.toInt() * 7),
              ),
            )
          }
          // Wake fish up so they eagerly rush toward the dropped food
          swimStates.forEach { fish ->
            fish.pauseTimer = 0f
            fish.hidingBehindDecor = false
          }
        }
        is TankEffectEvent.CleanSparkles -> repeat(20) {
          particles.add(
            EffectParticle(
              x = 48f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 96f),
              y = GameConfig.TANK_WATER_TOP_Y + 32f + Random.nextFloat() * (GameConfig.TANK_FLOOR_Y - GameConfig.TANK_WATER_TOP_Y - 64f),
              vx = (Random.nextFloat() - 0.5f) * 20f,
              vy = -20f - Random.nextFloat() * 18f,
              life = 0f,
              maxLife = 1.4f + Random.nextFloat() * 0.7f,
              kind = EffectParticle.Kind.SPARKLE,
            ),
          )
        }
        is TankEffectEvent.CheckHearts -> swimStates.forEach { fish ->
          repeat(3) { idx ->
            particles.add(
              EffectParticle(
                x = fish.x + (idx - 1) * 18f,
                y = fish.y - 22f - idx * 6f,
                vx = (Random.nextFloat() - 0.5f) * 12f,
                vy = -22f - Random.nextFloat() * 14f,
                life = 0f,
                maxLife = 1.5f + idx * 0.2f,
                kind = EffectParticle.Kind.HEART,
              ),
            )
          }
        }
        is TankEffectEvent.FishReactions -> swimStates.forEach { fish ->
          event.reactions[fish.fishId]?.let { reaction ->
            fish.reaction = reaction
            fish.reactionTimer = 3.2f
          }
        }
      }
    }
  }

  var animTimeMs by remember { mutableLongStateOf(0L) }
  var frameClock by remember { mutableFloatStateOf(0f) }
  var draggingDecorInstanceId by remember { mutableStateOf<Long?>(null) }
  var draggingOxygen by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      var lastNanos = 0L
      val activeFoods = ArrayList<EffectParticle>(16)
      val decorXs = ArrayList<Float>(3)
      while (true) {
        withFrameNanos { nowNanos ->
          val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
          lastNanos = nowNanos
          frameClock += dt
          animTimeMs = (frameClock * 1000f).toLong()

          val visibleWidthPxNow = (canvasWidthPx - currentRightInsetPx).coerceAtLeast(1f)
          val sxNow = (visibleWidthPxNow / GameConfig.BASE_WIDTH.toFloat()).coerceAtLeast(0.1f)
          val syNow = (canvasHeightPx / GameConfig.BASE_HEIGHT.toFloat()).coerceAtLeast(0.1f)
          val unitNow = minOf(sxNow, syNow)
          val waterTopPxNow = GameConfig.TANK_WATER_TOP_Y * syNow
          val floorPxNow = GameConfig.TANK_FLOOR_Y * syNow
          val lightTopPxNow = if (currentTopOverlayBottomPx > 0f) {
            (currentTopOverlayBottomPx + 4f * densityPx)
              .coerceAtLeast(waterTopPxNow)
              .coerceAtMost((floorPxNow * 0.44f).coerceAtLeast(waterTopPxNow))
          } else {
            waterTopPxNow
          }
          val activeLightId = currentLoadout.lightId
          val lightHeightPxNow = if (activeLightId != null) {
            if (activeLightId == "led_strip") {
              (22f * densityPx).coerceIn(16f, 28f * densityPx)
            } else {
              (28f * densityPx).coerceIn(18f, 38f * densityPx)
            }
          } else {
            0f
          }
          val lightBottomPxNow = lightTopPxNow + lightHeightPxNow
          val labelClearancePx = if (currentShowLabels) 12f * densityPx else 4f * densityPx

          val blockedV = currentBlockedLeftPx?.let { r ->
            Rect(
              left = (r.left / sxNow) - 6f,
              top = (r.top / syNow) - 6f,
              right = (r.right / sxNow) + 10f,
              bottom = (r.bottom / syNow) + 8f,
            )
          }

          val activeBottleNow = currentActiveBottle
          if (activeBottleNow != null) {
            if (activeBottleNow.id != bottleLastId) {
              bottleLastId = activeBottleNow.id
              bottleElapsedSec = 0f
            }
            bottleElapsedSec += dt
            val progress = bottleElapsedSec / GameConfig.FACT_BOTTLE_TRAVEL_DURATION_SEC
            if (progress >= 1f) {
              bottleLastId = -1L
              bottleElapsedSec = 0f
              currentOnFactBottleExpired()
            } else {
              val startX = if (activeBottleNow.fromLeft) -36f else GameConfig.BASE_WIDTH + 36f
              val endX = if (activeBottleNow.fromLeft) GameConfig.BASE_WIDTH + 36f else -36f
              bottleXVirtual = startX + (endX - startX) * progress
              val minSafeY = ((lightBottomPxNow + 24f * densityPx) / syNow).coerceAtLeast(GameConfig.TANK_WATER_TOP_Y + 58f)
              val maxSafeY = (GameConfig.TANK_FLOOR_Y - 76f).coerceAtLeast(minSafeY + 12f)
              bottleYVirtual = activeBottleNow.yVirtual.coerceIn(minSafeY, maxSafeY)
            }
          } else {
            bottleLastId = -1L
            bottleElapsedSec = 0f
          }

          activeFoods.clear()
          for (i in particles.indices) {
            val p = particles[i]
            if (p.kind == EffectParticle.Kind.PELLET && !p.eaten && p.foodId != GameConfig.MEDICINE_ID) activeFoods.add(p)
          }
          decorXs.clear()
          currentLoadout.placedDecor.forEach { d ->
            decorXs.add(d.posX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X))
          }

        swimStates.forEach { fish ->
          if (fish.reactionTimer > 0f) {
            fish.reactionTimer = (fish.reactionTimer - dt).coerceAtLeast(0f)
            if (fish.reactionTimer == 0f) fish.reaction = null
          }
          if (fish.tapInterestTimer > 0f) {
            fish.tapInterestTimer = (fish.tapInterestTimer - dt).coerceAtLeast(0f)
          }

          val mood = currentFishMoods[fish.fishId] ?: if (currentIsSick) 20.0 else 60.0
          val isTrulySick = fish.fishId in currentSickFishIds
          val isFishSick = isTrulySick || mood < GameConfig.SICK_HAPPINESS_THRESHOLD
          val isFishBright = !isTrulySick && mood >= GameConfig.BRIGHT_MOOD_THRESHOLD
          val moodSpeedFactor = when {
            isTrulySick -> 0.36f
            isFishSick -> 0.42f
            isFishBright -> 1.18f
            else -> 1f
          }

          val growthScale = currentGrowthScales[fish.fishId] ?: 1f
          val ownScale = FishSprites.tankScale(fish.speciesId) * growthScale
          val ownHalfWV = 32f * ownScale + 12f
          val minXVirtual = GameConfig.TANK_LEFT_X + ownHalfWV
          val maxXVirtual = (GameConfig.TANK_RIGHT_X - ownHalfWV).coerceAtLeast(minXVirtual + 10f)
          if (fish.x < minXVirtual) {
            fish.x = minXVirtual
          } else if (fish.x > maxXVirtual) {
            fish.x = maxXVirtual
          }
          fish.targetX = fish.targetX.coerceIn(minXVirtual, maxXVirtual)
          val ownHalfHPV = 24f * unitNow * ownScale
          val ownMinY = if (currentLoadout.lightId != null || currentTopOverlayBottomPx > 0f) {
            val clearanceBase = if (currentLoadout.lightId != null) lightBottomPxNow else lightTopPxNow
            ((clearanceBase + ownHalfHPV + labelClearancePx) / syNow)
              .coerceIn(GameConfig.TANK_WATER_TOP_Y + 46f, GameConfig.TANK_FLOOR_Y - 72f)
          } else {
            GameConfig.TANK_WATER_TOP_Y + 50f
          }
          val ownFloorMargin = (24f + 16f * ownScale).coerceAtLeast(44f)
          val ownMaxY = (GameConfig.TANK_FLOOR_Y - ownFloorMargin).coerceAtLeast(ownMinY + 16f)

          if (currentIsAllDead) {
            fish.hidingBehindDecor = false
            fish.reaction = null
            fish.reactionTimer = 0f
            fish.tapInterestTimer = 0f
            fish.tiltDegrees = 0f
            fish.turnScaleX = if (fish.facingRight) 1f else -1f
            val deadSurfaceY = ownMinY
            fish.y += (deadSurfaceY - fish.y) * (dt * 4f).coerceIn(0.1f, 1f)
            return@forEach
          }

          if (fish.y < ownMinY) {
            fish.y += (ownMinY - fish.y) * (dt * 6f).coerceIn(0.15f, 1f)
          } else if (fish.y > ownMaxY) {
            fish.y = ownMaxY
          }

          // Rush toward nearest falling food if available
          var chasingFood = false
          if (activeFoods.isNotEmpty() && !isFishSick) {
            val nearest = activeFoods.minByOrNull { fp ->
              val fx = fp.x - fish.x
              val fy = fp.y - fish.y
              fx * fx + fy * fy
            }
            if (nearest != null) {
              fish.targetX = nearest.x.coerceIn(minXVirtual, maxXVirtual)
              fish.targetY = nearest.y.coerceIn(ownMinY, ownMaxY)
              fish.pauseTimer = 0f
              fish.hidingBehindDecor = false
              chasingFood = true
              val fdx = nearest.x - fish.x
              val fdy = nearest.y - fish.y
              if (fdx * fdx + fdy * fdy < 460f) {
                nearest.eaten = true
              }
            }
          }

          fish.targetY = fish.targetY.coerceIn(ownMinY, ownMaxY)

          var targetTilt = if (isFishSick) 9f else 0f
          if (fish.pauseTimer > 0f && !chasingFood && fish.tapInterestTimer <= 0f) {
            fish.pauseTimer -= dt
          } else {
            val dx = fish.targetX - fish.x
            val dy = fish.targetY - fish.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 10f && !chasingFood) {
              fish.pauseTimer = if (isFishSick) 1.6f + Random.nextFloat() * 1.6f else 0.45f + Random.nextFloat() * 1.15f
              val hideChance = if (mood < 50.0) 0.45f else 0.25f
              if (decorXs.isNotEmpty() && fish.tapInterestTimer <= 0f && Random.nextFloat() < hideChance) {
                val chosenDecorX = decorXs.random()
                fish.targetX = (chosenDecorX + (Random.nextFloat() - 0.5f) * 26f).coerceIn(minXVirtual, maxXVirtual)
                fish.targetY = (ownMaxY - 4f - Random.nextFloat() * 18f).coerceIn(ownMinY, ownMaxY)
                fish.hidingBehindDecor = true
              } else {
                fish.targetX = minXVirtual + Random.nextFloat() * (maxXVirtual - minXVirtual)
                fish.targetY = ownMinY + Random.nextFloat() * (ownMaxY - ownMinY)
                fish.hidingBehindDecor = false
              }
              if (abs(fish.targetX - fish.x) > 8f) fish.facingRight = fish.targetX > fish.x
            } else if (dist >= 4f) {
              val rushFactor = if (chasingFood) 1.52f else if (fish.tapInterestTimer > 0f) 1.38f else 1f
              val step = fish.speed * moodSpeedFactor * rushFactor * dt
              val vx = (dx / dist) * step
              val vy = (dy / dist) * step * 0.72f
              fish.x = (fish.x + vx).coerceIn(minXVirtual - 6f, maxXVirtual + 6f)
              fish.y = (fish.y + vy).coerceIn(ownMinY - 10f, ownMaxY + 8f)
              if (abs(dx) > 4f) fish.facingRight = dx > 0f
              val slope = (dy / maxOf(abs(dx), 24f)).coerceIn(-0.45f, 0.45f)
              targetTilt = if (isFishSick) 11f else (-slope * 22f)
            }
          }

          // Keep fish targets and bodies out of the upper-left Camera/Games buttons area
          if (blockedV != null) {
            val targetHits = (fish.targetX - ownHalfWV) < blockedV.right &&
              (fish.targetY + 18f) > blockedV.top &&
              (fish.targetY - 18f) < blockedV.bottom
            if (targetHits) {
              fish.targetX = (blockedV.right + ownHalfWV + 12f).coerceIn(minXVirtual, maxXVirtual)
            }
            val bodyHits = (fish.x - ownHalfWV) < blockedV.right &&
              (fish.y + 16f) > blockedV.top &&
              (fish.y - 16f) < blockedV.bottom
            if (bodyHits) {
              val pushRight = ((blockedV.right + ownHalfWV + 8f) - fish.x).coerceAtLeast(0f)
              val pushDown = ((blockedV.bottom + 20f) - fish.y).coerceAtLeast(0f)
              if (pushDown < pushRight && (fish.y + pushDown) <= ownMaxY) {
                fish.y = (fish.y + pushDown.coerceAtMost(dt * 95f)).coerceIn(ownMinY, ownMaxY)
              } else {
                fish.x = (fish.x + pushRight.coerceAtMost(dt * 95f)).coerceIn(minXVirtual, maxXVirtual)
              }
            }
          }

          // Smooth organic turning & banking pitch
          val desiredScaleX = if (fish.facingRight) 1f else -1f
          val turnBlend = (dt * 6.5f).coerceIn(0f, 1f)
          fish.turnScaleX += (desiredScaleX - fish.turnScaleX) * turnBlend
          val tiltBlend = (dt * 4.2f).coerceIn(0f, 1f)
          fish.tiltDegrees += (targetTilt - fish.tiltDegrees) * tiltBlend
        }

        val activeOxyIdNow = currentLoadout.oxygenId
        val effectiveOxyXNow = if (activeOxyIdNow != null) {
          val (minV, maxV) = oxygenBoundsVirtual(activeOxyIdNow, visibleWidthPxNow, sxNow, unitNow)
          currentOxygenPosX.coerceIn(minV, maxV)
        } else {
          currentOxygenPosX
        }
        bubbles.forEach { b ->
          b.y -= b.speedY * dt
          if (b.y < GameConfig.TANK_WATER_TOP_Y + 4f) {
            b.y = GameConfig.TANK_FLOOR_Y - if (b.fromOxygen) 24f else 4f
            b.x = if (b.fromOxygen) {
              effectiveOxyXNow + (Random.nextFloat() - 0.5f) * 28f
            } else {
              40f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 80f)
            }
          }
        }

        val rIter = tapRipples.listIterator()
        while (rIter.hasNext()) {
          val r = rIter.next()
          r.age += dt
          if (r.age >= r.maxAge) rIter.remove()
        }

        val iter = particles.listIterator()
        while (iter.hasNext()) {
          val p = iter.next()
          p.life += dt
          if (p.eaten || p.life >= p.maxLife) {
            iter.remove()
          } else {
            val flutter = if (p.kind == EffectParticle.Kind.PELLET) {
              when (p.foodId) {
                "flakes" -> sin(frameClock * 3.4f + p.seed) * 24f
                "brine_shrimp" -> sin(frameClock * 5.2f + p.seed) * 14f
                "bloodworms" -> sin(frameClock * 6.0f + p.seed) * 8f
                "gourmet_mix" -> sin(frameClock * 3.8f + p.seed) * (if (p.seed % 4 == 1) 22f else 10f)
                "daphnia" -> sin(frameClock * 5.6f + p.seed) * 16f
                "royal_feast" -> sin(frameClock * 4.0f + p.seed) * (if (p.seed % 5 == 1) 22f else 12f)
                else -> 0f
              }
            } else {
              0f
            }
            p.x = (p.x + (p.vx + flutter) * dt).coerceIn(GameConfig.TANK_LEFT_X + 12f, GameConfig.TANK_RIGHT_X - 12f)
            p.y += p.vy * dt
            if (p.kind == EffectParticle.Kind.PELLET && p.y > GameConfig.TANK_FLOOR_Y - 5f) {
              p.y = GameConfig.TANK_FLOOR_Y - 5f
              p.vy = 0f
              p.vx = 0f
            }
          }
        }
      }
    }
    }
  }

  val t = frameClock

  Canvas(
    modifier = modifier
      .fillMaxSize()
      .onSizeChanged { sz ->
        if (sz.width > 0 && sz.height > 0) {
          canvasWidthPx = sz.width.toFloat()
          canvasHeightPx = sz.height.toFloat()
        }
      }
      .semantics { contentDescription = contentDescriptionText }
      // Tap lucky poop to collect or fish to inspect/rename
      .pointerInput(Unit) {
        detectTapGestures { tapOffset ->
          if (currentIsAllDead) return@detectTapGestures
          val visibleW = (size.width - currentRightInsetPx).coerceAtLeast(1f)
          if (tapOffset.x > visibleW) return@detectTapGestures
          val sx = visibleW / GameConfig.BASE_WIDTH.toFloat()
          val sy = size.height / GameConfig.BASE_HEIGHT.toFloat()
          val vx = tapOffset.x / sx
          val vy = tapOffset.y / sy

          if (!currentLoadout.isPreviewMode) {
            if (currentActiveBottle != null && abs(vx - bottleXVirtual) <= 42f && abs(vy - bottleYVirtual) <= 44f) {
              currentOnFactBottleTapped()
              return@detectTapGestures
            }
            val hitPoop = currentLuckyPoops.lastOrNull { poop ->
              abs(vx - poop.posX) <= 32f && abs(vy - poop.posY) <= 32f
            }
            if (hitPoop != null) {
              currentOnLuckyPoopTapped(hitPoop.id)
              return@detectTapGestures
            }
          }

          val hit = swimStates.lastOrNull { fish ->
            val bob = sin(t * 2.2f + fish.bobSeed) * 5.2f
            val scale = FishSprites.tankScale(fish.speciesId) * (currentGrowthScales[fish.fishId] ?: 1f)
            abs(vx - fish.x) <= 36f * scale && abs(vy - (fish.y + bob)) <= 28f * scale
          }
          if (hit != null) {
            currentFishList.firstOrNull { it.id == hit.fishId }?.let { currentOnFishTapped(it) }
          } else if (!currentLoadout.isPreviewMode) {
            // Tap on empty water: ripple ring + fish swim eagerly toward the tap!
            tapRipples.add(TapRipple(x = vx, y = vy))
            currentOnWaterTapped()
            swimStates.forEach { fish ->
              fish.targetX = (vx + (Random.nextFloat() - 0.5f) * 44f).coerceIn(GameConfig.TANK_LEFT_X + 48f, GameConfig.TANK_RIGHT_X - 48f)
              fish.targetY = (vy + (Random.nextFloat() - 0.5f) * 32f).coerceIn(GameConfig.TANK_WATER_TOP_Y + 60f, GameConfig.TANK_FLOOR_Y - 52f)
              fish.pauseTimer = 0f
              fish.hidingBehindDecor = false
              fish.tapInterestTimer = 2.6f
            }
          }
        }
      }
      // Horizontal drag along bottom to reposition plants, driftwood, rocks & active oxygen device
      .pointerInput(Unit) {
        detectHorizontalDragGestures(
          onDragStart = { start ->
            if (currentLoadout.isPreviewMode) return@detectHorizontalDragGestures
            val visibleW = (size.width - currentRightInsetPx).coerceAtLeast(1f)
            if (start.x > visibleW) return@detectHorizontalDragGestures
            val sx = visibleW / GameConfig.BASE_WIDTH.toFloat()
            val sy = size.height / GameConfig.BASE_HEIGHT.toFloat()
            val unit = minOf(sx, sy)
            val vx = start.x / sx
            val vy = start.y / sy
            if (vy in (GameConfig.TANK_FLOOR_Y - 76f)..(GameConfig.TANK_FLOOR_Y + 40f)) {
              val nearestDecor = currentLoadout.placedDecor
                .filter { !it.isPreview && abs(it.posX - vx) <= 56f }
                .minByOrNull { abs(it.posX - vx) }
              val decorDist = nearestDecor?.let { abs(it.posX - vx) } ?: Float.MAX_VALUE

              val oxyId = currentLoadout.oxygenId
              val oxyDist = if (oxyId != null) {
                val (minOxyV, maxOxyV) = oxygenBoundsVirtual(oxyId, visibleW, sx, unit)
                val clampedOxyX = currentOxygenPosX.coerceIn(minOxyV, maxOxyV)
                val halfWV = oxygenHalfWidthVirtual(oxyId, sx, unit)
                val d = abs(clampedOxyX - vx)
                if (d <= maxOf(48f, halfWV + 16f)) d else Float.MAX_VALUE
              } else {
                Float.MAX_VALUE
              }

              if (oxyDist < decorDist && oxyDist < Float.MAX_VALUE) {
                draggingOxygen = true
                draggingDecorInstanceId = null
              } else {
                draggingOxygen = false
                draggingDecorInstanceId = nearestDecor?.instanceId
              }
            }
          },
          onHorizontalDrag = { change, dragAmount ->
            val visibleW = (size.width - currentRightInsetPx).coerceAtLeast(1f)
            val sx = visibleW / GameConfig.BASE_WIDTH.toFloat()
            val sy = size.height / GameConfig.BASE_HEIGHT.toFloat()
            val unit = minOf(sx, sy)
            val deltaV = dragAmount / sx
            if (draggingOxygen) {
              val oxyId = currentLoadout.oxygenId ?: return@detectHorizontalDragGestures
              change.consume()
              val (minOxyV, maxOxyV) = oxygenBoundsVirtual(oxyId, visibleW, sx, unit)
              val clampedOld = currentOxygenPosX.coerceIn(minOxyV, maxOxyV)
              val newX = (clampedOld + deltaV).coerceIn(minOxyV, maxOxyV)
              val appliedDelta = newX - clampedOld
              if (abs(appliedDelta) > 0.001f) {
                bubbles.forEach { b -> if (b.fromOxygen) b.x += appliedDelta }
                lastBubbleOxygenX = newX
              }
              currentOnOxygenDragged(newX)
              return@detectHorizontalDragGestures
            }
            val activeId = draggingDecorInstanceId ?: return@detectHorizontalDragGestures
            change.consume()
            val oldX = currentLoadout.placedDecor.firstOrNull { it.instanceId == activeId }?.posX ?: 320f
            currentOnDecorDragged(activeId, (oldX + deltaV).coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X))
          },
          onDragEnd = {
            draggingDecorInstanceId = null
            draggingOxygen = false
          },
          onDragCancel = {
            draggingDecorInstanceId = null
            draggingOxygen = false
          },
        )
      },
  ) {
    val visibleW = (size.width - rightInsetPx).coerceAtLeast(1f)
    val sx = visibleW / GameConfig.BASE_WIDTH.toFloat()
    val sy = size.height / GameConfig.BASE_HEIGHT.toFloat()
    val unit = minOf(sx, sy)
    val waterTopY = GameConfig.TANK_WATER_TOP_Y * sy
    val floorY = GameConfig.TANK_FLOOR_Y * sy

    // 1. Layered vector backdrop or plain default water
    val backdropId = loadout.backdropId
    val hasVectorBackdrop = backdropId != null && SampleArtRegistry.isBackdrop(backdropId)
    if (hasVectorBackdrop && backdropId != null) {
      drawBackdropById(backdropId, 0f, 0f, size.width, size.height, t, lighting.isNight)
    } else {
      drawRect(
        color = lighting.topRimColor,
        topLeft = Offset.Zero,
        size = Size(size.width, waterTopY + 6f * sy),
      )
      drawTankBackdrop(lighting, waterTopY, floorY, sx, sy)
    }

    // 2. Twinkling stars at night (subtle top sky glow when dark on plain water)
    if (lighting.nightStarAlpha > 0.05f && !hasVectorBackdrop) {
      val starCoords = listOf(48f to 16f, 128f to 22f, 224f to 12f, 356f to 19f, 472f to 14f, 580f to 24f)
      starCoords.forEachIndexed { idx, (stX, stY) ->
        val twinkle = (0.55f + 0.45f * sin(t * 1.8f + idx * 1.3f)).coerceIn(0f, 1f)
        drawCircle(
          color = Color(0xFFFFF8D6).copy(alpha = lighting.nightStarAlpha * twinkle),
          radius = 1.8f * unit,
          center = Offset(stX * sx, stY * sy),
        )
      }
    }

    val lightAnchorTopPx = if (topOverlayBottomPx > 0f) {
      (topOverlayBottomPx + 4f * densityPx)
        .coerceAtLeast(waterTopY)
        .coerceAtMost((floorY * 0.44f).coerceAtLeast(waterTopY))
    } else {
      waterTopY
    }

    // 3. Soft diagonal animated light rays starting strictly below the status/care bars
    if (lighting.rayAlpha > 0.004f) {
      val rayColor = if (lighting.isNight) Color(0xFFB8D6FF) else Color(0xFFE8FFFF)
      val rayStartY = if (topOverlayBottomPx > 0f) lightAnchorTopPx else 0f
      val rayCount = 4
      for (i in 0 until rayCount) {
        val baseX = (90f + i * 145f + sin(t * 0.42f + i * 1.1f) * 20f) * sx
        val topW = (34f + (i % 2) * 18f) * sx
        val botW = topW * 1.9f
        val skew = 74f * sx
        val path = Path().apply {
          moveTo(baseX, rayStartY)
          lineTo(baseX + topW, rayStartY)
          lineTo(baseX + botW + skew, floorY)
          lineTo(baseX + skew - 18f * sx, floorY)
          close()
        }
        drawPath(
          path = path,
          brush = Brush.verticalGradient(
            colors = listOf(
              rayColor.copy(alpha = lighting.rayAlpha * 1.25f),
              rayColor.copy(alpha = lighting.rayAlpha * 0.45f),
              Color.Transparent,
            ),
            startY = rayStartY,
            endY = floorY,
          ),
        )
      }
    }

    // 4. Gently swaying underwater plants matching day/night tint
    drawSwayingAmbientPlants(floorY, sx, sy, t, lighting)

    // 5. Mounted Light Bar fixture hanging cleanly BELOW the fish status & care bars
    loadout.lightId?.let { lightId ->
      val aspect = SampleArtRegistry.aspectRatio(lightId)
      val targetW = if (lightId == "led_strip") {
        (132f * unit).coerceIn(84f, visibleW * 0.62f)
      } else {
        (120f * unit).coerceIn(74f, visibleW * 0.56f)
      }
      val lw = targetW.roundToInt()
      val lh = if (lightId == "led_strip") {
        (targetW / aspect).coerceIn(16f, 28f * densityPx).roundToInt()
      } else {
        (targetW / aspect).coerceIn(22f, 44f * densityPx).roundToInt()
      }
      val lightLeft = ((visibleW - lw) / 2f).roundToInt()
      val lightTop = lightAnchorTopPx.roundToInt()
      val lightBottom = (lightTop + lh).toFloat()

      // Subtle hanger cords tying the fixture neatly below the top water rim
      val cordTopY = (topOverlayBottomPx.coerceAtLeast(0f)).coerceAtMost(lightTop.toFloat())
      if (lightTop - cordTopY > 1f) {
        val cordW = (2f * densityPx).coerceAtLeast(1.5f)
        val cordColor = Color(0xFF0A2431).copy(alpha = 0.72f)
        drawLine(
          color = cordColor,
          start = Offset(lightLeft + lw * 0.14f, cordTopY),
          end = Offset(lightLeft + lw * 0.14f, lightTop + 2f),
          strokeWidth = cordW,
        )
        drawLine(
          color = cordColor,
          start = Offset(lightLeft + lw * 0.86f, cordTopY),
          end = Offset(lightLeft + lw * 0.86f, lightTop + 2f),
          strokeWidth = cordW,
        )
      }

      // Soft downward glow cone starting strictly BELOW the fixture (never overlapping status/care bars)
      if (lightEffectivelyOn || loadout.isPreviewMode) {
        val glowColor = when (lightId) {
          "sunlight_lamp" -> Color(0xFFFFE599)
          "moonlight_lamp" -> Color(0xFF9AC0FF)
          "coral_glow" -> Color(0xFFFFA69E)
          "aurora" -> Color(0xFF7CE8E8)
          else -> Color(0xFFC9FAFF)
        }
        val glowStartY = (lightBottom - 1f).coerceAtLeast(0f)
        val glowEndY = minOf(floorY, glowStartY + 135f * sy)
        val centerX = visibleW / 2f
        val topHalfW = lw * 0.46f
        val botHalfW = minOf(visibleW * 0.48f, lw * 0.82f)
        val beamPath = Path().apply {
          moveTo(centerX - topHalfW, glowStartY)
          lineTo(centerX + topHalfW, glowStartY)
          lineTo(centerX + botHalfW, glowEndY)
          lineTo(centerX - botHalfW, glowEndY)
          close()
        }
        drawPath(
          path = beamPath,
          brush = Brush.verticalGradient(
            colors = listOf(glowColor.copy(alpha = 0.30f), glowColor.copy(alpha = 0.10f), Color.Transparent),
            startY = glowStartY,
            endY = glowEndY,
          ),
        )
      }

      drawSampleItemInRect(
        itemId = lightId,
        left = lightLeft.toFloat(),
        top = lightTop.toFloat(),
        width = lw.toFloat(),
        height = lh.toFloat(),
        timeSeconds = t,
        isNight = lighting.isNight,
        lightOn = lightEffectivelyOn || loadout.isPreviewMode,
      )
    }

    // 6. Tank floor / equipped Sand layer (keep backdrop's painted sand when no custom sand equipped)
    if (loadout.sandId != null || !hasVectorBackdrop) {
      drawTankFloor(loadout.sandId, lighting, floorY, sx, sy, t)
    }

    // 7. Filter mounted at top-right of visible tank, strictly below coin badge/care bars & clear of light and side bar
    loadout.filterId?.let { filterId ->
      val aspect = SampleArtRegistry.aspectRatio(filterId)
      val fh = when (filterId) {
        "canister_filter" -> (64f * unit).coerceAtLeast(42f)
        "wet_dry_filter" -> (66f * unit).coerceAtLeast(42f)
        "smart_filter" -> (68f * unit).coerceAtLeast(44f)
        "sponge_filter" -> (56f * unit).coerceAtLeast(36f)
        else -> (58f * unit).coerceAtLeast(38f)
      }
      val fw = fh * aspect
      val rightMargin = 8f * sx
      val filterLeft = (visibleW - fw - rightMargin).coerceAtLeast(8f * sx)
      val topAnchor = when {
        coinBadgeBottomPx > 0f -> coinBadgeBottomPx + 6f * densityPx
        topOverlayBottomPx > 0f -> topOverlayBottomPx + 6f * densityPx
        else -> waterTopY + 8f * sy
      }
      val filterTop = topAnchor.coerceAtLeast(waterTopY + 6f * sy)
        .coerceAtMost((floorY - fh - 16f * sy).coerceAtLeast(waterTopY + 6f * sy))
      val rimTopY = when {
        coinBadgeBottomPx > 0f -> (coinBadgeBottomPx - 4f * densityPx).coerceAtLeast(0f)
        topOverlayBottomPx > 0f -> (topOverlayBottomPx - 4f * densityPx).coerceAtLeast(0f)
        else -> 0f
      }
      drawTopRightFilterHoses(
        filterId = filterId,
        left = filterLeft,
        top = filterTop,
        width = fw,
        height = fh,
        visibleW = visibleW,
        rimTopY = rimTopY,
        unit = unit,
      )
      drawSampleItemInRect(
        itemId = filterId,
        left = filterLeft,
        top = filterTop,
        width = fw,
        height = fh,
        timeSeconds = t,
        isNight = lighting.isNight,
      )
      drawTopRightFilterFlow(
        filterId = filterId,
        left = filterLeft,
        top = filterTop,
        width = fw,
        height = fh,
        unit = unit,
        timeSeconds = t,
      )
    }

    // 7b. Fish peeking/hiding behind decor
    swimStates.forEach { fish ->
      if (!fish.hidingBehindDecor) return@forEach
      drawSingleSwimmingFish(
        fish = fish,
        mood = currentFishMoods[fish.fishId] ?: if (currentIsSick) 20.0 else 60.0,
        animTimeMs = animTimeMs,
        t = t,
        sx = sx,
        sy = sy,
        unit = unit,
        showFishLabels = showFishLabels,
        labelPaint = labelPaint,
        labelShadowPaint = labelShadowPaint,
        isAllDead = isAllDead,
        growthScale = currentGrowthScales[fish.fishId] ?: 1f,
        isTrulySick = fish.fishId in currentSickFishIds,
      )
    }

    // 8. Draggable decor layer (in front of hiding fish, behind foreground fish)
    loadout.placedDecor.filter { it.category == GameConfig.ShopCategory.DRIFTWOOD }.forEach { d ->
      drawDecorSprite(d.itemId, d.posX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X), floorY, sx, sy, unit, yLift = 4f, t = t, isNight = lighting.isNight)
    }
    loadout.placedDecor.filter { it.category == GameConfig.ShopCategory.PLANT }.forEach { d ->
      drawDecorSprite(d.itemId, d.posX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X), floorY, sx, sy, unit, yLift = 4f, t = t, isNight = lighting.isNight)
    }
    loadout.placedDecor.filter { it.category == GameConfig.ShopCategory.ROCK }.forEach { d ->
      drawDecorSprite(d.itemId, d.posX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X), floorY, sx, sy, unit, yLift = 2f, t = t, isNight = lighting.isNight)
    }

    val activeDrag = draggingDecorInstanceId
    if (activeDrag != null) {
      val dx = loadout.placedDecor.firstOrNull { it.instanceId == activeDrag }?.posX?.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X)
      if (dx != null) {
        drawRoundRect(
          color = Color(0xFFFFD166).copy(alpha = 0.72f),
          topLeft = Offset((dx - 34f) * sx, floorY + 2f * sy),
          size = Size(68f * sx, 6f * sy),
        )
      }
    }

    // 9. Active draggable oxygen equipment along tank floor (bounded strictly inside visible tank area)
    loadout.oxygenId?.let { oxyId ->
      val oh = oxygenVisualHeight(oxyId, unit)
      val ow = oh * SampleArtRegistry.aspectRatio(oxyId)
      val (minOxyV, maxOxyV) = oxygenBoundsVirtual(oxyId, visibleW, sx, unit)
      val clampedCenterX = oxygenPosX.coerceIn(minOxyV, maxOxyV)
      val oxyLeft = clampedCenterX * sx - ow / 2f
      drawSampleItemInRect(
        itemId = oxyId,
        left = oxyLeft,
        top = floorY - oh + 6f * sy,
        width = ow,
        height = oh,
        timeSeconds = t,
        isNight = lighting.isNight,
      )
      if (draggingOxygen) {
        drawRoundRect(
          color = Color(0xFFFFD166).copy(alpha = 0.72f),
          topLeft = Offset(oxyLeft - 4f * sx, floorY + 2f * sy),
          size = Size(ow + 8f * sx, 6f * sy),
        )
      }
    }

    // 9b. Active shimmering Lucky Poops on tank bottom
    if (!loadout.isPreviewMode) {
      currentLuckyPoops.forEach { poop ->
        val px = poop.posX * sx
        val py = poop.posY * sy
        drawLuckyPoopArt(
          centerX = px,
          bottomY = py + 10f * sy,
          scaleSize = (36f * unit).coerceAtLeast(24f),
          timeSeconds = t + poop.id,
        )
      }
    }

    // 10. Glossy rising bubbles matching day/night
    val showOxygenBubbles = loadout.oxygenId != null
    val bubbleAlpha = if (lightEffectivelyOn) 0.78f else 0.42f
    bubbles.forEach { b ->
      if (b.fromOxygen && !showOxygenBubbles) return@forEach
      val bx = (b.x + sin(t * 2.2f + b.swaySeed) * 5.5f) * sx
      val by = b.y * sy
      val rad = b.radius * unit
      drawCircle(
        color = Color(0xFFBDF8FF).copy(alpha = bubbleAlpha * 0.35f),
        radius = rad,
        center = Offset(bx, by),
      )
      drawCircle(
        color = Color(0xFFEFFFFF).copy(alpha = bubbleAlpha * 0.72f),
        radius = rad,
        center = Offset(bx, by),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = (1.1f * unit).coerceAtLeast(1f)),
      )
      drawCircle(
        color = Color.White.copy(alpha = bubbleAlpha),
        radius = (rad * 0.28f).coerceAtLeast(1f),
        center = Offset(bx - rad * 0.32f, by - rad * 0.32f),
      )
    }

    // 11. Active foreground swimming fish (per-fish mood visuals + heart/grumpy bubbles)
    labelPaint.textSize = (12.5f * unit).coerceAtLeast(22f)
    labelShadowPaint.textSize = labelPaint.textSize

    swimStates.forEach { fish ->
      if (fish.hidingBehindDecor) return@forEach
      drawSingleSwimmingFish(
        fish = fish,
        mood = currentFishMoods[fish.fishId] ?: if (currentIsSick) 20.0 else 60.0,
        animTimeMs = animTimeMs,
        t = t,
        sx = sx,
        sy = sy,
        unit = unit,
        showFishLabels = showFishLabels,
        labelPaint = labelPaint,
        labelShadowPaint = labelShadowPaint,
        isAllDead = isAllDead,
        growthScale = currentGrowthScales[fish.fishId] ?: 1f,
        isTrulySick = fish.fishId in currentSickFishIds,
      )
    }

    // 11b. Gentle expanding water tap ripples
    tapRipples.forEach { ripple ->
      val p = (ripple.age / ripple.maxAge).coerceIn(0f, 1f)
      val alpha = (1f - p) * 0.7f
      drawCircle(
        color = Color(0xFFD6FCFF).copy(alpha = alpha),
        radius = (6f + p * 38f) * unit,
        center = Offset(ripple.x * sx, ripple.y * sy),
        style = Stroke(width = (1.9f * unit * (1f - p * 0.5f)).coerceAtLeast(1f)),
      )
    }

    // 11c. Floating Fish Fact message bottle (drifts by about every 5 minutes while open)
    if (!loadout.isPreviewMode && currentActiveBottle != null) {
      drawMessageBottleArt(
        center = Offset(bottleXVirtual * sx, bottleYVirtual * sy),
        scaleSize = (46f * unit).coerceAtLeast(32f),
        timeSeconds = t,
      )
    }

    // 12. Action particle effects (food-specific smooth vector shapes + sparkles + hearts)
    particles.forEach { p ->
      val alpha = (1f - (p.life / p.maxLife)).coerceIn(0f, 1f)
      val center = Offset(p.x * sx, p.y * sy)
      when (p.kind) {
        EffectParticle.Kind.PELLET -> drawFallingFoodParticle(
          foodId = p.foodId,
          center = center,
          unit = unit,
          alpha = alpha,
          timeSeconds = t,
          seed = p.seed,
        )
        EffectParticle.Kind.SPARKLE -> drawStarSparkle(
          center = center,
          radius = (6.8f * unit).coerceAtLeast(4.5f),
          color = Color(0xFFFFF8C2),
          alpha = alpha,
        )
        EffectParticle.Kind.HEART -> drawVectorHeart(center, radius = (6.2f * unit).coerceAtLeast(4.2f), alpha = alpha)
      }
    }

    // 13. Cleanliness algae haze
    val dirtiness = ((100.0 - cleanliness) / 100.0).toFloat().coerceIn(0f, 1f)
    if (dirtiness > 0.04f) {
      drawRect(
        color = Color(0xFF3E6334).copy(alpha = dirtiness * 0.34f),
        topLeft = Offset(0f, 0f),
        size = Size(size.width, floorY),
      )
      val speckColor = Color(0xFF6B8E4E).copy(alpha = (dirtiness * 0.78f).coerceAtMost(0.62f))
      dirtSpecks.forEach { speck ->
        if (speck.threshold <= dirtiness) {
          drawCircle(
            color = speckColor,
            radius = (speck.size * 0.55f) * unit,
            center = Offset(speck.x * sx, speck.y * sy),
          )
        }
      }
    }

    // 14. Time-of-day atmospheric tint overlay (keeps day, dawn, dusk, night cohesive across PNG backdrops)
    if (lighting.tintOverlay.alpha > 0.01f) {
      drawRect(
        color = lighting.tintOverlay,
        topLeft = Offset.Zero,
        size = size,
      )
    }

    // 15. Subtle glass edge reflection
    drawRect(
      color = Color.White.copy(alpha = if (lightEffectivelyOn) 0.12f else 0.05f),
      topLeft = Offset(8f * sx, 24f * sy),
      size = Size(3f * sx, floorY - 40f * sy),
    )
  }
}

private fun DrawScope.drawSwayingAmbientPlants(
  floorY: Float,
  sx: Float,
  sy: Float,
  t: Float,
  lighting: TankLightingPalette,
) {
  AMBIENT_PLANTS.forEach { plant ->
    val baseColor = Color(plant.colorHex)
    val tinted = if (lighting.isNight) lerp(baseColor, Color(0xFF0E2C3B), 0.45f) else baseColor
    val hiColor = lerp(tinted, Color(0xFF8FF5C8), if (lighting.isNight) 0.12f else 0.28f)

    for (b in 0 until plant.bladeCount) {
      val offsetFrac = b - (plant.bladeCount - 1) * 0.5f
      val rootX = (plant.baseX + offsetFrac * plant.width * 1.4f) * sx
      val h = (plant.height * (0.76f + 0.24f * (1f - abs(offsetFrac) * 0.45f))) * sy
      val w = plant.width * sx
      val sway = sin(t * 1.35f + plant.phase + b * 0.9f) * 10f * sx
      val midSway = sway * 0.42f

      val path = Path().apply {
        moveTo(rootX - w * 0.48f, floorY + 8f * sy)
        quadraticTo(rootX - w * 0.55f + midSway, floorY - h * 0.52f, rootX + sway, floorY - h)
        quadraticTo(rootX + w * 0.55f + midSway, floorY - h * 0.52f, rootX + w * 0.48f, floorY + 8f * sy)
        close()
      }
      drawPath(
        path = path,
        brush = Brush.verticalGradient(
          colors = listOf(hiColor.copy(alpha = 0.85f), tinted.copy(alpha = 0.82f)),
          startY = floorY - h,
          endY = floorY,
        ),
      )
    }
  }
}

private fun oxygenVisualHeight(oxyId: String, unit: Float): Float = when (oxyId) {
  "bubble_bar" -> (34f * unit).coerceAtLeast(24f)
  "air_stone" -> (40f * unit).coerceAtLeast(26f)
  "coral_bubbler" -> (54f * unit).coerceAtLeast(36f)
  "clam_bubbler" -> (52f * unit).coerceAtLeast(34f)
  else -> (48f * unit).coerceAtLeast(32f)
}

private fun oxygenHalfWidthVirtual(oxyId: String, sx: Float, unit: Float): Float {
  val oh = oxygenVisualHeight(oxyId, unit)
  val ow = oh * SampleArtRegistry.aspectRatio(oxyId)
  return (ow / 2f) / sx.coerceAtLeast(0.1f)
}

private fun oxygenBoundsVirtual(oxyId: String, visibleW: Float, sx: Float, unit: Float): Pair<Float, Float> {
  val safeSx = sx.coerceAtLeast(0.1f)
  val oh = oxygenVisualHeight(oxyId, unit)
  val ow = oh * SampleArtRegistry.aspectRatio(oxyId)
  val minPx = ow / 2f + 8f * safeSx
  val maxPx = (visibleW - ow / 2f - 8f * safeSx).coerceAtLeast(minPx)
  return (minPx / safeSx) to (maxPx / safeSx)
}

/**
 * Draws natural mounting hoses/pipes behind each filter when placed at the top right of the tank.
 */
private fun DrawScope.drawTopRightFilterHoses(
  filterId: String,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  visibleW: Float,
  rimTopY: Float,
  unit: Float,
) {
  val outline = Color(0xFF142636)
  val pipeCol = Color(0xFF5DC7DB)
  val edgeX = (visibleW - 2f * unit).coerceAtLeast(left + width * 0.85f)
  val hoseW = (4.2f * unit).coerceAtLeast(2.8f)
  val outerW = hoseW + (2.6f * unit).coerceAtLeast(1.8f)

  when (filterId) {
    "sponge_filter" -> {
      // Thin aqua airline rising cleanly up toward the top-right rim
      val airline = Path().apply {
        moveTo(left + width * 0.50f, top + height * 0.16f)
        cubicTo(
          left + width * 0.54f, rimTopY + (top - rimTopY) * 0.45f,
          edgeX - width * 0.08f, rimTopY + (top - rimTopY) * 0.35f,
          edgeX - width * 0.06f, rimTopY,
        )
      }
      drawPath(airline, outline, style = Stroke(outerW * 0.72f, cap = StrokeCap.Round))
      drawPath(airline, Color(0xFF9DE6F5), style = Stroke(hoseW * 0.72f, cap = StrokeCap.Round))
    }
    "hangon_filter" -> {
      // Subtle bracket lip hugging the right edge just under the coin badge
      val bracket = Path().apply {
        moveTo(left + width * 0.68f, top + height * 0.28f)
        cubicTo(
          left + width * 0.82f, top + height * 0.10f,
          edgeX - width * 0.05f, rimTopY + (top - rimTopY) * 0.45f,
          edgeX - width * 0.04f, rimTopY,
        )
      }
      drawPath(bracket, outline, style = Stroke(outerW * 0.85f, cap = StrokeCap.Round))
      drawPath(bracket, Color(0xFF6DA8C4), style = Stroke(hoseW * 0.85f, cap = StrokeCap.Round))
    }
    "canister_filter" -> {
      // Twin intake/outflow hoses curving smoothly up to the top-right rim
      val hoseLeft = Path().apply {
        moveTo(left + width * 0.36f, top + height * 0.24f)
        cubicTo(
          left + width * 0.36f, rimTopY + (top - rimTopY) * 0.35f,
          left + width * 0.58f, rimTopY + (top - rimTopY) * 0.18f,
          edgeX - width * 0.28f, rimTopY,
        )
      }
      val hoseRight = Path().apply {
        moveTo(left + width * 0.66f, top + height * 0.24f)
        cubicTo(
          left + width * 0.76f, rimTopY + (top - rimTopY) * 0.38f,
          edgeX - width * 0.08f, rimTopY + (top - rimTopY) * 0.22f,
          edgeX - width * 0.08f, rimTopY,
        )
      }
      listOf(hoseLeft, hoseRight).forEach { h ->
        drawPath(h, outline, style = Stroke(outerW * 0.88f, cap = StrokeCap.Round))
        drawPath(h, pipeCol, style = Stroke(hoseW * 0.84f, cap = StrokeCap.Round))
      }
    }
    "wet_dry_filter" -> {
      // Return feed pipe rising from top cap up to the right rim
      val pipe = Path().apply {
        moveTo(left + width * 0.60f, top + height * 0.14f)
        cubicTo(
          left + width * 0.68f, rimTopY + (top - rimTopY) * 0.35f,
          edgeX - width * 0.08f, rimTopY + (top - rimTopY) * 0.20f,
          edgeX - width * 0.08f, rimTopY,
        )
      }
      drawPath(pipe, outline, style = Stroke(outerW * 0.9f, cap = StrokeCap.Round))
      drawPath(pipe, Color(0xFF4C8BA3), style = Stroke(hoseW * 0.88f, cap = StrokeCap.Round))
    }
    "smart_filter" -> {
      // Sleek curved conduit hugging the right wall up toward the rim
      val conduit = Path().apply {
        moveTo(left + width * 0.66f, top + height * 0.18f)
        cubicTo(
          left + width * 0.80f, top + height * 0.04f,
          edgeX - width * 0.06f, rimTopY + (top - rimTopY) * 0.30f,
          edgeX - width * 0.06f, rimTopY,
        )
      }
      drawPath(conduit, outline, style = Stroke(outerW * 0.78f, cap = StrokeCap.Round))
      drawPath(conduit, Color(0xFF91D6E6), style = Stroke(hoseW * 0.72f, cap = StrokeCap.Round))
    }
  }
}

/**
 * Draws gentle animated leftward water-flow currents matching each filter mounted at the top right.
 */
private fun DrawScope.drawTopRightFilterFlow(
  filterId: String,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  unit: Float,
  timeSeconds: Float,
) {
  val strokeW = (1.7f * unit).coerceAtLeast(1.1f)
  when (filterId) {
    "sponge_filter" -> {
      // Soft clean outflow bubbles drifting slightly up and left from the lift tube
      for (i in 0..2) {
        val phase = (timeSeconds * 0.9f + i * 0.33f) % 1f
        val bx = left + width * (0.46f - phase * 0.32f)
        val by = top + height * (0.12f - phase * 0.10f) + sin(timeSeconds * 4f + i) * 1.8f * unit
        val r = (2.8f - phase * 1.0f).coerceAtLeast(1.4f) * unit
        drawCircle(
          color = Color(0xFFE0FFFF).copy(alpha = (1f - phase) * 0.75f),
          radius = r,
          center = Offset(bx, by),
          style = Stroke(width = (1.0f * unit).coerceAtLeast(0.8f)),
        )
      }
    }
    "hangon_filter" -> {
      // Soft waterfall ripples sweeping left & down from the left spout
      for (i in 0..2) {
        val phase = (timeSeconds * 1.3f + i * 0.33f) % 1f
        val sx = left + width * (0.08f - phase * 0.42f)
        val sy = top + height * (0.48f + i * 0.14f + phase * 0.12f)
        val ripple = Path().apply {
          moveTo(sx + 10f * unit, sy - 3f * unit)
          quadraticTo(sx, sy + 2f * unit, sx - 12f * unit, sy + 4f * unit)
        }
        drawPath(
          ripple,
          color = Color(0xFFCFFBFF).copy(alpha = (1f - phase) * 0.62f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
      }
    }
    "canister_filter" -> {
      // Gentle pressurized horizontal outflow ribbon streaming left
      for (i in 0..2) {
        val phase = (timeSeconds * 1.4f + i * 0.33f) % 1f
        val xStart = left + width * (0.18f - phase * 0.48f)
        val yLine = top + height * (0.34f + (i - 1) * 0.08f)
        val len = (14f - phase * 4f) * unit
        drawLine(
          color = Color(0xFF9DF7FF).copy(alpha = (1f - phase) * 0.68f),
          start = Offset(xStart, yLine),
          end = Offset(xStart - len, yLine + 2f * unit),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
        )
      }
    }
    "wet_dry_filter" -> {
      // Smooth cascading trickle-flow curves spilling down-left into open water
      for (i in 0..2) {
        val phase = (timeSeconds * 1.15f + i * 0.33f) % 1f
        val xBase = left + width * (0.16f - phase * 0.36f)
        val yBase = top + height * (0.56f + phase * 0.22f)
        val curve = Path().apply {
          moveTo(xBase + 8f * unit, yBase - 4f * unit)
          quadraticTo(xBase, yBase + 2f * unit, xBase - 9f * unit, yBase + 6f * unit)
        }
        drawPath(
          curve,
          color = Color(0xFFB5F2FF).copy(alpha = (1f - phase) * 0.65f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
      }
    }
    "smart_filter" -> {
      // Crisp glowing cyan leftward water-flow pulse arcs
      for (i in 0..2) {
        val phase = (timeSeconds * 1.25f + i * 0.33f) % 1f
        val ax = left - phase * 22f * unit
        val ay = top + height * 0.48f
        val r = (8f + phase * 10f) * unit
        drawArc(
          color = Color(0xFF5CF2E8).copy(alpha = (1f - phase) * 0.72f),
          startAngle = 140f,
          sweepAngle = 80f,
          useCenter = false,
          topLeft = Offset(ax - r, ay - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
      }
    }
  }
}

private fun DrawScope.drawDecorSprite(
  itemId: String?,
  posX: Float,
  floorY: Float,
  sx: Float,
  sy: Float,
  unit: Float,
  yLift: Float,
  t: Float,
  isNight: Boolean,
) {
  if (itemId == null) return
  val aspect = SampleArtRegistry.aspectRatio(itemId)
  val h = when (itemId) {
    "plant_java_moss" -> 58f * unit
    "plant_amazon_sword" -> 86f * unit
    "plant_red_lotus" -> 82f * unit
    "anubias" -> 72f * unit
    "blossom_moss_tree" -> 98f * unit
    "wood_small_branch" -> 64f * unit
    "wood_twisted_root" -> 82f * unit
    "wood_bonsai" -> 92f * unit
    "spider_wood" -> 84f * unit
    "hollow_log" -> 74f * unit
    "rock_river_pebbles" -> 56f * unit
    "rock_slate_stack" -> 74f * unit
    "rock_crystal_cave" -> 76f * unit
    "dragon_stone" -> 80f * unit
    "amethyst_geode" -> 78f * unit
    else -> 64f * unit
  }
  val w = h * aspect
  drawSampleItemInRect(
    itemId = itemId,
    left = posX * sx - w / 2f,
    top = floorY - h + (yLift + 5f) * sy,
    width = w,
    height = h,
    timeSeconds = t,
    isNight = isNight,
  )
}

private fun DrawScope.drawTankBackdrop(
  lighting: TankLightingPalette,
  waterTopY: Float,
  floorY: Float,
  sx: Float,
  sy: Float,
) {
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(lighting.waterTop, lighting.waterMid, lighting.waterDeep),
      startY = 0f,
      endY = size.height,
    ),
    topLeft = Offset.Zero,
    size = size,
  )
  // Subtle distant curved hill silhouettes for depth on default plain water
  val hill = Path().apply {
    moveTo(0f, size.height)
    lineTo(0f, floorY - 22f * sy)
    quadraticTo(140f * sx, floorY - 76f * sy, 310f * sx, floorY - 18f * sy)
    quadraticTo(490f * sx, floorY - 68f * sy, size.width, floorY - 20f * sy)
    lineTo(size.width, size.height)
    close()
  }
  drawPath(hill, color = lighting.waterDeep.copy(alpha = 0.55f))
  // Crisp top surface wave shimmer
  val shimmer = if (lighting.isNight) Color(0xFF7CA3C4) else Color(0xFFB5F9FF)
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(shimmer.copy(alpha = 0.42f), Color.Transparent),
      startY = waterTopY - 8f * sy,
      endY = waterTopY + 26f * sy,
    ),
    topLeft = Offset(0f, waterTopY - 8f * sy),
    size = Size(size.width, 34f * sy),
  )
}

private fun DrawScope.drawTankFloor(
  sandId: String?,
  lighting: TankLightingPalette,
  floorY: Float,
  sx: Float,
  sy: Float,
  t: Float,
) {
  when (sandId) {
    "sand_white" -> drawWhiteSandTankBed(floorY, sx, sy, t, lighting.isNight)
    "sand_black" -> drawBlackSandTankBed(floorY, sx, sy, t, lighting.isNight)
    "pink_coral_sand" -> drawPinkCoralSandTankBed(floorY, sx, sy, t, lighting.isNight)
    "golden_sand" -> drawGoldenSandTankBed(floorY, sx, sy, t, lighting.isNight)
    else -> {
      val dune = Path().apply {
        moveTo(0f, floorY + 2f * sy)
        quadraticTo(size.width * 0.25f, floorY - 6f * sy, size.width * 0.52f, floorY + 3f * sy)
        quadraticTo(size.width * 0.78f, floorY - 4f * sy, size.width, floorY + 2f * sy)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
      }
      drawPath(
        path = dune,
        brush = Brush.verticalGradient(
          colors = listOf(lighting.bedTop, lighting.bedDeep, Color(0xFF061520)),
          startY = floorY - 6f * sy,
          endY = size.height,
        ),
      )
    }
  }
}

private fun DrawScope.drawSingleSwimmingFish(
  fish: SwimmingFishState,
  mood: Double,
  animTimeMs: Long,
  t: Float,
  sx: Float,
  sy: Float,
  unit: Float,
  showFishLabels: Boolean,
  labelPaint: Paint,
  labelShadowPaint: Paint,
  isAllDead: Boolean = false,
  growthScale: Float = 1f,
  isTrulySick: Boolean = false,
) {
  val isFishSick = isTrulySick || mood < GameConfig.SICK_HAPPINESS_THRESHOLD
  val isFishBright = !isAllDead && !isTrulySick && mood >= GameConfig.BRIGHT_MOOD_THRESHOLD
  val spriteSet = FishSprites.get(fish.speciesId, fish.colorVariant)
  val localTime = animTimeMs + fish.frameOffsetMs
  val bmp = when {
    isAllDead -> spriteSet.sickFrames[0]
    isFishSick -> {
      val idx = ((localTime / 480L) % spriteSet.sickFrames.size.toLong()).toInt()
      spriteSet.sickFrames[idx]
    }
    else -> {
      val frameMs = if (isFishBright) 125L else 155L
      val idx = ((localTime / frameMs) % spriteSet.frames.size.toLong()).toInt()
      spriteSet.frames[idx]
    }
  }

  val bobAmp = when {
    isAllDead -> 2.4f
    isFishSick -> 3.0f
    isFishBright -> 6.6f
    else -> 5.2f
  }
  val bobFreq = when {
    isAllDead -> 0.9f
    isFishSick -> 1.3f
    isFishBright -> 2.9f
    else -> 2.4f
  }
  val bob = sin(t * bobFreq + fish.bobSeed) * bobAmp
  val centerX = fish.x * sx
  val centerY = (fish.y + bob) * sy

  val scaleFactor = FishSprites.tankScale(fish.speciesId) * growthScale
  val drawW = (bmp.width * unit * scaleFactor).roundToInt().coerceAtLeast(12)
  val drawH = (bmp.height * unit * scaleFactor).roundToInt().coerceAtLeast(10)
  val left = (centerX - drawW / 2f).roundToInt()
  val top = (centerY - drawH / 2f).roundToInt()

  // Bright & lively aura for 80+ mood fish
  if (isFishBright) {
    val pulse = 0.85f + 0.15f * sin(t * 3.5f + fish.bobSeed)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFFFFF4C2).copy(alpha = 0.28f * pulse), Color.Transparent),
        center = Offset(centerX, centerY),
        radius = drawW * 0.65f,
      ),
      radius = drawW * 0.65f,
      center = Offset(centerX, centerY),
    )
  }

  val flipFactor = fish.turnScaleX
  val drawScaleX = if (abs(flipFactor) < 0.08f) (if (flipFactor >= 0f) 0.08f else -0.08f) else flipFactor
  val drawScaleY = if (isAllDead) -1f else 1f
  val visualTilt = if (isAllDead) 0f else fish.tiltDegrees * (if (drawScaleX >= 0f) 1f else -1f)

  withTransform({
    rotate(degrees = visualTilt, pivot = Offset(centerX, centerY))
    scale(scaleX = drawScaleX, scaleY = drawScaleY, pivot = Offset(centerX, centerY))
  }) {
    drawImage(
      image = bmp,
      dstOffset = IntOffset(left, top),
      dstSize = IntSize(drawW, drawH),
      alpha = if (isAllDead) 0.86f else 1f,
      filterQuality = FilterQuality.None,
    )
    if (isAllDead) {
      val (eyeXFrac, eyeYFrac) = deadEyeOffsetFrac(fish.speciesId)
      val eyeCenter = Offset(left + drawW * eyeXFrac, top + drawH * eyeYFrac)
      val eyeR = (drawH * 0.085f).coerceAtLeast(3.2f)
      drawCircle(color = Color(0xFFE7EFF2), radius = eyeR * 1.15f, center = eyeCenter)
      val stroke = (eyeR * 0.42f).coerceAtLeast(1.4f)
      drawLine(
        color = Color(0xFF1A252B),
        start = Offset(eyeCenter.x - eyeR * 0.7f, eyeCenter.y - eyeR * 0.7f),
        end = Offset(eyeCenter.x + eyeR * 0.7f, eyeCenter.y + eyeR * 0.7f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFF1A252B),
        start = Offset(eyeCenter.x + eyeR * 0.7f, eyeCenter.y - eyeR * 0.7f),
        end = Offset(eyeCenter.x - eyeR * 0.7f, eyeCenter.y + eyeR * 0.7f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
      )
    }
  }

  // Reaction heart or grumpy bubble takes priority briefly when reacting to food/decor/light
  if (!isAllDead) {
    val activeReaction = fish.reaction
    if (activeReaction != null && fish.reactionTimer > 0f) {
      val alpha = (fish.reactionTimer / 0.6f).coerceIn(0f, 1f)
      val bx = centerX + (if (fish.facingRight) drawW * 0.34f else -drawW * 0.34f)
      val by = top - 16f * unit + sin(t * 4.5f + fish.bobSeed) * 2.5f * sy
      drawReactionBubble(
        center = Offset(bx, by),
        radius = (11.5f * unit).coerceAtLeast(8.5f),
        isLove = activeReaction == FishReaction.LOVE,
        alpha = alpha,
      )
    } else if (isTrulySick) {
      val pulse = 0.85f + 0.15f * sin(t * 5.2f + fish.bobSeed)
      val markX = centerX + (if (fish.facingRight) drawW * 0.30f else -drawW * 0.30f)
      val markY = top - 10f * unit + sin(t * 3.6f + fish.bobSeed) * 2.5f * sy
      drawVectorMedicalSickBadge(center = Offset(markX, markY), radius = (9.5f * unit * pulse).coerceAtLeast(7f))
    } else if (isFishSick) {
      val markX = centerX + (if (fish.facingRight) drawW * 0.30f else -drawW * 0.30f)
      val markY = top - 8f * unit + sin(t * 4f + fish.bobSeed) * 3f * sy
      drawVectorSickMark(center = Offset(markX, markY), radius = (7.5f * unit).coerceAtLeast(5.5f))
    } else if (isFishBright) {
      val sparkPhase = sin(t * 4.2f + fish.bobSeed)
      if (sparkPhase > 0.3f) {
        drawStarSparkle(
          center = Offset(centerX + (if (fish.facingRight) -drawW * 0.32f else drawW * 0.32f), top - 2f * sy),
          radius = (5.0f * unit * ((sparkPhase - 0.3f) / 0.7f)).coerceAtLeast(2.5f),
          color = Color(0xFFFFF4B8),
          alpha = 0.85f,
        )
      }
    }
  }

  if (showFishLabels || (isTrulySick && !isAllDead)) {
    val labelText = if (isTrulySick && !isAllDead) "${fish.name} [SICK]" else fish.name
    val ly = top - 5f * sy
    drawContext.canvas.nativeCanvas.drawText(labelText, centerX + 1.5f, ly + 1.5f, labelShadowPaint)
    drawContext.canvas.nativeCanvas.drawText(labelText, centerX, ly, labelPaint)
  }
}

private fun DrawScope.drawVectorMedicalSickBadge(center: Offset, radius: Float) {
  drawCircle(color = Color(0xFFE84F5E), radius = radius, center = center)
  drawCircle(color = Color.White, radius = radius, center = center, style = Stroke(width = (radius * 0.2f).coerceAtLeast(1.2f)))
  val cw = radius * 0.36f
  val cl = radius * 0.62f
  drawRoundRect(
    color = Color.White,
    topLeft = Offset(center.x - cw * 0.5f, center.y - cl),
    size = Size(cw, cl * 2f),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cw * 0.25f, cw * 0.25f),
  )
  drawRoundRect(
    color = Color.White,
    topLeft = Offset(center.x - cl, center.y - cw * 0.5f),
    size = Size(cl * 2f, cw),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cw * 0.25f, cw * 0.25f),
  )
}

private fun deadEyeOffsetFrac(speciesId: String): Pair<Float, Float> = when (speciesId) {
  "arowana" -> 0.80f to 0.45f
  "angelfish" -> 0.66f to 0.44f
  "discus" -> 0.68f to 0.42f
  "betta" -> 0.76f to 0.45f
  "zebra_danio" -> 0.77f to 0.46f
  "pearl_gourami" -> 0.74f to 0.47f
  "ram_cichlid" -> 0.71f to 0.47f
  "koi" -> 0.76f to 0.48f
  "flowerhorn" -> 0.74f to 0.48f
  "oscar" -> 0.74f to 0.46f
  else -> 0.73f to 0.45f
}

private fun DrawScope.drawVectorHeart(center: Offset, radius: Float, alpha: Float) {
  val heart = Path().apply {
    moveTo(center.x, center.y + radius * 0.78f)
    cubicTo(
      center.x - radius * 1.25f, center.y + radius * 0.05f,
      center.x - radius * 1.15f, center.y - radius * 0.92f,
      center.x, center.y - radius * 0.26f,
    )
    cubicTo(
      center.x + radius * 1.15f, center.y - radius * 0.92f,
      center.x + radius * 1.25f, center.y + radius * 0.05f,
      center.x, center.y + radius * 0.78f,
    )
    close()
  }
  drawPath(
    path = heart,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFA3B5).copy(alpha = alpha), Color(0xFFFF4F79).copy(alpha = alpha)),
      startY = center.y - radius * 0.8f,
      endY = center.y + radius * 0.8f,
    ),
  )
  drawPath(
    path = heart,
    color = Color(0xFF8C1D3E).copy(alpha = alpha),
    style = Stroke(width = (radius * 0.22f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawCircle(
    color = Color.White.copy(alpha = alpha * 0.85f),
    radius = radius * 0.19f,
    center = center + Offset(-radius * 0.34f, -radius * 0.28f),
  )
}

private fun DrawScope.drawVectorSickMark(center: Offset, radius: Float) {
  val drop = Path().apply {
    moveTo(center.x, center.y - radius * 1.05f)
    cubicTo(
      center.x + radius * 0.95f, center.y - radius * 0.1f,
      center.x + radius * 0.95f, center.y + radius * 0.95f,
      center.x, center.y + radius * 0.95f,
    )
    cubicTo(
      center.x - radius * 0.95f, center.y + radius * 0.95f,
      center.x - radius * 0.95f, center.y - radius * 0.1f,
      center.x, center.y - radius * 1.05f,
    )
    close()
  }
  drawPath(
    path = drop,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFB5F073), Color(0xFF56A844)),
      startY = center.y - radius,
      endY = center.y + radius,
    ),
  )
  drawPath(
    path = drop,
    color = Color(0xFF214A1F),
    style = Stroke(width = (radius * 0.22f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawCircle(
    color = Color(0xFFF0FFDA).copy(alpha = 0.88f),
    radius = radius * 0.22f,
    center = center + Offset(-radius * 0.24f, radius * 0.14f),
  )
}

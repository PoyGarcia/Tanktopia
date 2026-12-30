package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaOnPrimary
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark

enum class GuideTarget {
  FEED,
  CHECK,
  COINS,
  SHOP,
}

private data class GuideStepMeta(
  val target: GuideTarget,
  val titleRes: Int,
  val bulletRes: List<Int>,
  val icon: ImageVector,
  val accent: Color,
)

private val GUIDE_STEPS = listOf(
  GuideStepMeta(
    target = GuideTarget.FEED,
    titleRes = R.string.guide_care_title,
    bulletRes = listOf(
      R.string.guide_care_b1,
      R.string.guide_care_b2,
      R.string.guide_care_b3,
      R.string.guide_care_b4,
    ),
    icon = Icons.Default.Restaurant,
    accent = CoralAccent,
  ),
  GuideStepMeta(
    target = GuideTarget.CHECK,
    titleRes = R.string.guide_timers_title,
    bulletRes = listOf(
      R.string.guide_timers_b1,
      R.string.guide_timers_b2,
      R.string.guide_timers_b3,
    ),
    icon = Icons.Default.Schedule,
    accent = AquaPrimary,
  ),
  GuideStepMeta(
    target = GuideTarget.CHECK,
    titleRes = R.string.guide_health_title,
    bulletRes = listOf(
      R.string.guide_health_b1,
      R.string.guide_health_b2,
      R.string.guide_health_b3,
      R.string.guide_health_b4,
    ),
    icon = Icons.Default.Favorite,
    accent = KelpGreen,
  ),
  GuideStepMeta(
    target = GuideTarget.COINS,
    titleRes = R.string.guide_coins_title,
    bulletRes = listOf(
      R.string.guide_coins_b1,
      R.string.guide_coins_b2,
      R.string.guide_coins_b3,
      R.string.guide_coins_b4,
    ),
    icon = Icons.Default.MonetizationOn,
    accent = CoinGold,
  ),
  GuideStepMeta(
    target = GuideTarget.SHOP,
    titleRes = R.string.guide_shop_title,
    bulletRes = listOf(
      R.string.guide_shop_b1,
      R.string.guide_shop_b2,
      R.string.guide_shop_b3,
      R.string.guide_shop_b4,
    ),
    icon = Icons.Default.Storefront,
    accent = CoinGold,
  ),
  GuideStepMeta(
    target = GuideTarget.SHOP,
    titleRes = R.string.guide_levels_title,
    bulletRes = listOf(
      R.string.guide_levels_b1,
      R.string.guide_levels_b2,
      R.string.guide_levels_b3,
    ),
    icon = Icons.Default.Star,
    accent = AquaPrimary,
  ),
)

@Composable
fun FirstTimeGuideOverlay(
  stepIndex: Int,
  targetBounds: Map<GuideTarget, Rect>,
  onNext: () -> Unit,
  onBack: () -> Unit,
  onSkip: () -> Unit,
) {
  val totalSteps = GUIDE_STEPS.size
  val safeIndex = stepIndex.coerceIn(0, GUIDE_STEPS.lastIndex)
  val step = GUIDE_STEPS[safeIndex]
  val isFirstStep = safeIndex == 0
  val isLastStep = safeIndex == GUIDE_STEPS.lastIndex
  val targetRect = targetBounds[step.target]

  val density = LocalDensity.current
  val padPx = with(density) { 5.dp.toPx() }
  val cornerPx = with(density) { 10.dp.toPx() }
  val borderPx = with(density) { 3.dp.toPx() }

  val pulse by rememberInfiniteTransition(label = "guide_pulse").animateFloat(
    initialValue = 0.55f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(750),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "guide_pulse_alpha",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = { /* block background taps while guide is active */ },
      )
      .testTag("first_time_guide_overlay"),
  ) {
    // Dimmed overlay with crisp cutout around the highlighted control
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
      drawRect(color = Color.Black.copy(alpha = 0.62f))
      if (targetRect != null && !targetRect.isEmpty) {
        val left = (targetRect.left - padPx).coerceAtLeast(0f)
        val top = (targetRect.top - padPx).coerceAtLeast(0f)
        val width = (targetRect.width + padPx * 2f).coerceAtMost(size.width - left)
        val height = (targetRect.height + padPx * 2f).coerceAtMost(size.height - top)

        drawRoundRect(
          color = Color.Transparent,
          topLeft = Offset(left, top),
          size = Size(width, height),
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          blendMode = BlendMode.Clear,
        )
        drawRoundRect(
          color = CoinGold.copy(alpha = pulse),
          topLeft = Offset(left, top),
          size = Size(width, height),
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          style = Stroke(width = borderPx),
        )
      }
    }

    // Compact bullet-point guide card tuned for 6.5-inch landscape screens
    PixelPanel(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(horizontal = 24.dp, vertical = 12.dp)
        .fillMaxWidth()
        .widthIn(max = 460.dp),
      backgroundColor = TankPanelDark.copy(alpha = 0.97f),
      borderColor = CoinGold,
      borderWidth = 2.dp,
      contentPadding = 14.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .background(AbyssDeep, RoundedCornerShape(10.dp))
                .border(1.5.dp, step.accent, RoundedCornerShape(10.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(step.icon, contentDescription = null, tint = step.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
              text = stringResource(step.titleRes),
              style = MaterialTheme.typography.titleLarge,
              color = SandCream,
              maxLines = 1,
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.guide_step_counter, safeIndex + 1, totalSteps),
            style = MaterialTheme.typography.labelMedium,
            color = CoinGold,
          )
        }

        Spacer(Modifier.height(10.dp))

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          step.bulletRes.forEach { bulletId ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .padding(top = 6.dp)
                  .size(6.dp)
                  .background(step.accent, CircleShape),
              )
              Text(
                text = stringResource(bulletId),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                color = SandCream,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Step progress dots
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(totalSteps) { idx ->
            val active = idx == safeIndex
            Box(
              modifier = Modifier
                .padding(horizontal = 3.5.dp)
                .size(if (active) 9.dp else 6.dp)
                .background(
                  color = if (active) CoinGold else TankBorderHighlight.copy(alpha = 0.6f),
                  shape = CircleShape,
                ),
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onSkip,
            modifier = Modifier
              .height(48.dp)
              .testTag("guide_skip_button"),
          ) {
            Text(
              text = stringResource(R.string.guide_skip),
              style = MaterialTheme.typography.labelLarge,
              color = SandMuted,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (!isFirstStep) {
              OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("guide_back_button"),
              ) {
                Text(
                  text = stringResource(R.string.guide_back),
                  style = MaterialTheme.typography.labelLarge,
                  color = SandCream,
                )
              }
            }

            Button(
              onClick = onNext,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isLastStep) CoinGold else AquaPrimary,
                contentColor = AquaOnPrimary,
              ),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 18.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("guide_next_button"),
            ) {
              Text(
                text = stringResource(if (isLastStep) R.string.guide_done else R.string.guide_next),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

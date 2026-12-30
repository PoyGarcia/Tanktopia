package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.DayPhase
import com.example.ui.art.CoinArt
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.CoralShadow
import com.example.ui.theme.CreamBubbleBottom
import com.example.ui.theme.CreamBubbleMid
import com.example.ui.theme.CreamBubbleRim
import com.example.ui.theme.CreamBubbleTop
import com.example.ui.theme.CreamIconInk
import com.example.ui.theme.CreamLabelBg
import com.example.ui.theme.DeepTealDark
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.DeepTealStroke
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.GlassBubbleFillBottom
import com.example.ui.theme.GlassBubbleFillMid
import com.example.ui.theme.GlassBubbleFillTop
import com.example.ui.theme.GlassBubbleRim
import com.example.ui.theme.GlassEdgeHighlight
import com.example.ui.theme.GlassPanelBottom
import com.example.ui.theme.GlassPanelTop
import com.example.ui.theme.LiquidCleanliness
import com.example.ui.theme.LiquidXpEnd
import com.example.ui.theme.LiquidXpStart
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SeafoamCard
import com.example.ui.theme.SeafoamCardMuted
import com.example.ui.theme.SeafoamStroke
import com.example.ui.theme.SeafoamTextDark
import com.example.ui.theme.ShellCream
import com.example.ui.theme.ShellOutline
import com.example.ui.theme.SickCoral
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowDark
import com.example.ui.theme.SunnyYellowLight
import com.example.ui.theme.TubeGlassBack
import com.example.ui.theme.TubeGlassTint
import com.example.ui.theme.TubeOutline
import com.example.ui.theme.WoodGrainDark
import com.example.ui.theme.WoodGrainLight
import com.example.ui.theme.WoodHighlight
import com.example.ui.theme.WoodPanelBottom
import com.example.ui.theme.WoodPanelMid
import com.example.ui.theme.WoodPanelTop
import com.example.ui.theme.WoodTrimDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ==================== CUSTOM FLAT VECTOR CARTOON ICONS ====================

@Composable
fun FoodCanIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.068f
    val outline = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Shaker body (teal-blue tin with coral wrap band)
    val bodyLeft = w * 0.22f
    val bodyTop = h * 0.24f
    val bodyW = w * 0.56f
    val bodyH = h * 0.64f
    drawRoundRect(
      color = SeafoamCard,
      topLeft = Offset(bodyLeft, bodyTop),
      size = Size(bodyW, bodyH),
      cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
    )
    // Coral label band
    drawRect(
      color = CoralMain,
      topLeft = Offset(bodyLeft, h * 0.42f),
      size = Size(bodyW, h * 0.32f),
    )
    // Cute tiny fish emblem inside label
    val fishPath = Path().apply {
      moveTo(w * 0.38f, h * 0.58f)
      cubicTo(w * 0.44f, h * 0.48f, w * 0.58f, h * 0.49f, w * 0.62f, h * 0.58f)
      cubicTo(w * 0.58f, h * 0.67f, w * 0.44f, h * 0.68f, w * 0.38f, h * 0.58f)
      close()
    }
    val tail = Path().apply {
      moveTo(w * 0.40f, h * 0.58f)
      lineTo(w * 0.31f, h * 0.51f)
      lineTo(w * 0.31f, h * 0.65f)
      close()
    }
    drawPath(tail, color = SunnyYellow)
    drawPath(fishPath, color = SunnyYellow)
    drawCircle(color = DeepTealStroke, radius = w * 0.025f, center = Offset(w * 0.56f, h * 0.56f))

    // Left glossy stripe
    drawRoundRect(
      color = Color.White.copy(alpha = 0.35f),
      topLeft = Offset(bodyLeft + w * 0.07f, bodyTop + h * 0.05f),
      size = Size(w * 0.08f, bodyH - h * 0.10f),
      cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
    drawRoundRect(
      color = DeepTealStroke,
      topLeft = Offset(bodyLeft, bodyTop),
      size = Size(bodyW, bodyH),
      cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
      style = outline,
    )

    // Lid rim
    drawRoundRect(
      color = SunnyYellow,
      topLeft = Offset(w * 0.17f, h * 0.14f),
      size = Size(w * 0.66f, h * 0.16f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    drawRoundRect(
      color = DeepTealStroke,
      topLeft = Offset(w * 0.17f, h * 0.14f),
      size = Size(w * 0.66f, h * 0.16f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
      style = outline,
    )
    // Shaker dots
    drawCircle(DeepTealStroke, w * 0.028f, Offset(w * 0.36f, h * 0.22f))
    drawCircle(DeepTealStroke, w * 0.028f, Offset(w * 0.50f, h * 0.22f))
    drawCircle(DeepTealStroke, w * 0.028f, Offset(w * 0.64f, h * 0.22f))
  }
}

@Composable
fun SpongeIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    rotate(degrees = -12f, pivot = Offset(w * 0.48f, h * 0.55f)) {
      // Bottom scrub bevel
      drawRoundRect(
        color = SunnyYellowDark,
        topLeft = Offset(w * 0.14f, h * 0.38f),
        size = Size(w * 0.68f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
      )
      // Main bright sponge face
      drawRoundRect(
        color = SunnyYellow,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.68f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
      )
      // Top highlight
      drawRoundRect(
        color = SunnyYellowLight.copy(alpha = 0.72f),
        topLeft = Offset(w * 0.22f, h * 0.34f),
        size = Size(w * 0.36f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
      )
      // Cozy pores
      drawCircle(color = SunnyYellowDark.copy(alpha = 0.85f), radius = w * 0.055f, center = Offset(w * 0.31f, h * 0.49f))
      drawCircle(color = SunnyYellowDark.copy(alpha = 0.85f), radius = w * 0.042f, center = Offset(w * 0.52f, h * 0.44f))
      drawCircle(color = SunnyYellowDark.copy(alpha = 0.85f), radius = w * 0.050f, center = Offset(w * 0.66f, h * 0.53f))
      drawCircle(color = SunnyYellowDark.copy(alpha = 0.85f), radius = w * 0.032f, center = Offset(w * 0.46f, h * 0.58f))

      drawRoundRect(
        color = DeepTealStroke,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.68f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        style = stroke,
      )
    }

    // Two glossy floating soap bubbles
    drawCartoonBubbleDot(Offset(w * 0.75f, h * 0.22f), w * 0.11f)
    drawCartoonBubbleDot(Offset(w * 0.24f, h * 0.20f), w * 0.075f)
  }
}

private fun DrawScope.drawCartoonBubbleDot(center: Offset, radius: Float) {
  drawCircle(color = SeafoamCard.copy(alpha = 0.88f), radius = radius, center = center)
  drawCircle(color = Color.White, radius = radius * 0.3f, center = center + Offset(-radius * 0.3f, -radius * 0.3f))
  drawCircle(color = DeepTealStroke, radius = radius, center = center, style = Stroke(width = radius * 0.26f))
}

@Composable
fun MagnifyingGlassIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeW = w * 0.07f
    val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val lensCenter = Offset(w * 0.43f, h * 0.42f)
    val lensR = w * 0.26f

    // Handle (warm coral grip)
    drawLine(
      color = DeepTealStroke,
      start = Offset(w * 0.60f, h * 0.60f),
      end = Offset(w * 0.84f, h * 0.84f),
      strokeWidth = w * 0.20f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = CoralMain,
      start = Offset(w * 0.60f, h * 0.60f),
      end = Offset(w * 0.83f, h * 0.83f),
      strokeWidth = w * 0.11f,
      cap = StrokeCap.Round,
    )

    // Outer teal ring
    drawCircle(color = LiquidCleanliness, radius = lensR + strokeW * 0.9f, center = lensCenter)
    drawCircle(color = DeepTealStroke, radius = lensR + strokeW * 0.9f, center = lensCenter, style = outline)

    // Glass interior
    drawCircle(color = SeafoamCard, radius = lensR, center = lensCenter)
    drawArc(
      color = Color.White.copy(alpha = 0.85f),
      startAngle = 200f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = lensCenter - Offset(lensR * 0.72f, lensR * 0.72f),
      size = Size(lensR * 1.44f, lensR * 1.44f),
      style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
    )
    drawCircle(color = Color.White, radius = w * 0.036f, center = lensCenter + Offset(lensR * 0.36f, lensR * 0.34f))
    drawCircle(color = DeepTealStroke, radius = lensR, center = lensCenter, style = Stroke(width = strokeW * 0.78f))
  }
}

@Composable
fun ShopAwningIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val outline = Stroke(width = w * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Shop base
    drawRoundRect(
      color = SeafoamCard,
      topLeft = Offset(w * 0.18f, h * 0.42f),
      size = Size(w * 0.64f, h * 0.44f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    // Display window
    drawRoundRect(
      color = LiquidCleanliness.copy(alpha = 0.85f),
      topLeft = Offset(w * 0.28f, h * 0.54f),
      size = Size(w * 0.44f, h * 0.22f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    drawRoundRect(
      color = DeepTealStroke,
      topLeft = Offset(w * 0.18f, h * 0.42f),
      size = Size(w * 0.64f, h * 0.44f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
      style = outline,
    )

    // Striped awning roof
    val awningTop = h * 0.18f
    val awningBot = h * 0.44f
    val stripeCount = 5
    val sw = (w * 0.76f) / stripeCount
    for (i in 0 until stripeCount) {
      val left = w * 0.12f + i * sw
      drawRect(
        color = if (i % 2 == 0) CoralMain else SunnyYellowLight,
        topLeft = Offset(left, awningTop),
        size = Size(sw + 0.5f, awningBot - awningTop - h * 0.06f),
      )
      drawCircle(
        color = if (i % 2 == 0) CoralMain else SunnyYellowLight,
        radius = sw * 0.52f,
        center = Offset(left + sw * 0.5f, awningBot - h * 0.06f),
      )
    }
    drawRoundRect(
      color = DeepTealStroke,
      topLeft = Offset(w * 0.12f, awningTop),
      size = Size(w * 0.76f, awningBot - awningTop),
      cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
      style = outline,
    )
  }
}

@Composable
fun LightLampIcon(isOn: Boolean, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val outline = Stroke(width = w * 0.066f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val c = Offset(w * 0.50f, h * 0.44f)
    val r = w * 0.25f

    if (isOn) {
      // Flat cartoon sun-rays
      val rayColor = SunnyYellow
      val angles = listOf(-145f, -90f, -35f, 15f, 165f)
      angles.forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        val p1 = Offset(c.x + (r * 1.28f * cos(rad)).toFloat(), c.y + (r * 1.28f * sin(rad)).toFloat())
        val p2 = Offset(c.x + (r * 1.62f * cos(rad)).toFloat(), c.y + (r * 1.62f * sin(rad)).toFloat())
        drawLine(rayColor, p1, p2, strokeWidth = w * 0.075f, cap = StrokeCap.Round)
      }
    }

    // Screw base
    drawRoundRect(
      color = SeafoamCardMuted,
      topLeft = Offset(w * 0.37f, h * 0.68f),
      size = Size(w * 0.26f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
    )
    drawRoundRect(
      color = DeepTealStroke,
      topLeft = Offset(w * 0.37f, h * 0.68f),
      size = Size(w * 0.26f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
      style = outline,
    )

    // Bulb globe
    drawCircle(color = if (isOn) SunnyYellow else Color(0xFF9BBAC2), radius = r, center = c)
    if (isOn) {
      drawCircle(color = SunnyYellowLight, radius = r * 0.58f, center = c + Offset(-r * 0.18f, -r * 0.18f))
    } else {
      drawCircle(color = Color.White.copy(alpha = 0.4f), radius = r * 0.32f, center = c + Offset(-r * 0.28f, -r * 0.28f))
    }
    drawCircle(color = DeepTealStroke, radius = r, center = c, style = outline)
  }
}

@Composable
fun SettingsGearIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    val teeth = 8
    val outerR = w * 0.40f
    val innerR = w * 0.29f
    val path = Path()
    for (i in 0 until teeth * 2) {
      val a = (i * PI / teeth) - PI / 2
      val r = if (i % 2 == 0) outerR else innerR
      val pt = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
      if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color = SeafoamCard)
    drawPath(path, color = DeepTealStroke, style = Stroke(width = w * 0.068f, join = StrokeJoin.Round))
    drawCircle(color = DeepTealPanel, radius = w * 0.14f, center = c)
    drawCircle(color = DeepTealStroke, radius = w * 0.14f, center = c, style = Stroke(width = w * 0.055f))
  }
}

@Composable
fun FullnessDropIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val outline = Stroke(width = w * 0.09f, join = StrokeJoin.Round)
    // Cute round fish pellet bowl / food morsel
    val c = Offset(w * 0.5f, h * 0.5f)
    drawCircle(color = SunnyYellow, radius = w * 0.36f, center = c)
    drawCircle(color = SunnyYellowLight, radius = w * 0.16f, center = Offset(w * 0.39f, h * 0.39f))
    drawCircle(color = DeepTealStroke, radius = w * 0.36f, center = c, style = outline)
    // Little smile specks
    drawCircle(color = ShellOutline, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.56f))
    drawCircle(color = ShellOutline, radius = w * 0.045f, center = Offset(w * 0.44f, h * 0.62f))
  }
}

@Composable
fun CleanlinessDropletIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val drop = Path().apply {
      moveTo(w * 0.50f, h * 0.12f)
      cubicTo(w * 0.78f, h * 0.46f, w * 0.84f, h * 0.86f, w * 0.50f, h * 0.86f)
      cubicTo(w * 0.16f, h * 0.86f, w * 0.22f, h * 0.46f, w * 0.50f, h * 0.12f)
      close()
    }
    drawPath(drop, color = LiquidCleanliness)
    drawCircle(color = Color.White.copy(alpha = 0.8f), radius = w * 0.09f, center = Offset(w * 0.38f, h * 0.56f))
    drawPath(drop, color = DeepTealStroke, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
  }
}

@Composable
fun HappinessFaceIcon(isSad: Boolean = false, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    val r = w * 0.38f
    drawCircle(color = if (isSad) SickCoral else CoralLight, radius = r, center = c)
    drawCircle(color = DeepTealStroke, radius = r, center = c, style = Stroke(width = w * 0.085f))
    drawCircle(color = DeepTealStroke, radius = w * 0.055f, center = Offset(w * 0.37f, h * 0.43f))
    drawCircle(color = DeepTealStroke, radius = w * 0.055f, center = Offset(w * 0.63f, h * 0.43f))
    val mouth = Path().apply {
      if (isSad) {
        moveTo(w * 0.36f, h * 0.69f)
        quadraticTo(w * 0.50f, h * 0.56f, w * 0.64f, h * 0.69f)
      } else {
        moveTo(w * 0.34f, h * 0.60f)
        quadraticTo(w * 0.50f, h * 0.77f, w * 0.66f, h * 0.60f)
      }
    }
    drawPath(mouth, color = DeepTealStroke, style = Stroke(width = w * 0.075f, cap = StrokeCap.Round))
  }
}

@Composable
fun DayPhaseVectorIcon(phase: DayPhase, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    when (phase) {
      DayPhase.DAY -> {
        drawCircle(SunnyYellow, w * 0.25f, c)
        for (i in 0 until 8) {
          val a = Math.toRadians((i * 45).toDouble())
          val p1 = Offset(c.x + (w * 0.33f * cos(a)).toFloat(), c.y + (w * 0.33f * sin(a)).toFloat())
          val p2 = Offset(c.x + (w * 0.44f * cos(a)).toFloat(), c.y + (w * 0.44f * sin(a)).toFloat())
          drawLine(SunnyYellow, p1, p2, strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        }
      }
      DayPhase.DAWN, DayPhase.DUSK -> {
        drawArc(CoralLight, 180f, 180f, true, Offset(w * 0.20f, h * 0.32f), Size(w * 0.60f, h * 0.60f))
        drawLine(SunnyYellow, Offset(w * 0.14f, h * 0.64f), Offset(w * 0.86f, h * 0.64f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
      }
      DayPhase.NIGHT -> {
        val moon = Path().apply {
          addOval(Rect(w * 0.18f, h * 0.16f, w * 0.82f, h * 0.84f))
        }
        drawPath(moon, SunnyYellowLight)
        drawCircle(DeepTealPanel, w * 0.28f, Offset(w * 0.64f, h * 0.38f))
      }
    }
  }
}

// ==================== AQUARIUM WIDGETS ====================

@Composable
fun ShellCoinBadge(
  coins: Int,
  contentDescriptionText: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .semantics { contentDescription = contentDescriptionText }
      .testTag("coins_badge")
      .height(48.dp)
      .widthIn(min = 78.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      // Scalloped flat-vector seashell silhouette
      val shell = Path().apply {
        moveTo(w * 0.24f, h * 0.86f)
        lineTo(w * 0.06f, h * 0.56f)
        quadraticTo(w * 0.02f, h * 0.30f, w * 0.20f, h * 0.22f)
        quadraticTo(w * 0.30f, h * 0.06f, w * 0.50f, h * 0.06f)
        quadraticTo(w * 0.70f, h * 0.06f, w * 0.80f, h * 0.22f)
        quadraticTo(w * 0.98f, h * 0.30f, w * 0.94f, h * 0.56f)
        lineTo(w * 0.76f, h * 0.86f)
        quadraticTo(w * 0.50f, h * 0.96f, w * 0.24f, h * 0.86f)
        close()
      }
      // Subtle bottom shadow ridge
      drawPath(shell, color = SunnyYellowDark)
      val innerShell = Path().apply {
        moveTo(w * 0.26f, h * 0.78f)
        lineTo(w * 0.09f, h * 0.52f)
        quadraticTo(w * 0.06f, h * 0.31f, w * 0.23f, h * 0.23f)
        quadraticTo(w * 0.33f, h * 0.10f, w * 0.50f, h * 0.10f)
        quadraticTo(w * 0.67f, h * 0.10f, w * 0.77f, h * 0.23f)
        quadraticTo(w * 0.94f, h * 0.31f, w * 0.91f, h * 0.52f)
        lineTo(w * 0.74f, h * 0.78f)
        quadraticTo(w * 0.50f, h * 0.88f, w * 0.26f, h * 0.78f)
        close()
      }
      drawPath(innerShell, color = SunnyYellow)

      // Radiating scallop ridges
      val base = Offset(w * 0.50f, h * 0.84f)
      val ridgeTips = listOf(0.22f, 0.35f, 0.50f, 0.65f, 0.78f)
      ridgeTips.forEach { rx ->
        drawLine(
          color = ShellCream.copy(alpha = 0.78f),
          start = base,
          end = Offset(w * rx, h * 0.16f),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
      // Shell outline
      drawPath(shell, color = ShellOutline, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))
      // Little bottom hinge tab
      drawRoundRect(
        color = ShellCream,
        topLeft = Offset(w * 0.38f, h * 0.81f),
        size = Size(w * 0.24f, h * 0.11f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawRoundRect(
        color = ShellOutline,
        topLeft = Offset(w * 0.38f, h * 0.81f),
        size = Size(w * 0.24f, h * 0.11f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx()),
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 3.dp),
    ) {
      CoinArt(modifier = Modifier.size(16.dp))
      Text(
        text = "$coins",
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = ShellOutline,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun WaveXpBar(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val safeFrac = progress.coerceIn(0f, 1f)
  val phase by rememberInfiniteTransition(label = "xp_wave").animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
    label = "xp_wave_phase",
  )

  Canvas(
    modifier = modifier
      .height(10.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(DeepTealDark)
      .border(1.2.dp, SeafoamStroke.copy(alpha = 0.65f), RoundedCornerShape(6.dp)),
  ) {
    val w = size.width
    val h = size.height
    if (safeFrac <= 0.005f) return@Canvas
    val fillW = (w * safeFrac).coerceAtLeast(h * 0.7f)

    // Wave-shaped right/top liquid fill clipped inside the pill
    val wavePath = Path().apply {
      moveTo(0f, h)
      val waveTop = h * 0.28f
      val amp = h * 0.19f
      var x = 0f
      while (x <= fillW) {
        val y = waveTop + sin((x / 18f) + phase) * amp
        lineTo(x, y)
        x += 3f
      }
      lineTo(fillW, h)
      close()
    }
    drawPath(
      path = wavePath,
      brush = Brush.horizontalGradient(listOf(LiquidXpStart, LiquidXpEnd), startX = 0f, endX = fillW.coerceAtLeast(1f)),
    )
    // Bright foam crest
    val crestPath = Path().apply {
      val waveTop = h * 0.28f
      val amp = h * 0.19f
      var x = 0f
      while (x <= fillW) {
        val y = waveTop + sin((x / 18f) + phase) * amp
        if (x == 0f) moveTo(x, y) else lineTo(x, y)
        x += 3f
      }
    }
    drawPath(crestPath, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
  }
}

@Composable
fun GlassCareTube(
  value: Double,
  maxValue: Double,
  displayText: String,
  warnBelow: Double,
  liquidColor: Color,
  liquidTopColor: Color,
  wavePhaseOffset: Float,
  contentDesc: String,
  icon: @Composable () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fraction = (value / maxValue.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
  val isLow = value < warnBelow
  val isWarn = !isLow && value < warnBelow + 15.0
  val fillCol = when {
    isLow -> SickCoral
    isWarn -> AmberWarn
    else -> liquidColor
  }
  val topCol = when {
    isLow -> CoralLight
    isWarn -> SunnyYellowLight
    else -> liquidTopColor
  }

  val animTime by rememberInfiniteTransition(label = "tube_wave").animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
    label = "tube_phase",
  )

  Row(
    modifier = modifier
      .height(34.dp)
      .semantics { contentDescription = contentDesc },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Icon socket resting flush on the left of the glass tube
    Box(
      modifier = Modifier
        .size(28.dp)
        .background(SeafoamCard, CircleShape)
        .border(1.8.dp, TubeOutline, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      icon()
    }
    Spacer(Modifier.width(3.dp))
    // Rounded glass tube with gently sloshing liquid
    Box(
      modifier = Modifier
        .weight(1f)
        .height(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val r = h * 0.5f
        val tubePath = Path().apply {
          addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w, h, CornerRadius(r, r)))
        }
        // Glass backing
        drawPath(tubePath, color = TubeGlassBack)
        drawPath(
          tubePath,
          brush = Brush.verticalGradient(listOf(TubeGlassBack, TubeGlassTint)),
        )
        // Animated liquid clipped inside tube
        clipPath(tubePath) {
          if (fraction > 0.01f) {
            val fillEdge = (w * fraction).coerceIn(h * 0.4f, w)
            val liquidPath = Path().apply {
              moveTo(0f, 0f)
              val topWaveAmp = h * 0.14f
              var y = 0f
              while (y <= h) {
                val slosh = sin((y / 6.5f) + animTime + wavePhaseOffset) * topWaveAmp
                val edgeX = (fillEdge + slosh).coerceIn(0f, w)
                lineTo(edgeX, y)
                y += 3f
              }
              lineTo(0f, h)
              close()
            }
            drawPath(
              liquidPath,
              brush = Brush.verticalGradient(listOf(topCol, fillCol)),
            )
            // Soft rising bubble dots inside the liquid
            val b1x = ((fillEdge * 0.30f) + sin(animTime + wavePhaseOffset) * 2.5f).coerceIn(4f, fillEdge - 3f)
            val b1y = h * (0.78f - ((animTime / (2f * PI.toFloat()) + wavePhaseOffset * 0.1f) % 1f) * 0.56f)
            drawCircle(Color.White.copy(alpha = 0.55f), radius = h * 0.085f, center = Offset(b1x, b1y))
            if (fillEdge > w * 0.42f) {
              val b2x = (fillEdge * 0.68f).coerceIn(8f, fillEdge - 4f)
              val b2y = h * (0.80f - (((animTime / (2f * PI.toFloat())) + 0.5f + wavePhaseOffset * 0.1f) % 1f) * 0.56f)
              drawCircle(Color.White.copy(alpha = 0.45f), radius = h * 0.07f, center = Offset(b2x, b2y))
            }
          }
          // Glossy glass reflection strip near top
          drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(r * 0.55f, h * 0.14f),
            size = Size(w - r * 1.1f, h * 0.22f),
            cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
          )
        }
        // Crisp glass outline + tiny cork/teal end cap line
        drawPath(tubePath, color = TubeOutline, style = Stroke(width = 1.9.dp.toPx()))
      }

      Text(
        text = displayText,
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = if (isLow) DeepTealStroke else SeafoamTextDark,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 6.dp),
      )
    }
  }
}

@Composable
fun GlassyStandRail(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val railShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
  Box(
    modifier = modifier
      .clip(railShape)
      .background(
        Brush.horizontalGradient(
          colors = listOf(WoodPanelTop, WoodPanelMid, WoodPanelBottom),
        ),
      ),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      val cornerR = 24.dp.toPx()

      // Soft vertical wood planks sheen
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0x26FFE0B5),
            Color.Transparent,
            Color(0x2B2C1406),
          ),
        ),
      )

      // Subtle curved wood grain lines
      val grainOffsets = listOf(0.18f, 0.34f, 0.52f, 0.70f, 0.86f)
      grainOffsets.forEachIndexed { idx, fx ->
        val baseX = w * fx
        val sway = if (idx % 2 == 0) 6.dp.toPx() else -5.dp.toPx()
        val grainPath = Path().apply {
          moveTo(baseX, 0f)
          cubicTo(
            baseX + sway, h * 0.28f,
            baseX - sway, h * 0.62f,
            baseX + sway * 0.4f, h,
          )
        }
        drawPath(
          path = grainPath,
          color = if (idx % 2 == 0) WoodGrainDark else WoodGrainLight,
          style = Stroke(width = if (idx == 2) 2.2.dp.toPx() else 1.4.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      // Cozy plank seam
      val seamX = w * 0.50f
      drawLine(
        color = WoodTrimDark.copy(alpha = 0.24f),
        start = Offset(seamX, 0f),
        end = Offset(seamX, h),
        strokeWidth = 1.2.dp.toPx(),
      )

      // Soft rounded inner-left wood bevel highlight + dark outer trim matching exact circular clip radius
      val halfStroke = 1.5.dp.toPx()
      val innerR = (cornerR - halfStroke).coerceAtLeast(1f)
      val edgePath = Path().apply {
        moveTo(w, halfStroke)
        lineTo(cornerR, halfStroke)
        arcTo(
          rect = androidx.compose.ui.geometry.Rect(
            left = halfStroke,
            top = halfStroke,
            right = halfStroke + innerR * 2f,
            bottom = halfStroke + innerR * 2f,
          ),
          startAngleDegrees = -90f,
          sweepAngleDegrees = -90f,
          forceMoveTo = false,
        )
        lineTo(halfStroke, h - cornerR)
        arcTo(
          rect = androidx.compose.ui.geometry.Rect(
            left = halfStroke,
            top = h - halfStroke - innerR * 2f,
            right = halfStroke + innerR * 2f,
            bottom = h - halfStroke,
          ),
          startAngleDegrees = 180f,
          sweepAngleDegrees = -90f,
          forceMoveTo = false,
        )
        lineTo(w, h - halfStroke)
      }
      drawPath(
        path = edgePath,
        color = WoodTrimDark.copy(alpha = 0.85f),
        style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
      drawLine(
        color = WoodHighlight.copy(alpha = 0.55f),
        start = Offset(4.5.dp.toPx(), cornerR),
        end = Offset(4.5.dp.toPx(), h - cornerR),
        strokeWidth = 1.8.dp.toPx(),
      )
    }
    content()
  }
}

@Composable
fun BubbleActionButton(
  label: String,
  badgeText: String? = null,
  subText: String? = null,
  isSelected: Boolean,
  rewardReady: Boolean,
  onClick: () -> Unit,
  contentDescriptionText: String,
  testTag: String,
  modifier: Modifier = Modifier,
  icon: @Composable () -> Unit,
) {
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 1.10f else 1.0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "bubble_scale",
  )
  val glowAlpha by animateFloatAsState(
    targetValue = if (isSelected) 0.65f else if (rewardReady) 0.28f else 0f,
    animationSpec = tween(220),
    label = "bubble_glow",
  )
  val glowColor = if (isSelected) CoralLight else SunnyYellowLight

  val interaction = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .semantics { contentDescription = contentDescriptionText }
      .testTag(testTag)
      .width(68.dp)
      .height(52.dp)
      .clickable(
        interactionSource = interaction,
        indication = ripple(bounded = false, radius = 32.dp, color = glowColor),
        role = Role.Button,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Soft outer glow halo when selected (coral) or reward ready (warm yellow)
    if (glowAlpha > 0.02f) {
      Canvas(modifier = Modifier.size(58.dp).scale(scale)) {
        drawCircle(
          brush = Brush.radialGradient(
            listOf(glowColor.copy(alpha = glowAlpha), glowColor.copy(alpha = 0f)),
          ),
          radius = size.minDimension * 0.56f,
        )
      }
    }

    // Cream bubble button (turns coral when selected)
    Box(
      modifier = Modifier
        .size(44.dp)
        .scale(scale),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.47f
        if (isSelected) {
          drawCircle(
            brush = Brush.radialGradient(
              listOf(CoralLight, CoralMain, CoralShadow),
              center = c + Offset(-r * 0.25f, -r * 0.28f),
              radius = r * 1.48f,
            ),
            radius = r,
            center = c,
          )
        } else {
          drawCircle(
            brush = Brush.radialGradient(
              listOf(CreamBubbleTop, CreamBubbleMid, CreamBubbleBottom),
              center = c + Offset(-r * 0.28f, -r * 0.30f),
              radius = r * 1.48f,
            ),
            radius = r,
            center = c,
          )
        }
        // Glossy specular bubble arc
        drawArc(
          color = Color.White.copy(alpha = if (isSelected) 0.72f else 0.90f),
          startAngle = 204f,
          sweepAngle = 64f,
          useCenter = false,
          topLeft = Offset(c.x - r * 0.73f, c.y - r * 0.73f),
          size = Size(r * 1.46f, r * 1.46f),
          style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.88f),
          radius = r * 0.095f,
          center = Offset(c.x + r * 0.39f, c.y - r * 0.35f),
        )
        // Warm wood rim border
        drawCircle(
          color = if (isSelected) CoralLight else CreamBubbleRim,
          radius = r,
          center = c,
          style = Stroke(width = if (isSelected) 2.0.dp.toPx() else 1.5.dp.toPx()),
        )
      }
      Box(modifier = Modifier.size(23.dp).padding(bottom = 2.dp), contentAlignment = Alignment.Center) {
        icon()
      }
    }

    // Small count / ready badge tucked top-right
    if (badgeText != null) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(end = 4.dp, top = 0.dp)
          .background(SunnyYellow, RoundedCornerShape(8.dp))
          .border(1.1.dp, ShellOutline, RoundedCornerShape(8.dp))
          .padding(horizontal = 4.dp),
      ) {
        Text(badgeText, fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = ShellOutline, lineHeight = 11.sp)
      }
    } else if (rewardReady) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(end = 9.dp, top = 2.dp)
          .size(10.dp)
          .background(SunnyYellow, CircleShape)
          .border(1.3.dp, Color.White, CircleShape),
      )
    }

    // Readable pill caption along bottom edge of bubble
    val caption = if (subText != null && !rewardReady) subText else label
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .background(
          color = if (isSelected) CoralMain else CreamLabelBg,
          shape = RoundedCornerShape(8.dp),
        )
        .border(
          width = 1.dp,
          color = if (isSelected) CoralLight.copy(alpha = 0.9f) else CreamBubbleRim.copy(alpha = 0.85f),
          shape = RoundedCornerShape(8.dp),
        )
        .padding(horizontal = 5.dp),
    ) {
      Text(
        text = caption,
        fontFamily = FredokaFont,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
        fontSize = 9.5.sp,
        lineHeight = 11.5.sp,
        color = if (isSelected) Color.White else CreamIconInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

// ---- Simple Crisp Icons for Warm Wood Tank Sidebar ----

@Composable
fun WhiteFoodIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.22f, h * 0.28f),
      size = Size(w * 0.56f, h * 0.56f),
      cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
      style = stroke,
    )
    drawRoundRect(
      color = tint.copy(alpha = 0.86f),
      topLeft = Offset(w * 0.28f, h * 0.45f),
      size = Size(w * 0.44f, h * 0.22f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.16f, h * 0.14f),
      size = Size(w * 0.68f, h * 0.16f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
  }
}

@Composable
fun WhiteMedicineIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.34f, h * 0.12f),
      size = Size(w * 0.32f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
    )
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.20f, h * 0.30f),
      size = Size(w * 0.60f, h * 0.58f),
      cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
      style = stroke,
    )
    // Medical cross inside bottle
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.43f, h * 0.42f),
      size = Size(w * 0.14f, h * 0.34f),
      cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.33f, h * 0.52f),
      size = Size(w * 0.34f, h * 0.14f),
      cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
  }
}

@Composable
fun WhiteSpongeIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.086f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val pore = if (tint == Color.White) Color(0x55062834) else Color(0x44FFFBF2)
    rotate(degrees = -12f, pivot = Offset(w * 0.48f, h * 0.55f)) {
      drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.15f, h * 0.34f),
        size = Size(w * 0.66f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.15f, w * 0.15f),
      )
      drawCircle(pore, w * 0.06f, Offset(w * 0.33f, h * 0.50f))
      drawCircle(pore, w * 0.045f, Offset(w * 0.54f, h * 0.46f))
      drawCircle(pore, w * 0.055f, Offset(w * 0.66f, h * 0.61f))
      drawCircle(pore, w * 0.04f, Offset(w * 0.42f, h * 0.64f))
    }
    drawCircle(tint, w * 0.10f, Offset(w * 0.76f, h * 0.21f), style = stroke)
    drawCircle(tint, w * 0.065f, Offset(w * 0.24f, h * 0.20f), style = stroke)
  }
}

@Composable
fun WhiteMagnifyIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val lensCenter = Offset(w * 0.43f, h * 0.42f)
    val lensR = w * 0.26f
    drawLine(
      color = tint,
      start = Offset(w * 0.62f, h * 0.62f),
      end = Offset(w * 0.84f, h * 0.84f),
      strokeWidth = w * 0.13f,
      cap = StrokeCap.Round,
    )
    drawCircle(tint.copy(alpha = 0.20f), radius = lensR, center = lensCenter)
    drawCircle(tint, radius = lensR, center = lensCenter, style = Stroke(w * 0.10f))
    drawArc(
      color = tint,
      startAngle = 200f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = lensCenter - Offset(lensR * 0.62f, lensR * 0.62f),
      size = Size(lensR * 1.24f, lensR * 1.24f),
      style = Stroke(w * 0.055f, cap = StrokeCap.Round),
    )
  }
}

@Composable
fun WhiteShopIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.18f, h * 0.44f),
      size = Size(w * 0.64f, h * 0.40f),
      cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
      style = stroke,
    )
    val awning = Path().apply {
      moveTo(w * 0.12f, h * 0.42f)
      lineTo(w * 0.20f, h * 0.18f)
      lineTo(w * 0.80f, h * 0.18f)
      lineTo(w * 0.88f, h * 0.42f)
      close()
    }
    drawPath(awning, tint)
    drawRoundRect(
      color = tint.copy(alpha = 0.82f),
      topLeft = Offset(w * 0.36f, h * 0.56f),
      size = Size(w * 0.28f, h * 0.26f),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
  }
}

@Composable
fun WhiteLightIcon(isOn: Boolean, tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.50f, h * 0.44f)
    val r = w * 0.24f
    if (isOn) {
      val angles = listOf(-145f, -90f, -35f, 15f, 165f)
      angles.forEach { deg ->
        val rad = Math.toRadians(deg.toDouble())
        val p1 = Offset(c.x + (r * 1.32f * cos(rad)).toFloat(), c.y + (r * 1.32f * sin(rad)).toFloat())
        val p2 = Offset(c.x + (r * 1.66f * cos(rad)).toFloat(), c.y + (r * 1.66f * sin(rad)).toFloat())
        drawLine(tint, p1, p2, strokeWidth = w * 0.08f, cap = StrokeCap.Round)
      }
    }
    drawRoundRect(
      color = tint.copy(alpha = 0.84f),
      topLeft = Offset(w * 0.38f, h * 0.69f),
      size = Size(w * 0.24f, h * 0.16f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    if (isOn) {
      drawCircle(tint, radius = r, center = c)
    } else {
      drawCircle(tint, radius = r, center = c, style = Stroke(w * 0.095f))
    }
  }
}

@Composable
fun WhiteSettingsIcon(tint: Color = Color.White, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    val teeth = 8
    val outerR = w * 0.40f
    val innerR = w * 0.28f
    val path = Path()
    for (i in 0 until teeth * 2) {
      val a = (i * PI / teeth) - PI / 2
      val r = if (i % 2 == 0) outerR else innerR
      val pt = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
      if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, tint)
    drawCircle(if (tint == Color.White) Color(0x66062834) else CreamBubbleMid, radius = w * 0.145f, center = c)
  }
}

@Composable
fun WhiteCameraIcon(tint: Color = CreamIconInk, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Camera top hump
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.30f, h * 0.18f),
      size = Size(w * 0.28f, h * 0.18f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )
    // Camera body
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.10f, h * 0.28f),
      size = Size(w * 0.80f, h * 0.52f),
      cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
    )
    // Lens cutout
    val lensBg = if (tint == Color.White) Color(0xFFDF6C58) else CreamBubbleMid
    drawCircle(color = lensBg, radius = w * 0.19f, center = Offset(w * 0.50f, h * 0.55f))
    drawCircle(color = tint, radius = w * 0.105f, center = Offset(w * 0.50f, h * 0.55f))
    // Tiny glint / flash dot
    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = w * 0.045f, center = Offset(w * 0.46f, h * 0.51f))
    drawCircle(color = lensBg, radius = w * 0.055f, center = Offset(w * 0.77f, h * 0.40f))
  }
}

@Composable
fun WhiteGamesIcon(tint: Color = CreamIconInk, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Gamepad silhouette
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.09f, h * 0.28f),
      size = Size(w * 0.82f, h * 0.46f),
      cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
    )
    // D-pad cutout on left
    val cut = if (tint == Color.White) Color(0xFFDF6C58) else CreamBubbleMid
    drawRoundRect(
      color = cut,
      topLeft = Offset(w * 0.22f, h * 0.46f),
      size = Size(w * 0.22f, h * 0.095f),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
    drawRoundRect(
      color = cut,
      topLeft = Offset(w * 0.285f, h * 0.395f),
      size = Size(w * 0.09f, h * 0.225f),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
    // Two action buttons on right
    drawCircle(color = cut, radius = w * 0.058f, center = Offset(w * 0.65f, h * 0.56f))
    drawCircle(color = cut, radius = w * 0.058f, center = Offset(w * 0.75f, h * 0.45f))
  }
}

@Composable
fun RoundCreamTankButton(
  label: String,
  onClick: () -> Unit,
  contentDescriptionText: String,
  testTag: String,
  modifier: Modifier = Modifier,
  showCoralHighlight: Boolean = false,
  badgeDot: Boolean = false,
  icon: @Composable () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  Column(
    modifier = modifier
      .semantics { contentDescription = contentDescriptionText }
      .testTag(testTag)
      .clip(RoundedCornerShape(16.dp))
      .clickable(
        interactionSource = interaction,
        indication = ripple(bounded = false, radius = 28.dp, color = CoralLight),
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = 2.dp, vertical = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(44.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.47f
        if (showCoralHighlight) {
          drawCircle(
            brush = Brush.radialGradient(
              listOf(CoralLight, CoralMain, CoralShadow),
              center = c + Offset(-r * 0.25f, -r * 0.28f),
              radius = r * 1.48f,
            ),
            radius = r,
            center = c,
          )
        } else {
          drawCircle(
            brush = Brush.radialGradient(
              listOf(CreamBubbleTop, CreamBubbleMid, CreamBubbleBottom),
              center = c + Offset(-r * 0.28f, -r * 0.30f),
              radius = r * 1.48f,
            ),
            radius = r,
            center = c,
          )
        }
        drawArc(
          color = Color.White.copy(alpha = if (showCoralHighlight) 0.72f else 0.90f),
          startAngle = 204f,
          sweepAngle = 64f,
          useCenter = false,
          topLeft = Offset(c.x - r * 0.73f, c.y - r * 0.73f),
          size = Size(r * 1.46f, r * 1.46f),
          style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.88f),
          radius = r * 0.095f,
          center = Offset(c.x + r * 0.39f, c.y - r * 0.35f),
        )
        drawCircle(
          color = if (showCoralHighlight) CoralLight else CreamBubbleRim,
          radius = r,
          center = c,
          style = Stroke(width = if (showCoralHighlight) 2.0.dp.toPx() else 1.7.dp.toPx()),
        )
      }
      Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        icon()
      }
      if (badgeDot) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 3.dp, top = 3.dp)
            .size(10.dp)
            .background(SunnyYellow, CircleShape)
            .border(1.2.dp, ShellOutline, CircleShape),
        )
      }
    }
    Box(
      modifier = Modifier
        .background(CreamLabelBg, RoundedCornerShape(8.dp))
        .border(1.dp, CreamBubbleRim.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
        .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
      Text(
        text = label,
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
        color = CreamIconInk,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun CoralPrimaryButton(
  text: String,
  enabled: Boolean = true,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (enabled) CoralMain else SeafoamCardMuted
  val shadow = if (enabled) CoralShadow else SeafoamStroke
  val fg = if (enabled) CoralOnMain else SeafoamTextDark.copy(alpha = 0.55f)
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(shadow)
      .border(2.dp, DeepTealStroke, RoundedCornerShape(16.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(bottom = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(bg, RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun SeafoamOutlineButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(SeafoamCardMuted)
      .border(2.dp, DeepTealStroke, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(bottom = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(SeafoamCard, RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = SeafoamTextDark,
        maxLines = 1,
      )
    }
  }
}

package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark
import kotlin.math.roundToInt

/**
 * Renders a pixel art ImageBitmap with FilterQuality.None (nearest-neighbor, no smoothing).
 */
@Composable
fun PixelSprite(
  bitmap: ImageBitmap,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  flipHorizontal: Boolean = false,
) {
  Canvas(
    modifier = if (contentDescription != null) {
      modifier.semantics { this.contentDescription = contentDescription }
    } else {
      modifier
    },
  ) {
    val srcW = bitmap.width.toFloat()
    val srcH = bitmap.height.toFloat()
    val scale = minOf(size.width / srcW, size.height / srcH)
    val drawW = (srcW * scale).roundToInt().coerceAtLeast(1)
    val drawH = (srcH * scale).roundToInt().coerceAtLeast(1)
    val offsetX = ((size.width - drawW) / 2f).roundToInt()
    val offsetY = ((size.height - drawH) / 2f).roundToInt()

    withTransform({
      if (flipHorizontal) {
        scale(scaleX = -1f, scaleY = 1f, pivot = center)
      }
    }) {
      drawImage(
        image = bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(bitmap.width, bitmap.height),
        dstOffset = IntOffset(offsetX, offsetY),
        dstSize = IntSize(drawW, drawH),
        filterQuality = FilterQuality.None,
      )
    }
  }
}

/**
 * Cozy rounded container panel matching the upgraded Phase 5 UI style.
 */
@Composable
fun PixelPanel(
  modifier: Modifier = Modifier,
  backgroundColor: Color = TankPanelDark.copy(alpha = 0.88f),
  borderColor: Color = TankBorderHighlight,
  borderWidth: Dp = 1.5.dp,
  cornerRadius: Dp = 14.dp,
  contentPadding: Dp = 12.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .clip(shape)
      .background(backgroundColor, shape)
      .border(width = borderWidth, color = borderColor, shape = shape)
      .padding(contentPadding),
    content = content,
  )
}

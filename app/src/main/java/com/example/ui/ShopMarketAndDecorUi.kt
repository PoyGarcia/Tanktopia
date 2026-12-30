package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GameConfig
import com.example.game.data.PlacedDecorEntity
import com.example.ui.art.CoinArt
import com.example.ui.art.SampleItemArtCanvas
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.CoralShadow
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.DeepTealStroke
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SeafoamCard
import com.example.ui.theme.SeafoamCardMuted
import com.example.ui.theme.SeafoamStroke
import com.example.ui.theme.SeafoamTextDark
import com.example.ui.theme.SickCoral
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowDark
import com.example.ui.theme.TankPanelDark

internal sealed interface SellTarget {
  val item: GameConfig.ShopItem
  val ownedLevel: Int
  val refundCoins: Int
  val statusLabel: String?
  val testTagSuffix: String

  data class Standard(
    override val item: GameConfig.ShopItem,
    override val ownedLevel: Int,
    override val refundCoins: Int,
    val isEquipped: Boolean,
  ) : SellTarget {
    override val statusLabel: String? = if (isEquipped) "Equipped" else null
    override val testTagSuffix: String = "item_${item.id}"
  }

  data class Decor(
    val entity: PlacedDecorEntity,
    override val item: GameConfig.ShopItem,
    override val refundCoins: Int,
  ) : SellTarget {
    override val ownedLevel: Int = 1
    override val statusLabel: String = if (entity.isPlaced) "Placed" else "Stored"
    override val testTagSuffix: String = "decor_${entity.id}"
  }
}

@Composable
internal fun MarketSubTabToggleBar(
  isItemsTab: Boolean,
  itemsCount: Int,
  fishMarketUnlocked: Boolean = true,
  onSelectItemsTab: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = if (!isItemsTab) AquaPrimary else DeepTealPanel,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier
        .weight(1f)
        .height(48.dp)
        .border(
          width = 1.5.dp,
          color = if (!isItemsTab) SandCream else SeafoamStroke.copy(alpha = 0.45f),
          shape = RoundedCornerShape(10.dp),
        )
        .clickable { onSelectItemsTab(false) }
        .testTag("market_tab_fish"),
    ) {
      Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!fishMarketUnlocked) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = if (!isItemsTab) AbyssDeep else SandMuted,
            modifier = Modifier.size(13.dp),
          )
          Spacer(Modifier.width(4.dp))
        }
        Text(
          text = stringResource(R.string.market_tab_fish),
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = if (!isItemsTab) AbyssDeep else SandCream,
        )
      }
    }
    Surface(
      color = if (isItemsTab) AquaPrimary else DeepTealPanel,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier
        .weight(1f)
        .height(48.dp)
        .border(
          width = 1.5.dp,
          color = if (isItemsTab) SandCream else SeafoamStroke.copy(alpha = 0.45f),
          shape = RoundedCornerShape(10.dp),
        )
        .clickable { onSelectItemsTab(true) }
        .testTag("market_tab_items"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = "${stringResource(R.string.market_tab_items)} ($itemsCount)",
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = if (isItemsTab) AbyssDeep else SandCream,
        )
      }
    }
  }
}

@Composable
internal fun DecorOwnedStrip(
  category: GameConfig.ShopCategory,
  ownedInstances: List<PlacedDecorEntity>,
  onTogglePlaced: (Long) -> Unit,
) {
  val maxOwned = GameConfig.maxDecorOwned(category)
  val count = ownedInstances.size
  val atLimit = count >= maxOwned
  val placedCount = ownedInstances.count { it.isPlaced }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(DeepTealPanel.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
      .border(
        width = 1.2.dp,
        color = if (atLimit) SunnyYellowDark else SeafoamStroke.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
      )
      .padding(horizontal = 10.dp, vertical = 7.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.decor_owned_count, count, maxOwned),
        fontFamily = NunitoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = SeafoamCard,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      if (count > 0) {
        Spacer(Modifier.width(6.dp))
        Text(
          text = "$placedCount/$maxOwned in tank",
          fontFamily = FredokaFont,
          fontWeight = FontWeight.SemiBold,
          fontSize = 10.5.sp,
          color = AquaPrimary,
          maxLines = 1,
        )
      }
    }

    if (atLimit) {
      Text(
        text = stringResource(R.string.decor_limit_reached),
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = SunnyYellow,
      )
    }

    if (ownedInstances.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ownedInstances.forEach { entity ->
          val itemName = GameConfig.findShopItem(entity.itemId)?.name ?: entity.itemId
          val isPlaced = entity.isPlaced
          Surface(
            color = if (isPlaced) KelpGreen.copy(alpha = 0.92f) else SeafoamCardMuted,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .border(
                width = 1.2.dp,
                color = if (isPlaced) SandCream.copy(alpha = 0.85f) else SeafoamStroke,
                shape = RoundedCornerShape(10.dp),
              )
              .clickable { onTogglePlaced(entity.id) }
              .testTag("toggle_decor_${entity.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (isPlaced) Icons.Default.Check else Icons.Default.Inventory2,
                contentDescription = null,
                tint = if (isPlaced) Color.White else DeepTealPanel,
                modifier = Modifier.size(15.dp),
              )
              Column {
                Text(
                  text = itemName,
                  fontFamily = FredokaFont,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  color = if (isPlaced) Color.White else SeafoamTextDark,
                  maxLines = 1,
                )
                Text(
                  text = stringResource(
                    if (isPlaced) R.string.decor_placed_chip else R.string.decor_stored_chip,
                  ),
                  fontFamily = NunitoFont,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  color = if (isPlaced) Color.White.copy(alpha = 0.9f) else DeepTealPanel,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun MarketItemsEmptyCard(isEarlyMode: Boolean = false) {
  PixelPanel(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp),
    backgroundColor = TankPanelDark,
    borderColor = SeafoamStroke.copy(alpha = 0.6f),
    contentPadding = 18.dp,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = stringResource(if (isEarlyMode) R.string.market_items_empty_early else R.string.market_items_empty),
        fontFamily = NunitoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = SandMuted,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
internal fun MarketItemGridCard(
  target: SellTarget,
  onSellClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val item = target.item
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(SeafoamCard)
      .border(1.5.dp, SeafoamStroke, RoundedCornerShape(14.dp))
      .padding(6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(60.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))))
        .border(1.dp, DeepTealStroke.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
        .padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      SampleItemArtCanvas(itemId = item.id, contentDescription = item.name)
      target.statusLabel?.let { status ->
        Text(
          text = status,
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 8.5.sp,
          color = Color.White,
          modifier = Modifier
            .align(Alignment.TopStart)
            .background(
              if (status == "Stored") DeepTealPanel.copy(alpha = 0.9f) else KelpGreen.copy(alpha = 0.9f),
              RoundedCornerShape(6.dp),
            )
            .padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
      if (item.isUpgradeable) {
        Text(
          text = stringResource(R.string.shop_level_chip, target.ownedLevel),
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 9.sp,
          color = SeafoamTextDark,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .background(SunnyYellow, RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }

    Spacer(Modifier.height(3.dp))
    Text(
      text = item.name,
      fontFamily = FredokaFont,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = SeafoamTextDark,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )
    Text(
      text = item.category.label,
      fontFamily = NunitoFont,
      fontWeight = FontWeight.Bold,
      fontSize = 9.5.sp,
      color = DeepTealPanel,
      maxLines = 1,
    )
    Spacer(Modifier.height(4.dp))
    Button(
      onClick = onSellClick,
      colors = ButtonDefaults.buttonColors(containerColor = SunnyYellow, contentColor = SeafoamTextDark),
      shape = RoundedCornerShape(10.dp),
      contentPadding = PaddingValues(horizontal = 4.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("sell_${target.testTagSuffix}"),
    ) {
      CoinArt(modifier = Modifier.size(13.dp))
      Spacer(Modifier.width(3.dp))
      Text(
        text = stringResource(R.string.market_sell_button, target.refundCoins),
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun SellItemConfirmDialog(
  target: SellTarget,
  warnings: List<String>,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val itemName = remember(target.item.id) { target.item.name }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
  ) {
    KeepDialogImmersive()
    PixelPanel(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("sell_item_confirm_dialog"),
      backgroundColor = TankPanelDark,
      borderColor = if (warnings.isNotEmpty()) SunnyYellow else SickCoral,
      borderWidth = 2.5.dp,
      contentPadding = 18.dp,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        Text(
          text = stringResource(R.string.market_sell_title, itemName),
          style = MaterialTheme.typography.headlineSmall,
          color = SandCream,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.market_sell_body, itemName, target.refundCoins),
          style = MaterialTheme.typography.bodyLarge,
          color = SandMuted,
          textAlign = TextAlign.Center,
        )

        if (warnings.isNotEmpty()) {
          Spacer(Modifier.height(10.dp))
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(CoralShadow.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
              .border(1.2.dp, SunnyYellow.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = SunnyYellow,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.market_sell_warning_header),
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = SunnyYellow,
              )
            }
            warnings.forEach { warning ->
              Text(
                text = "• $warning",
                fontFamily = NunitoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = SandCream,
              )
            }
          }
        }

        Spacer(Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Text(stringResource(R.string.cancel_button), style = MaterialTheme.typography.labelLarge)
          }
          Button(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("sell_item_confirm_button"),
          ) {
            Text(stringResource(R.string.market_sell_confirm), style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

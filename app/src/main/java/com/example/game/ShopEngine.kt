package com.example.game

import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity

/**
 * Pure Kotlin shop purchase, equip, upgrade, sell, food-consumption, and effect calculator.
 * Guarantees coins never go below 0 and max happiness never exceeds 100.
 */
object ShopEngine {

  data class PurchaseResult(
    val success: Boolean,
    val updatedState: PlayerStateEntity,
    val updatedOwnedItem: OwnedItemEntity?,
    val message: String,
    val isUpgrade: Boolean = false,
  )

  data class DecorPurchaseResult(
    val success: Boolean,
    val updatedState: PlayerStateEntity,
    val newDecor: PlacedDecorEntity?,
    val message: String,
  )

  data class SellResult(
    val success: Boolean,
    val updatedState: PlayerStateEntity,
    val refundCoins: Int,
    val message: String,
  )

  data class DuplicateGearCleanupResult(
    val updatedState: PlayerStateEntity,
    val updatedOwnedItems: Map<String, OwnedItemEntity>,
    val removedItemIds: List<String>,
    val refundCoins: Int,
  )

  data class FoodConsumptionResult(
    val updatedState: PlayerStateEntity,
    val updatedOwnedItem: OwnedItemEntity?,
    val extraHappiness: Double,
    val usedFoodId: String,
    val usedFoodName: String,
    val ranOutSwitchedToPellets: Boolean,
  )

  fun equippedIdForCategory(state: PlayerStateEntity, category: GameConfig.ShopCategory): String? =
    when (category) {
      GameConfig.ShopCategory.BACKDROP -> state.equippedBackdropId
      GameConfig.ShopCategory.FOOD -> state.selectedFoodId
      GameConfig.ShopCategory.OXYGEN -> state.equippedOxygenId
      GameConfig.ShopCategory.FILTER -> state.equippedFilterId
      GameConfig.ShopCategory.LIGHT -> state.equippedLightId
      GameConfig.ShopCategory.SAND -> state.equippedSandId
      GameConfig.ShopCategory.PLANT -> state.equippedPlantId
      GameConfig.ShopCategory.DRIFTWOOD -> state.equippedDriftwoodId
      GameConfig.ShopCategory.ROCK -> state.equippedRockId
    }

  fun withEquipped(
    state: PlayerStateEntity,
    category: GameConfig.ShopCategory,
    itemId: String?,
  ): PlayerStateEntity = when (category) {
    GameConfig.ShopCategory.BACKDROP -> state.copy(equippedBackdropId = itemId)
    GameConfig.ShopCategory.FOOD -> state.copy(selectedFoodId = itemId ?: GameConfig.FOOD_PELLETS_ID)
    GameConfig.ShopCategory.OXYGEN -> state.copy(equippedOxygenId = itemId)
    GameConfig.ShopCategory.FILTER -> state.copy(equippedFilterId = itemId)
    GameConfig.ShopCategory.LIGHT -> state.copy(equippedLightId = itemId)
    GameConfig.ShopCategory.SAND -> state.copy(equippedSandId = itemId)
    GameConfig.ShopCategory.PLANT -> state.copy(equippedPlantId = itemId)
    GameConfig.ShopCategory.DRIFTWOOD -> state.copy(equippedDriftwoodId = itemId)
    GameConfig.ShopCategory.ROCK -> state.copy(equippedRockId = itemId)
  }

  fun isSingleOwnedCategory(category: GameConfig.ShopCategory): Boolean =
    category == GameConfig.ShopCategory.OXYGEN || category == GameConfig.ShopCategory.FILTER

  fun hasOtherOwnedInCategory(
    ownedItems: Map<String, OwnedItemEntity>,
    category: GameConfig.ShopCategory,
    excludeItemId: String,
  ): Boolean = ownedItems.entries.any { (id, _) ->
    id != excludeItemId && GameConfig.findShopItem(id)?.category == category
  }

  /**
   * One-time cleanup for existing saves with multiple owned oxygen devices or filters.
   * Keeps the most expensive item (with its upgrades), equips it, removes all extras,
   * and refunds the full coins paid (purchase price + upgrades) for each removed extra.
   */
  fun cleanupDuplicateGear(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): DuplicateGearCleanupResult {
    var updatedState = state
    val updatedOwned = ownedItems.toMutableMap()
    val removedIds = mutableListOf<String>()
    var totalRefund = 0

    listOf(GameConfig.ShopCategory.OXYGEN, GameConfig.ShopCategory.FILTER).forEach { category ->
      val entries = updatedOwned.values.mapNotNull { entity ->
        val item = GameConfig.findShopItem(entity.itemId) ?: return@mapNotNull null
        if (item.category == category) item to entity else null
      }
      if (entries.size > 1) {
        val sorted = entries.sortedWith(
          compareByDescending<Pair<GameConfig.ShopItem, OwnedItemEntity>> { it.first.price }
            .thenByDescending { it.second.level }
            .thenBy { it.first.id },
        )
        val keeper = sorted.first()
        sorted.drop(1).forEach { (item, entity) ->
          totalRefund += GameConfig.totalCoinsPaid(item, entity.level)
          removedIds.add(entity.itemId)
          updatedOwned.remove(entity.itemId)
        }
        updatedState = withEquipped(updatedState, category, keeper.first.id)
      }
    }

    if (removedIds.isEmpty()) {
      return DuplicateGearCleanupResult(
        updatedState = state,
        updatedOwnedItems = ownedItems,
        removedItemIds = emptyList(),
        refundCoins = 0,
      )
    }

    updatedState = updatedState.copy(coins = updatedState.coins + totalRefund)
    return DuplicateGearCleanupResult(
      updatedState = updatedState,
      updatedOwnedItems = updatedOwned,
      removedItemIds = removedIds,
      refundCoins = totalRefund,
    )
  }

  fun hasOwnedLight(ownedItems: Map<String, OwnedItemEntity>): Boolean =
    GameConfig.LIGHT_ITEMS.any { ownedItems.containsKey(it.id) }

  fun isLightEffectivelyOn(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Boolean {
    val lightId = state.equippedLightId ?: return false
    return state.lightOn && ownedItems.containsKey(lightId)
  }

  /**
   * Max happiness = 70 + active oxygen + active backdrop bonus + active sand
   *               + best placed plant + best placed driftwood + best placed rock.
   * Never above 100.
   */
  fun maxHappiness(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Double {
    var total = GameConfig.BASE_MAX_HAPPINESS

    // Active Oxygen + its upgrade level
    state.equippedOxygenId?.let { id ->
      val item = GameConfig.findShopItem(id)
      val owned = ownedItems[id]
      if (item != null && owned != null) {
        total += GameConfig.effectiveValue(item, owned.level)
      }
    }

    // Active Backdrop bonus (e.g., Atlantis Ruins +5)
    state.equippedBackdropId?.let { id ->
      val item = GameConfig.findShopItem(id)
      if (item != null && ownedItems.containsKey(id)) {
        total += item.baseEffectValue
      }
    }

    // Active Sand
    state.equippedSandId?.let { id ->
      val item = GameConfig.findShopItem(id)
      if (item != null && ownedItems.containsKey(id)) {
        total += item.baseEffectValue
      }
    }

    // ONLY the best placed Plant, best placed Driftwood, and best placed Rock
    val placedByCategory = placedDecor.filter { it.isPlaced }.groupBy { it.category }
    listOf(
      GameConfig.ShopCategory.PLANT.name,
      GameConfig.ShopCategory.DRIFTWOOD.name,
      GameConfig.ShopCategory.ROCK.name,
    ).forEach { catName ->
      val bestBonus = placedByCategory[catName]?.maxOfOrNull { entity ->
        GameConfig.findShopItem(entity.itemId)?.baseEffectValue ?: 0
      } ?: 0
      total += bestBonus
    }

    return total.coerceIn(GameConfig.BASE_MAX_HAPPINESS, GameConfig.ABSOLUTE_MAX_HAPPINESS)
  }

  /** Picks a spread-out initial tank floor X coordinate when buying a repeat/new plant, driftwood, or rock. */
  fun nextDecorSpawnX(
    category: GameConfig.ShopCategory,
    existingDecor: List<PlacedDecorEntity>,
    defaultPosX: Float,
  ): Float {
    val existingXs = existingDecor.filter { it.isPlaced }.map { it.posX }
    val candidates = when (category) {
      GameConfig.ShopCategory.PLANT -> listOf(115f, 175f, 235f, 415f, 540f, 80f)
      GameConfig.ShopCategory.DRIFTWOOD -> listOf(310f, 385f, 260f, 440f)
      GameConfig.ShopCategory.ROCK -> listOf(475f, 545f, 210f, 415f)
      else -> listOf(defaultPosX)
    }
    return candidates.maxByOrNull { cx ->
      existingXs.minOfOrNull { kotlin.math.abs(it - cx) } ?: 200f
    } ?: defaultPosX
  }

  fun buyDecorInstance(
    state: PlayerStateEntity,
    placedDecor: List<PlacedDecorEntity>,
    itemId: String,
  ): DecorPurchaseResult {
    val item = GameConfig.findShopItem(itemId)
      ?: return DecorPurchaseResult(false, state, null, "Item not found")
    if (!item.isDraggableDecor) {
      return DecorPurchaseResult(false, state, null, "Not a placeable decoration")
    }
    val ownedCount = placedDecor.count { it.category == item.category.name }
    val limit = GameConfig.maxDecorOwned(item.category)
    if (ownedCount >= limit) {
      return DecorPurchaseResult(false, state, null, GameConfig.DECOR_LIMIT_MESSAGE)
    }
    if (state.coins < item.price) {
      return DecorPurchaseResult(false, state, null, "Need ${item.price} coins")
    }
    val spawnX = nextDecorSpawnX(item.category, placedDecor, item.defaultPosX)
    val placedCount = placedDecor.count { it.category == item.category.name && it.isPlaced }
    val newDecor = PlacedDecorEntity(
      itemId = item.id,
      category = item.category.name,
      posX = spawnX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X),
      isPlaced = placedCount < limit,
    )
    val updatedState = state.copy(
      coins = (state.coins - item.price).coerceAtLeast(0),
      firstDecorPurchased = true,
    )
    return DecorPurchaseResult(
      success = true,
      updatedState = updatedState,
      newDecor = newDecor,
      message = "Bought & placed ${item.name}!",
    )
  }

  fun sellNonDecorItem(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    itemId: String,
  ): SellResult {
    val item = GameConfig.findShopItem(itemId)
      ?: return SellResult(false, state, 0, "Item not found")
    if (item.category == GameConfig.ShopCategory.FOOD || item.isDraggableDecor) {
      return SellResult(false, state, 0, "This item cannot be sold here")
    }
    val owned = ownedItems[itemId]
      ?: return SellResult(false, state, 0, "You don't own this item")
    val refund = GameConfig.sellRefund(item, owned.level)
    var updated = state.copy(coins = state.coins + refund)
    if (equippedIdForCategory(updated, item.category) == itemId) {
      updated = withEquipped(updated, item.category, null)
    }
    return SellResult(
      success = true,
      updatedState = updated,
      refundCoins = refund,
      message = "Sold ${item.name} for $refund coins",
    )
  }

  fun sellDecorInstance(
    state: PlayerStateEntity,
    decor: PlacedDecorEntity,
  ): SellResult {
    val item = GameConfig.findShopItem(decor.itemId)
      ?: return SellResult(false, state, 0, "Item not found")
    val refund = GameConfig.sellRefund(item, ownedLevel = 1)
    val updated = state.copy(coins = state.coins + refund)
    return SellResult(
      success = true,
      updatedState = updated,
      refundCoins = refund,
      message = "Sold ${item.name} for $refund coins",
    )
  }

  /** Returns owned non-food, non-draggable-decor items eligible for selling in Market -> Items. */
  fun sellableNonDecorItems(
    ownedItems: Map<String, OwnedItemEntity>,
  ): List<Pair<GameConfig.ShopItem, OwnedItemEntity>> =
    ownedItems.values.mapNotNull { entity ->
      val item = GameConfig.findShopItem(entity.itemId) ?: return@mapNotNull null
      if (item.category == GameConfig.ShopCategory.FOOD || item.isDraggableDecor) null
      else item to entity
    }.sortedWith(compareBy({ it.first.category.ordinal }, { it.first.price }))

  private fun sellRequirementWarning(fishName: String): String =
    "You'll need this again to buy $fishName. Fish you already own will stay."

  /** Returns Premium fish purchase requirement warnings if selling this item would drop below a requirement. */
  fun rareFishWarningsForSell(
    itemId: String,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity>,
  ): List<String> {
    val item = GameConfig.findShopItem(itemId) ?: return emptyList()
    val ownedEntity = ownedItems[itemId]
    val affectedFish = linkedSetOf<String>()

    if (item.category == GameConfig.ShopCategory.FILTER) {
      val lvl = ownedEntity?.level ?: 1
      if (lvl >= 2) {
        val otherL2Plus = ownedItems.entries.any { (id, e) ->
          id != itemId && GameConfig.findShopItem(id)?.category == GameConfig.ShopCategory.FILTER && e.level >= 2
        }
        if (!otherL2Plus) affectedFish.add("Discus")
      }
      if (lvl >= 3) {
        val otherL3 = ownedItems.entries.any { (id, e) ->
          id != itemId && GameConfig.findShopItem(id)?.category == GameConfig.ShopCategory.FILTER && e.level >= 3
        }
        if (!otherL3) affectedFish.add("Oscar")
      }
    }

    when (itemId) {
      "moonlit_pond" -> affectedFish.add("Koi")
      "golden_sand" -> affectedFish.add("Oscar")
      "clam_bubbler" -> affectedFish.add("Arowana")
      "smart_filter" -> affectedFish.add("Arowana")
    }

    when (item.category) {
      GameConfig.ShopCategory.PLANT -> {
        val countAfter = placedDecor.count { it.category == GameConfig.ShopCategory.PLANT.name } - 1
        if (countAfter < 3) affectedFish.add("Koi")
      }
      GameConfig.ShopCategory.ROCK -> {
        val countAfter = placedDecor.count { it.category == GameConfig.ShopCategory.ROCK.name } - 1
        if (countAfter < 2) affectedFish.add("Flowerhorn")
      }
      GameConfig.ShopCategory.DRIFTWOOD -> {
        val countAfter = placedDecor.count { it.category == GameConfig.ShopCategory.DRIFTWOOD.name } - 1
        if (countAfter < 2) affectedFish.add("Flowerhorn")
      }
      else -> Unit
    }

    return affectedFish.map { sellRequirementWarning(it) }
  }

  /** Multiplier applied to cleanliness decay rate (e.g. 0.75 = 25% slower dirt). */
  fun filterDirtMultiplier(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Double {
    val id = state.equippedFilterId ?: return 1.0
    val item = GameConfig.findShopItem(id) ?: return 1.0
    val owned = ownedItems[id] ?: return 1.0
    val pct = GameConfig.effectiveValue(item, owned.level).coerceIn(0, 90)
    return 1.0 - (pct / 100.0)
  }

  /** Multiplier applied to night-time happiness drop when equipped owned light is ON. */
  fun lightNightDropMultiplier(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Double {
    if (!isLightEffectivelyOn(state, ownedItems)) return 1.0
    val id = state.equippedLightId ?: return 1.0
    val item = GameConfig.findShopItem(id) ?: return 1.0
    val owned = ownedItems[id] ?: return 1.0
    val pct = GameConfig.effectiveValue(item, owned.level).coerceIn(0, 90)
    return 1.0 - (pct / 100.0)
  }

  /** Selected food portions left (-1 means unlimited Pellets). */
  fun selectedFoodPortions(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Int {
    if (state.selectedFoodId == GameConfig.FOOD_PELLETS_ID) return -1
    return ownedItems[state.selectedFoodId]?.quantity ?: 0
  }

  fun buyItem(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    itemId: String,
  ): PurchaseResult {
    val item = GameConfig.findShopItem(itemId)
      ?: return PurchaseResult(false, state, null, "Item not found")

    // Food & Medicine handling (Pellets free; Medicine 1 dose & no auto-equip; paid food +10 portions & auto-equips)
    if (item.category == GameConfig.ShopCategory.FOOD) {
      if (item.id == GameConfig.FOOD_PELLETS_ID) {
        return PurchaseResult(
          success = true,
          updatedState = state.copy(selectedFoodId = GameConfig.FOOD_PELLETS_ID),
          updatedOwnedItem = null,
          message = "Selected Pellets",
        )
      }
      if (state.coins < item.price) {
        return PurchaseResult(false, state, null, "Need ${item.price} coins")
      }
      if (item.id == GameConfig.MEDICINE_ID) {
        val existing = ownedItems[item.id]
        val newQty = (existing?.quantity ?: 0) + 1
        val updatedOwned = OwnedItemEntity(
          itemId = item.id,
          category = item.category.name,
          level = 1,
          quantity = newQty,
          posX = 90f,
        )
        return PurchaseResult(
          success = true,
          updatedState = state.copy(
            coins = (state.coins - item.price).coerceAtLeast(0),
            // Never auto-equip Medicine on purchase
          ),
          updatedOwnedItem = updatedOwned,
          message = "Bought Medicine (+1 dose, $newQty total)",
        )
      }
      val existing = ownedItems[item.id]
      val newQty = (existing?.quantity ?: 0) + GameConfig.FOOD_PACK_PORTIONS
      val updatedOwned = OwnedItemEntity(
        itemId = item.id,
        category = item.category.name,
        level = 1,
        quantity = newQty,
        posX = 90f,
      )
      return PurchaseResult(
        success = true,
        updatedState = state.copy(
          coins = (state.coins - item.price).coerceAtLeast(0),
          selectedFoodId = item.id,
          previousFoodId = item.id,
        ),
        updatedOwnedItem = updatedOwned,
        message = "Bought ${item.name} (+${GameConfig.FOOD_PACK_PORTIONS} portions)",
      )
    }

    // Non-food items: cannot buy twice; oxygen and filter allow only 1 owned at a time
    if (ownedItems.containsKey(item.id)) {
      return PurchaseResult(false, state, ownedItems[item.id], "Already owned")
    }
    if (isSingleOwnedCategory(item.category) && hasOtherOwnedInCategory(ownedItems, item.category, item.id)) {
      return PurchaseResult(false, state, null, GameConfig.SINGLE_EQUIP_LIMIT_MESSAGE)
    }
    if (state.coins < item.price) {
      return PurchaseResult(false, state, null, "Need ${item.price} coins")
    }

    val updatedOwned = OwnedItemEntity(
      itemId = item.id,
      category = item.category.name,
      level = 1,
      quantity = 1,
      posX = item.defaultPosX,
    )
    var updatedState = withEquipped(
      state = state.copy(coins = (state.coins - item.price).coerceAtLeast(0)),
      category = item.category,
      itemId = item.id,
    )
    if (item.isDecor) {
      updatedState = updatedState.copy(firstDecorPurchased = true)
    }
    if (item.category == GameConfig.ShopCategory.LIGHT) {
      updatedState = updatedState.copy(lightOn = true)
    }

    return PurchaseResult(
      success = true,
      updatedState = updatedState,
      updatedOwnedItem = updatedOwned,
      message = "Bought & equipped ${item.name}!",
    )
  }

  fun upgradeItem(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    itemId: String,
  ): PurchaseResult {
    val item = GameConfig.findShopItem(itemId)
      ?: return PurchaseResult(false, state, null, "Item not found")
    val existing = ownedItems[item.id]
      ?: return PurchaseResult(false, state, null, "Buy first to upgrade")
    val cost = GameConfig.upgradeCost(item, existing.level)
      ?: return PurchaseResult(false, state, existing, "Already max level")
    if (state.coins < cost) {
      return PurchaseResult(false, state, existing, "Need $cost coins to upgrade")
    }

    val newLevel = existing.level + 1
    val updatedOwned = existing.copy(level = newLevel)
    return PurchaseResult(
      success = true,
      updatedState = state.copy(coins = (state.coins - cost).coerceAtLeast(0)),
      updatedOwnedItem = updatedOwned,
      message = "${item.name} upgraded to Lv.$newLevel!",
      isUpgrade = true,
    )
  }

  fun equipItem(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    itemId: String,
  ): PlayerStateEntity? {
    val item = GameConfig.findShopItem(itemId) ?: return null
    if (item.id == GameConfig.FOOD_PELLETS_ID) {
      return state.copy(selectedFoodId = GameConfig.FOOD_PELLETS_ID, previousFoodId = GameConfig.FOOD_PELLETS_ID)
    }
    val owned = ownedItems[item.id] ?: return null
    if (item.category == GameConfig.ShopCategory.FOOD && owned.quantity <= 0) {
      return null
    }
    if (item.id == GameConfig.MEDICINE_ID) {
      val prevFood = if (state.selectedFoodId != GameConfig.MEDICINE_ID) state.selectedFoodId else state.previousFoodId
      return state.copy(
        selectedFoodId = GameConfig.MEDICINE_ID,
        previousFoodId = prevFood.ifBlank { GameConfig.FOOD_PELLETS_ID },
      )
    }
    val updated = withEquipped(state, item.category, item.id)
    return when (item.category) {
      GameConfig.ShopCategory.FOOD -> updated.copy(previousFoodId = item.id)
      GameConfig.ShopCategory.LIGHT -> updated.copy(lightOn = true)
      else -> updated
    }
  }

  /**
   * Consumes 1 dose of Medicine and restores selectedFoodId back to previousFoodId
   * (falling back to Pellets if that food is out of stock).
   */
  fun consumeMedicineDose(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Pair<PlayerStateEntity, OwnedItemEntity?> {
    val owned = ownedItems[GameConfig.MEDICINE_ID]
    val fallbackFood = resolveReturnFoodId(state.previousFoodId, ownedItems)
    if (owned == null || owned.quantity <= 0) {
      return state.copy(selectedFoodId = fallbackFood) to owned
    }
    val newQty = (owned.quantity - 1).coerceAtLeast(0)
    val updatedOwned = owned.copy(quantity = newQty)
    val updatedState = state.copy(selectedFoodId = fallbackFood)
    return updatedState to updatedOwned
  }

  fun resolveReturnFoodId(
    previousFoodId: String,
    ownedItems: Map<String, OwnedItemEntity>,
  ): String {
    if (previousFoodId.isBlank() || previousFoodId == GameConfig.MEDICINE_ID || previousFoodId == GameConfig.FOOD_PELLETS_ID) {
      return GameConfig.FOOD_PELLETS_ID
    }
    val qty = ownedItems[previousFoodId]?.quantity ?: 0
    return if (qty > 0) previousFoodId else GameConfig.FOOD_PELLETS_ID
  }

  /**
   * Called on every feeding (rewarded or extra during cooldown).
   * Uses 1 portion of the selected paid food (if any); switches back to Pellets when it hits 0.
   */
  fun consumeSelectedFoodForRewardedFeed(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): FoodConsumptionResult = consumeSelectedFood(state, ownedItems)

  fun consumeSelectedFood(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): FoodConsumptionResult {
    val foodId = state.selectedFoodId
    if (foodId == GameConfig.FOOD_PELLETS_ID) {
      return FoodConsumptionResult(
        updatedState = state,
        updatedOwnedItem = null,
        extraHappiness = 0.0,
        usedFoodId = GameConfig.FOOD_PELLETS_ID,
        usedFoodName = "Pellets",
        ranOutSwitchedToPellets = false,
      )
    }
    val item = GameConfig.findShopItem(foodId)
    val owned = ownedItems[foodId]
    if (item == null || owned == null || owned.quantity <= 0) {
      return FoodConsumptionResult(
        updatedState = state.copy(selectedFoodId = GameConfig.FOOD_PELLETS_ID),
        updatedOwnedItem = owned,
        extraHappiness = 0.0,
        usedFoodId = GameConfig.FOOD_PELLETS_ID,
        usedFoodName = "Pellets",
        ranOutSwitchedToPellets = true,
      )
    }

    val newQty = (owned.quantity - 1).coerceAtLeast(0)
    val updatedOwned = owned.copy(quantity = newQty)
    val ranOut = newQty == 0
    val updatedState = if (ranOut) {
      state.copy(selectedFoodId = GameConfig.FOOD_PELLETS_ID)
    } else {
      state
    }
    return FoodConsumptionResult(
      updatedState = updatedState,
      updatedOwnedItem = updatedOwned,
      extraHappiness = item.baseEffectValue.toDouble(),
      usedFoodId = item.id,
      usedFoodName = item.name,
      ranOutSwitchedToPellets = ranOut,
    )
  }
}

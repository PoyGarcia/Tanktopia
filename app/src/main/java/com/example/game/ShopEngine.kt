package com.example.game

import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlayerStateEntity

/**
 * Pure Kotlin shop purchase, equip, upgrade, food-consumption, and effect calculator.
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

  fun hasOwnedLight(ownedItems: Map<String, OwnedItemEntity>): Boolean =
    GameConfig.LIGHT_ITEMS.any { ownedItems.containsKey(it.id) }

  fun isLightEffectivelyOn(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Boolean {
    val lightId = state.equippedLightId ?: return false
    return state.lightOn && ownedItems.containsKey(lightId)
  }

  fun maxHappiness(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
  ): Double {
    var total = GameConfig.BASE_MAX_HAPPINESS

    // Equipped Oxygen + its upgrade level
    state.equippedOxygenId?.let { id ->
      val item = GameConfig.findShopItem(id)
      val owned = ownedItems[id]
      if (item != null && owned != null) {
        total += GameConfig.effectiveValue(item, owned.level)
      }
    }

    // Equipped Decor (one per category: Sand, Plant, Driftwood, Rock)
    val decorIds = listOfNotNull(
      state.equippedSandId,
      state.equippedPlantId,
      state.equippedDriftwoodId,
      state.equippedRockId,
    )
    decorIds.forEach { id ->
      val item = GameConfig.findShopItem(id)
      if (item != null && ownedItems.containsKey(id)) {
        total += item.baseEffectValue
      }
    }

    return total.coerceIn(GameConfig.BASE_MAX_HAPPINESS, GameConfig.ABSOLUTE_MAX_HAPPINESS)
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

    // Food handling (Pellets free; paid food adds +10 portions and stacks)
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
        ),
        updatedOwnedItem = updatedOwned,
        message = "Bought ${item.name} (+${GameConfig.FOOD_PACK_PORTIONS} portions)",
      )
    }

    // Non-food items: cannot buy twice
    if (ownedItems.containsKey(item.id)) {
      return PurchaseResult(false, state, ownedItems[item.id], "Already owned")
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
      return state.copy(selectedFoodId = GameConfig.FOOD_PELLETS_ID)
    }
    val owned = ownedItems[item.id] ?: return null
    if (item.category == GameConfig.ShopCategory.FOOD && owned.quantity <= 0) {
      return null
    }
    val updated = withEquipped(state, item.category, item.id)
    return if (item.category == GameConfig.ShopCategory.LIGHT) {
      updated.copy(lightOn = true)
    } else {
      updated
    }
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

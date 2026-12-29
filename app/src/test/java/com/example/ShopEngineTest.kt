package com.example

import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.ShopEngine
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ShopEngineTest {
  private val utc = TimeZone.getTimeZone("UTC")
  private val startMs = 1_700_000_000_000L

  private fun stateWithCoins(coins: Int) = PlayerStateEntity(
    id = 1,
    playerName = "Ampy",
    onboardingComplete = true,
    createdAtEpochMs = startMs,
    coins = coins,
    fullness = 80.0,
    cleanliness = 100.0,
    happiness = 60.0,
    lastTickEpochMs = startMs,
    lastKnownWallEpochMs = startMs,
  )

  @Test
  fun cannotGoBelowZeroCoinsAndDecorClearsFirstGoal() {
    val poor = stateWithCoins(50)
    val fail = ShopEngine.buyItem(poor, emptyMap(), "rock_river_pebbles")
    assertFalse(fail.success)
    assertEquals(50, fail.updatedState.coins)
    assertFalse(fail.updatedState.firstDecorPurchased)

    val rich = stateWithCoins(80)
    val ok = ShopEngine.buyItem(rich, emptyMap(), "rock_river_pebbles")
    assertTrue(ok.success)
    assertEquals(0, ok.updatedState.coins)
    assertTrue(ok.updatedState.firstDecorPurchased)
    assertEquals("rock_river_pebbles", ok.updatedState.equippedRockId)
  }

  @Test
  fun foodPacksStackConsumeOnlyOnRewardedFeedAndAutoSwitchToPellets() {
    var state = stateWithCoins(100)
    val owned = mutableMapOf<String, OwnedItemEntity>()

    // Buy two packs of Flakes (30 each -> 20 portions total)
    val p1 = ShopEngine.buyItem(state, owned, "flakes")
    assertTrue(p1.success)
    state = p1.updatedState
    owned["flakes"] = p1.updatedOwnedItem!!

    val p2 = ShopEngine.buyItem(state, owned, "flakes")
    assertTrue(p2.success)
    state = p2.updatedState
    owned["flakes"] = p2.updatedOwnedItem!!
    assertEquals(20, owned["flakes"]!!.quantity)

    // Reduce to 1 portion left to test depletion switch
    owned["flakes"] = owned["flakes"]!!.copy(quantity = 1)
    state = state.copy(happiness = 50.0)

    // First rewarded feed uses Flakes (+10 base + 5 extra = +15 happy) and switches to Pellets
    val f1 = CareEngine.feed(state, startMs, clockMovedBack = false, utc, owned)
    assertTrue(f1.boostApplied)
    assertEquals(65.0, f1.updatedState.happiness, 0.01)
    assertTrue(f1.switchedToPellets)
    assertEquals(GameConfig.FOOD_PELLETS_ID, f1.updatedState.selectedFoodId)
    assertEquals(0, f1.updatedOwnedFood!!.quantity)

    // Restore 1 portion, feed again while on cooldown -> must NOT consume portion
    owned["flakes"] = owned["flakes"]!!.copy(quantity = 1)
    val fCooldown = CareEngine.feed(f1.updatedState.copy(selectedFoodId = "flakes"), startMs + 60_000L, clockMovedBack = false, utc, owned)
    assertFalse(fCooldown.boostApplied)
    assertEquals(null, fCooldown.updatedOwnedFood)
  }

  @Test
  fun upgradesAndMaxHappinessCapAt100() {
    var state = stateWithCoins(5000)
    val owned = mutableMapOf<String, OwnedItemEntity>()

    // Buy Turbo Pump (700, +15 max happy)
    val buy = ShopEngine.buyItem(state, owned, "turbo_pump")
    state = buy.updatedState
    owned["turbo_pump"] = buy.updatedOwnedItem!!
    assertEquals(85.0, ShopEngine.maxHappiness(state, owned), 0.01)

    // Upgrade L1->L2 costs 50% (350), adds +2 max happy
    val up2 = ShopEngine.upgradeItem(state, owned, "turbo_pump")
    assertTrue(up2.success)
    assertEquals(350, state.coins - up2.updatedState.coins)
    state = up2.updatedState
    owned["turbo_pump"] = up2.updatedOwnedItem!!
    assertEquals(87.0, ShopEngine.maxHappiness(state, owned), 0.01)

    // Upgrade L2->L3 costs 100% (700), adds +2 more -> 89 max happy
    val up3 = ShopEngine.upgradeItem(state, owned, "turbo_pump")
    assertTrue(up3.success)
    assertEquals(700, state.coins - up3.updatedState.coins)
    state = up3.updatedState
    owned["turbo_pump"] = up3.updatedOwnedItem!!
    assertEquals(89.0, ShopEngine.maxHappiness(state, owned), 0.01)

    // Equip all four highest decor items (+3 each = +12) -> 89 + 12 = 101 -> MUST cap at 100!
    listOf("sand_rainbow", "plant_red_lotus", "wood_bonsai", "rock_crystal_cave").forEach { id ->
      val r = ShopEngine.buyItem(state, owned, id)
      state = r.updatedState
      owned[id] = r.updatedOwnedItem!!
    }
    assertEquals(100.0, ShopEngine.maxHappiness(state, owned), 0.01)
  }

  @Test
  fun filterSlowsDirtAndLightWorksOnlyWhenOwnedAndAtNight() {
    val owned = mutableMapOf<String, OwnedItemEntity>()
    var state = stateWithCoins(2000)

    // Without owning a light, light is NOT effectively on
    assertFalse(ShopEngine.hasOwnedLight(owned))
    assertFalse(ShopEngine.isLightEffectivelyOn(state.copy(lightOn = true), owned))

    // Buy Canister Filter (40% slower dirt at L1, 50% at L3)
    val fBuy = ShopEngine.buyItem(state, owned, "canister_filter")
    state = fBuy.updatedState
    owned["canister_filter"] = fBuy.updatedOwnedItem!!
    assertEquals(0.60, ShopEngine.filterDirtMultiplier(state, owned), 0.001)

    val cal = Calendar.getInstance(utc).apply {
      set(2026, Calendar.JUNE, 1, 22, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val nightMs = cal.timeInMillis
    val after24h = CareEngine.tick(
      state.copy(lastTickEpochMs = nightMs, lastKnownWallEpochMs = nightMs),
      nightMs + 24L * GameConfig.HOUR_MS,
      utc,
      owned,
    ).updatedState
    // Without filter 24h drops 25; with 40% filter it drops 15 -> 85 left
    assertEquals(85.0, after24h.cleanliness, 0.2)

    // Buy Moonlight Lamp (30% slower night happiness drop)
    val lBuy = ShopEngine.buyItem(state, owned, "moonlight_lamp")
    state = lBuy.updatedState
    owned["moonlight_lamp"] = lBuy.updatedOwnedItem!!
    assertTrue(ShopEngine.isLightEffectivelyOn(state, owned))
    assertEquals(0.70, ShopEngine.lightNightDropMultiplier(state, owned), 0.001)

    // Turn light off -> no reduction
    assertEquals(1.0, ShopEngine.lightNightDropMultiplier(state.copy(lightOn = false), owned), 0.001)
    assertNotNull(ShopEngine.upgradeItem(state, owned, "moonlight_lamp").updatedOwnedItem)
  }
}

package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameConfig
import com.example.game.ReminderScheduler
import com.example.game.data.FishEntity
import com.example.game.data.GameRepository
import com.example.game.data.KeepFishingDatabase
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlayerStateEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewGameResetTest {

  private lateinit var context: Context
  private lateinit var database: KeepFishingDatabase
  private lateinit var repository: GameRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database = Room.inMemoryDatabaseBuilder(context, KeepFishingDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = GameRepository(database.gameDao())
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun newGameResetClearsAllDatabaseDataAndPendingReminder() = runBlocking {
    val nowMs = 1_798_450_000_000L
    repository.savePlayerState(
      PlayerStateEntity(
        id = 1,
        playerName = "CaptainKai",
        onboardingComplete = true,
        createdAtEpochMs = nowMs - 86_400_000L * 10,
        coins = 1250,
        xp = 420,
        level = 12,
        fullness = 45.0,
        cleanliness = 52.0,
        happiness = 88.0,
        lastTickEpochMs = nowMs,
        lastKnownWallEpochMs = nowMs,
        feedCountToday = 2,
        feedDayKey = 20_815L,
        lastFeedRewardEpochMs = nowMs - 10_000L,
        lastCleanRewardEpochMs = nowMs - 20_000L,
        lastCheckDayKey = 20_815L,
        lastDailyLoginDayKey = 20_815L,
        lightOn = false,
        showFishLabels = false,
        debugTimeOffsetMs = 259_200_000L,
        selectedFoodId = "food_gourmet_mix",
        equippedBackdropId = "coral_reef",
        equippedOxygenId = "turbo_pump",
        equippedFilterId = "canister_filter",
        equippedLightId = "moonlight_lamp",
        equippedSandId = "sand_rainbow",
        equippedPlantId = "plant_red_lotus",
        equippedDriftwoodId = "wood_bonsai",
        equippedRockId = "rock_crystal_cave",
        firstDecorPurchased = true,
        luckyPoopCountToday = 2,
        luckyPoopDayKey = 20_815L,
        guideCompleted = true,
        hasFedOnce = true,
        notificationPermissionAsked = true,
        lastOpenedDayKey = 20_815L,
        lastReminderSentDayKey = 20_814L,
        reminderEnabled = true,
        reminderHour = 20,
        reminderMinute = 15,
      ),
    )

    repository.insertFish(
      FishEntity(
        speciesId = "guppy",
        name = "Bubbles",
        addedAtEpochMs = nowMs - 86_400_000L * 5,
        posX = 180f,
        posY = 160f,
      ),
    )
    repository.insertFish(
      FishEntity(
        speciesId = "arowana",
        name = "Goldie",
        addedAtEpochMs = nowMs - 86_400_000L * 2,
        posX = 420f,
        posY = 130f,
      ),
    )

    repository.saveOwnedItem(OwnedItemEntity("coral_reef", GameConfig.ShopCategory.BACKDROP.name, level = 1))
    repository.saveOwnedItem(OwnedItemEntity("food_gourmet_mix", GameConfig.ShopCategory.FOOD.name, quantity = 10))
    repository.saveOwnedItem(OwnedItemEntity("turbo_pump", GameConfig.ShopCategory.OXYGEN.name, level = 3))
    repository.saveOwnedItem(OwnedItemEntity("canister_filter", GameConfig.ShopCategory.FILTER.name, level = 2))
    repository.saveOwnedItem(OwnedItemEntity("moonlight_lamp", GameConfig.ShopCategory.LIGHT.name, level = 1))
    repository.saveOwnedItem(OwnedItemEntity("plant_red_lotus", GameConfig.ShopCategory.PLANT.name, posX = 240f))

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    ReminderScheduler.scheduleNext(context, hour = 20, minute = 15, nowMs = nowMs)
    assertNotNull("Expected scheduled reminder alarm before reset", Shadows.shadowOf(alarmManager).nextScheduledAlarm)

    // Execute the same reset sequence as GameViewModel.startNewGame()
    ReminderScheduler.cancel(context)
    ReminderScheduler.cancelAllNotifications(context)
    repository.resetAllData()

    assertNull("Expected player state cleared", repository.getPlayerState())
    assertTrue("Expected fish table empty", repository.getFishList().isEmpty())
    assertTrue("Expected owned items empty", repository.getOwnedItems().isEmpty())
    assertNull("Expected reminder alarm cancelled", Shadows.shadowOf(alarmManager).nextScheduledAlarm)

    // Verify fresh start defaults contain nothing from the old game
    val fresh = PlayerStateEntity()
    assertEquals("", fresh.playerName)
    assertFalse(fresh.onboardingComplete)
    assertEquals(0, fresh.coins)
    assertEquals(0, fresh.xp)
    assertEquals(1, fresh.level)
    assertEquals(0L, fresh.lastFeedRewardEpochMs)
    assertEquals(0L, fresh.lastCleanRewardEpochMs)
    assertEquals(0L, fresh.lastCheckDayKey)
    assertEquals(0L, fresh.lastDailyLoginDayKey)
    assertEquals(0L, fresh.debugTimeOffsetMs)
    assertEquals(GameConfig.FOOD_PELLETS_ID, fresh.selectedFoodId)
    assertNull(fresh.equippedBackdropId)
    assertNull(fresh.equippedOxygenId)
    assertNull(fresh.equippedFilterId)
    assertNull(fresh.equippedLightId)
    assertNull(fresh.equippedSandId)
    assertNull(fresh.equippedPlantId)
    assertNull(fresh.equippedDriftwoodId)
    assertNull(fresh.equippedRockId)
    assertFalse(fresh.firstDecorPurchased)
    assertEquals(0, fresh.luckyPoopCountToday)
    assertFalse(fresh.guideCompleted)
    assertFalse(fresh.hasFedOnce)
    assertFalse(fresh.notificationPermissionAsked)
    assertFalse(fresh.reminderEnabled)
    assertEquals(GameConfig.DEFAULT_REMINDER_HOUR, fresh.reminderHour)
    assertEquals(GameConfig.DEFAULT_REMINDER_MINUTE, fresh.reminderMinute)
  }

  @Test
  fun appNameStringsAreTanktopia() {
    assertEquals("Tanktopia", context.getString(R.string.app_name))
    assertEquals("Tanktopia", context.getString(R.string.welcome_title))
    assertEquals("Tanktopia", context.getString(R.string.reminder_notification_title))
  }
}

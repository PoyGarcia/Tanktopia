package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.ProgressionEngine
import com.example.game.ReminderScheduler
import com.example.game.data.GameRepository
import com.example.game.data.KeepFishingDatabase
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
import java.io.File
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReleaseReadinessTest {

  private lateinit var context: Context
  private lateinit var tempDbFile: File

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDbFile = File(context.cacheDir, "release_migration_test_${System.nanoTime()}.db")
  }

  @After
  fun tearDown() {
    if (tempDbFile.exists()) tempDbFile.delete()
    File("${tempDbFile.path}-wal").delete()
    File("${tempDbFile.path}-shm").delete()
  }

  @Test
  fun freshInstallHasEmptyDatabaseAndSafeDefaults() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(context, KeepFishingDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = GameRepository(db.gameDao())
      assertNull(repo.getPlayerState())
      assertTrue(repo.getFishList().isEmpty())
      assertTrue(repo.getOwnedItems().isEmpty())

      val defaults = PlayerStateEntity()
      assertFalse(defaults.onboardingComplete)
      assertFalse(defaults.guideCompleted)
      assertFalse(defaults.reminderEnabled)
      assertTrue(defaults.musicEnabled)
      assertTrue(defaults.soundEnabled)
      assertNull(defaults.lastFedFoodId)
    } finally {
      db.close()
    }
  }

  @Test
  fun updatingFromV6ToV7PreservesExistingSaveAndValidatesSchema() = runBlocking {
    // Build a real SQLite database matching exact v6 schema before Phase 6 columns existed
    val helper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(tempDbFile.absolutePath)
        .callback(
          object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
              db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `player_state` (
                  `id` INTEGER NOT NULL,
                  `playerName` TEXT NOT NULL,
                  `onboardingComplete` INTEGER NOT NULL,
                  `createdAtEpochMs` INTEGER NOT NULL,
                  `coins` INTEGER NOT NULL,
                  `xp` INTEGER NOT NULL,
                  `level` INTEGER NOT NULL,
                  `fullness` REAL NOT NULL,
                  `cleanliness` REAL NOT NULL,
                  `happiness` REAL NOT NULL,
                  `lastTickEpochMs` INTEGER NOT NULL,
                  `lastKnownWallEpochMs` INTEGER NOT NULL,
                  `feedCountToday` INTEGER NOT NULL,
                  `feedDayKey` INTEGER NOT NULL,
                  `lastFeedRewardEpochMs` INTEGER NOT NULL,
                  `lastCleanRewardEpochMs` INTEGER NOT NULL,
                  `lastCheckDayKey` INTEGER NOT NULL,
                  `lastDailyLoginDayKey` INTEGER NOT NULL,
                  `lightOn` INTEGER NOT NULL,
                  `showFishLabels` INTEGER NOT NULL,
                  `debugTimeOffsetMs` INTEGER NOT NULL,
                  `selectedFoodId` TEXT NOT NULL,
                  `equippedBackdropId` TEXT,
                  `equippedOxygenId` TEXT,
                  `equippedFilterId` TEXT,
                  `equippedLightId` TEXT,
                  `equippedSandId` TEXT,
                  `equippedPlantId` TEXT,
                  `equippedDriftwoodId` TEXT,
                  `equippedRockId` TEXT,
                  `firstDecorPurchased` INTEGER NOT NULL,
                  `luckyPoopCountToday` INTEGER NOT NULL,
                  `luckyPoopDayKey` INTEGER NOT NULL,
                  `guideCompleted` INTEGER NOT NULL,
                  `hasFedOnce` INTEGER NOT NULL,
                  `notificationPermissionAsked` INTEGER NOT NULL,
                  `lastOpenedDayKey` INTEGER NOT NULL,
                  `lastReminderSentDayKey` INTEGER NOT NULL,
                  `reminderEnabled` INTEGER NOT NULL,
                  `reminderHour` INTEGER NOT NULL,
                  `reminderMinute` INTEGER NOT NULL,
                  PRIMARY KEY(`id`)
                )
                """.trimIndent(),
              )
              db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fish` (
                  `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                  `speciesId` TEXT NOT NULL,
                  `name` TEXT NOT NULL,
                  `addedAtEpochMs` INTEGER NOT NULL,
                  `posX` REAL NOT NULL,
                  `posY` REAL NOT NULL,
                  `facingRight` INTEGER NOT NULL
                )
                """.trimIndent(),
              )
              db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `owned_items` (
                  `itemId` TEXT NOT NULL,
                  `category` TEXT NOT NULL,
                  `level` INTEGER NOT NULL,
                  `quantity` INTEGER NOT NULL,
                  `posX` REAL NOT NULL,
                  PRIMARY KEY(`itemId`)
                )
                """.trimIndent(),
              )

              // Insert existing v6 save
              db.execSQL(
                """
                INSERT INTO `player_state` VALUES (
                  1, 'Kai', 1, 1798000000000, 320, 45, 7,
                  78.0, 81.0, 72.0, 1798400000000, 1798400000000,
                  1, 20261227, 1798390000000, 1798395000000, 20261227, 20261227,
                  1, 1, 0, 'pellets', 'coral_reef', 'air_stone', NULL, NULL, NULL,
                  'plant_java_moss', NULL, NULL, 1, 1, 20261227,
                  1, 1, 1, 20261227, 20261226, 1, 18, 30
                )
                """.trimIndent(),
              )
              db.execSQL(
                "INSERT INTO `fish` (`speciesId`, `name`, `addedAtEpochMs`, `posX`, `posY`, `facingRight`) VALUES ('guppy', 'Bubbles', 1798000000000, 240.0, 160.0, 1)",
              )
              db.execSQL(
                "INSERT INTO `owned_items` (`itemId`, `category`, `level`, `quantity`, `posX`) VALUES ('plant_java_moss', 'PLANT', 1, 0, 180.0)",
              )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
          },
        )
        .build(),
    )
    helper.writableDatabase.close()
    helper.close()

    // Open with Room v7 + real MIGRATION_6_7 (Room automatically validates the resulting schema)
    val roomDb = Room.databaseBuilder(context, KeepFishingDatabase::class.java, tempDbFile.absolutePath)
      .addMigrations(KeepFishingDatabase.MIGRATION_6_7)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = GameRepository(roomDb.gameDao())
      val player = repo.getPlayerState()
      assertNotNull(player)
      player!!
      assertEquals("Kai", player.playerName)
      assertEquals(320, player.coins)
      assertEquals(7, player.level)
      assertEquals(45, player.xp)
      assertEquals("coral_reef", player.equippedBackdropId)
      assertEquals("plant_java_moss", player.equippedPlantId)
      assertTrue(player.reminderEnabled)
      assertEquals(18, player.reminderHour)
      assertEquals(30, player.reminderMinute)
      // New v7 defaults applied cleanly
      assertNull(player.lastFedFoodId)
      assertTrue(player.musicEnabled)
      assertTrue(player.soundEnabled)

      val fish = repo.getFishList()
      assertEquals(1, fish.size)
      assertEquals("Bubbles", fish.first().name)
      assertEquals("guppy", fish.first().speciesId)

      val items = repo.getOwnedItems()
      assertEquals(1, items.size)
      assertEquals("plant_java_moss", items.first().itemId)
      assertEquals(180f, items.first().posX, 0.01f)
    } finally {
      roomDb.close()
    }
  }

  @Test
  fun deniedNotificationPermissionFailsGracefullyAndCareStillWorks() {
    val app = context as Application
    Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

    assertFalse(ReminderScheduler.hasNotificationPermission(context))
    assertFalse(ReminderScheduler.showNotification(context, "Bubbles would like a visit."))

    // Core gameplay actions work identically when notification permission is denied
    val nowMs = 1_798_450_000_000L
    val state = PlayerStateEntity(
      onboardingComplete = true,
      lastTickEpochMs = nowMs,
      lastKnownWallEpochMs = nowMs,
      fullness = 50.0,
      cleanliness = 50.0,
      happiness = 50.0,
    )
    val fed = CareEngine.feed(state, wallNowMs = nowMs, clockMovedBack = false)
    assertTrue(fed.updatedState.fullness > 50.0)
    assertTrue(fed.coinsEarned > 0)
  }

  @Test
  fun reopeningAfterSeveralDaysAwayClampsStatsAndResetsDailyLimits() {
    val tz = TimeZone.getTimeZone("UTC")
    val startMs = 1_798_000_000_000L
    val startDayKey = CareEngine.localDayKey(startMs, tz)
    val fourDaysLaterMs = startMs + 4L * GameConfig.DAY_MS

    val oldState = PlayerStateEntity(
      onboardingComplete = true,
      fullness = 85.0,
      cleanliness = 85.0,
      happiness = 85.0,
      lastTickEpochMs = startMs,
      lastKnownWallEpochMs = startMs,
      feedCountToday = 3,
      feedDayKey = startDayKey,
      lastFeedRewardEpochMs = startMs,
      lastCleanRewardEpochMs = startMs,
      lastCheckDayKey = startDayKey,
      lastDailyLoginDayKey = startDayKey,
    )

    val result = CareEngine.tick(oldState, wallNowMs = fourDaysLaterMs, timeZone = tz)
    assertFalse(result.clockMovedBack)
    val s = result.updatedState
    assertEquals(0.0, s.fullness, 0.001)
    assertTrue(s.cleanliness in 0.0..100.0)
    assertTrue(s.happiness in 0.0..100.0)
    assertEquals(0, s.feedCountToday)
    assertTrue(s.feedDayKey > startDayKey)
    assertEquals(0L, CareEngine.feedCooldownMs(s, fourDaysLaterMs, tz))
    assertEquals(0L, CareEngine.cleanCooldownMs(s, fourDaysLaterMs))
    assertEquals(0L, CareEngine.checkCooldownMs(s, fourDaysLaterMs, tz))

    val loginBonus = ProgressionEngine.tryClaimDailyLogin(s, fourDaysLaterMs, clockMovedBack = false, timeZone = tz)
    assertNotNull("Expected daily login bonus after returning days later", loginBonus)
    assertEquals(GameConfig.DAILY_LOGIN_COINS, loginBonus?.coinsEarned)
  }

  @Test
  fun newGameCancelsScheduledReminderAndClearsSave() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(context, KeepFishingDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = GameRepository(db.gameDao())
      val nowMs = 1_798_450_000_000L
      repo.savePlayerState(PlayerStateEntity(onboardingComplete = true, playerName = "Tester", coins = 999))
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
      ReminderScheduler.scheduleNext(context, hour = 18, minute = 0, nowMs = nowMs)
      assertNotNull(Shadows.shadowOf(alarmManager).nextScheduledAlarm)

      ReminderScheduler.cancel(context)
      ReminderScheduler.cancelAllNotifications(context)
      repo.resetAllData()

      assertNull(repo.getPlayerState())
      assertNull(Shadows.shadowOf(alarmManager).nextScheduledAlarm)
    } finally {
      db.close()
    }
  }

  @Test
  fun releaseMetadataAndVersionMatchSpecification() {
    assertEquals("Tanktopia", context.getString(R.string.app_name))
    assertEquals("1.0", BuildConfig.VERSION_NAME)
    assertEquals(1, BuildConfig.VERSION_CODE)
    assertEquals("com.aistudio.keepfishing.qmrtpx", BuildConfig.APPLICATION_ID)
  }
}

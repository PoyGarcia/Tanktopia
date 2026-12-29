package com.example.game.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [PlayerStateEntity::class, FishEntity::class, OwnedItemEntity::class],
  version = 10,
  exportSchema = false,
)
abstract class KeepFishingDatabase : RoomDatabase() {
  abstract fun gameDao(): GameDao

  companion object {
    @Volatile
    private var INSTANCE: KeepFishingDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE player_state ADD COLUMN lastDailyLoginDayKey INTEGER NOT NULL DEFAULT 0",
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN selectedFoodId TEXT NOT NULL DEFAULT 'pellets'")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedBackdropId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedOxygenId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedFilterId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedLightId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedSandId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedPlantId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedDriftwoodId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN equippedRockId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN firstDecorPurchased INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS owned_items (
            itemId TEXT NOT NULL PRIMARY KEY,
            category TEXT NOT NULL,
            level INTEGER NOT NULL DEFAULT 1,
            quantity INTEGER NOT NULL DEFAULT 0,
            posX REAL NOT NULL DEFAULT 90.0
          )
          """.trimIndent(),
        )
      }
    }

    /** Non-destructive v3 -> v4 migration adding lucky poop daily counter columns. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN luckyPoopCountToday INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN luckyPoopDayKey INTEGER NOT NULL DEFAULT 0")
      }
    }

    /** Non-destructive v4 -> v5 migration adding Phase 4 guide & reminder tracking columns. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN guideCompleted INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN hasFedOnce INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN notificationPermissionAsked INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastOpenedDayKey INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastReminderSentDayKey INTEGER NOT NULL DEFAULT 0")
      }
    }

    /** Non-destructive v5 -> v6 migration rescaling saved coordinates from 180x320 to 640x360 landscape. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          UPDATE fish SET
            posX = MIN(584.0, MAX(56.0, posX * (640.0 / 180.0))),
            posY = MIN(272.0, MAX(82.0, 38.0 + ((posY - 74.0) / 176.0) * 272.0))
          """.trimIndent(),
        )
        db.execSQL(
          """
          UPDATE owned_items SET
            posX = MIN(592.0, MAX(48.0, 48.0 + ((posX - 22.0) / 136.0) * 544.0))
          """.trimIndent(),
        )
      }
    }

    /** Non-destructive v6 -> v7 migration adding Phase 6 last-fed food & audio preference columns. */
    val MIGRATION_6_7 = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastFedFoodId TEXT")
        db.execSQL("ALTER TABLE player_state ADD COLUMN musicEnabled INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE player_state ADD COLUMN soundEnabled INTEGER NOT NULL DEFAULT 1")
      }
    }

    /** Non-destructive v7 -> v8 migration adding 3h check, neglect, secret, and growth stage columns. */
    val MIGRATION_7_8 = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastCheckRewardEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastHappyBonusDayKey INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastOpenedEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN allFishDead INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN neglectPenaltyApplied INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN warning24Sent INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN warning48Sent INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastSecretClaimEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE fish ADD COLUMN lastGrowthStage INTEGER NOT NULL DEFAULT 0")
      }
    }

    /** Non-destructive v8 -> v9 migration adding separate XP secret cooldown column. */
    val MIGRATION_8_9 = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastXpSecretClaimEpochMs INTEGER NOT NULL DEFAULT 0")
      }
    }

    /** Non-destructive v9 -> v10 migration adding fish colorVariant (0 = existing color) and v1.1 growth sync flag. */
    val MIGRATION_9_10 = object : Migration(9, 10) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN growthV11Synced INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE fish ADD COLUMN colorVariant INTEGER NOT NULL DEFAULT 0")
      }
    }

    fun getInstance(context: Context): KeepFishingDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          KeepFishingDatabase::class.java,
          "keep_fishing.db",
        )
          .addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
          )
          .build()
          .also { INSTANCE = it }
      }
  }
}

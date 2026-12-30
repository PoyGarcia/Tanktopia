package com.example.game.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [PlayerStateEntity::class, FishEntity::class, OwnedItemEntity::class, PlacedDecorEntity::class],
  version = 14,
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

    /** Non-destructive v10 -> v11 migration adding placed_decor and rainbowGravelRefunded flag. */
    val MIGRATION_10_11 = object : Migration(10, 11) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN rainbowGravelRefunded INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS placed_decor (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            itemId TEXT NOT NULL,
            category TEXT NOT NULL,
            posX REAL NOT NULL,
            isPlaced INTEGER NOT NULL DEFAULT 1
          )
          """.trimIndent(),
        )
        // Read currently equipped plant/driftwood/rock so existing equipped pieces stay placed first
        val equipped = mutableSetOf<String>()
        db.query("SELECT equippedPlantId, equippedDriftwoodId, equippedRockId FROM player_state WHERE id = 1").use { cursor ->
          if (cursor.moveToFirst()) {
            for (col in 0..2) {
              if (!cursor.isNull(col)) equipped.add(cursor.getString(col))
            }
          }
        }
        val limitByCategory = mapOf("PLANT" to 5, "DRIFTWOOD" to 2, "ROCK" to 2)
        val placedCountByCategory = mutableMapOf("PLANT" to 0, "DRIFTWOOD" to 0, "ROCK" to 0)
        // Backfill equipped items first so they are guaranteed placed
        val rows = mutableListOf<Triple<String, String, Float>>()
        db.query(
          "SELECT itemId, category, posX FROM owned_items WHERE category IN ('PLANT', 'DRIFTWOOD', 'ROCK')",
        ).use { cursor ->
          while (cursor.moveToNext()) {
            rows.add(Triple(cursor.getString(0), cursor.getString(1), cursor.getFloat(2)))
          }
        }
        val ordered = rows.sortedByDescending { it.first in equipped }
        ordered.forEach { (itemId, category, posX) ->
          val safePosX = posX.coerceIn(48f, 592f)
          val limit = limitByCategory[category] ?: 0
          val used = placedCountByCategory[category] ?: 0
          val shouldPlace = if (used < limit) {
            placedCountByCategory[category] = used + 1
            1
          } else {
            0
          }
          db.execSQL(
            "INSERT INTO placed_decor (itemId, category, posX, isPlaced) VALUES (?, ?, ?, ?)",
            arrayOf<Any>(itemId, category, safePosX, shouldPlace),
          )
        }
        // Remove migrated plant/driftwood/rock rows from owned_items so placed_decor is the single source of truth
        db.execSQL("DELETE FROM owned_items WHERE category IN ('PLANT', 'DRIFTWOOD', 'ROCK')")
      }
    }

    /** Non-destructive v11 -> v12 migration adding Phase 3 economy, medicine, sickness, and secret columns. */
    val MIGRATION_11_12 = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastFeedHappyEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastCleanHappyEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastCheckHappyEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN previousFoodId TEXT NOT NULL DEFAULT 'pellets'")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastDeathCoinsLost INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastDeadFishCount INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastFishPicSecretClaimEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN lastAboutSecretClaimEpochMs INTEGER NOT NULL DEFAULT 0")

        // Preserve existing players' active 3-hour happiness cooldowns seamlessly
        db.execSQL(
          """
          UPDATE player_state SET
            lastFeedHappyEpochMs = lastFeedRewardEpochMs,
            lastCleanHappyEpochMs = lastCleanRewardEpochMs,
            lastCheckHappyEpochMs = lastCheckRewardEpochMs
          """.trimIndent(),
        )

        db.execSQL("ALTER TABLE fish ADD COLUMN isSick INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE fish ADD COLUMN sickConditionMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE fish ADD COLUMN sickSeenAtEpochMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE fish ADD COLUMN sickNotified INTEGER NOT NULL DEFAULT 0")
      }
    }

    /** Non-destructive v12 -> v13 migration adding mini-game daily coin cap & fact book columns. */
    val MIGRATION_12_13 = object : Migration(12, 13) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN miniGameCoinsToday INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN miniGameDayKey INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_state ADD COLUMN unlockedFactIdsCsv TEXT NOT NULL DEFAULT ''")
      }
    }

    /** Non-destructive v13 -> v14 migration adding saved active oxygen device position. */
    val MIGRATION_13_14 = object : Migration(13, 14) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_state ADD COLUMN oxygenPosX REAL NOT NULL DEFAULT 562.0")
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
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
          )
          .build()
          .also { INSTANCE = it }
      }
  }
}

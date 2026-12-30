package com.example.game.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.game.GameConfig

@Entity(tableName = "player_state")
data class PlayerStateEntity(
  @PrimaryKey val id: Int = 1,
  val playerName: String = "",
  val onboardingComplete: Boolean = false,
  val createdAtEpochMs: Long = 0L,

  // Economy & progression (Phase 2)
  val coins: Int = 0,
  val xp: Int = 0,
  val level: Int = 1,

  // Care metrics (0..100)
  val fullness: Double = GameConfig.INITIAL_FULLNESS,
  val cleanliness: Double = GameConfig.INITIAL_CLEANLINESS,
  val happiness: Double = GameConfig.INITIAL_HAPPINESS,

  // Real-time simulation & anti-clock-rewind tracking
  val lastTickEpochMs: Long = 0L,
  val lastKnownWallEpochMs: Long = 0L,

  // Care reward cooldown tracking
  val feedCountToday: Int = 0,
  val feedDayKey: Long = 0L,
  val lastFeedRewardEpochMs: Long = 0L,
  val lastCleanRewardEpochMs: Long = 0L,
  val lastCheckDayKey: Long = 0L,
  val lastCheckRewardEpochMs: Long = 0L,
  val lastHappyBonusDayKey: Long = 0L,
  val lastDailyLoginDayKey: Long = 0L,

  // Tank & settings
  val lightOn: Boolean = true,
  val showFishLabels: Boolean = true,
  val debugTimeOffsetMs: Long = 0L,

  // Phase 3A: Equipped shop items & food selection
  val selectedFoodId: String = GameConfig.FOOD_PELLETS_ID,
  val equippedBackdropId: String? = null,
  val equippedOxygenId: String? = null,
  val equippedFilterId: String? = null,
  val equippedLightId: String? = null,
  val equippedSandId: String? = null,
  val equippedPlantId: String? = null,
  val equippedDriftwoodId: String? = null,
  val equippedRockId: String? = null,
  val firstDecorPurchased: Boolean = false,

  // Phase 3B: Lucky Poop daily tracking
  val luckyPoopCountToday: Int = 0,
  val luckyPoopDayKey: Long = 0L,

  // Phase 4: First-time guide & daily reminder
  val guideCompleted: Boolean = false,
  val hasFedOnce: Boolean = false,
  val notificationPermissionAsked: Boolean = false,
  val lastOpenedDayKey: Long = 0L,
  val lastReminderSentDayKey: Long = 0L,
  val reminderEnabled: Boolean = false,
  val reminderHour: Int = GameConfig.DEFAULT_REMINDER_HOUR,
  val reminderMinute: Int = GameConfig.DEFAULT_REMINDER_MINUTE,

  // Phase 6: Personalities & Audio preferences
  val lastFedFoodId: String? = null,
  val musicEnabled: Boolean = true,
  val soundEnabled: Boolean = true,

  // Neglect warning/death & secret cooldown
  val lastOpenedEpochMs: Long = 0L,
  val allFishDead: Boolean = false,
  val neglectPenaltyApplied: Boolean = false,
  val warning24Sent: Boolean = false,
  val warning48Sent: Boolean = false,
  val lastSecretClaimEpochMs: Long = 0L,
  val lastXpSecretClaimEpochMs: Long = 0L,
  val growthV11Synced: Boolean = false,
  val rainbowGravelRefunded: Boolean = false,

  // v1.1 Phase 3: Separate 3h happiness boost timestamps, medicine return food, death summary, new secrets
  val lastFeedHappyEpochMs: Long = 0L,
  val lastCleanHappyEpochMs: Long = 0L,
  val lastCheckHappyEpochMs: Long = 0L,
  val previousFoodId: String = GameConfig.FOOD_PELLETS_ID,
  val lastDeathCoinsLost: Int = 0,
  val lastDeadFishCount: Int = 0,
  val lastFishPicSecretClaimEpochMs: Long = 0L,
  val lastAboutSecretClaimEpochMs: Long = 0L,

  // Mini-games shared daily limit & Fish Fact Book
  val miniGameCoinsToday: Int = 0,
  val miniGameDayKey: Long = 0L,
  val unlockedFactIdsCsv: String = "",

  // Draggable active oxygen device horizontal position
  val oxygenPosX: Float = GameConfig.DEFAULT_OXYGEN_POS_X,
)

@Entity(tableName = "fish")
data class FishEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val speciesId: String,
  val name: String,
  val addedAtEpochMs: Long,
  val posX: Float,
  val posY: Float,
  val facingRight: Boolean = true,
  val lastGrowthStage: Int = 0,
  val colorVariant: Int = 0,
  val isSick: Boolean = false,
  val sickConditionMs: Long = 0L,
  val sickSeenAtEpochMs: Long = 0L,
  val sickNotified: Boolean = false,
)

/**
 * Tracks owned non-decor shop items, equipment upgrade levels (1..3), and food portion counts.
 * (Legacy plant/driftwood/rock rows are migrated into placed_decor in v11.)
 */
@Entity(tableName = "owned_items")
data class OwnedItemEntity(
  @PrimaryKey val itemId: String,
  val category: String,
  val level: Int = 1,
  val quantity: Int = 0,
  val posX: Float = 90f,
)

/**
 * Tracks owned plant, driftwood, and rock pieces individually so players can own repeats
 * (up to 5 plants, 2 driftwood, 2 rocks), place/unplace each one, drag independently, and sell one at a time.
 */
@Entity(tableName = "placed_decor")
data class PlacedDecorEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val itemId: String,
  val category: String,
  val posX: Float,
  val isPlaced: Boolean = true,
)

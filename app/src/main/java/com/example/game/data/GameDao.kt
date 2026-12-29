package com.example.game.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
  @Query("SELECT * FROM player_state WHERE id = 1")
  fun observePlayerState(): Flow<PlayerStateEntity?>

  @Query("SELECT * FROM player_state WHERE id = 1")
  suspend fun getPlayerState(): PlayerStateEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPlayerState(state: PlayerStateEntity)

  @Query("SELECT * FROM fish ORDER BY addedAtEpochMs ASC")
  fun observeFish(): Flow<List<FishEntity>>

  @Query("SELECT * FROM fish ORDER BY addedAtEpochMs ASC")
  suspend fun getFishList(): List<FishEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFish(fish: FishEntity): Long

  @Update
  suspend fun updateFish(fish: FishEntity)

  @Query("DELETE FROM fish WHERE id = :fishId")
  suspend fun deleteFish(fishId: Long)

  // Phase 3A: Owned shop items
  @Query("SELECT * FROM owned_items")
  fun observeOwnedItems(): Flow<List<OwnedItemEntity>>

  @Query("SELECT * FROM owned_items")
  suspend fun getOwnedItems(): List<OwnedItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOwnedItem(item: OwnedItemEntity)

  @Query("UPDATE owned_items SET posX = :posX WHERE itemId = :itemId")
  suspend fun updateOwnedItemPosition(itemId: String, posX: Float)

  // Full New Game reset
  @Query("DELETE FROM player_state")
  suspend fun clearPlayerState()

  @Query("DELETE FROM fish")
  suspend fun clearFish()

  @Query("DELETE FROM owned_items")
  suspend fun clearOwnedItems()

  @Transaction
  suspend fun clearAll() {
    clearOwnedItems()
    clearFish()
    clearPlayerState()
  }
}

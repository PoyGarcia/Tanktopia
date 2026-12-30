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

  @Query("UPDATE player_state SET oxygenPosX = :posX WHERE id = 1")
  suspend fun updateOxygenPosition(posX: Float)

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

  @Query("DELETE FROM owned_items WHERE itemId = :itemId")
  suspend fun deleteOwnedItem(itemId: String)

  @Transaction
  suspend fun applyDuplicateGearCleanup(state: PlayerStateEntity, removedItemIds: List<String>) {
    removedItemIds.forEach { deleteOwnedItem(it) }
    upsertPlayerState(state)
  }

  // v1.1 Phase 2: Individual repeatable plant/driftwood/rock pieces
  @Query("SELECT * FROM placed_decor ORDER BY id ASC")
  fun observePlacedDecor(): Flow<List<PlacedDecorEntity>>

  @Query("SELECT * FROM placed_decor ORDER BY id ASC")
  suspend fun getPlacedDecor(): List<PlacedDecorEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlacedDecor(item: PlacedDecorEntity): Long

  @Update
  suspend fun updatePlacedDecor(item: PlacedDecorEntity)

  @Query("UPDATE placed_decor SET posX = :posX WHERE id = :id")
  suspend fun updatePlacedDecorPosition(id: Long, posX: Float)

  @Query("UPDATE placed_decor SET isPlaced = :isPlaced WHERE id = :id")
  suspend fun updatePlacedDecorPlaced(id: Long, isPlaced: Boolean)

  @Query("DELETE FROM placed_decor WHERE id = :id")
  suspend fun deletePlacedDecor(id: Long)

  // Full New Game reset
  @Query("DELETE FROM player_state")
  suspend fun clearPlayerState()

  @Query("DELETE FROM fish")
  suspend fun clearFish()

  @Query("DELETE FROM owned_items")
  suspend fun clearOwnedItems()

  @Query("DELETE FROM placed_decor")
  suspend fun clearPlacedDecor()

  @Transaction
  suspend fun clearAll() {
    clearPlacedDecor()
    clearOwnedItems()
    clearFish()
    clearPlayerState()
  }
}

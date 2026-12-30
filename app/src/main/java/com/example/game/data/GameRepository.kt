package com.example.game.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val dao: GameDao) {
  val playerState: Flow<PlayerStateEntity?> = dao.observePlayerState()
  val fishList: Flow<List<FishEntity>> = dao.observeFish()
  val ownedItems: Flow<List<OwnedItemEntity>> = dao.observeOwnedItems()
  val placedDecor: Flow<List<PlacedDecorEntity>> = dao.observePlacedDecor()

  suspend fun getPlayerState(): PlayerStateEntity? = dao.getPlayerState()
  suspend fun savePlayerState(state: PlayerStateEntity) = dao.upsertPlayerState(state)
  suspend fun updateOxygenPosition(posX: Float) = dao.updateOxygenPosition(posX)
  suspend fun getFishList(): List<FishEntity> = dao.getFishList()
  suspend fun insertFish(fish: FishEntity): Long = dao.insertFish(fish)
  suspend fun updateFish(fish: FishEntity) = dao.updateFish(fish)
  suspend fun deleteFish(fishId: Long) = dao.deleteFish(fishId)

  suspend fun getOwnedItems(): List<OwnedItemEntity> = dao.getOwnedItems()
  suspend fun saveOwnedItem(item: OwnedItemEntity) = dao.upsertOwnedItem(item)
  suspend fun updateOwnedItemPosition(itemId: String, posX: Float) =
    dao.updateOwnedItemPosition(itemId, posX)
  suspend fun deleteOwnedItem(itemId: String) = dao.deleteOwnedItem(itemId)
  suspend fun applyDuplicateGearCleanup(state: PlayerStateEntity, removedItemIds: List<String>) =
    dao.applyDuplicateGearCleanup(state, removedItemIds)

  suspend fun getPlacedDecor(): List<PlacedDecorEntity> = dao.getPlacedDecor()
  suspend fun insertPlacedDecor(item: PlacedDecorEntity): Long = dao.insertPlacedDecor(item)
  suspend fun updatePlacedDecor(item: PlacedDecorEntity) = dao.updatePlacedDecor(item)
  suspend fun updatePlacedDecorPosition(id: Long, posX: Float) = dao.updatePlacedDecorPosition(id, posX)
  suspend fun updatePlacedDecorPlaced(id: Long, isPlaced: Boolean) = dao.updatePlacedDecorPlaced(id, isPlaced)
  suspend fun deletePlacedDecor(id: Long) = dao.deletePlacedDecor(id)

  suspend fun resetAllData() = dao.clearAll()
}

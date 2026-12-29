package com.example.game.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val dao: GameDao) {
  val playerState: Flow<PlayerStateEntity?> = dao.observePlayerState()
  val fishList: Flow<List<FishEntity>> = dao.observeFish()
  val ownedItems: Flow<List<OwnedItemEntity>> = dao.observeOwnedItems()

  suspend fun getPlayerState(): PlayerStateEntity? = dao.getPlayerState()
  suspend fun savePlayerState(state: PlayerStateEntity) = dao.upsertPlayerState(state)
  suspend fun getFishList(): List<FishEntity> = dao.getFishList()
  suspend fun insertFish(fish: FishEntity): Long = dao.insertFish(fish)
  suspend fun updateFish(fish: FishEntity) = dao.updateFish(fish)
  suspend fun deleteFish(fishId: Long) = dao.deleteFish(fishId)

  suspend fun getOwnedItems(): List<OwnedItemEntity> = dao.getOwnedItems()
  suspend fun saveOwnedItem(item: OwnedItemEntity) = dao.upsertOwnedItem(item)
  suspend fun updateOwnedItemPosition(itemId: String, posX: Float) =
    dao.updateOwnedItemPosition(itemId, posX)

  suspend fun resetAllData() = dao.clearAll()
}

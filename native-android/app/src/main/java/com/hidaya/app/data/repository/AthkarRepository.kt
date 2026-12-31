package com.hidaya.app.data.repository

import com.hidaya.app.data.local.AthkarDao
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AthkarRepository @Inject constructor(
    private val athkarDao: AthkarDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun observeAthkar(): Flow<List<DhikrEntity>> = athkarDao.observeAll()

    suspend fun upsertDhikr(entity: DhikrEntity) = withContext(ioDispatcher) {
        athkarDao.upsert(entity)
    }

    suspend fun toggleFavorite(entity: DhikrEntity) = withContext(ioDispatcher) {
        athkarDao.upsert(entity.copy(isFavorite = !entity.isFavorite))
    }

    suspend fun deleteDhikr(id: String) = withContext(ioDispatcher) {
        athkarDao.deleteById(id)
    }
}

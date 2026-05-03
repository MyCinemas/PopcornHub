package com.popcornhub.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedMetaDao {
    @Query("SELECT * FROM cached_meta")
    suspend fun getAll(): List<CachedMeta>

    @Query("SELECT * FROM cached_meta WHERE type = :type")
    suspend fun getByType(type: String): List<CachedMeta>

    @Query("SELECT * FROM cached_meta WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedMeta?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedMeta>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CachedMeta)

    @Query("DELETE FROM cached_meta WHERE cachedAt < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)

    @Query("DELETE FROM cached_meta")
    suspend fun clearAll()
}

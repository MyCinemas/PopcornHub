package com.popcornhub.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    suspend fun getAll(): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE contentId = :contentId LIMIT 1")
    suspend fun getById(contentId: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE localPath = :localPath LIMIT 1")
    suspend fun getByLocalPath(localPath: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadEntity)

    @Update
    suspend fun update(item: DownloadEntity)

    @Query("DELETE FROM downloads WHERE contentId = :contentId")
    suspend fun delete(contentId: String)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

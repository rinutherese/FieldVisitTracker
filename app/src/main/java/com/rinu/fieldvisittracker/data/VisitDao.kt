package com.rinu.fieldvisittracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits WHERE createdAt >= :startOfDay AND createdAt < :startOfNextDay ORDER BY createdAt DESC")
    fun observeVisitsForDay(startOfDay: Long, startOfNextDay: Long): Flow<List<Visit>>

    @Query("SELECT * FROM visits WHERE id = :visitId LIMIT 1")
    suspend fun findById(visitId: Long): Visit?

    @Query("SELECT * FROM visits WHERE syncStatus = :status ORDER BY createdAt DESC")
    suspend fun findBySyncStatus(status: SyncStatus): List<Visit>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(visit: Visit): Long

    @Query("UPDATE visits SET syncStatus = :status WHERE id = :visitId")
    suspend fun updateSyncStatus(visitId: Long, status: SyncStatus)
}

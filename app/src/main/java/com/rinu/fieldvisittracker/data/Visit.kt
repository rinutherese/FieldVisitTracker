package com.rinu.fieldvisittracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A locally stored field visit that remains available regardless of sync outcome. */
@Entity(tableName = "visits")
data class Visit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val shopName: String,
    val outcome: String,
    val notes: String,
    /** Epoch time in milliseconds. */
    val createdAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.Pending,
)

enum class SyncStatus {
    Pending,
    Synced,
    Failed,
}

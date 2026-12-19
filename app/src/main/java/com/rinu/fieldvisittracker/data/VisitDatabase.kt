package com.rinu.fieldvisittracker.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(entities = [Visit::class], version = 1, exportSchema = false)
@TypeConverters(VisitConverters::class)
abstract class VisitDatabase : RoomDatabase() {
    abstract fun visitDao(): VisitDao
}

class VisitConverters {
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
}

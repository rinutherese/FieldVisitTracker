package com.rinu.fieldvisittracker.data

import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/** Coordinates local persistence and best-effort synchronization with the fake API. */
class VisitRepository(
    private val visitDao: VisitDao,
    private val fakeVisitApi: FakeVisitApi,
) {
    /** Emits visits created during the current local calendar day. */
    fun observeTodaysVisits(): Flow<List<Visit>> {
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfNextDay = (startOfToday.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }
        return visitDao.observeVisitsForDay(
            startOfDay = startOfToday.timeInMillis,
            startOfNextDay = startOfNextDay.timeInMillis,
        )
    }

    /** Inserts first; then syncs using the generated Room ID and records the outcome. */
    suspend fun addVisit(shopName: String, outcome: String, notes: String): Long {
        val visit = Visit(shopName = shopName, outcome = outcome, notes = notes)
        val visitId = visitDao.insert(visit)
        synchronizeAndRecordResult(visit.copy(id = visitId))
        return visitId
    }

    /** Retries one visit only when its persisted status is Failed. */
    suspend fun retryFailedVisit(visitId: Long) {
        val visit = visitDao.findById(visitId) ?: return
        if (visit.syncStatus != SyncStatus.Failed) return
        synchronizeAndRecordResult(visit)
    }

    private suspend fun synchronizeAndRecordResult(visit: Visit) {
        try {
            fakeVisitApi.synchronize(visitId = visit.id, visit = visit)
            visitDao.updateSyncStatus(visit.id, SyncStatus.Synced)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the Room row; only its status changes so it can be retried later.
            visitDao.updateSyncStatus(visit.id, SyncStatus.Failed)
        }
    }
}

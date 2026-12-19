package com.rinu.fieldvisittracker.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import kotlin.random.Random

/**
 * In-memory stand-in for a server. A successfully accepted visit ID is idempotent,
 * so sending the same local visit again does not create a second server record.
 */
class FakeVisitApi(
    private val failureRate: Double = 0.2,
    private val random: Random = Random.Default,
) {
    private val mutex = Mutex()
    private val acceptedVisitIds = mutableSetOf<Long>()

    init {
        require(failureRate in 0.0..1.0) { "failureRate must be between 0 and 1" }
    }

    /** Simulates a network call, failing occasionally and deduplicating by the Room ID. */
    suspend fun synchronize(visitId: Long, visit: Visit) {
        require(visitId > 0L) { "A persisted visit ID is required for synchronization" }
        require(visit.id == visitId) { "The synchronization ID must match the visit ID" }

        delay(300)
        mutex.withLock {
            if (visitId in acceptedVisitIds) return
            if (random.nextDouble() < failureRate) {
                throw IOException("Simulated synchronization failure")
            }
            acceptedVisitIds += visitId
        }
    }
}

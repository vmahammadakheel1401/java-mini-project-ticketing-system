package com.example.domain.concurrency

import com.example.domain.exceptions.TicketingException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.system.measureTimeMillis

data class ConcurrentAttemptLog(
    val id: String,
    val threadName: String,
    val buyerName: String,
    val requestedSeats: Int,
    val succeeded: Boolean,
    val outcomeCode: String,
    val message: String,
    val elapsedMs: Long
)

data class ConcurrencySimulationResult(
    val eventTitle: String,
    val initialSeatsAvailable: Int,
    val finalSeatsRemaining: Int,
    val succeededCount: Int,
    val rejectedCount: Int,
    val totalSeatsAllocated: Int,
    val logs: List<ConcurrentAttemptLog>
)

/**
 * Launches simultaneous worker Threads racing via a CountDownLatch to book seats on an event.
 * Demonstrates synchronization, mutual exclusion, and race-condition prevention.
 * Covers Lab Topic: Multithreading & Concurrency.
 */
object ConcurrentBookingSimulator {

    private val buyerProfiles = listOf(
        "Aarav Mehta" to 2,
        "Sofia Chen" to 1,
        "Liam O'Connor" to 2,
        "Zara Patel" to 1,
        "Noah Kim" to 2,
        "Maya Rivera" to 1,
        "Ethan Brooks" to 2,
        "Nadia Hassan" to 1
    )

    fun runBurstSimulation(
        eventTitle: String,
        initialRemainingSeats: Int,
        attemptBookingOnLock: (buyerName: String, buyerEmail: String, qty: Int, threadName: String) -> Result<String>
    ): ConcurrencySimulationResult {
        val threadPool = Executors.newFixedThreadPool(buyerProfiles.size)
        val startGate = CountDownLatch(1)
        val completionLatch = CountDownLatch(buyerProfiles.size)
        val logs = Collections.synchronizedList(mutableListOf<ConcurrentAttemptLog>())
        var allocated = 0
        val allocLock = Any()

        buyerProfiles.forEachIndexed { index, (buyerName, qty) ->
            threadPool.submit {
                val workerName = "TicketWorker-${index + 1}"
                Thread.currentThread().name = workerName
                startGate.await() // Release all 8 threads simultaneously for true contention

                var resultMessage = ""
                var outcomeCode = ""
                var ok = false
                val elapsed = measureTimeMillis {
                    val emailSlug = buyerName.lowercase().replace(" ", ".").replace("'", "")
                    val email = "$emailSlug+$index@stagepass.demo"
                    val outcome = attemptBookingOnLock(buyerName, email, qty, workerName)
                    outcome.fold(
                        onSuccess = { msg ->
                            ok = true
                            outcomeCode = "CONFIRMED"
                            resultMessage = msg
                            synchronized(allocLock) { allocated += qty }
                        },
                        onFailure = { err ->
                            ok = false
                            outcomeCode = (err as? TicketingException)?.errorCode ?: "ERR_FAILED"
                            resultMessage = err.message ?: "Booking rejected"
                        }
                    )
                }

                logs.add(
                    ConcurrentAttemptLog(
                        id = "${System.nanoTime()}_$index",
                        threadName = workerName,
                        buyerName = buyerName,
                        requestedSeats = qty,
                        succeeded = ok,
                        outcomeCode = outcomeCode,
                        message = resultMessage,
                        elapsedMs = elapsed
                    )
                )
                completionLatch.countDown()
            }
        }

        // Fire all threads at once
        startGate.countDown()
        completionLatch.await(10, TimeUnit.SECONDS)
        threadPool.shutdownNow()

        val sortedLogs = logs.sortedBy { it.threadName }
        val succeededCount = sortedLogs.count { it.succeeded }
        val rejectedCount = sortedLogs.count { !it.succeeded }

        return ConcurrencySimulationResult(
            eventTitle = eventTitle,
            initialSeatsAvailable = initialRemainingSeats,
            finalSeatsRemaining = (initialRemainingSeats - allocated).coerceAtLeast(0),
            succeededCount = succeededCount,
            rejectedCount = rejectedCount,
            totalSeatsAllocated = allocated,
            logs = sortedLogs
        )
    }
}

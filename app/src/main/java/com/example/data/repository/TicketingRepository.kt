package com.example.data.repository

import com.example.data.local.BookingEntity
import com.example.data.local.EventEntity
import com.example.data.local.StagePassDatabase
import com.example.data.local.TicketingDao
import com.example.domain.collections.EventRegistry
import com.example.domain.concurrency.ConcurrencySimulationResult
import com.example.domain.concurrency.ConcurrentBookingSimulator
import com.example.domain.exceptions.DuplicateAttendeeException
import com.example.domain.exceptions.InvalidBookingException
import com.example.domain.exceptions.SoldOutException
import com.example.domain.model.Event
import com.example.domain.model.TicketBooking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Thread-safe repository combining Room SQLite persistence (JDBC equivalent),
 * generic EventRegistry<Event> caching, and ReentrantLock concurrency control.
 */
class TicketingRepository(
    private val database: StagePassDatabase,
    private val dao: TicketingDao = database.ticketingDao()
) {
    private val bookingLock = ReentrantLock(true)
    val eventRegistry = EventRegistry<Event>()

    val eventsFlow: Flow<List<Event>> = dao.observeEvents()
        .map { entities -> entities.map { it.toDomain() } }
        .onEach { domainList -> eventRegistry.replaceAll(domainList) }

    val bookingsFlow: Flow<List<TicketBooking>> = dao.observeBookings()
        .map { entities -> entities.map { it.toDomain() } }
        .onEach { bookings ->
            val grouped = bookings.groupBy { it.eventId }
                .mapValues { (_, list) -> list.map { it.attendeeEmail }.toSet() }
            eventRegistry.replaceAttendeeIndex(grouped)
        }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        bookingLock.withLock {
            if (dao.getAllEventsSync().isEmpty()) {
                dao.insertEventsSync(StagePassDatabase.defaultSeedEvents())
                StagePassDatabase.defaultSeedBookings().forEach { dao.insertBookingSync(it) }
            }
        }
    }

    suspend fun resetDemoData() = withContext(Dispatchers.IO) {
        bookingLock.withLock {
            database.runInTransaction {
                dao.clearAllBookingsSync()
                dao.clearAllEventsSync()
                dao.insertEventsSync(StagePassDatabase.defaultSeedEvents())
                StagePassDatabase.defaultSeedBookings().forEach { dao.insertBookingSync(it) }
            }
        }
    }

    suspend fun addEvent(event: Event) = withContext(Dispatchers.IO) {
        dao.insertEvent(EventEntity.fromDomain(event))
        eventRegistry.register(event)
    }

    suspend fun bookTickets(
        eventId: String,
        attendeeName: String,
        attendeeEmail: String,
        quantity: Int,
        applyEarlyBird: Boolean,
        allowDuplicateEmail: Boolean = false
    ): Result<TicketBooking> = withContext(Dispatchers.IO) {
        bookTicketsSynchronized(
            eventId = eventId,
            attendeeName = attendeeName,
            attendeeEmail = attendeeEmail,
            quantity = quantity,
            applyEarlyBird = applyEarlyBird,
            threadName = Thread.currentThread().name,
            allowDuplicateEmail = allowDuplicateEmail
        )
    }

    /**
     * Synchronous critical section protected by ReentrantLock + Room SQLite Transaction.
     * Guarantees zero overselling even when 8 threads race simultaneously.
     */
    fun bookTicketsSynchronized(
        eventId: String,
        attendeeName: String,
        attendeeEmail: String,
        quantity: Int,
        applyEarlyBird: Boolean,
        threadName: String,
        allowDuplicateEmail: Boolean = false
    ): Result<TicketBooking> = bookingLock.withLock {
        try {
            val cleanName = attendeeName.trim()
            val cleanEmail = attendeeEmail.trim()
            if (cleanName.length < 2) {
                throw InvalidBookingException("Please enter the attendee's full name.")
            }
            if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                throw InvalidBookingException("Please enter a valid attendee email address.")
            }

            var createdBooking: TicketBooking? = null
            database.runInTransaction {
                val eventEntity = dao.getEventByIdSync(eventId)
                    ?: throw InvalidBookingException("Selected event no longer exists.")
                val event = eventEntity.toDomain()

                if (!allowDuplicateEmail && dao.countBookingsForAttendeeSync(eventId, cleanEmail) > 0) {
                    throw DuplicateAttendeeException(cleanEmail, event.title)
                }

                // Throws SoldOutException, InsufficientSeatsException, or InvalidBookingException
                event.validateBookingRequest(quantity)

                val breakdown = event.paymentSummary(quantity, applyEarlyBird)
                val ticketCode = "TKT-" + UUID.randomUUID().toString().take(4).uppercase()
                val booking = TicketBooking(
                    bookingId = ticketCode,
                    eventId = event.id,
                    eventTitle = event.title,
                    eventCategory = event.category,
                    attendeeName = cleanName,
                    attendeeEmail = cleanEmail,
                    quantity = quantity,
                    unitPrice = breakdown.unitPrice,
                    serviceFee = breakdown.serviceFee,
                    discount = breakdown.discount,
                    totalPaid = breakdown.total,
                    bookedAtMillis = System.currentTimeMillis(),
                    threadName = threadName,
                    promoApplied = applyEarlyBird
                )

                dao.updateSeatsBookedSync(event.id, event.seatsBooked + quantity)
                dao.insertBookingSync(BookingEntity.fromDomain(booking))
                createdBooking = booking
            }

            val finalBooking = createdBooking ?: throw InvalidBookingException("Transaction failed.")
            eventRegistry.registerAttendeeEmail(eventId, cleanEmail)
            Result.success(finalBooking)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String): Result<Unit> = withContext(Dispatchers.IO) {
        bookingLock.withLock {
            try {
                database.runInTransaction {
                    val booking = dao.getBookingByIdSync(bookingId)
                        ?: throw InvalidBookingException("Ticket not found.")
                    val event = dao.getEventByIdSync(booking.eventId)
                    if (event != null) {
                        val updatedSeats = (event.seatsBooked - booking.quantity).coerceAtLeast(0)
                        dao.updateSeatsBookedSync(event.id, updatedSeats)
                    }
                    dao.deleteBookingByIdSync(bookingId)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun runConcurrencySimulation(eventId: String): Result<ConcurrencySimulationResult> =
        withContext(Dispatchers.IO) {
            val event = dao.getEventByIdSync(eventId)?.toDomain()
                ?: return@withContext Result.failure(InvalidBookingException("Event not found."))

            if (event.isSoldOut) {
                return@withContext Result.failure(SoldOutException(event.title))
            }

            val result = ConcurrentBookingSimulator.runBurstSimulation(
                eventTitle = event.title,
                initialRemainingSeats = event.remainingSeats
            ) { buyerName, buyerEmail, qty, workerThread ->
                bookTicketsSynchronized(
                    eventId = event.id,
                    attendeeName = buyerName,
                    attendeeEmail = buyerEmail,
                    quantity = qty,
                    applyEarlyBird = false,
                    threadName = workerThread,
                    allowDuplicateEmail = true
                ).map { booking ->
                    "Booked ${booking.quantity} seat(s) • ${booking.bookingId} ($${String.format("%.2f", booking.totalPaid)})"
                }
            }
            Result.success(result)
        }
}

package com.example

import com.example.domain.collections.EventRegistry
import com.example.domain.concurrency.ConcurrentBookingSimulator
import com.example.domain.exceptions.InsufficientSeatsException
import com.example.domain.exceptions.SoldOutException
import com.example.domain.model.Concert
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.Seminar
import com.example.domain.model.TicketBooking
import com.example.domain.streams.RevenueReportEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class StagePassDomainTest {

    @Test
    fun polymorphicPayablePricing_distinguishesConcertAndSeminar() {
        val concert = Concert(
            id = "c1",
            title = "Neon Live",
            venue = "Arena",
            dateLabel = "Fri",
            basePrice = 100.0,
            totalCapacity = 20,
            seatsBooked = 5,
            headliner = "Aria",
            genre = "Synth",
            hasVipPass = true,
            vipSurcharge = 30.0
        )
        val seminar = Seminar(
            id = "s1",
            title = "Systems",
            venue = "Hall A",
            dateLabel = "Mon",
            basePrice = 100.0,
            totalCapacity = 20,
            seatsBooked = 5,
            speaker = "Dr. E",
            track = "Cloud",
            ceuCredits = 4.0,
            includesWorkshopKit = true,
            kitFee = 20.0
        )

        val concertSummary = concert.paymentSummary(2, applyEarlyBird = false)
        assertEquals(260.0, concertSummary.subtotal, 0.01)
        assertEquals(26.0, concertSummary.serviceFee, 0.01)
        assertEquals(286.0, concertSummary.total, 0.01)

        val seminarSummary = seminar.paymentSummary(2, applyEarlyBird = true)
        assertEquals(240.0, seminarSummary.subtotal, 0.01)
        assertEquals(48.0, seminarSummary.discount, 0.01)
        assertEquals(9.6, seminarSummary.serviceFee, 0.01)
        assertEquals(201.6, seminarSummary.total, 0.01)
    }

    @Test(expected = SoldOutException::class)
    fun soldOutEvent_throwsSoldOutException() {
        val soldOut = Seminar(
            id = "s2",
            title = "Sold Out Workshop",
            venue = "Loft",
            dateLabel = "Tue",
            basePrice = 50.0,
            totalCapacity = 10,
            seatsBooked = 10,
            speaker = "Julian",
            track = "UX",
            ceuCredits = 2.0
        )
        soldOut.validateBookingRequest(1)
    }

    @Test(expected = InsufficientSeatsException::class)
    fun insufficientSeats_throwsInsufficientSeatsException() {
        val concert = Concert(
            id = "c2",
            title = "Jazz Night",
            venue = "Club",
            dateLabel = "Sat",
            basePrice = 60.0,
            totalCapacity = 10,
            seatsBooked = 8,
            headliner = "Quartet",
            genre = "Jazz"
        )
        concert.validateBookingRequest(3)
    }

    @Test
    fun genericRegistryAndStreams_aggregateCorrectly() {
        val registry = EventRegistry<Event>()
        val c1 = Concert("c1", "A", "V1", "D1", 50.0, 10, 4, "H1", "Pop")
        val s1 = Seminar("s1", "B", "V2", "D2", 80.0, 10, 10, "Sp1", "AI", 3.0)
        registry.replaceAll(listOf(c1, s1))

        assertEquals(1, registry.filterBySubtype<Concert>().size)
        assertEquals(1, registry.filterBySubtype<Seminar>().size)

        val bookings = listOf(
            TicketBooking("T1", "c1", "A", EventCategory.CONCERT, "U1", "u1@x.com", 2, 50.0, 10.0, 0.0, 110.0, 1L, "main", false),
            TicketBooking("T2", "s1", "B", EventCategory.SEMINAR, "U2", "u2@x.com", 3, 80.0, 12.0, 0.0, 252.0, 2L, "main", false)
        )
        val report = RevenueReportEngine.generate(registry.getAll(), bookings)
        assertEquals(362.0, report.totalGrossRevenue, 0.01)
        assertEquals(110.0, report.concertRevenue, 0.01)
        assertEquals(252.0, report.seminarRevenue, 0.01)
        assertEquals(5, report.totalTicketsSold)
        assertEquals(1, report.soldOutCount)
    }

    @Test
    fun concurrentBurstSimulation_neverOversellsSeats() {
        val remaining = AtomicInteger(4)
        val lock = Any()

        val result = ConcurrentBookingSimulator.runBurstSimulation(
            eventTitle = "Race Concert",
            initialRemainingSeats = 4
        ) { _, _, qty, _ ->
            synchronized(lock) {
                val left = remaining.get()
                when {
                    left <= 0 -> Result.failure(SoldOutException("Race Concert"))
                    qty > left -> Result.failure(InsufficientSeatsException("Race Concert", qty, left))
                    else -> {
                        remaining.addAndGet(-qty)
                        Result.success("Confirmed $qty")
                    }
                }
            }
        }

        assertTrue(result.totalSeatsAllocated <= 4)
        assertEquals(4 - result.totalSeatsAllocated, remaining.get())
        assertEquals(8, result.logs.size)
    }
}

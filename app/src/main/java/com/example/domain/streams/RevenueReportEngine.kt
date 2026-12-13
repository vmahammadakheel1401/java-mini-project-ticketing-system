package com.example.domain.streams

import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.TicketBooking
import kotlin.math.round

data class EventRevenueSummary(
    val eventId: String,
    val title: String,
    val category: EventCategory,
    val ticketsSold: Int,
    val capacity: Int,
    val grossRevenue: Double,
    val serviceFees: Double,
    val occupancyPercent: Int
)

data class RevenueReport(
    val totalGrossRevenue: Double,
    val totalServiceFees: Double,
    val totalDiscounts: Double,
    val totalTicketsSold: Int,
    val concertRevenue: Double,
    val seminarRevenue: Double,
    val concertTickets: Int,
    val seminarTickets: Int,
    val averageOrderValue: Double,
    val soldOutCount: Int,
    val topEvents: List<EventRevenueSummary>
)

/**
 * Generates live financial & occupancy reports using functional Sequence / Stream pipelines.
 * Covers Lab Topic: Streams & Functional Data Processing.
 */
object RevenueReportEngine {

    fun generate(events: List<Event>, bookings: List<TicketBooking>): RevenueReport {
        val bookingsStream = bookings.asSequence()

        val totalGross = bookingsStream.sumOf { it.totalPaid }.round2()
        val totalFees = bookingsStream.sumOf { it.serviceFee }.round2()
        val totalDiscounts = bookingsStream.sumOf { it.discount }.round2()
        val totalTickets = bookingsStream.sumOf { it.quantity }

        val revenueByCategory = bookingsStream
            .groupBy { it.eventCategory }
            .mapValues { (_, list) -> list.sumOf { it.totalPaid }.round2() }

        val ticketsByCategory = bookingsStream
            .groupingBy { it.eventCategory }
            .fold(0) { acc, item -> acc + item.quantity }

        val bookingsByEvent = bookingsStream.groupBy { it.eventId }

        val summaries = events.asSequence()
            .map { event ->
                val eventBookings = bookingsByEvent[event.id].orEmpty()
                EventRevenueSummary(
                    eventId = event.id,
                    title = event.title,
                    category = event.category,
                    ticketsSold = event.seatsBooked,
                    capacity = event.totalCapacity,
                    grossRevenue = eventBookings.sumOf { it.totalPaid }.round2(),
                    serviceFees = eventBookings.sumOf { it.serviceFee }.round2(),
                    occupancyPercent = (event.occupancyRate * 100).toInt()
                )
            }
            .sortedByDescending { it.grossRevenue }
            .toList()

        val avgOrder = if (bookings.isNotEmpty()) (totalGross / bookings.size).round2() else 0.0
        val soldOutCount = events.asSequence().count { it.isSoldOut }

        return RevenueReport(
            totalGrossRevenue = totalGross,
            totalServiceFees = totalFees,
            totalDiscounts = totalDiscounts,
            totalTicketsSold = totalTickets,
            concertRevenue = revenueByCategory[EventCategory.CONCERT] ?: 0.0,
            seminarRevenue = revenueByCategory[EventCategory.SEMINAR] ?: 0.0,
            concertTickets = ticketsByCategory[EventCategory.CONCERT] ?: 0,
            seminarTickets = ticketsByCategory[EventCategory.SEMINAR] ?: 0,
            averageOrderValue = avgOrder,
            soldOutCount = soldOutCount,
            topEvents = summaries
        )
    }

    private fun Double.round2(): Double = round(this * 100.0) / 100.0
}

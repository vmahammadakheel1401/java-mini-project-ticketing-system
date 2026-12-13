package com.example.domain.model

data class Attendee(
    val id: String,
    val name: String,
    val email: String,
    val tier: String
)

data class TicketBooking(
    val bookingId: String,
    val eventId: String,
    val eventTitle: String,
    val eventCategory: EventCategory,
    val attendeeName: String,
    val attendeeEmail: String,
    val quantity: Int,
    val unitPrice: Double,
    val serviceFee: Double,
    val discount: Double,
    val totalPaid: Double,
    val bookedAtMillis: Long,
    val threadName: String,
    val promoApplied: Boolean
)

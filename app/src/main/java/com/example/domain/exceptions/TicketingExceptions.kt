package com.example.domain.exceptions

/**
 * Custom domain exception hierarchy for the StagePass Event Ticketing System.
 * Covers Lab Topic: Exception Handling (custom checked/domain exceptions).
 */
sealed class TicketingException(
    override val message: String,
    val errorCode: String
) : Exception(message)

class SoldOutException(
    val eventTitle: String
) : TicketingException(
    message = "\"$eventTitle\" is completely sold out. No seats remain.",
    errorCode = "ERR_SOLD_OUT"
)

class InsufficientSeatsException(
    val eventTitle: String,
    val requestedSeats: Int,
    val availableSeats: Int
) : TicketingException(
    message = "Cannot book $requestedSeats seat(s) for \"$eventTitle\" — only $availableSeats remaining.",
    errorCode = "ERR_INSUFFICIENT_SEATS"
)

class InvalidBookingException(
    reason: String
) : TicketingException(
    message = reason,
    errorCode = "ERR_INVALID_BOOKING"
)

class DuplicateAttendeeException(
    val email: String,
    val eventTitle: String
) : TicketingException(
    message = "$email already holds a ticket for \"$eventTitle\".",
    errorCode = "ERR_DUPLICATE_ATTENDEE"
)

package com.example.domain.model

import com.example.domain.exceptions.InsufficientSeatsException
import com.example.domain.exceptions.InvalidBookingException
import com.example.domain.exceptions.SoldOutException

enum class EventCategory(val displayName: String) {
    CONCERT("Concert"),
    SEMINAR("Seminar")
}

/**
 * Abstract base class Event implementing Payable.
 * Subclassed by Concert and Seminar to demonstrate OOP inheritance & polymorphism.
 */
abstract class Event(
    val id: String,
    val title: String,
    val venue: String,
    val dateLabel: String,
    val basePrice: Double,
    val totalCapacity: Int,
    val seatsBooked: Int
) : Payable {

    abstract val category: EventCategory

    val remainingSeats: Int
        get() = (totalCapacity - seatsBooked).coerceAtLeast(0)

    val isSoldOut: Boolean
        get() = remainingSeats <= 0

    val occupancyRate: Float
        get() = if (totalCapacity > 0) (seatsBooked.toFloat() / totalCapacity).coerceIn(0f, 1f) else 0f

    abstract fun eventTypeLabel(): String

    abstract fun highlightDetail(): String

    abstract fun withAdditionalSeatsBooked(additional: Int): Event

    @Throws(SoldOutException::class, InsufficientSeatsException::class, InvalidBookingException::class)
    fun validateBookingRequest(quantity: Int) {
        if (quantity <= 0) {
            throw InvalidBookingException("Ticket quantity must be at least 1.")
        }
        if (quantity > 8) {
            throw InvalidBookingException("Maximum 8 tickets allowed per transaction.")
        }
        if (isSoldOut) {
            throw SoldOutException(title)
        }
        if (quantity > remainingSeats) {
            throw InsufficientSeatsException(
                eventTitle = title,
                requestedSeats = quantity,
                availableSeats = remainingSeats
            )
        }
    }

    override fun serviceFee(subtotal: Double): Double = (subtotal * 0.08).roundCurrency()

    override fun paymentSummary(quantity: Int, applyEarlyBird: Boolean): PaymentBreakdown {
        val rawUnit = calculateTicketPrice(1, applyEarlyBird = false)
        val rawSubtotal = (rawUnit * quantity).roundCurrency()
        val discountedSubtotal = calculateTicketPrice(quantity, applyEarlyBird).roundCurrency()
        val discount = (rawSubtotal - discountedSubtotal).coerceAtLeast(0.0).roundCurrency()
        val fee = serviceFee(discountedSubtotal)
        val total = (discountedSubtotal + fee).roundCurrency()
        return PaymentBreakdown(
            unitPrice = rawUnit,
            quantity = quantity,
            subtotal = rawSubtotal,
            serviceFee = fee,
            discount = discount,
            total = total
        )
    }

    protected fun Double.roundCurrency(): Double = kotlin.math.round(this * 100.0) / 100.0
}

/**
 * Concert subclass of Event with headliner, genre, and optional VIP lounge surcharge.
 */
class Concert(
    id: String,
    title: String,
    venue: String,
    dateLabel: String,
    basePrice: Double,
    totalCapacity: Int,
    seatsBooked: Int,
    val headliner: String,
    val genre: String,
    val hasVipPass: Boolean = false,
    val vipSurcharge: Double = 35.0
) : Event(id, title, venue, dateLabel, basePrice, totalCapacity, seatsBooked) {

    override val category: EventCategory = EventCategory.CONCERT

    override fun eventTypeLabel(): String = if (hasVipPass) "VIP Concert • $genre" else "Live Concert • $genre"

    override fun highlightDetail(): String = "Headliner: $headliner"

    override fun calculateTicketPrice(quantity: Int, applyEarlyBird: Boolean): Double {
        val unit = basePrice + if (hasVipPass) vipSurcharge else 0.0
        val subtotal = unit * quantity
        return if (applyEarlyBird) (subtotal * 0.85).roundCurrency() else subtotal.roundCurrency()
    }

    override fun serviceFee(subtotal: Double): Double = (subtotal * 0.10).roundCurrency()

    override fun withAdditionalSeatsBooked(additional: Int): Event = Concert(
        id = id,
        title = title,
        venue = venue,
        dateLabel = dateLabel,
        basePrice = basePrice,
        totalCapacity = totalCapacity,
        seatsBooked = (seatsBooked + additional).coerceAtMost(totalCapacity),
        headliner = headliner,
        genre = genre,
        hasVipPass = hasVipPass,
        vipSurcharge = vipSurcharge
    )
}

/**
 * Seminar subclass of Event with keynote speaker, track, CEU credits, and optional workshop kit.
 */
class Seminar(
    id: String,
    title: String,
    venue: String,
    dateLabel: String,
    basePrice: Double,
    totalCapacity: Int,
    seatsBooked: Int,
    val speaker: String,
    val track: String,
    val ceuCredits: Double,
    val includesWorkshopKit: Boolean = false,
    val kitFee: Double = 20.0
) : Event(id, title, venue, dateLabel, basePrice, totalCapacity, seatsBooked) {

    override val category: EventCategory = EventCategory.SEMINAR

    override fun eventTypeLabel(): String = "Tech Seminar • $track"

    override fun highlightDetail(): String = "Speaker: $speaker • ${ceuCredits} CEU"

    override fun calculateTicketPrice(quantity: Int, applyEarlyBird: Boolean): Double {
        val unit = basePrice + if (includesWorkshopKit) kitFee else 0.0
        val subtotal = unit * quantity
        return if (applyEarlyBird) (subtotal * 0.80).roundCurrency() else subtotal.roundCurrency()
    }

    override fun serviceFee(subtotal: Double): Double = (subtotal * 0.05).roundCurrency()

    override fun withAdditionalSeatsBooked(additional: Int): Event = Seminar(
        id = id,
        title = title,
        venue = venue,
        dateLabel = dateLabel,
        basePrice = basePrice,
        totalCapacity = totalCapacity,
        seatsBooked = (seatsBooked + additional).coerceAtMost(totalCapacity),
        speaker = speaker,
        track = track,
        ceuCredits = ceuCredits,
        includesWorkshopKit = includesWorkshopKit,
        kitFee = kitFee
    )
}

package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Concert
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.Seminar
import com.example.domain.model.TicketBooking

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val categoryType: String,
    val title: String,
    val venue: String,
    val dateLabel: String,
    val basePrice: Double,
    val totalCapacity: Int,
    val seatsBooked: Int,
    val primaryPerson: String,
    val secondaryTag: String,
    val extraFlag: Boolean,
    val extraDouble: Double
) {
    fun toDomain(): Event = when (EventCategory.valueOf(categoryType)) {
        EventCategory.CONCERT -> Concert(
            id = id,
            title = title,
            venue = venue,
            dateLabel = dateLabel,
            basePrice = basePrice,
            totalCapacity = totalCapacity,
            seatsBooked = seatsBooked,
            headliner = primaryPerson,
            genre = secondaryTag,
            hasVipPass = extraFlag,
            vipSurcharge = extraDouble
        )
        EventCategory.SEMINAR -> Seminar(
            id = id,
            title = title,
            venue = venue,
            dateLabel = dateLabel,
            basePrice = basePrice,
            totalCapacity = totalCapacity,
            seatsBooked = seatsBooked,
            speaker = primaryPerson,
            track = secondaryTag,
            ceuCredits = extraDouble,
            includesWorkshopKit = extraFlag
        )
    }

    companion object {
        fun fromDomain(event: Event): EventEntity = when (event) {
            is Concert -> EventEntity(
                id = event.id,
                categoryType = EventCategory.CONCERT.name,
                title = event.title,
                venue = event.venue,
                dateLabel = event.dateLabel,
                basePrice = event.basePrice,
                totalCapacity = event.totalCapacity,
                seatsBooked = event.seatsBooked,
                primaryPerson = event.headliner,
                secondaryTag = event.genre,
                extraFlag = event.hasVipPass,
                extraDouble = event.vipSurcharge
            )
            is Seminar -> EventEntity(
                id = event.id,
                categoryType = EventCategory.SEMINAR.name,
                title = event.title,
                venue = event.venue,
                dateLabel = event.dateLabel,
                basePrice = event.basePrice,
                totalCapacity = event.totalCapacity,
                seatsBooked = event.seatsBooked,
                primaryPerson = event.speaker,
                secondaryTag = event.track,
                extraFlag = event.includesWorkshopKit,
                extraDouble = event.ceuCredits
            )
            else -> error("Unsupported Event subclass: ${event::class.simpleName}")
        }
    }
}

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val bookingId: String,
    val eventId: String,
    val eventTitle: String,
    val eventCategory: String,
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
) {
    fun toDomain(): TicketBooking = TicketBooking(
        bookingId = bookingId,
        eventId = eventId,
        eventTitle = eventTitle,
        eventCategory = EventCategory.valueOf(eventCategory),
        attendeeName = attendeeName,
        attendeeEmail = attendeeEmail,
        quantity = quantity,
        unitPrice = unitPrice,
        serviceFee = serviceFee,
        discount = discount,
        totalPaid = totalPaid,
        bookedAtMillis = bookedAtMillis,
        threadName = threadName,
        promoApplied = promoApplied
    )

    companion object {
        fun fromDomain(b: TicketBooking): BookingEntity = BookingEntity(
            bookingId = b.bookingId,
            eventId = b.eventId,
            eventTitle = b.eventTitle,
            eventCategory = b.eventCategory.name,
            attendeeName = b.attendeeName,
            attendeeEmail = b.attendeeEmail,
            quantity = b.quantity,
            unitPrice = b.unitPrice,
            serviceFee = b.serviceFee,
            discount = b.discount,
            totalPaid = b.totalPaid,
            bookedAtMillis = b.bookedAtMillis,
            threadName = b.threadName,
            promoApplied = b.promoApplied
        )
    }
}

package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.model.Concert
import com.example.domain.model.EventCategory
import com.example.domain.model.Seminar
import com.example.domain.model.TicketBooking

@Database(
    entities = [EventEntity::class, BookingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class StagePassDatabase : RoomDatabase() {
    abstract fun ticketingDao(): TicketingDao

    companion object {
        @Volatile
        private var INSTANCE: StagePassDatabase? = null

        fun getInstance(context: Context): StagePassDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StagePassDatabase::class.java,
                    "stagepass_ticketing.db"
                ).build().also { INSTANCE = it }
            }
        }

        fun defaultSeedEvents(): List<EventEntity> {
            val events = listOf(
                Concert(
                    id = "evt_concert_neon",
                    title = "Midnight Echoes Tour",
                    venue = "Civic Symphony Arena",
                    dateLabel = "Fri, Dec 18 • 8:00 PM",
                    basePrice = 85.0,
                    totalCapacity = 24,
                    seatsBooked = 19,
                    headliner = "Aria Vance & The Pulse",
                    genre = "Indie Synth",
                    hasVipPass = true,
                    vipSurcharge = 35.0
                ),
                Concert(
                    id = "evt_concert_jazz",
                    title = "Velvet Brass Live",
                    venue = "Harbor Pavilion",
                    dateLabel = "Sat, Dec 19 • 7:30 PM",
                    basePrice = 62.0,
                    totalCapacity = 30,
                    seatsBooked = 12,
                    headliner = "Marcus Cole Quartet",
                    genre = "Neo-Jazz",
                    hasVipPass = false,
                    vipSurcharge = 0.0
                ),
                Seminar(
                    id = "evt_seminar_ai",
                    title = "Distributed Systems Summit",
                    venue = "Foundry Hall A",
                    dateLabel = "Mon, Dec 21 • 9:30 AM",
                    basePrice = 110.0,
                    totalCapacity = 20,
                    seatsBooked = 15,
                    speaker = "Dr. Elena Rostova",
                    track = "Cloud & Concurrency",
                    ceuCredits = 4.5,
                    includesWorkshopKit = true
                ),
                Seminar(
                    id = "evt_seminar_design",
                    title = "Adaptive Craft Workshop",
                    venue = "Studio Loft 4B",
                    dateLabel = "Tue, Dec 22 • 1:00 PM",
                    basePrice = 75.0,
                    totalCapacity = 16,
                    seatsBooked = 16,
                    speaker = "Julian Thorne",
                    track = "Product Design",
                    ceuCredits = 3.0,
                    includesWorkshopKit = false
                )
            )
            return events.map { EventEntity.fromDomain(it) }
        }

        fun defaultSeedBookings(): List<BookingEntity> {
            val now = System.currentTimeMillis()
            val seeds = listOf(
                TicketBooking(
                    bookingId = "TKT-9014",
                    eventId = "evt_concert_neon",
                    eventTitle = "Midnight Echoes Tour",
                    eventCategory = EventCategory.CONCERT,
                    attendeeName = "Priya Sharma",
                    attendeeEmail = "priya.sharma@stagepass.demo",
                    quantity = 2,
                    unitPrice = 120.0,
                    serviceFee = 24.0,
                    discount = 0.0,
                    totalPaid = 264.0,
                    bookedAtMillis = now - 86_400_000L,
                    threadName = "main",
                    promoApplied = false
                ),
                TicketBooking(
                    bookingId = "TKT-9015",
                    eventId = "evt_seminar_ai",
                    eventTitle = "Distributed Systems Summit",
                    eventCategory = EventCategory.SEMINAR,
                    attendeeName = "Daniel Park",
                    attendeeEmail = "daniel.park@stagepass.demo",
                    quantity = 3,
                    unitPrice = 130.0,
                    serviceFee = 15.6,
                    discount = 78.0,
                    totalPaid = 327.6,
                    bookedAtMillis = now - 43_200_000L,
                    threadName = "main",
                    promoApplied = true
                ),
                TicketBooking(
                    bookingId = "TKT-9016",
                    eventId = "evt_concert_jazz",
                    eventTitle = "Velvet Brass Live",
                    eventCategory = EventCategory.CONCERT,
                    attendeeName = "Chloe Bennett",
                    attendeeEmail = "chloe.b@stagepass.demo",
                    quantity = 4,
                    unitPrice = 62.0,
                    serviceFee = 24.8,
                    discount = 0.0,
                    totalPaid = 272.8,
                    bookedAtMillis = now - 14_400_000L,
                    threadName = "main",
                    promoApplied = false
                )
            )
            return seeds.map { BookingEntity.fromDomain(it) }
        }
    }
}

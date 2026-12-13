package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TicketingDao {

    @Query("SELECT * FROM events ORDER BY categoryType ASC, title ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM bookings ORDER BY bookedAtMillis DESC")
    fun observeBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    fun getEventByIdSync(eventId: String): EventEntity?

    @Query("SELECT * FROM events")
    fun getAllEventsSync(): List<EventEntity>

    @Query("SELECT * FROM bookings")
    fun getAllBookingsSync(): List<BookingEntity>

    @Query("SELECT COUNT(*) FROM bookings WHERE eventId = :eventId AND LOWER(attendeeEmail) = LOWER(:email)")
    fun countBookingsForAttendeeSync(eventId: String, email: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertEventsSync(events: List<EventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity)

    @Query("UPDATE events SET seatsBooked = :newSeatsBooked WHERE id = :eventId")
    fun updateSeatsBookedSync(eventId: String, newSeatsBooked: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBookingSync(booking: BookingEntity)

    @Query("SELECT * FROM bookings WHERE bookingId = :bookingId LIMIT 1")
    fun getBookingByIdSync(bookingId: String): BookingEntity?

    @Query("DELETE FROM bookings WHERE bookingId = :bookingId")
    fun deleteBookingByIdSync(bookingId: String)

    @Query("DELETE FROM bookings")
    fun clearAllBookingsSync()

    @Query("DELETE FROM events")
    fun clearAllEventsSync()
}

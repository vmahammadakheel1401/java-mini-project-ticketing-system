package com.example.domain.collections

import com.example.domain.model.Event
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * Generic collection registry managing Event subtypes and attendee email sets.
 * Covers Lab Topic: Collections & Generics.
 */
class EventRegistry<T : Event> {

    private val lock = ReentrantReadWriteLock()
    private val eventsMap: MutableMap<String, T> = LinkedHashMap()
    private val attendeeIndex: MutableMap<String, MutableSet<String>> = HashMap()

    fun replaceAll(items: Collection<T>) = lock.write {
        eventsMap.clear()
        items.forEach { eventsMap[it.id] = it }
    }

    fun register(event: T) = lock.write {
        eventsMap[event.id] = event
    }

    fun findById(id: String): T? = lock.read { eventsMap[id] }

    fun getAll(): List<T> = lock.read { eventsMap.values.toList() }

    inline fun <reified R : T> filterBySubtype(): List<R> =
        getAll().filterIsInstance<R>()

    fun registerAttendeeEmail(eventId: String, email: String): Boolean = lock.write {
        val normalized = email.trim().lowercase()
        val set = attendeeIndex.getOrPut(eventId) { LinkedHashSet() }
        set.add(normalized)
    }

    fun hasAttendee(eventId: String, email: String): Boolean = lock.read {
        attendeeIndex[eventId]?.contains(email.trim().lowercase()) == true
    }

    fun replaceAttendeeIndex(eventEmails: Map<String, Set<String>>) = lock.write {
        attendeeIndex.clear()
        eventEmails.forEach { (eventId, emails) ->
            attendeeIndex[eventId] = emails.map { it.trim().lowercase() }.toMutableSet()
        }
    }

    fun topByOccupancy(limit: Int = 3): List<T> = lock.read {
        eventsMap.values
            .sortedByDescending { it.occupancyRate }
            .take(limit)
    }

    fun size(): Int = lock.read { eventsMap.size }
}

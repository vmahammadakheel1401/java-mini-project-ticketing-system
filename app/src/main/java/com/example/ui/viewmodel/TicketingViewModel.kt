package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.StagePassDatabase
import com.example.data.repository.TicketingRepository
import com.example.domain.concurrency.ConcurrencySimulationResult
import com.example.domain.exceptions.TicketingException
import com.example.domain.model.Concert
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.Seminar
import com.example.domain.model.TicketBooking
import com.example.domain.streams.RevenueReport
import com.example.domain.streams.RevenueReportEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class EventFilter(val label: String) {
    ALL("All"),
    CONCERTS("Concerts"),
    SEMINARS("Seminars"),
    AVAILABLE("Available")
}

sealed interface UiMessage {
    data class Success(val text: String) : UiMessage
    data class Error(val code: String, val text: String) : UiMessage
}

data class StagePassUiState(
    val isLoading: Boolean = true,
    val events: List<Event> = emptyList(),
    val filteredEvents: List<Event> = emptyList(),
    val bookings: List<TicketBooking> = emptyList(),
    val revenueReport: RevenueReport = RevenueReportEngine.generate(emptyList(), emptyList()),
    val selectedFilter: EventFilter = EventFilter.ALL,
    val ticketSearchQuery: String = "",
    val selectedSimEventId: String? = null,
    val isSimulating: Boolean = false,
    val simulationResult: ConcurrencySimulationResult? = null
)

class TicketingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TicketingRepository = TicketingRepository(
        database = StagePassDatabase.getInstance(application)
    )

    private val selectedFilter = MutableStateFlow(EventFilter.ALL)
    private val ticketSearchQuery = MutableStateFlow("")
    private val selectedSimEventId = MutableStateFlow<String?>(null)
    private val isSimulating = MutableStateFlow(false)
    private val simulationResult = MutableStateFlow<ConcurrencySimulationResult?>(null)
    private val isReady = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<UiMessage>()
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<StagePassUiState> = combine(
        repository.eventsFlow,
        repository.bookingsFlow,
        selectedFilter,
        ticketSearchQuery,
        combine(selectedSimEventId, isSimulating, simulationResult, isReady) { simId, simRunning, simRes, ready ->
            Quad(simId, simRunning, simRes, ready)
        }
    ) { events, bookings, filter, query, simTuple ->
        val filtered = events.filter { event ->
            when (filter) {
                EventFilter.ALL -> true
                EventFilter.CONCERTS -> event.category == EventCategory.CONCERT
                EventFilter.SEMINARS -> event.category == EventCategory.SEMINAR
                EventFilter.AVAILABLE -> !event.isSoldOut
            }
        }
        val filteredBookings = if (query.isBlank()) {
            bookings
        } else {
            val q = query.trim().lowercase()
            bookings.filter {
                it.bookingId.lowercase().contains(q) ||
                    it.eventTitle.lowercase().contains(q) ||
                    it.attendeeName.lowercase().contains(q) ||
                    it.attendeeEmail.lowercase().contains(q)
            }
        }
        val defaultSimId = simTuple.first
            ?.takeIf { id -> events.any { it.id == id } }
            ?: events.firstOrNull { !it.isSoldOut }?.id
            ?: events.firstOrNull()?.id

        StagePassUiState(
            isLoading = !simTuple.fourth,
            events = events,
            filteredEvents = filtered,
            bookings = filteredBookings,
            revenueReport = RevenueReportEngine.generate(events, bookings),
            selectedFilter = filter,
            ticketSearchQuery = query,
            selectedSimEventId = defaultSimId,
            isSimulating = simTuple.second,
            simulationResult = simTuple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StagePassUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            isReady.value = true
        }
    }

    fun setEventFilter(filter: EventFilter) {
        selectedFilter.value = filter
    }

    fun setTicketSearchQuery(query: String) {
        ticketSearchQuery.value = query
    }

    fun selectSimulationEvent(eventId: String) {
        selectedSimEventId.value = eventId
    }

    fun bookTicket(
        eventId: String,
        attendeeName: String,
        attendeeEmail: String,
        quantity: Int,
        applyEarlyBird: Boolean,
        onBooked: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.bookTickets(
                eventId = eventId,
                attendeeName = attendeeName,
                attendeeEmail = attendeeEmail,
                quantity = quantity,
                applyEarlyBird = applyEarlyBird
            )
            result.fold(
                onSuccess = { booking ->
                    onBooked()
                    _messages.emit(
                        UiMessage.Success(
                            "Pass ${booking.bookingId} issued for ${booking.attendeeName} ($${String.format("%.2f", booking.totalPaid)})"
                        )
                    )
                },
                onFailure = { error ->
                    val code = (error as? TicketingException)?.errorCode ?: "ERR_BOOKING"
                    _messages.emit(
                        UiMessage.Error(code, error.message ?: "Unable to complete booking.")
                    )
                }
            )
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            repository.cancelBooking(bookingId).fold(
                onSuccess = {
                    _messages.emit(UiMessage.Success("Booking $bookingId refunded & seats released."))
                },
                onFailure = { err ->
                    _messages.emit(UiMessage.Error("ERR_CANCEL", err.message ?: "Refund failed."))
                }
            )
        }
    }

    fun createNewEvent(
        category: EventCategory,
        title: String,
        venue: String,
        dateLabel: String,
        basePrice: Double,
        capacity: Int,
        primaryPerson: String,
        secondaryTag: String,
        extraFlag: Boolean,
        ceuCredits: Double,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            if (title.isBlank() || venue.isBlank() || primaryPerson.isBlank() || basePrice <= 0 || capacity <= 0) {
                _messages.emit(
                    UiMessage.Error("ERR_VALIDATION", "Please complete all event fields with valid price & capacity.")
                )
                return@launch
            }
            val newId = "evt_${category.name.lowercase()}_${UUID.randomUUID().toString().take(6)}"
            val newEvent: Event = when (category) {
                EventCategory.CONCERT -> Concert(
                    id = newId,
                    title = title.trim(),
                    venue = venue.trim(),
                    dateLabel = dateLabel.ifBlank { "Sat, Dec 26 • 8:00 PM" },
                    basePrice = basePrice,
                    totalCapacity = capacity,
                    seatsBooked = 0,
                    headliner = primaryPerson.trim(),
                    genre = secondaryTag.ifBlank { "Live Electronic" },
                    hasVipPass = extraFlag
                )
                EventCategory.SEMINAR -> Seminar(
                    id = newId,
                    title = title.trim(),
                    venue = venue.trim(),
                    dateLabel = dateLabel.ifBlank { "Tue, Dec 29 • 10:00 AM" },
                    basePrice = basePrice,
                    totalCapacity = capacity,
                    seatsBooked = 0,
                    speaker = primaryPerson.trim(),
                    track = secondaryTag.ifBlank { "Software Architecture" },
                    ceuCredits = ceuCredits.coerceAtLeast(1.0),
                    includesWorkshopKit = extraFlag
                )
            }
            repository.addEvent(newEvent)
            onCreated()
            _messages.emit(UiMessage.Success("${category.displayName} \"${newEvent.title}\" published."))
        }
    }

    fun runConcurrencyBurst() {
        val targetId = uiState.value.selectedSimEventId ?: return
        if (isSimulating.value) return
        viewModelScope.launch {
            isSimulating.value = true
            val result = repository.runConcurrencySimulation(targetId)
            isSimulating.value = false
            result.fold(
                onSuccess = { simResult ->
                    simulationResult.value = simResult
                    _messages.emit(
                        UiMessage.Success(
                            "8 Threads finished: ${simResult.succeededCount} confirmed, ${simResult.rejectedCount} safely blocked."
                        )
                    )
                },
                onFailure = { err ->
                    val code = (err as? TicketingException)?.errorCode ?: "ERR_SIM"
                    _messages.emit(UiMessage.Error(code, err.message ?: "Simulation stopped."))
                }
            )
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            simulationResult.value = null
            _messages.emit(UiMessage.Success("Demo events, seats, and bookings restored."))
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

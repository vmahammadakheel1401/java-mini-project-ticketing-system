package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MicExternalOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Concert
import com.example.domain.model.Event
import com.example.domain.model.EventCategory
import com.example.domain.model.Seminar
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.EventFilter
import com.example.ui.viewmodel.StagePassUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    uiState: StagePassUiState,
    onSelectFilter: (EventFilter) -> Unit,
    onBookTicket: (
        eventId: String,
        name: String,
        email: String,
        qty: Int,
        earlyBird: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onCreateEvent: (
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
        onDone: () -> Unit
    ) -> Unit,
    onTriggerSoldOutDemo: (Event) -> Unit,
    modifier: Modifier = Modifier
) {
    var bookingTarget by remember { mutableStateOf<Event?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BoxOfficeHeaderCard(
                    totalEvents = uiState.events.size,
                    seatsRemaining = uiState.events.sumOf { it.remainingSeats },
                    grossRevenue = uiState.revenueReport.totalGrossRevenue,
                    onNewEventClick = { showCreateSheet = true }
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(EventFilter.entries) { filter ->
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (uiState.filteredEvents.isEmpty()) {
                item {
                    EmptyEventsCard(onResetFilter = { onSelectFilter(EventFilter.ALL) })
                }
            } else {
                items(uiState.filteredEvents, key = { it.id }) { event ->
                    EventShowcaseCard(
                        event = event,
                        onBookClick = {
                            if (event.isSoldOut) {
                                onTriggerSoldOutDemo(event)
                            } else {
                                bookingTarget = event
                            }
                        }
                    )
                }
            }
        }
    }

    bookingTarget?.let { selectedEvent ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { bookingTarget = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            BookingCheckoutSheet(
                event = selectedEvent,
                onConfirm = { name, email, qty, earlyBird ->
                    onBookTicket(selectedEvent.id, name, email, qty, earlyBird) {
                        bookingTarget = null
                    }
                },
                onDismiss = { bookingTarget = null }
            )
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CreateEventSheet(
                onCreate = { cat, title, venue, date, price, cap, person, tag, flag, ceu ->
                    onCreateEvent(cat, title, venue, date, price, cap, person, tag, flag, ceu) {
                        showCreateSheet = false
                    }
                },
                onDismiss = { showCreateSheet = false }
            )
        }
    }
}

@Composable
private fun BoxOfficeHeaderCard(
    totalEvents: Int,
    seatsRemaining: Int,
    grossRevenue: Double,
    onNewEventClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE BOX OFFICE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Upcoming Events",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Button(
                    onClick = onNewEventClick,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("create_event_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add event",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Event")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatPill(
                    label = "Events",
                    value = "$totalEvents",
                    modifier = Modifier.weight(1f)
                )
                MiniStatPill(
                    label = "Open Seats",
                    value = "$seatsRemaining",
                    modifier = Modifier.weight(1f)
                )
                MiniStatPill(
                    label = "Revenue",
                    value = "$${String.format("%.0f", grossRevenue)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EventShowcaseCard(
    event: Event,
    onBookClick: () -> Unit
) {
    val artworkRes = when (event) {
        is Concert -> R.drawable.img_concert_stage_1797189292010
        is Seminar -> R.drawable.img_seminar_hall_1797189292209
        else -> R.drawable.img_concert_stage_1797189292010
    }
    val unitPrice = event.calculateTicketPrice(1, applyEarlyBird = false)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("event_card_${event.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Image(
                    painter = painterResource(id = artworkRes),
                    contentDescription = "${event.title} stage artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.80f)
                                )
                            )
                        )
                )

                // Top Row Badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (event is Concert) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (event is Concert) Icons.Default.MusicNote else Icons.Default.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = event.eventTypeLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (event.isSoldOut) ErrorCrimson else Color.Black.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = if (event.isSoldOut) "SOLD OUT" else "${event.remainingSeats} / ${event.totalCapacity} LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Bottom Title Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = event.highlightDetail(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${event.venue} • ${event.dateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { event.occupancyRate },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (event.isSoldOut) ErrorCrimson else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PER PASS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$${String.format("%.2f", unitPrice)}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (event.isSoldOut) {
                        OutlinedButton(
                            onClick = onBookClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCrimson),
                            modifier = Modifier.testTag("test_soldout_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Test SoldOutException",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test SoldOutException")
                        }
                    } else {
                        Button(
                            onClick = onBookClick,
                            modifier = Modifier.testTag("book_event_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ConfirmationNumber,
                                contentDescription = "Book pass",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Book Pass")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyEventsCard(onResetFilter: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EventSeat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text("No matching events", style = MaterialTheme.typography.titleMedium)
            Text(
                "All events in this filter are currently hidden or sold out.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onResetFilter) {
                Text("Show All Events")
            }
        }
    }
}

@Composable
private fun BookingCheckoutSheet(
    event: Event,
    onConfirm: (name: String, email: String, qty: Int, earlyBird: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }
    var applyEarlyBird by remember { mutableStateOf(false) }

    val breakdown = remember(event, quantity, applyEarlyBird) {
        event.paymentSummary(quantity, applyEarlyBird)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Checkout • ${event.category.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = event.title,
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "${event.remainingSeats} seats remaining • ${event.venue}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Attendee Full Name") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_name_input")
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Attendee Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_email_input")
        )

        // Quantity Stepper (allows selecting up to 8 to test InsufficientSeatsException too!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Ticket Quantity", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Max 8 per order (${event.remainingSeats} left)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (quantity > 1) quantity-- },
                    modifier = Modifier.testTag("qty_minus_button")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                }
                Text(
                    text = "$quantity",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                IconButton(
                    onClick = { if (quantity < 8) quantity++ },
                    modifier = Modifier.testTag("qty_plus_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                }
            }
        }

        // Payable Discount Toggle
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { applyEarlyBird = !applyEarlyBird }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (event is Concert) "Early-Bird Promo (15% Off)" else "Academic Pass (20% Off)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Computed via Payable.calculateTicketPrice()",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = applyEarlyBird,
                    onCheckedChange = { applyEarlyBird = it },
                    modifier = Modifier.testTag("early_bird_switch")
                )
            }
        }

        // Payable Summary Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriceLine("Unit Pass (${breakdown.quantity}x)", "$${String.format("%.2f", breakdown.subtotal)}")
                if (breakdown.discount > 0) {
                    PriceLine("Promo Discount", "-$${String.format("%.2f", breakdown.discount)}", SuccessMint)
                }
                PriceLine(
                    label = if (event is Concert) "Box Office Fee (10%)" else "Admin Fee (5%)",
                    value = "$${String.format("%.2f", breakdown.serviceFee)}"
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Payable", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$${String.format("%.2f", breakdown.total)}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onConfirm(name, email, quantity, applyEarlyBird) },
                modifier = Modifier
                    .weight(1.6f)
                    .testTag("confirm_booking_button")
            ) {
                Text("Confirm & Pay")
            }
        }
    }
}

@Composable
private fun PriceLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor
        )
    }
}

@Composable
private fun CreateEventSheet(
    onCreate: (
        category: EventCategory,
        title: String,
        venue: String,
        dateLabel: String,
        basePrice: Double,
        capacity: Int,
        primaryPerson: String,
        secondaryTag: String,
        extraFlag: Boolean,
        ceuCredits: Double
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(EventCategory.CONCERT) }
    var title by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("Sun, Dec 27 • 7:00 PM") }
    var priceText by remember { mutableStateOf("65") }
    var capacityText by remember { mutableStateOf("18") }
    var personText by remember { mutableStateOf("") }
    var tagText by remember { mutableStateOf("") }
    var extraFlag by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Publish New Event", style = MaterialTheme.typography.headlineSmall)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            EventCategory.entries.forEachIndexed { index, cat ->
                SegmentedButton(
                    selected = category == cat,
                    onClick = { category = cat },
                    shape = SegmentedButtonDefaults.itemShape(index, EventCategory.entries.size),
                    icon = {
                        Icon(
                            imageVector = if (cat == EventCategory.CONCERT) Icons.Default.MusicNote else Icons.Default.MicExternalOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text(cat.displayName)
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Event Title") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_event_title_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = venue,
                onValueChange = { venue = it },
                label = { Text("Venue") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dateLabel,
                onValueChange = { dateLabel = it },
                label = { Text("Date & Time") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Base Price ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = capacityText,
                onValueChange = { capacityText = it },
                label = { Text("Capacity") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = personText,
                onValueChange = { personText = it },
                label = { Text(if (category == EventCategory.CONCERT) "Headliner" else "Keynote Speaker") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = tagText,
                onValueChange = { tagText = it },
                label = { Text(if (category == EventCategory.CONCERT) "Genre" else "Track") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (category == EventCategory.CONCERT) "Include VIP Lounge (+$35)" else "Include Workshop Kit (+$20)",
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(checked = extraFlag, onCheckedChange = { extraFlag = it })
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val cap = capacityText.toIntOrNull() ?: 0
                    onCreate(category, title, venue, dateLabel, price, cap, personText, tagText, extraFlag, 3.5)
                },
                modifier = Modifier
                    .weight(1.5f)
                    .testTag("publish_event_button")
            ) {
                Text("Publish Event")
            }
        }
    }
}

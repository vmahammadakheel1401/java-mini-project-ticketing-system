package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.concurrency.ConcurrentAttemptLog
import com.example.domain.model.EventCategory
import com.example.domain.streams.EventRevenueSummary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.StagePassUiState

@Composable
fun ReportsAndLabScreen(
    uiState: StagePassUiState,
    onSelectSimEvent: (String) -> Unit,
    onRunSimulation: () -> Unit,
    onResetDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = uiState.revenueReport

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Stream Revenue Analytics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "KOTLIN SEQUENCE STREAMS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Live Revenue Report",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = "Revenue report",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        label = "Gross Revenue",
                        value = "$${String.format("%.2f", report.totalGrossRevenue)}",
                        subtext = "Fees: $${String.format("%.2f", report.totalServiceFees)}",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        label = "Tickets Sold",
                        value = "${report.totalTicketsSold}",
                        subtext = "Avg Order: $${String.format("%.2f", report.averageOrderValue)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                CategorySplitChartCard(
                    concertRevenue = report.concertRevenue,
                    seminarRevenue = report.seminarRevenue,
                    concertTickets = report.concertTickets,
                    seminarTickets = report.seminarTickets
                )
            }

            if (report.topEvents.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Top Events by Stream Aggregation",
                                style = MaterialTheme.typography.titleMedium
                            )
                            report.topEvents.forEach { summary ->
                                EventRevenueRow(summary = summary)
                            }
                        }
                    }
                }
            }

            // Section 2: Concurrent Thread Booking Lab
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "THREADS & SYNCHRONIZATION LAB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Concurrent Booking Race",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            OutlinedButton(
                                onClick = onResetDemo,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.testTag("reset_demo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset demo data",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset")
                            }
                        }

                        Text(
                            text = "Fires 8 parallel worker Threads via CountDownLatch against a ReentrantLock + Room SQLite transaction. Guarantees zero overselling and captures SoldOutException / InsufficientSeatsException.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.events, key = { it.id }) { event ->
                                FilterChip(
                                    selected = uiState.selectedSimEventId == event.id,
                                    onClick = { onSelectSimEvent(event.id) },
                                    label = {
                                        Text(
                                            text = "${event.title} (${event.remainingSeats} left)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = onRunSimulation,
                            enabled = !uiState.isSimulating && uiState.selectedSimEventId != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_concurrency_button")
                        ) {
                            if (uiState.isSimulating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Running 8 Worker Threads...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Launch 8 concurrent threads",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Launch 8 Concurrent Buyer Threads")
                            }
                        }
                    }
                }
            }

            uiState.simulationResult?.let { sim ->
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "TRACE SUMMARY • ${sim.eventTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Initial Seats: ${sim.initialSeatsAvailable}  |  Allocated: ${sim.totalSeatsAllocated}  |  Final Left: ${sim.finalSeatsRemaining}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${sim.succeededCount} thread(s) confirmed • ${sim.rejectedCount} thread(s) safely caught exceptions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(sim.logs, key = { it.id }) { log ->
                    ThreadAttemptLogCard(log = log)
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CategorySplitChartCard(
    concertRevenue: Double,
    seminarRevenue: Double,
    concertTickets: Int,
    seminarTickets: Int
) {
    val total = (concertRevenue + seminarRevenue).coerceAtLeast(0.01)
    val concertRatio = (concertRevenue / total).toFloat().coerceIn(0f, 1f)
    val concertColor = MaterialTheme.colorScheme.primary
    val seminarColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Stream Split: Concert vs. Seminar", style = MaterialTheme.typography.titleMedium)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                if (concertRevenue + seminarRevenue <= 0.0) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                        size = size
                    )
                } else {
                    val splitX = size.width * concertRatio
                    drawRoundRect(
                        color = seminarColor,
                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                        size = size
                    )
                    if (splitX > 0f) {
                        drawRoundRect(
                            color = concertColor,
                            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                            topLeft = Offset.Zero,
                            size = Size(splitX, size.height)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "CONCERTS ($concertTickets tix)",
                        style = MaterialTheme.typography.labelSmall,
                        color = concertColor
                    )
                    Text(
                        text = "$${String.format("%.2f", concertRevenue)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "SEMINARS ($seminarTickets tix)",
                        style = MaterialTheme.typography.labelSmall,
                        color = seminarColor
                    )
                    Text(
                        text = "$${String.format("%.2f", seminarRevenue)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun EventRevenueRow(summary: EventRevenueSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$${String.format("%.2f", summary.grossRevenue)} (${summary.occupancyPercent}%)",
                style = MaterialTheme.typography.labelMedium,
                color = if (summary.category == EventCategory.CONCERT) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                }
            )
        }
        LinearProgressIndicator(
            progress = { summary.occupancyPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (summary.category == EventCategory.CONCERT) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun ThreadAttemptLogCard(log: ConcurrentAttemptLog) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (log.succeeded) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = if (log.succeeded) "Confirmed" else "Rejected",
                tint = if (log.succeeded) SuccessMint else ErrorCrimson,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${log.threadName} • ${log.buyerName}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${log.elapsedMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "[${log.outcomeCode}] ${log.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (log.succeeded) SuccessMint else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.StagePassUiState

private data class TopicMapping(
    val topic: String,
    val androidModule: String,
    val implementationSummary: String
)

private val labTopicMappings = listOf(
    TopicMapping(
        topic = "1. OOP & Inheritance",
        androidModule = "domain.model.Event -> Concert, Seminar",
        implementationSummary = "Abstract Event base class holds shared capacity/venue state and polymorphically delegates pricing & highlights to Concert and Seminar subclasses."
    ),
    TopicMapping(
        topic = "2. Interfaces & Polymorphism",
        androidModule = "domain.model.Payable",
        implementationSummary = "Event implements Payable with calculateTicketPrice(), serviceFee(), and paymentSummary() overridden per subclass (10% Concert vs 5% Seminar fee)."
    ),
    TopicMapping(
        topic = "3. Exception Handling",
        androidModule = "domain.exceptions.TicketingException",
        implementationSummary = "Custom sealed domain exceptions (SoldOutException, InsufficientSeatsException, DuplicateAttendeeException, InvalidBookingException) enforced pre-commit."
    ),
    TopicMapping(
        topic = "4. Collections & Generics",
        androidModule = "domain.collections.EventRegistry<T : Event>",
        implementationSummary = "Generic thread-safe registry managing LinkedHashMap<String, T>, reified subtype filters, and HashMap<String, Set<String>> attendee deduplication."
    ),
    TopicMapping(
        topic = "5. Streams & Functional API",
        androidModule = "domain.streams.RevenueReportEngine",
        implementationSummary = "Kotlin Sequence stream pipeline (asSequence, groupBy, groupingBy, fold, sumOf, sortedByDescending) producing live financial analytics."
    ),
    TopicMapping(
        topic = "6. Threads & Concurrency",
        androidModule = "domain.concurrency.ConcurrentBookingSimulator",
        implementationSummary = "ExecutorService + CountDownLatch launches 8 competing worker Threads synchronized via ReentrantLock + SQLite transactions with zero overselling."
    ),
    TopicMapping(
        topic = "7. SQLite (JDBC eq.) & Compose UI (Swing eq.)",
        androidModule = "data.local.StagePassDatabase & ui.screens.*",
        implementationSummary = "Room SQLite DAO transactions replace raw JDBC queries while reactive Jetpack Compose Material 3 replaces desktop Swing/Servlets."
    )
)

@Composable
fun ArchitectureScreen(
    uiState: StagePassUiState,
    modifier: Modifier = Modifier
) {
    val report = uiState.revenueReport
    val sim = uiState.simulationResult

    val sampleOutput = buildString {
        appendLine("=== STAGEPASS LIVE SYSTEM OUTPUT ===")
        appendLine("Events Loaded (Room SQLite): ${uiState.events.size}")
        uiState.events.forEach { e ->
            appendLine(" - [${e.category.name}] ${e.title}: ${e.seatsBooked}/${e.totalCapacity} booked (${e.remainingSeats} left)")
        }
        appendLine()
        appendLine("=== STREAM REVENUE REPORT ===")
        appendLine("Total Gross Revenue : $${String.format("%.2f", report.totalGrossRevenue)}")
        appendLine("Total Service Fees  : $${String.format("%.2f", report.totalServiceFees)}")
        appendLine("Concert Revenue     : $${String.format("%.2f", report.concertRevenue)} (${report.concertTickets} tix)")
        appendLine("Seminar Revenue     : $${String.format("%.2f", report.seminarRevenue)} (${report.seminarTickets} tix)")
        appendLine("Sold-Out Events     : ${report.soldOutCount}")
        if (sim != null) {
            appendLine()
            appendLine("=== LAST CONCURRENCY BURST (${sim.eventTitle}) ===")
            sim.logs.forEach { log ->
                appendLine("${log.threadName} (${log.requestedSeats}x) -> ${log.outcomeCode}: ${log.message}")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Q25 INTEGRATED MINI-PROJECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Design & Topic Mapping",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("OOP Class Hierarchy", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = """
                                Payable (interface)
                                  └── abstract class Event
                                        ├── Concert (headliner, genre, VIP surcharge)
                                        └── Seminar (speaker, track, CEU credits, kit)
                            """.trimIndent(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            items(labTopicMappings) { item ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = item.androidModule,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = item.implementationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LIVE SAMPLE OUTPUT TRANSCRIPT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = sampleOutput,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.exceptions.SoldOutException
import com.example.ui.screens.ArchitectureScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.ReportsAndLabScreen
import com.example.ui.screens.TicketsScreen
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.TicketingViewModel
import com.example.ui.viewmodel.UiMessage
import kotlinx.coroutines.launch

enum class StagePassTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EVENTS("Events", Icons.Filled.Event, Icons.Outlined.Event),
    TICKETS("Passes", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
    LAB("Lab & Stats", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    ARCHITECTURE("Q25 Map", Icons.Filled.AccountTree, Icons.Outlined.AccountTree)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StagePassApp(
    viewModel: TicketingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(StagePassTab.EVENTS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var lastMessageIsError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            when (msg) {
                is UiMessage.Success -> {
                    lastMessageIsError = false
                    snackbarHostState.showSnackbar(
                        message = msg.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiMessage.Error -> {
                    lastMessageIsError = true
                    snackbarHostState.showSnackbar(
                        message = "[${msg.code}] ${msg.text}",
                        duration = SnackbarDuration.Long
                    )
                }
            }
        }
    }

    // Return to primary Events tab on system Back from secondary tabs
    BackHandler(enabled = currentTab != StagePassTab.EVENTS) {
        currentTab = StagePassTab.EVENTS
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "StagePass",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (lastMessageIsError) {
                            ErrorCrimson
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (lastMessageIsError) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            SuccessMint
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        StagePassTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        StagePassTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    StagePassTab.EVENTS -> EventsScreen(
                        uiState = uiState,
                        onSelectFilter = viewModel::setEventFilter,
                        onBookTicket = viewModel::bookTicket,
                        onCreateEvent = viewModel::createNewEvent,
                        onTriggerSoldOutDemo = { event ->
                            scope.launch {
                                try {
                                    event.validateBookingRequest(1)
                                } catch (ex: SoldOutException) {
                                    lastMessageIsError = true
                                    snackbarHostState.showSnackbar(
                                        message = "[${ex.errorCode}] ${ex.message}",
                                        duration = SnackbarDuration.Long
                                    )
                                }
                            }
                        }
                    )
                    StagePassTab.TICKETS -> TicketsScreen(
                        uiState = uiState,
                        onSearchChange = viewModel::setTicketSearchQuery,
                        onCancelBooking = viewModel::cancelBooking
                    )
                    StagePassTab.LAB -> ReportsAndLabScreen(
                        uiState = uiState,
                        onSelectSimEvent = viewModel::selectSimulationEvent,
                        onRunSimulation = viewModel::runConcurrencyBurst,
                        onResetDemo = viewModel::resetDemoData
                    )
                    StagePassTab.ARCHITECTURE -> ArchitectureScreen(
                        uiState = uiState
                    )
                }
            }
        }
    }
}

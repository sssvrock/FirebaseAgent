package com.vinodsakala.firebaseagent.presentation.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vinodsakala.firebaseagent.core.theme.BrandHeroGradient
import com.vinodsakala.firebaseagent.core.theme.SunsetOrange
import com.vinodsakala.firebaseagent.domain.model.DayPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelAdvisorScreen(
    viewModel: TravelAdvisorViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dateRangePickerState = rememberDateRangePickerState()

    if (state.isDatePickerOpen) {
        DatePickerDialog(
            onDismissRequest = { viewModel.onIntent(TravelIntent.SetDatePickerOpen(false)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onIntent(
                            TravelIntent.UpdateDateRange(
                                startMillis = dateRangePickerState.selectedStartDateMillis,
                                endMillis = dateRangePickerState.selectedEndDateMillis
                            )
                        )
                    }
                ) {
                    Text("Confirm Dates", color = SunsetOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onIntent(TravelIntent.SetDatePickerOpen(false)) }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = dateRangePickerState,
                title = { Text("Select Holiday Dates", modifier = Modifier.padding(16.dp)) },
                modifier = Modifier.height(460.dp)
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Holiday Travel Advisor") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Planner Input Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Plan Your Dream Holiday",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = state.destination,
                            onValueChange = { viewModel.onIntent(TravelIntent.UpdateDestination(it)) },
                            label = { Text("Destination (e.g., Kyoto, Munnar, Switzerland)") },
                            leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, tint = SunsetOrange) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )

                        // From Date & To Date Selector Card
                        OutlinedCard(
                            onClick = { viewModel.onIntent(TravelIntent.SetDatePickerOpen(true)) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("FROM DATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(state.formattedFromDate, style = MaterialTheme.typography.titleMedium)
                                }
                                Icon(Icons.Rounded.DateRange, contentDescription = null, tint = SunsetOrange)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("TO DATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(state.formattedToDate, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        if (state.totalDays > 0) {
                            Text(
                                text = "Trip Duration: ${state.totalDays} Days",
                                style = MaterialTheme.typography.labelLarge,
                                color = SunsetOrange
                            )
                        }

                        // Adults & Children Counter Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TravelerCounterCard(
                                title = "Adults",
                                subtitle = "Ages 13+",
                                count = state.adultsCount,
                                onDecrement = { viewModel.onIntent(TravelIntent.DecrementAdults) },
                                onIncrement = { viewModel.onIntent(TravelIntent.IncrementAdults) },
                                modifier = Modifier.weight(1f)
                            )
                            TravelerCounterCard(
                                title = "Children",
                                subtitle = "Ages 0–12",
                                count = state.childrenCount,
                                onDecrement = { viewModel.onIntent(TravelIntent.DecrementChildren) },
                                onIncrement = { viewModel.onIntent(TravelIntent.IncrementChildren) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        state.errorMessage?.let { err ->
                            Text(text = err, color = MaterialTheme.colorScheme.error)
                        }

                        Button(
                            onClick = { viewModel.onIntent(TravelIntent.GenerateItinerary) },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange)
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Crafting AI Itinerary...", color = Color.White)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Detailed Trip Plan", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }

            // Generated Itinerary Result Section
            state.itinerary?.let { plan ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(BrandHeroGradient)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${plan.destination} • ${plan.days.size} Days",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Estimated Budget: ₹${plan.estimatedBudgetINR} INR",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                items(plan.days) { day ->
                    DayItineraryCard(day = day, showKidNotes = state.childrenCount > 0)
                }
            }
        }
    }
}

@Composable
private fun TravelerCounterCard(
    title: String,
    subtitle: String,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease $title")
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                FilledTonalIconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase $title")
                }
            }
        }
    }
}

@Composable
private fun DayItineraryCard(day: DayPlan, showKidNotes: Boolean) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = SunsetOrange, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "DAY ${day.dayNumber}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(day.title, style = MaterialTheme.typography.titleMedium)
            }

            Text("Morning: ${day.morningActivity}", style = MaterialTheme.typography.bodyLarge)
            Text("Afternoon: ${day.afternoonActivity}", style = MaterialTheme.typography.bodyLarge)
            Text("Evening: ${day.eveningActivity}", style = MaterialTheme.typography.bodyLarge)

            if (showKidNotes && day.kidFriendlyNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Kids Tip: ${day.kidFriendlyNote}",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
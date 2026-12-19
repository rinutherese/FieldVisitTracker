package com.rinu.fieldvisittracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rinu.fieldvisittracker.data.SyncStatus
import com.rinu.fieldvisittracker.data.Visit
import com.rinu.fieldvisittracker.viewmodel.VisitViewModel
import java.text.DateFormat
import java.util.Date

private enum class VisitScreen { Today, Add }

@Composable
fun VisitTrackerApp(viewModel: VisitViewModel) {
    var currentScreen by rememberSaveable { mutableStateOf(VisitScreen.Today) }
    val error by viewModel.error.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = currentScreen == VisitScreen.Add) {
        currentScreen = VisitScreen.Today
    }

    LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(error!!)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            VisitTopBar(
                currentScreen = currentScreen,
                onBack = { currentScreen = VisitScreen.Today },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        when (currentScreen) {
            VisitScreen.Today -> TodayVisitsScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(contentPadding),
                onAddVisit = { currentScreen = VisitScreen.Add },
            )
            VisitScreen.Add -> AddVisitScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(contentPadding),
                onSaved = { currentScreen = VisitScreen.Today },
                onCancel = { currentScreen = VisitScreen.Today },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitTopBar(currentScreen: VisitScreen, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(if (currentScreen == VisitScreen.Today) "Today's Visits" else "Add Visit") },
        navigationIcon = {
            if (currentScreen == VisitScreen.Add) {
                TextButton(onClick = onBack) { Text("Back") }
            }
        },
    )
}

@Composable
private fun TodayVisitsScreen(
    viewModel: VisitViewModel,
    modifier: Modifier = Modifier,
    onAddVisit: () -> Unit,
) {
    val visits by viewModel.todaysVisits.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val retryingVisitId by viewModel.retryingVisitId.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Visits recorded today", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        when {
            isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            visits.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No visits yet. Add your first visit to get started.")
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visits, key = { it.id }) { visit ->
                    VisitCard(
                        visit = visit,
                        isRetrying = retryingVisitId == visit.id,
                        onRetry = { viewModel.retryFailedVisit(visit.id) },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onAddVisit, modifier = Modifier.fillMaxWidth()) {
            Text("Add Visit")
        }
    }
}

@Composable
private fun VisitCard(visit: Visit, isRetrying: Boolean, onRetry: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(visit.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SyncStatusLabel(visit.syncStatus)
            }
            Text("Outcome: ${visit.outcome}", style = MaterialTheme.typography.bodyMedium)
            if (visit.notes.isNotBlank()) Text(visit.notes, style = MaterialTheme.typography.bodyMedium)
            Text(
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(visit.createdAt)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (visit.syncStatus == SyncStatus.Failed) {
                OutlinedButton(onClick = onRetry, enabled = !isRetrying) {
                    if (isRetrying) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun SyncStatusLabel(status: SyncStatus) {
    val label = when (status) {
        SyncStatus.Pending -> "Pending"
        SyncStatus.Synced -> "Synced"
        SyncStatus.Failed -> "Failed"
    }
    val color = when (status) {
        SyncStatus.Pending -> MaterialTheme.colorScheme.tertiary
        SyncStatus.Synced -> MaterialTheme.colorScheme.primary
        SyncStatus.Failed -> MaterialTheme.colorScheme.error
    }
    Surface(color = color.copy(alpha = 0.12f), shape = MaterialTheme.shapes.small) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = color,
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AddVisitScreen(
    viewModel: VisitViewModel,
    modifier: Modifier = Modifier,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
) {
    var shopName by rememberSaveable { mutableStateOf("") }
    var outcome by rememberSaveable { mutableStateOf("Interested") }
    var notes by rememberSaveable { mutableStateOf("") }
    var showNameError by rememberSaveable { mutableStateOf(false) }
    val isAdding by viewModel.isAddingVisit.collectAsStateWithLifecycle()
    val outcomes = listOf("Interested", "Not Interested", "Follow-up")

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Text("Record a field visit", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it; showNameError = false },
            label = { Text("Shop name *") },
            isError = showNameError,
            supportingText = if (showNameError) ({ Text("Shop name is required") }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        Text("Outcome", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        outcomes.forEach { option ->
            FilterChip(
                selected = outcome == option,
                onClick = { outcome = option },
                label = { Text(option) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (optional)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                if (shopName.isBlank()) showNameError = true
                else viewModel.addVisit(shopName.trim(), outcome, notes.trim(), onSaved)
            },
            enabled = !isAdding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isAdding) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Save Visit")
        }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
    }
}

package com.manan.gymreminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createNotificationChannel(this)
        ReminderScheduler.scheduleDaily530PmIst(this)

        setContent {
            MaterialTheme {
                GymReminderApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymReminderApp() {
    val context = LocalContext.current
    val repository = remember { WorkoutRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var schedule by remember { mutableStateOf(repository.getWeeklySchedule()) }
    var completedIds by remember { mutableStateOf(repository.getCompletedExerciseIdsForToday()) }
    var editingDay by remember { mutableStateOf<DayWorkout?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("GYM 'S CALL", fontWeight = FontWeight.Bold)
                        Text(
                            "Daily alert at 5:30 PM IST",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { NotificationHelper.showTodayWorkoutNotification(context) }) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Test notification"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.FitnessCenter, contentDescription = "Today") },
                    label = { Text("Today") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Schedule") },
                    label = { Text("Schedule") }
                )
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            val today = LocalDate.now(ZoneId.of("Asia/Kolkata"))
            val todayWorkout = schedule.first { it.dayOfWeek == today.dayOfWeek }
            TodayScreen(
                modifier = Modifier.padding(innerPadding),
                today = today,
                workout = todayWorkout,
                completedIds = completedIds,
                onToggleExercise = { exerciseId ->
                    completedIds = repository.toggleExerciseCompleted(exerciseId)
                },
                onTestNotification = {
                    NotificationHelper.showTodayWorkoutNotification(context)
                }
            )
        } else {
            ScheduleScreen(
                modifier = Modifier.padding(innerPadding),
                schedule = schedule,
                onEditDay = { day -> editingDay = day }
            )
        }
    }

    editingDay?.let { dayToEdit ->
        EditDayDialog(
            dayWorkout = dayToEdit,
            onDismiss = { editingDay = null },
            onSave = { updatedDay ->
                val updatedSchedule = schedule.map {
                    if (it.dayOfWeek == updatedDay.dayOfWeek) updatedDay else it
                }
                schedule = updatedSchedule
                repository.saveWeeklySchedule(updatedSchedule)
                ReminderScheduler.scheduleDaily530PmIst(context)
                editingDay = null
            }
        )
    }
}

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    today: LocalDate,
    workout: DayWorkout,
    completedIds: Set<String>,
    onToggleExercise: (String) -> Unit,
    onTestNotification: () -> Unit
) {
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
    val completedCount = workout.exercises.count { it.id in completedIds }
    val totalCount = workout.exercises.size

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = workout.muscleGroup,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (!workout.isRestDay && totalCount > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { completedCount.toFloat() / totalCount.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$completedCount of $totalCount exercises completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (workout.isRestDay || workout.exercises.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Rest & Recovery Day",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "No exercises scheduled today. Hydrate, stretch, and rest well.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(workout.exercises, key = { it.id }) { exercise ->
                val isDone = exercise.id in completedIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleExercise(exercise.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isDone,
                            onCheckedChange = { onToggleExercise(exercise.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${exercise.sets} sets × ${exercise.reps} reps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onTestNotification,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Test Notification Now")
            }
        }
    }
}

@Composable
fun ScheduleScreen(
    modifier: Modifier = Modifier,
    schedule: List<DayWorkout>,
    onEditDay: (DayWorkout) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(schedule, key = { it.dayOfWeek.name }) { dayWorkout ->
            val dayName = dayWorkout.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditDay(dayWorkout) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dayWorkout.muscleGroup,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (dayWorkout.isRestDay) {
                                "Rest day"
                            } else {
                                "${dayWorkout.exercises.size} exercises"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditDay(dayWorkout) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit $dayName")
                    }
                }
            }
        }
    }
}

@Composable
fun EditDayDialog(
    dayWorkout: DayWorkout,
    onDismiss: () -> Unit,
    onSave: (DayWorkout) -> Unit
) {
    val dayName = dayWorkout.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    var muscleGroup by remember { mutableStateOf(dayWorkout.muscleGroup) }
    var isRestDay by remember { mutableStateOf(dayWorkout.isRestDay) }
    var exercises by remember { mutableStateOf(dayWorkout.exercises) }

    var newName by remember { mutableStateOf("") }
    var newSets by remember { mutableStateOf("3") }
    var newReps by remember { mutableStateOf("10-12") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit $dayName") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rest Day")
                        Switch(
                            checked = isRestDay,
                            onCheckedChange = { isRestDay = it }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = muscleGroup,
                        onValueChange = { muscleGroup = it },
                        label = { Text("Muscle Group") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isRestDay) {
                    items(exercises, key = { it.id }) { ex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.name, fontWeight = FontWeight.Medium)
                                Text(
                                    "${ex.sets} sets × ${ex.reps}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { exercises = exercises.filterNot { it.id == ex.id } }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove exercise")
                            }
                        }
                    }

                    item {
                        Text(
                            "Add Exercise",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Exercise Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newSets,
                                onValueChange = { newSets = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Sets") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newReps,
                                onValueChange = { newReps = it },
                                label = { Text("Reps") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                val trimmed = newName.trim()
                                val setsInt = newSets.toIntOrNull()?.coerceAtLeast(1) ?: 3
                                val repsText = newReps.trim().ifEmpty { "10" }
                                if (trimmed.isNotEmpty()) {
                                    exercises = exercises + Exercise(
                                        name = trimmed,
                                        sets = setsInt,
                                        reps = repsText
                                    )
                                    newName = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Exercise")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        dayWorkout.copy(
                            muscleGroup = muscleGroup.trim().ifEmpty {
                                if (isRestDay) "Rest & Recovery" else "Workout"
                            },
                            isRestDay = isRestDay,
                            exercises = if (isRestDay) emptyList() else exercises
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

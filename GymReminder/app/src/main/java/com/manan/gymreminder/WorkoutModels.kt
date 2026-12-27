package com.manan.gymreminder

import java.time.DayOfWeek
import java.util.UUID

data class Exercise(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sets: Int,
    val reps: String
)

data class DayWorkout(
    val dayOfWeek: DayOfWeek,
    val muscleGroup: String,
    val isRestDay: Boolean = false,
    val exercises: List<Exercise> = emptyList()
)

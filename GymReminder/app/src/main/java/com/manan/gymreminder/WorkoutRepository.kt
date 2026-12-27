package com.manan.gymreminder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class WorkoutRepository(context: Context) {
    private val prefs = context.getSharedPreferences("gym_reminder_prefs", Context.MODE_PRIVATE)
    private val indiaZone = ZoneId.of("Asia/Kolkata")

    fun getWeeklySchedule(): List<DayWorkout> {
        val raw = prefs.getString(KEY_SCHEDULE, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultSchedule()
            saveWeeklySchedule(defaults)
            return defaults
        }
        return try {
            val array = JSONArray(raw)
            val parsed = mutableListOf<DayWorkout>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val day = DayOfWeek.valueOf(obj.getString("dayOfWeek"))
                val muscleGroup = obj.getString("muscleGroup")
                val isRestDay = obj.optBoolean("isRestDay", false)
                val exArray = obj.getJSONArray("exercises")
                val exercises = mutableListOf<Exercise>()
                for (j in 0 until exArray.length()) {
                    val exObj = exArray.getJSONObject(j)
                    exercises.add(
                        Exercise(
                            id = exObj.getString("id"),
                            name = exObj.getString("name"),
                            sets = exObj.getInt("sets"),
                            reps = exObj.getString("reps")
                        )
                    )
                }
                parsed.add(DayWorkout(day, muscleGroup, isRestDay, exercises))
            }
            DayOfWeek.entries.map { day ->
                parsed.find { it.dayOfWeek == day } ?: DayWorkout(day, "Rest Day", isRestDay = true)
            }
        } catch (_: Exception) {
            defaultSchedule()
        }
    }

    fun saveWeeklySchedule(schedule: List<DayWorkout>) {
        val array = JSONArray()
        schedule.forEach { dayWorkout ->
            val obj = JSONObject().apply {
                put("dayOfWeek", dayWorkout.dayOfWeek.name)
                put("muscleGroup", dayWorkout.muscleGroup)
                put("isRestDay", dayWorkout.isRestDay)
                val exArray = JSONArray()
                dayWorkout.exercises.forEach { ex ->
                    exArray.put(
                        JSONObject().apply {
                            put("id", ex.id)
                            put("name", ex.name)
                            put("sets", ex.sets)
                            put("reps", ex.reps)
                        }
                    )
                }
                put("exercises", exArray)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SCHEDULE, array.toString()).apply()
    }

    fun getTodayWorkout(): DayWorkout {
        val today = LocalDate.now(indiaZone).dayOfWeek
        return getWeeklySchedule().first { it.dayOfWeek == today }
    }

    fun getCompletedExerciseIdsForToday(): Set<String> {
        val todayKey = KEY_COMPLETED_PREFIX + LocalDate.now(indiaZone).toString()
        return prefs.getStringSet(todayKey, emptySet()) ?: emptySet()
    }

    fun toggleExerciseCompleted(exerciseId: String): Set<String> {
        val todayKey = KEY_COMPLETED_PREFIX + LocalDate.now(indiaZone).toString()
        val current = getCompletedExerciseIdsForToday().toMutableSet()
        if (!current.add(exerciseId)) {
            current.remove(exerciseId)
        }
        prefs.edit().putStringSet(todayKey, current).apply()
        return current
    }

    private fun defaultSchedule(): List<DayWorkout> = listOf(
        DayWorkout(
            dayOfWeek = DayOfWeek.MONDAY,
            muscleGroup = "Chest & Triceps",
            exercises = listOf(
                Exercise(name = "Barbell Bench Press", sets = 4, reps = "8-10"),
                Exercise(name = "Incline Dumbbell Press", sets = 3, reps = "10-12"),
                Exercise(name = "Cable Chest Fly", sets = 3, reps = "12-15"),
                Exercise(name = "Tricep Rope Pushdown", sets = 3, reps = "12-15")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.TUESDAY,
            muscleGroup = "Back & Biceps",
            exercises = listOf(
                Exercise(name = "Lat Pulldown", sets = 4, reps = "10-12"),
                Exercise(name = "Seated Cable Row", sets = 3, reps = "10-12"),
                Exercise(name = "Dumbbell Curl", sets = 3, reps = "12"),
                Exercise(name = "Hammer Curl", sets = 3, reps = "12")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.WEDNESDAY,
            muscleGroup = "Legs & Core",
            exercises = listOf(
                Exercise(name = "Barbell Squat", sets = 4, reps = "8-10"),
                Exercise(name = "Leg Press", sets = 3, reps = "12"),
                Exercise(name = "Romanian Deadlift", sets = 3, reps = "10"),
                Exercise(name = "Plank", sets = 3, reps = "60s")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.THURSDAY,
            muscleGroup = "Shoulders & Arms",
            exercises = listOf(
                Exercise(name = "Overhead Dumbbell Press", sets = 4, reps = "8-10"),
                Exercise(name = "Lateral Raises", sets = 4, reps = "15"),
                Exercise(name = "Face Pulls", sets = 3, reps = "15"),
                Exercise(name = "EZ-Bar Curl", sets = 3, reps = "12")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.FRIDAY,
            muscleGroup = "Upper Body",
            exercises = listOf(
                Exercise(name = "Pull-Ups", sets = 3, reps = "Max"),
                Exercise(name = "Dumbbell Bench Press", sets = 3, reps = "10-12"),
                Exercise(name = "Dumbbell Row", sets = 3, reps = "10-12"),
                Exercise(name = "Overhead Tricep Extension", sets = 3, reps = "12")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.SATURDAY,
            muscleGroup = "Lower Body & Cardio",
            exercises = listOf(
                Exercise(name = "Walking Lunges", sets = 3, reps = "12 each"),
                Exercise(name = "Leg Curl", sets = 3, reps = "12"),
                Exercise(name = "Calf Raises", sets = 4, reps = "15"),
                Exercise(name = "Incline Treadmill Walk", sets = 1, reps = "20 min")
            )
        ),
        DayWorkout(
            dayOfWeek = DayOfWeek.SUNDAY,
            muscleGroup = "Rest & Recovery",
            isRestDay = true,
            exercises = emptyList()
        )
    )

    companion object {
        private const val KEY_SCHEDULE = "weekly_schedule_json"
        private const val KEY_COMPLETED_PREFIX = "completed_"
    }
}

package com.loglatih.data

import com.loglatih.model.Exercise
import com.loglatih.model.MuscleGroup

/** Data awal: 25 gerakan bawaan, dimasukkan ke tabel exercises saat database pertama dibuat. */
object SeedData {
    val exercises = listOf(
        Exercise("ex_01", "Bench Press", MuscleGroup.DADA, "kg"),
        Exercise("ex_02", "Incline Dumbbell Press", MuscleGroup.DADA, "kg"),
        Exercise("ex_03", "Push Up", MuscleGroup.DADA, "kg"),
        Exercise("ex_04", "Cable Fly", MuscleGroup.DADA, "kg"),
        Exercise("ex_05", "Deadlift", MuscleGroup.PUNGGUNG, "kg"),
        Exercise("ex_06", "Pull Up", MuscleGroup.PUNGGUNG, "kg"),
        Exercise("ex_07", "Barbell Row", MuscleGroup.PUNGGUNG, "kg"),
        Exercise("ex_08", "Lat Pulldown", MuscleGroup.PUNGGUNG, "kg"),
        Exercise("ex_09", "Overhead Press", MuscleGroup.BAHU, "kg"),
        Exercise("ex_10", "Lateral Raise", MuscleGroup.BAHU, "kg"),
        Exercise("ex_11", "Face Pull", MuscleGroup.BAHU, "kg"),
        Exercise("ex_12", "Barbell Curl", MuscleGroup.LENGAN, "kg"),
        Exercise("ex_13", "Hammer Curl", MuscleGroup.LENGAN, "kg"),
        Exercise("ex_14", "Triceps Pushdown", MuscleGroup.LENGAN, "kg"),
        Exercise("ex_15", "Skull Crusher", MuscleGroup.LENGAN, "kg"),
        Exercise("ex_16", "Squat", MuscleGroup.KAKI, "kg"),
        Exercise("ex_17", "Leg Press", MuscleGroup.KAKI, "kg"),
        Exercise("ex_18", "Romanian Deadlift", MuscleGroup.KAKI, "kg"),
        Exercise("ex_19", "Lunge", MuscleGroup.KAKI, "kg"),
        Exercise("ex_20", "Calf Raise", MuscleGroup.KAKI, "kg"),
        Exercise("ex_21", "Plank", MuscleGroup.PERUT, "detik"),
        Exercise("ex_22", "Crunch", MuscleGroup.PERUT, "kg"),
        Exercise("ex_23", "Hanging Leg Raise", MuscleGroup.PERUT, "kg"),
        Exercise("ex_24", "Lari", MuscleGroup.KARDIO, "km"),
        Exercise("ex_25", "Bersepeda", MuscleGroup.KARDIO, "km")
    )
}

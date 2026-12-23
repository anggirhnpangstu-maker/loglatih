package com.loglatih.domain

import com.loglatih.model.*
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

data class LevelInfo(val level: Int, val title: String, val xp: Int, val xpIntoLevel: Int, val xpForNext: Int) {
    val progress: Float get() = if (xpForNext <= 0) 0f else (xpIntoLevel.toFloat() / xpForNext).coerceIn(0f, 1f)
}

data class Lencana(val title: String, val desc: String, val unlocked: Boolean)

data class Tantangan(val title: String, val label: String, val progress: Float) {
    val done: Boolean get() = progress >= 1f
}

/** XP, level, lencana, dan tantangan mingguan. Semuanya dihitung dari data latihan, tidak disimpan. */
object Gamification {
    private val titles = listOf("Pemula", "Rajin", "Konsisten", "Kuat", "Atlet", "Veteran", "Legenda")

    fun xp(sessions: List<WorkoutSession>, sets: List<WorkoutSet>, records: List<PersonalRecord>): Int =
        sessions.size * 20 + sets.size * 10 + (sets.sumOf { it.volume } / 100).toInt() + records.size * 50

    /** Level naik dengan kurva kuadrat: level n dimulai pada 100 x (n-1)^2 XP. */
    fun level(xp: Int): LevelInfo {
        val lvl = 1 + floor(sqrt(xp / 100.0)).toInt()
        val start = 100 * (lvl - 1) * (lvl - 1)
        val next = 100 * lvl * lvl
        return LevelInfo(lvl, titles[min(lvl - 1, titles.size - 1)], xp, xp - start, next - start)
    }

    fun lencana(
        sessions: List<WorkoutSession>, sets: List<WorkoutSet>, records: List<PersonalRecord>, today: LocalDate
    ): List<Lencana> {
        val volume = sets.sumOf { it.volume }
        val variety = sets.map { it.exerciseId }.distinct().size
        val streak = Logic.streakWeeks(sessions, today)
        return listOf(
            Lencana("Langkah Pertama", "Selesaikan 1 sesi", sessions.isNotEmpty()),
            Lencana("Rajin", "Selesaikan 10 sesi", sessions.size >= 10),
            Lencana("Beban Berat", "Total volume 10.000 kg", volume >= 10_000),
            Lencana("Pemburu Rekor", "Raih 3 rekor", records.size >= 3),
            Lencana("Streak 4 Minggu", "Latihan 4 minggu beruntun", streak >= 4),
            Lencana("Serba Bisa", "Latih 5 gerakan berbeda", variety >= 5)
        )
    }

    fun tantangan(
        sessions: List<WorkoutSession>, sets: List<WorkoutSet>, records: List<PersonalRecord>,
        settings: AppSettings, today: LocalDate
    ): List<Tantangan> {
        val start = Logic.weekStart(today)
        val end = start.plusDays(6)
        fun inWeek(d: LocalDate) = !d.isBefore(start) && !d.isAfter(end)
        val weekSessions = sessions.filter { inWeek(LocalDate.parse(it.tanggal)) }
        val ids = weekSessions.map { it.id }.toSet()
        val volume = sets.filter { it.sessionId in ids }.sumOf { it.volume }
        val newRecords = records.count { r ->
            val d = runCatching { LocalDate.parse(r.tanggal) }.getOrNull()
            d != null && inWeek(d)
        }
        val target = settings.targetSesiMingguan.coerceAtLeast(1)
        return listOf(
            Tantangan("Capai $target sesi", "${weekSessions.size}/$target sesi", weekSessions.size.toFloat() / target),
            Tantangan("Kumpulkan 5.000 kg volume", "${volume.toInt()}/5000 kg", (volume / 5000.0).toFloat()),
            Tantangan("Pecahkan 1 rekor baru", if (newRecords > 0) "Selesai" else "Belum", if (newRecords > 0) 1f else 0f)
        )
    }
}

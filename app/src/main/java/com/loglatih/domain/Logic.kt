package com.loglatih.domain

import com.loglatih.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.floor

data class RecordResult(val record: PersonalRecord, val isNewBest: Boolean)

/** Semua perhitungan aplikasi. Dihitung dari data set, tidak disimpan terpisah. */
object Logic {

    /** 62.5 jadi "62,5", 60.0 jadi "60". */
    fun kg(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString().replace('.', ',')

    fun sessionVolume(sets: List<WorkoutSet>): Double = sets.sumOf { it.volume }

    /**
     * Cek rekor. Set pertama sebuah gerakan menjadi rekor awal (isNewBest = false).
     * Rekor baru jika estimasi 1RM lebih tinggi dari rekor tersimpan.
     */
    fun checkRecord(set: WorkoutSet, current: PersonalRecord?, tanggal: String, userId: String = ""): RecordResult? {
        val est = set.est1RM
        // Toleransi kecil: database membulatkan DOUBLE (sekitar 15 digit), set yang sama persis tidak boleh dianggap rekor baru.
        if (current != null && est <= current.est1RM + 1e-6) return null
        val record = PersonalRecord(
            exerciseId = set.exerciseId,
            rekorBeban = maxOf(set.beban, current?.rekorBeban ?: 0.0),
            est1RM = maxOf(est, current?.est1RM ?: 0.0),
            tanggal = tanggal,
            userId = userId
        )
        return RecordResult(record, isNewBest = current != null)
    }

    /** Saran beban sesi berikutnya berdasarkan sesi terakhir gerakan tersebut. */
    fun suggestLoad(
        exerciseId: String,
        sessions: List<WorkoutSession>,
        sets: List<WorkoutSet>,
        settings: AppSettings,
        excludeSessionId: String? = null,
        energi: Int = 2
    ): LoadSuggestion? {
        val sessionById = sessions.associateBy { it.id }
        val bySession = sets
            .filter { it.exerciseId == exerciseId && it.sessionId != excludeSessionId }
            .groupBy { it.sessionId }
        val ordered = bySession.keys.mapNotNull { sessionById[it] }
            .sortedWith(compareByDescending<WorkoutSession> { it.tanggal }.thenByDescending { it.id })
        if (ordered.isEmpty()) return null

        fun reached(sid: String) = bySession.getValue(sid).all { it.repetisi >= settings.targetRepetisi }
        val last = ordered[0]
        val lastBeban = bySession.getValue(last.id).maxOf { it.beban }
        val step = settings.kenaikanBeban

        val base = when {
            reached(last.id) -> LoadSuggestion(
                exerciseId, lastBeban + step, "Semua set tercapai, naik ${kg(step)} kg"
            )
            ordered.size >= 2 && !reached(ordered[1].id) -> LoadSuggestion(
                exerciseId, (lastBeban - step).coerceAtLeast(0.0),
                "Gagal dua sesi berturut-turut, beban diturunkan"
            )
            else -> LoadSuggestion(
                exerciseId, lastBeban, "Belum mencapai target repetisi, pertahankan beban"
            )
        }
        // Energi rendah: saran beban dikurangi 8% dan dibulatkan ke kelipatan 1,25 kg.
        if (energi == 1) {
            val lowered = Math.round(base.bebanSaran * 0.92 / 1.25) * 1.25
            return base.copy(bebanSaran = lowered, alasan = base.alasan + " (energi rendah: dikurangi 8%)")
        }
        return base
    }

    /** Plateau: rekor 1RM tidak naik 4 minggu atau lebih, padahal masih berlatih. */
    fun plateau(
        exerciseId: String,
        sessions: List<WorkoutSession>,
        sets: List<WorkoutSet>,
        today: LocalDate
    ): PlateauWarning? {
        val sessionById = sessions.associateBy { it.id }
        val rows = sets.filter { it.exerciseId == exerciseId }.mapNotNull { s ->
            sessionById[s.sessionId]?.let { LocalDate.parse(it.tanggal) to s.est1RM }
        }
        if (rows.size < 2) return null
        val best = rows.maxOf { it.second }
        val bestDate = rows.filter { it.second >= best - 1e-9 }.minOf { it.first }
        val days = ChronoUnit.DAYS.between(bestDate, today)
        val stillTraining = rows.any { ChronoUnit.DAYS.between(it.first, today) <= 28 }
        if (days < 28 || !stillTraining) return null
        val weeks = (days / 7).toInt()
        return PlateauWarning(exerciseId, weeks, "Rekor tidak naik $weeks minggu. Coba variasi gerakan atau minggu deload.")
    }

    /** Piringan per sisi (greedy). Mengembalikan daftar (berat, jumlah) dan sisa yang tidak bisa dipenuhi. */
    fun platesPerSide(
        target: Double,
        bar: Double = 20.0,
        available: List<Double> = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    ): Pair<List<Pair<Double, Int>>, Double> {
        var rem = (target - bar) / 2
        if (rem <= 0) return emptyList<Pair<Double, Int>>() to 0.0
        val out = mutableListOf<Pair<Double, Int>>()
        for (p in available) {
            val n = floor(rem / p + 1e-9).toInt()
            if (n > 0) {
                out += p to n
                rem -= n * p
            }
        }
        return out to if (rem < 1e-6) 0.0 else rem
    }

    // ---------- Ringkasan mingguan ----------

    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun sessionsThisWeek(sessions: List<WorkoutSession>, today: LocalDate): List<WorkoutSession> {
        val start = weekStart(today)
        return sessions.filter {
            val d = LocalDate.parse(it.tanggal)
            !d.isBefore(start) && !d.isAfter(start.plusDays(6))
        }
    }

    fun weekly(
        sessions: List<WorkoutSession>, sets: List<WorkoutSet>,
        exercises: List<Exercise>, settings: AppSettings, today: LocalDate
    ): WeeklySummary {
        val inWeek = sessionsThisWeek(sessions, today)
        val ids = inWeek.map { it.id }.toSet()
        val weekSets = sets.filter { it.sessionId in ids }
        val byId = exercises.associateBy { it.id }
        val target = settings.targetSesiMingguan.coerceAtLeast(1)
        return WeeklySummary(
            jumlahSesi = inWeek.size,
            totalVolume = sessionVolume(weekSets),
            ototDilatih = weekSets.mapNotNull { byId[it.exerciseId]?.otot }.toSet(),
            konsistensiPersen = (inWeek.size * 100 / target).coerceAtMost(100)
        )
    }

    /** Indeks hari (0 = Senin) pada minggu ini yang punya sesi. */
    fun daysDone(sessions: List<WorkoutSession>, today: LocalDate): Set<Int> =
        sessionsThisWeek(sessions, today).map { LocalDate.parse(it.tanggal).dayOfWeek.value - 1 }.toSet()

    /** Volume per hari (Senin sampai Minggu) pada minggu ini. */
    fun dailyVolume(sessions: List<WorkoutSession>, sets: List<WorkoutSet>, today: LocalDate): List<Double> {
        val result = DoubleArray(7)
        val inWeek = sessionsThisWeek(sessions, today)
        inWeek.forEach { s ->
            val day = LocalDate.parse(s.tanggal).dayOfWeek.value - 1
            result[day] += sessionVolume(sets.filter { it.sessionId == s.id })
        }
        return result.toList()
    }

    /** Jumlah minggu beruntun yang punya minimal satu sesi. */
    fun streakWeeks(sessions: List<WorkoutSession>, today: LocalDate): Int {
        val weeks = sessions.map { weekStart(LocalDate.parse(it.tanggal)) }.toSet()
        var w = weekStart(today)
        if (w !in weeks) w = w.minusWeeks(1)
        var n = 0
        while (w in weeks) {
            n++
            w = w.minusWeeks(1)
        }
        return n
    }

    /** Titik grafik: estimasi 1RM terbaik per sesi untuk satu gerakan, urut tanggal. */
    fun progressPoints(
        exerciseId: String, sessions: List<WorkoutSession>, sets: List<WorkoutSet>
    ): List<Pair<String, Double>> {
        val sessionById = sessions.associateBy { it.id }
        return sets.filter { it.exerciseId == exerciseId }
            .groupBy { it.sessionId }
            .mapNotNull { (sid, list) -> sessionById[sid]?.let { it.tanggal to list.maxOf { s -> s.est1RM } } }
            .sortedBy { it.first }
    }

    /** Susun ulang rekor dari seluruh set (dipakai setelah set dihapus atau data contoh dimuat). */
    fun rebuildRecords(sessions: List<WorkoutSession>, sets: List<WorkoutSet>, userId: String = ""): List<PersonalRecord> {
        val sessionById = sessions.associateBy { it.id }
        return sets.groupBy { it.exerciseId }.mapNotNull { (exId, list) ->
            val best = list.maxByOrNull { it.est1RM } ?: return@mapNotNull null
            PersonalRecord(exId, list.maxOf { it.beban }, best.est1RM, sessionById[best.sessionId]?.tanggal ?: "", userId)
        }
    }

    // ---------- Fitur tambahan ----------

    /** Set pemanasan menuju beban kerja: batang kosong lalu 50%, 70%, dan 85%. Hanya untuk satuan kg. */
    fun warmup(target: Double, bar: Double = 20.0): List<Pair<Double, Int>> {
        if (target < bar * 2) return emptyList()
        fun round(x: Double): Double = Math.round(x / 1.25) * 1.25
        val out = mutableListOf(bar to 10)
        listOf(0.5 to 8, 0.7 to 5, 0.85 to 3).forEach { (factor, reps) ->
            val w = round(target * factor)
            if (w > bar && w < target && out.none { it.first == w }) out += w to reps
        }
        return out
    }

    /** Berapa hari sejak sesi terakhir, atau null bila belum pernah berlatih. */
    fun daysSinceLastSession(sessions: List<WorkoutSession>, today: LocalDate): Int? =
        sessions.maxOfOrNull { LocalDate.parse(it.tanggal) }?.let { ChronoUnit.DAYS.between(it, today).toInt() }

    fun activeDates(sessions: List<WorkoutSession>): Set<LocalDate> =
        sessions.map { LocalDate.parse(it.tanggal) }.toSet()

    /** Ringkasan sesi dalam bentuk teks untuk dibagikan. */
    fun sessionSummary(nama: String, session: WorkoutSession, sets: List<WorkoutSet>, exercises: List<Exercise>): String {
        val mine = sets.filter { it.sessionId == session.id }
        val lines = mine.groupBy { it.exerciseId }.map { (id, list) ->
            val name = exercises.firstOrNull { it.id == id }?.nama ?: id
            name + ": " + list.sortedBy { it.setKe }.joinToString(", ") { "${kg(it.beban)} x ${it.repetisi}" }
        }
        return buildString {
            append("LogLatih · ").append(nama).append("\n")
            append(session.tanggal).append("\n")
            lines.forEach { append(it).append("\n") }
            append("Total volume: ").append(kg(Math.round(sessionVolume(mine)).toDouble())).append(" kg")
        }
    }
}

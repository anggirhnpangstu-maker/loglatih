package com.loglatih.model

/** Kelompok otot. Disimpan di database sebagai teks (nama konstanta), kolom otot_utama. */
enum class MuscleGroup(val label: String) {
    DADA("Dada"), PUNGGUNG("Punggung"), BAHU("Bahu"),
    LENGAN("Lengan"), KAKI("Kaki"), PERUT("Perut"), KARDIO("Kardio")
}

/** Tabel users: akun pengguna. Password tidak disimpan, hanya hash PBKDF2 dengan salt acak. */
data class UserAccount(
    val id: String,
    val username: String,
    val nama: String,
    val salt: String,
    val passwordHash: String,       // kolom password_hash
    val dibuat: String
)

/** Tabel exercises: daftar gerakan (bawaan dan buatan pengguna), dipakai bersama semua akun. */
data class Exercise(
    val id: String,
    val nama: String,
    val otot: MuscleGroup,          // kolom otot_utama
    val satuan: String = "kg",
    val custom: Boolean = false
)

/** Tabel sessions: satu baris per sesi milik satu akun. energi: 1 rendah, 2 normal, 3 tinggi. */
data class WorkoutSession(
    val id: String,
    val tanggal: String,            // format yyyy-MM-dd
    val catatan: String = "",
    val durasiMenit: Int = 0,       // kolom durasi_menit
    val userId: String = "",        // kolom user_id
    val energi: Int = 2
)

/** Tabel sets: satu baris per set. Foreign key ke sessions dan exercises. */
data class WorkoutSet(
    val id: String,
    val sessionId: String,          // kolom session_id
    val exerciseId: String,         // kolom exercise_id
    val setKe: Int,                 // kolom set_ke
    val repetisi: Int,
    val beban: Double
) {
    /** Volume set = repetisi x beban. */
    val volume: Double get() = repetisi * beban

    /** Estimasi 1RM dengan rumus Epley: beban x (1 + repetisi / 30). */
    val est1RM: Double get() = beban * (1 + repetisi / 30.0)
}

/** Tabel records: rekor pribadi, satu baris per akun per gerakan (kunci utama gabungan). */
data class PersonalRecord(
    val exerciseId: String,         // kolom exercise_id
    val rekorBeban: Double,         // kolom rekor_beban
    val est1RM: Double,             // kolom est_1rm
    val tanggal: String,
    val userId: String = ""         // kolom user_id
)

/** Tabel settings: satu baris per akun (id = id akun), termasuk tautan musik. */
data class AppSettings(
    val id: String = "default",
    val targetSesiMingguan: Int = 4,    // kolom target_sesi_mingguan
    val kenaikanBeban: Double = 2.5,    // kolom kenaikan_beban
    val targetRepetisi: Int = 8,        // kolom target_repetisi
    val tema: String = "sistem",        // sistem, terang, atau gelap
    val musicApp: String = "",          // kolom music_app
    val musicLabel: String = "",        // kolom music_label
    val playlistUrl: String = ""        // kolom playlist_url
)

// Model hasil hitung. Tidak disimpan ke database, dihitung dari data set.
data class LoadSuggestion(val exerciseId: String, val bebanSaran: Double, val alasan: String)
data class PlateauWarning(val exerciseId: String, val minggu: Int, val saran: String)
data class WeeklySummary(
    val jumlahSesi: Int,
    val totalVolume: Double,
    val ototDilatih: Set<MuscleGroup>,
    val konsistensiPersen: Int
)

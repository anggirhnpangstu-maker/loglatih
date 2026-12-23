package com.loglatih.data

import android.content.Context
import com.loglatih.model.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Kesalahan saat bicara dengan server. Pesannya sudah berbahasa Indonesia dan siap ditampilkan. */
class ApiException(message: String) : Exception(message)

/**
 * Lapisan data versi API (MySQL di XAMPP). Nama fungsinya sama dengan versi JSON dan Room,
 * sehingga ViewModel, logika, dan layar hampir tidak berubah.
 * Semua fungsi memblokir (jaringan), jadi hanya dipanggil dari thread khusus data.
 *
 * Cara simpan: setiap save hanya mengirim baris yang berubah sejak terakhir sinkron, ditambah
 * daftar kunci baris yang dihapus. Baris milik perangkat lain yang belum pernah dimuat di sini
 * tidak ikut terhapus.
 */
class RemoteRepository(context: Context) {
    private val prefs = context.getSharedPreferences("loglatih_prefs", Context.MODE_PRIVATE)

    // Keadaan terakhir yang diketahui ada di server: tabel -> (kunci baris -> isi JSON baris).
    private val synced = HashMap<String, Map<List<String>, String>>()

    // ---------- Alamat server ----------

    var baseUrl: String
        get() = prefs.getString("server_url", DEFAULT_URL) ?: DEFAULT_URL
        set(value) = prefs.edit().putString("server_url", normalizeUrl(value)).apply()

    var apiKey: String
        get() = prefs.getString("api_key", DEFAULT_KEY) ?: DEFAULT_KEY
        set(value) = prefs.edit().putString("api_key", value.trim()).apply()

    private fun normalizeUrl(raw: String): String {
        var u = raw.trim()
        if (u.isEmpty()) return DEFAULT_URL
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
        if (!u.endsWith("/")) u += "/"
        return u
    }

    // ---------- Akun yang sedang masuk (disimpan lokal di perangkat) ----------

    fun currentUserId(): String? = prefs.getString("current_user", null)
    fun setCurrentUserId(id: String?) {
        prefs.edit().apply { if (id == null) remove("current_user") else putString("current_user", id) }.apply()
    }

    // ---------- HTTP ----------

    private fun call(method: String, query: String, body: String? = null): JSONObject {
        val conn = try {
            URL(baseUrl + "index.php?" + query).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            throw ApiException("Alamat server tidak valid. Periksa pengaturan server.")
        }
        try {
            conn.requestMethod = method
            conn.connectTimeout = 8000
            conn.readTimeout = 15000
            conn.setRequestProperty("X-API-Key", apiKey)
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            val json = try {
                JSONObject(text)
            } catch (e: JSONException) {
                throw ApiException("Balasan server tidak dikenali (kode $code). Periksa alamat server dan pastikan Apache menyala.")
            }
            if (!json.optBoolean("ok", false)) {
                throw ApiException(json.optString("error", "Kesalahan server (kode $code)"))
            }
            return json
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException("Tidak bisa terhubung ke server. Pastikan XAMPP menyala, alamat benar, dan HP satu Wi-Fi dengan laptop.")
        } finally {
            conn.disconnect()
        }
    }

    private fun <T> load(table: String, fromJson: (JSONObject) -> T, toJson: (T) -> JSONObject, key: (T) -> List<String>): List<T> {
        try {
            val arr = call("GET", "r=load&t=$table").getJSONArray("rows")
            val list = List(arr.length()) { fromJson(arr.getJSONObject(it)) }
            synced[table] = list.associate { key(it) to toJson(it).toString() }
            return list
        } catch (e: JSONException) {
            throw ApiException("Data dari server tidak sesuai format ($table).")
        } catch (e: IllegalArgumentException) {
            throw ApiException("Data dari server tidak sesuai format ($table).")
        }
    }

    private fun <T> save(table: String, list: List<T>, toJson: (T) -> JSONObject, key: (T) -> List<String>) {
        val previous = synced[table] ?: emptyMap()
        val current = LinkedHashMap<List<String>, String>()
        list.forEach { current[key(it)] = toJson(it).toString() }

        val changed = list.filter { previous[key(it)] != current[key(it)] }
        val removed = previous.keys.filter { it !in current }
        if (changed.isEmpty() && removed.isEmpty()) return

        val body = JSONObject()
        body.put("rows", JSONArray().apply { changed.forEach { put(toJson(it)) } })
        body.put("delete", JSONArray().apply {
            removed.forEach { k -> put(JSONArray().apply { k.forEach { part -> put(part) } }) }
        })
        call("POST", "r=save&t=$table", body.toString())
        synced[table] = current
    }

    // ---------- Pengecekan koneksi dan data awal ----------

    /** Isi gerakan bawaan bila tabel exercises di server masih kosong. */
    fun ensureSeeded() {
        if (loadExercises().isEmpty()) saveExercises(SeedData.exercises)
    }

    // ---------- Baca ----------

    fun loadUsers(): List<UserAccount> = load("users", this::userFromJson, this::userToJson) { listOf(it.id) }
    fun loadExercises(): List<Exercise> = load("exercises", this::exerciseFromJson, this::exerciseToJson) { listOf(it.id) }
    fun loadSessions(): List<WorkoutSession> = load("sessions", this::sessionFromJson, this::sessionToJson) { listOf(it.id) }
    fun loadSets(): List<WorkoutSet> = load("sets", this::setFromJson, this::setToJson) { listOf(it.id) }
    fun loadRecords(): List<PersonalRecord> = load("records", this::recordFromJson, this::recordToJson) { listOf(it.userId, it.exerciseId) }
    fun loadAllSettings(): List<AppSettings> = load("settings", this::settingsFromJson, this::settingsToJson) { listOf(it.id) }

    // ---------- Tulis ----------

    fun saveUsers(v: List<UserAccount>) = save("users", v, this::userToJson) { listOf(it.id) }
    fun saveExercises(v: List<Exercise>) = save("exercises", v, this::exerciseToJson) { listOf(it.id) }
    fun saveSessions(v: List<WorkoutSession>) = save("sessions", v, this::sessionToJson) { listOf(it.id) }
    fun saveSets(v: List<WorkoutSet>) = save("sets", v, this::setToJson) { listOf(it.id) }
    fun saveRecords(v: List<PersonalRecord>) = save("records", v, this::recordToJson) { listOf(it.userId, it.exerciseId) }
    fun saveAllSettings(v: List<AppSettings>) = save("settings", v, this::settingsToJson) { listOf(it.id) }

    // ---------- Pemetaan JSON <-> model (nama kunci = nama kolom di MySQL) ----------

    private fun userFromJson(j: JSONObject) = UserAccount(
        id = j.getString("id"), username = j.getString("username"), nama = j.getString("nama"),
        salt = j.getString("salt"), passwordHash = j.getString("password_hash"), dibuat = j.getString("dibuat")
    )

    private fun userToJson(u: UserAccount) = JSONObject()
        .put("id", u.id).put("username", u.username).put("nama", u.nama)
        .put("salt", u.salt).put("password_hash", u.passwordHash).put("dibuat", u.dibuat)

    private fun exerciseFromJson(j: JSONObject) = Exercise(
        id = j.getString("id"), nama = j.getString("nama"), otot = MuscleGroup.valueOf(j.getString("otot_utama")),
        satuan = j.getString("satuan"), custom = j.getInt("custom") == 1
    )

    private fun exerciseToJson(e: Exercise) = JSONObject()
        .put("id", e.id).put("nama", e.nama).put("otot_utama", e.otot.name)
        .put("satuan", e.satuan).put("custom", if (e.custom) 1 else 0)

    private fun sessionFromJson(j: JSONObject) = WorkoutSession(
        id = j.getString("id"), tanggal = j.getString("tanggal"), catatan = j.getString("catatan"),
        durasiMenit = j.getInt("durasi_menit"), userId = j.getString("user_id"), energi = j.getInt("energi")
    )

    private fun sessionToJson(s: WorkoutSession) = JSONObject()
        .put("id", s.id).put("tanggal", s.tanggal).put("catatan", s.catatan)
        .put("durasi_menit", s.durasiMenit).put("energi", s.energi).put("user_id", s.userId)

    private fun setFromJson(j: JSONObject) = WorkoutSet(
        id = j.getString("id"), sessionId = j.getString("session_id"), exerciseId = j.getString("exercise_id"),
        setKe = j.getInt("set_ke"), repetisi = j.getInt("repetisi"), beban = j.getDouble("beban")
    )

    private fun setToJson(s: WorkoutSet) = JSONObject()
        .put("id", s.id).put("session_id", s.sessionId).put("exercise_id", s.exerciseId)
        .put("set_ke", s.setKe).put("repetisi", s.repetisi).put("beban", s.beban)

    private fun recordFromJson(j: JSONObject) = PersonalRecord(
        exerciseId = j.getString("exercise_id"), rekorBeban = j.getDouble("rekor_beban"),
        est1RM = j.getDouble("est_1rm"), tanggal = j.getString("tanggal"), userId = j.getString("user_id")
    )

    private fun recordToJson(r: PersonalRecord) = JSONObject()
        .put("user_id", r.userId).put("exercise_id", r.exerciseId)
        .put("rekor_beban", r.rekorBeban).put("est_1rm", r.est1RM).put("tanggal", r.tanggal)

    private fun settingsFromJson(j: JSONObject) = AppSettings(
        id = j.getString("id"), targetSesiMingguan = j.getInt("target_sesi_mingguan"),
        kenaikanBeban = j.getDouble("kenaikan_beban"), targetRepetisi = j.getInt("target_repetisi"),
        tema = j.getString("tema"), musicApp = j.getString("music_app"),
        musicLabel = j.getString("music_label"), playlistUrl = j.getString("playlist_url")
    )

    private fun settingsToJson(s: AppSettings) = JSONObject()
        .put("id", s.id).put("target_sesi_mingguan", s.targetSesiMingguan).put("kenaikan_beban", s.kenaikanBeban)
        .put("target_repetisi", s.targetRepetisi).put("tema", s.tema).put("music_app", s.musicApp)
        .put("music_label", s.musicLabel).put("playlist_url", s.playlistUrl)

    companion object {
        /** Alamat bawaan untuk emulator (10.0.2.2 = laptop). Untuk HP, ganti di layar Server dengan IP laptop. */
        const val DEFAULT_URL = "http://10.0.2.2/loglatih/api/"
        const val DEFAULT_KEY = "loglatih-kunci-ganti-ini"
    }
}

package com.loglatih.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.loglatih.data.RemoteRepository
import com.loglatih.domain.Auth
import com.loglatih.domain.Logic
import com.loglatih.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Keadaan aplikasi. Data semua akun disimpan di daftar "all...", sedangkan
 * sessions/sets/records/settings di bawah adalah tampilan khusus akun yang sedang masuk.
 */
data class AppState(
    val users: List<UserAccount> = emptyList(),
    val currentUserId: String? = null,
    val exercises: List<Exercise> = emptyList(),
    val allSessions: List<WorkoutSession> = emptyList(),
    val allSets: List<WorkoutSet> = emptyList(),
    val allRecords: List<PersonalRecord> = emptyList(),
    val allSettings: List<AppSettings> = emptyList(),
    // keadaan sesi yang sedang berjalan
    val selectedIds: List<String> = emptyList(),
    val currentSessionId: String? = null,
    val activeIdx: Int = 0,
    val beban: Double = 20.0,
    val reps: Int = 8,
    val restSeconds: Int = 0,
    val restTotal: Int = 60,
    val energi: Int = 2,
    val recordMessage: String? = null,
    val authError: String? = null,
    val notice: String? = null,
    val busy: Boolean = false,
    val loaded: Boolean = false,
    // koneksi ke server (API di XAMPP)
    val serverError: String? = null,   // gagal memuat data awal: layar Server ditampilkan
    val syncError: String? = null,     // gagal menyimpan: banner kecil di atas layar
    val showServer: Boolean = false    // layar Server dibuka dari Pengaturan atau layar masuk
) {
    val currentUser: UserAccount? get() = users.firstOrNull { it.id == currentUserId }
    val sessions: List<WorkoutSession> get() = allSessions.filter { it.userId == currentUserId }
    val sets: List<WorkoutSet>
        get() {
            val ids = sessions.map { it.id }.toSet()
            return allSets.filter { it.sessionId in ids }
        }
    val records: List<PersonalRecord> get() = allRecords.filter { it.userId == currentUserId }
    val settings: AppSettings
        get() = allSettings.firstOrNull { it.id == currentUserId } ?: AppSettings(id = currentUserId ?: "default")
}

/** Satu ViewModel bersama untuk semua layar. Baca dan tulis data selalu berurutan di satu thread. */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RemoteRepository(app)
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    // Satu thread khusus data: penulisan file selalu berurutan sesuai pemanggilan.
    private val dataDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private var restJob: Job? = null
    private var sessionStart = 0L

    init {
        loadAll()
    }

    /** Ambil semua data dari server. Melempar exception bila server tidak bisa dihubungi. */
    private fun fetchAll(): AppState {
        repo.ensureSeeded()
        val users = repo.loadUsers()
        val current = repo.currentUserId()?.takeIf { id -> users.any { it.id == id } }
        return AppState(
            users = users,
            currentUserId = current,
            exercises = repo.loadExercises(),
            allSessions = repo.loadSessions(),
            allSets = repo.loadSets(),
            allRecords = repo.loadRecords(),
            allSettings = repo.loadAllSettings(),
            loaded = true
        )
    }

    private fun loadAll() {
        viewModelScope.launch(dataDispatcher) {
            try {
                _state.value = fetchAll()
            } catch (e: Exception) {
                _state.update { it.copy(loaded = true, serverError = e.message ?: "Tidak bisa terhubung ke server") }
            }
        }
    }

    /** Dipakai layar Server: coba muat ulang dengan alamat yang tersimpan. */
    fun retryLoad() {
        _state.update { it.copy(loaded = false, serverError = null, showServer = false) }
        loadAll()
    }

    fun serverUrl(): String = repo.baseUrl
    fun serverKey(): String = repo.apiKey
    fun showServerSettings(show: Boolean) = _state.update { it.copy(showServer = show) }

    /** Simpan alamat server dan kunci API, lalu muat ulang data dari server itu. */
    fun saveServer(url: String, key: String) {
        repo.baseUrl = url
        repo.apiKey = key
        retryLoad()
    }

    fun clearSyncError() = _state.update { it.copy(syncError = null) }

    // Semua penyimpanan ke server lewat sini: gagal jaringan tidak membuat aplikasi tertutup.
    private fun io(block: () -> Unit) {
        viewModelScope.launch(dataDispatcher) {
            try {
                block()
            } catch (e: Exception) {
                _state.update { it.copy(syncError = "Gagal menyimpan ke server: ${e.message}") }
            }
        }
    }

    // ---------- Akun ----------

    fun clearAuthError() = _state.update { it.copy(authError = null) }

    fun register(username: String, nama: String, password: String) {
        val u = username.trim().lowercase()
        val n = nama.trim()
        val error = when {
            !Auth.validUsername(u) -> "Username 3 sampai 20 karakter: huruf kecil, angka, atau _"
            n.isEmpty() -> "Nama tidak boleh kosong"
            !Auth.validPassword(password) -> "Password minimal 6 karakter"
            _state.value.users.any { it.username == u } -> "Username sudah dipakai"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(authError = error) }
            return
        }
        _state.update { it.copy(busy = true, authError = null) }
        viewModelScope.launch(dataDispatcher) {
            try {
                val salt = Auth.newSalt()
                val user = UserAccount(UUID.randomUUID().toString(), u, n, salt, Auth.hash(password, salt), LocalDate.now().toString())
                val s = _state.value
                val users = s.users + user
                val settings = s.allSettings + AppSettings(id = user.id)
                repo.saveUsers(users)
                repo.saveAllSettings(settings)
                repo.setCurrentUserId(user.id)
                _state.update {
                    it.copy(users = users, allSettings = settings, currentUserId = user.id, busy = false,
                        selectedIds = emptyList(), currentSessionId = null, activeIdx = 0)
                }
            } catch (e: Exception) {
                val msg = if (e.message?.contains("Duplicate", ignoreCase = true) == true) "Username sudah dipakai"
                else "Gagal membuat akun: ${e.message}"
                _state.update { it.copy(busy = false, authError = msg) }
            }
        }
    }

    fun login(username: String, password: String) {
        val u = username.trim().lowercase()
        if (u.isEmpty() || password.isEmpty()) {
            _state.update { it.copy(authError = "Username atau password salah") }
            return
        }
        _state.update { it.copy(busy = true, authError = null) }
        viewModelScope.launch(dataDispatcher) {
            // Muat ulang dari server dulu supaya akun yang dibuat di perangkat lain ikut terbaca.
            // Kalau server tidak terjangkau, pakai data yang sudah dimuat.
            val base = try { fetchAll() } catch (e: Exception) { _state.value }
            val user = base.users.firstOrNull { it.username == u }
            val ok = user != null && Auth.verify(password, user.salt, user.passwordHash)
            if (ok && user != null) repo.setCurrentUserId(user.id)
            _state.value = if (ok && user != null) {
                base.copy(currentUserId = user.id, busy = false, authError = null, selectedIds = emptyList(),
                    currentSessionId = null, activeIdx = 0)
            } else {
                base.copy(busy = false, authError = "Username atau password salah")
            }
        }
    }

    fun logout() {
        restJob?.cancel()
        repo.setCurrentUserId(null)
        _state.update {
            it.copy(currentUserId = null, selectedIds = emptyList(), currentSessionId = null, activeIdx = 0,
                restSeconds = 0, recordMessage = null, authError = null)
        }
    }

    fun updateNama(nama: String) {
        val n = nama.trim()
        val uid = _state.value.currentUserId ?: return
        if (n.isEmpty()) return
        val users = _state.value.users.map { if (it.id == uid) it.copy(nama = n) else it }
        _state.update { it.copy(users = users) }
        io { repo.saveUsers(users) }
    }

    fun clearNotice() = _state.update { it.copy(notice = null) }

    /** Ganti password: password lama diverifikasi, lalu dibuat salt dan hash baru. */
    fun changePassword(old: String, new: String) {
        val user = _state.value.currentUser ?: return
        if (!Auth.validPassword(new)) {
            _state.update { it.copy(authError = "Password baru minimal 6 karakter") }
            return
        }
        _state.update { it.copy(busy = true, authError = null) }
        viewModelScope.launch(dataDispatcher) {
            if (!Auth.verify(old, user.salt, user.passwordHash)) {
                _state.update { it.copy(busy = false, authError = "Password lama salah") }
                return@launch
            }
            try {
                val salt = Auth.newSalt()
                val updated = user.copy(salt = salt, passwordHash = Auth.hash(new, salt))
                val users = _state.value.users.map { if (it.id == user.id) updated else it }
                repo.saveUsers(users)
                _state.update { it.copy(users = users, busy = false, authError = null, notice = "Password diubah") }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, authError = "Gagal menyimpan ke server: ${e.message}") }
            }
        }
    }

    // ---------- Pemilihan gerakan ----------

    fun toggleSelect(id: String) = _state.update {
        it.copy(selectedIds = if (id in it.selectedIds) it.selectedIds - id else it.selectedIds + id)
    }

    fun addCustomExercise(nama: String, otot: MuscleGroup) {
        val name = nama.trim()
        if (name.isEmpty()) return
        val ex = Exercise(UUID.randomUUID().toString(), name, otot, if (otot == MuscleGroup.KARDIO) "km" else "kg", true)
        val list = _state.value.exercises + ex
        _state.update { it.copy(exercises = list) }
        io { repo.saveExercises(list) }
    }

    // ---------- Sesi latihan ----------

    fun beginSession() {
        val s = _state.value
        val uid = s.currentUserId ?: return
        if (s.selectedIds.isEmpty()) return
        if (s.currentSessionId != null) {
            // Sesi masih berjalan: lanjutkan di sesi yang sama dengan daftar gerakan terbaru.
            _state.update { it.copy(activeIdx = 0, recordMessage = null) }
            prefill(s.selectedIds[0], s.currentSessionId)
            return
        }
        val session = WorkoutSession(UUID.randomUUID().toString(), LocalDate.now().toString(), userId = uid, energi = s.energi)
        val sessions = s.allSessions + session
        sessionStart = System.currentTimeMillis()
        _state.update { it.copy(allSessions = sessions, currentSessionId = session.id, activeIdx = 0, recordMessage = null) }
        prefill(s.selectedIds[0], session.id)
        io { repo.saveSessions(sessions) }
    }

    /** Mulai sesi cepat dengan satu gerakan (dari kartu saran di Beranda). */
    fun startWith(exerciseId: String) {
        _state.update { it.copy(selectedIds = listOf(exerciseId)) }
        beginSession()
    }

    private fun prefill(exerciseId: String, sessionId: String?) {
        val s = _state.value
        val suggestion = Logic.suggestLoad(exerciseId, s.sessions, s.sets, s.settings, sessionId, s.energi)
        val lastBeban = s.sets.lastOrNull { it.exerciseId == exerciseId }?.beban
        _state.update {
            it.copy(beban = suggestion?.bebanSaran ?: lastBeban ?: 20.0, reps = it.settings.targetRepetisi)
        }
    }

    fun setEnergi(level: Int) {
        _state.update { it.copy(energi = level) }
        val s = _state.value
        val id = s.selectedIds.getOrNull(s.activeIdx)
        if (id != null && s.currentSessionId != null) prefill(id, s.currentSessionId)
    }

    fun setActive(idx: Int) {
        val s = _state.value
        val id = s.selectedIds.getOrNull(idx) ?: return
        _state.update { it.copy(activeIdx = idx, recordMessage = null) }
        prefill(id, s.currentSessionId)
    }

    fun changeBeban(delta: Double) = _state.update { it.copy(beban = (it.beban + delta).coerceAtLeast(0.0)) }
    fun changeReps(delta: Int) = _state.update { it.copy(reps = (it.reps + delta).coerceAtLeast(1)) }

    fun logSet() {
        val s = _state.value
        val uid = s.currentUserId ?: return
        val sid = s.currentSessionId ?: return
        val exId = s.selectedIds.getOrNull(s.activeIdx) ?: return
        val count = s.allSets.count { it.sessionId == sid && it.exerciseId == exId }
        val set = WorkoutSet(UUID.randomUUID().toString(), sid, exId, count + 1, s.reps, s.beban)
        val allSets = s.allSets + set

        val current = s.records.firstOrNull { it.exerciseId == exId }
        val result = Logic.checkRecord(set, current, LocalDate.now().toString(), uid)
        val allRecords = if (result != null) {
            s.allRecords.filter { !(it.userId == uid && it.exerciseId == exId) } + result.record
        } else s.allRecords
        val name = s.exercises.firstOrNull { it.id == exId }?.nama ?: ""
        val message = if (result?.isNewBest == true) {
            "Rekor baru di $name: estimasi 1RM ${Logic.kg(Math.round(set.est1RM * 10) / 10.0)} kg"
        } else null

        _state.update { it.copy(allSets = allSets, allRecords = allRecords, recordMessage = message) }
        startRest(s.restTotal)
        io {
            repo.saveSets(allSets)
            repo.saveRecords(allRecords)
        }
    }

    private fun startRest(seconds: Int) {
        restJob?.cancel()
        _state.update { st -> st.copy(restSeconds = seconds) }
        restJob = viewModelScope.launch {
            while (_state.value.restSeconds > 0) {
                delay(1000)
                _state.update { st -> st.copy(restSeconds = (st.restSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }

    fun addRest(sec: Int) = _state.update { it.copy(restSeconds = it.restSeconds + sec, restTotal = maxOf(it.restTotal, it.restSeconds + sec)) }

    fun skipRest() {
        restJob?.cancel()
        _state.update { it.copy(restSeconds = 0) }
    }

    fun finishSession() {
        val s = _state.value
        val sid = s.currentSessionId ?: return
        restJob?.cancel()
        val hasSets = s.allSets.any { it.sessionId == sid }
        val minutes = ((System.currentTimeMillis() - sessionStart) / 60000).toInt().coerceAtLeast(1)
        // Sesi tanpa set dibuang agar riwayat tidak berisi sesi kosong.
        val sessions = if (hasSets) s.allSessions.map { if (it.id == sid) it.copy(durasiMenit = minutes) else it }
        else s.allSessions.filter { it.id != sid }
        _state.update {
            it.copy(allSessions = sessions, currentSessionId = null, selectedIds = emptyList(), activeIdx = 0,
                restSeconds = 0, recordMessage = null)
        }
        io { repo.saveSessions(sessions) }
    }

    // ---------- Hapus set, data contoh, dan reset ----------

    /** Hapus satu set, nomor set di gerakan yang sama dirapikan, rekor akun ini disusun ulang. */
    fun deleteSet(id: String) {
        val s = _state.value
        val uid = s.currentUserId ?: return
        val target = s.allSets.firstOrNull { it.id == id } ?: return
        var n = 0
        val allSets = s.allSets.filter { it.id != id }.map {
            if (it.sessionId == target.sessionId && it.exerciseId == target.exerciseId) { n++; it.copy(setKe = n) } else it
        }
        val allRecords = rebuildMyRecords(uid, s.allSessions, allSets, s.allRecords)
        _state.update { it.copy(allSets = allSets, allRecords = allRecords, recordMessage = null) }
        io {
            repo.saveSets(allSets)
            repo.saveRecords(allRecords)
        }
    }

    private fun rebuildMyRecords(
        uid: String, allSessions: List<WorkoutSession>, allSets: List<WorkoutSet>, allRecords: List<PersonalRecord>
    ): List<PersonalRecord> {
        val mySessions = allSessions.filter { it.userId == uid }
        val ids = mySessions.map { it.id }.toSet()
        val mine = Logic.rebuildRecords(mySessions, allSets.filter { it.sessionId in ids }, uid)
        return allRecords.filter { it.userId != uid } + mine
    }

    /**
     * Isi data contoh (6 minggu, 3 gerakan) untuk akun ini supaya grafik, rekor, level, dan plateau
     * langsung terlihat saat demo. Bisa dihapus dengan Reset data saya.
     */
    fun loadDemoData() {
        val s = _state.value
        val uid = s.currentUserId ?: return
        val today = LocalDate.now()
        val prefix = "demo_${uid.take(8)}_"
        // gerakan: ex_01 Bench Press, ex_16 Squat, ex_05 Deadlift (deadlift sengaja stagnan)
        val plan = listOf(
            Triple("ex_01", listOf(40, 33, 26, 19, 12, 5), listOf(55.0, 57.5, 60.0, 60.0, 62.5, 65.0)),
            Triple("ex_16", listOf(38, 31, 24, 17, 10, 3), listOf(80.0, 85.0, 90.0, 95.0, 95.0, 100.0)),
            Triple("ex_05", listOf(45, 38, 31, 24, 10), listOf(90.0, 100.0, 95.0, 95.0, 95.0))
        )
        val byDay = java.util.TreeMap<Int, MutableList<Triple<String, Double, Int>>>(compareByDescending<Int> { it })
        plan.forEach { (ex, days, loads) ->
            days.forEachIndexed { i, d -> byDay.getOrPut(d) { mutableListOf() }.add(Triple(ex, loads[i], if (ex == "ex_05") 5 else 8)) }
        }
        val demoSessions = mutableListOf<WorkoutSession>()
        val demoSets = mutableListOf<WorkoutSet>()
        byDay.forEach { (daysAgo, items) ->
            val date = today.minusDays(daysAgo.toLong()).toString()
            val sid = "$prefix$date"
            demoSessions += WorkoutSession(sid, date, "", 50 + items.size * 5, uid, 2)
            items.forEach { (ex, beban, reps) ->
                for (k in 1..3) demoSets += WorkoutSet("${sid}_${ex}_$k", sid, ex, k, if (k == 3) reps - 1 else reps, beban)
            }
        }
        val allSessions = s.allSessions.filter { !it.id.startsWith(prefix) } + demoSessions
        val allSets = s.allSets.filter { !it.sessionId.startsWith(prefix) } + demoSets
        val allRecords = rebuildMyRecords(uid, allSessions, allSets, s.allRecords)
        _state.update { it.copy(allSessions = allSessions, allSets = allSets, allRecords = allRecords) }
        io {
            repo.saveSessions(allSessions)
            repo.saveSets(allSets)
            repo.saveRecords(allRecords)
        }
    }

    /** Hapus semua sesi, set, dan rekor milik akun ini. Akun dan pengaturan tetap ada. */
    fun resetMyData() {
        val s = _state.value
        val uid = s.currentUserId ?: return
        restJob?.cancel()
        val myIds = s.sessions.map { it.id }.toSet()
        val allSessions = s.allSessions.filter { it.userId != uid }
        val allSets = s.allSets.filter { it.sessionId !in myIds }
        val allRecords = s.allRecords.filter { it.userId != uid }
        _state.update {
            it.copy(allSessions = allSessions, allSets = allSets, allRecords = allRecords, currentSessionId = null,
                selectedIds = emptyList(), activeIdx = 0, restSeconds = 0, recordMessage = null)
        }
        io {
            repo.saveSessions(allSessions)
            repo.saveSets(allSets)
            repo.saveRecords(allRecords)
        }
    }

    // ---------- Pengaturan ----------

    fun updateSettings(settings: AppSettings) {
        val uid = _state.value.currentUserId ?: return
        val fixed = settings.copy(id = uid)
        val all = _state.value.allSettings.filter { it.id != uid } + fixed
        _state.update { it.copy(allSettings = all) }
        io { repo.saveAllSettings(all) }
    }
}

package com.loglatih.domain

import com.loglatih.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private val settings = AppSettings(targetRepetisi = 8, kenaikanBeban = 2.5)

    private fun set(id: String, sid: String, rep: Int, beban: Double, ex: String = "ex_01") =
        WorkoutSet(id, sid, ex, 1, rep, beban)

    @Test fun piringan_62koma5_adalah20Dan1koma25() {
        val (plates, leftover) = Logic.platesPerSide(62.5)
        assertEquals(listOf(20.0 to 1, 1.25 to 1), plates)
        assertEquals(0.0, leftover, 0.0001)
    }

    @Test fun piringan_hanyaBatang_kosong() {
        assertTrue(Logic.platesPerSide(20.0).first.isEmpty())
    }

    @Test fun saran_semuaSetTercapai_bebanNaik() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"))
        val sets = listOf(set("a", "s1", 8, 60.0), set("b", "s1", 8, 60.0))
        assertEquals(62.5, Logic.suggestLoad("ex_01", sessions, sets, settings)!!.bebanSaran, 0.0001)
    }

    @Test fun saran_gagalTarget_bebanTetap() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"))
        val sets = listOf(set("a", "s1", 8, 60.0), set("b", "s1", 6, 60.0))
        assertEquals(60.0, Logic.suggestLoad("ex_01", sessions, sets, settings)!!.bebanSaran, 0.0001)
    }

    @Test fun saran_gagalDuaSesi_bebanTurun() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"), WorkoutSession("s2", "2026-11-08"))
        val sets = listOf(set("a", "s1", 6, 60.0), set("b", "s2", 6, 60.0))
        assertEquals(57.5, Logic.suggestLoad("ex_01", sessions, sets, settings)!!.bebanSaran, 0.0001)
    }

    @Test fun saran_gerakanBaru_null() {
        assertNull(Logic.suggestLoad("ex_01", emptyList(), emptyList(), settings))
    }

    @Test fun rekor_pertamaBukanRekorBaru_lalu_naikJadiRekorBaru() {
        val first = Logic.checkRecord(set("a", "s1", 8, 60.0), null, "2026-11-01")!!
        assertFalse(first.isNewBest)
        val higher = Logic.checkRecord(set("b", "s2", 8, 65.0), first.record, "2026-11-08")!!
        assertTrue(higher.isNewBest)
        assertNull(Logic.checkRecord(set("c", "s3", 8, 55.0), higher.record, "2026-11-15"))
    }

    @Test fun plateau_rekorTidakNaik4Minggu() {
        val sessions = listOf(WorkoutSession("s1", "2026-09-01"), WorkoutSession("s2", "2026-11-10"))
        val sets = listOf(set("a", "s1", 8, 80.0), set("b", "s2", 8, 70.0))
        assertNotNull(Logic.plateau("ex_01", sessions, sets, LocalDate.parse("2026-11-22")))
    }

    @Test fun plateau_rekorBaruSaatIni_null() {
        val sessions = listOf(WorkoutSession("s1", "2026-10-01"), WorkoutSession("s2", "2026-11-20"))
        val sets = listOf(set("a", "s1", 8, 60.0), set("b", "s2", 8, 70.0))
        assertNull(Logic.plateau("ex_01", sessions, sets, LocalDate.parse("2026-11-22")))
    }

    @Test fun format_kg() {
        assertEquals("62,5", Logic.kg(62.5))
        assertEquals("60", Logic.kg(60.0))
    }

    @Test fun rebuildRecords_ambilSetTerbaikPerGerakan() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"), WorkoutSession("s2", "2026-11-08"))
        val sets = listOf(set("a", "s1", 8, 60.0), set("b", "s2", 8, 65.0), set("c", "s2", 8, 40.0, "ex_02"))
        val records = Logic.rebuildRecords(sessions, sets)
        assertEquals(2, records.size)
        val bench = records.first { it.exerciseId == "ex_01" }
        assertEquals(65.0, bench.rekorBeban, 0.0001)
        assertEquals("2026-11-08", bench.tanggal)
    }
}

class LogicV2Test {
    @Test fun pemanasan_menujuBeban100() {
        assertEquals(listOf(20.0 to 10, 50.0 to 8, 70.0 to 5, 85.0 to 3), Logic.warmup(100.0))
    }

    @Test fun pemanasan_bebanRingan_kosong() {
        assertTrue(Logic.warmup(30.0).isEmpty())
    }

    @Test fun saran_energiRendah_dikurangi() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"))
        val sets = listOf(WorkoutSet("a", "s1", "ex_01", 1, 8, 60.0), WorkoutSet("b", "s1", "ex_01", 2, 8, 60.0))
        val normal = Logic.suggestLoad("ex_01", sessions, sets, AppSettings(), null, 2)!!.bebanSaran
        val lelah = Logic.suggestLoad("ex_01", sessions, sets, AppSettings(), null, 1)!!.bebanSaran
        assertTrue(lelah < normal)
    }
}

class AuthTest {
    @Test fun hash_samaUntukInputSama_dan_verifyBenar() {
        val salt = Auth.newSalt()
        val h = Auth.hash("rahasia1", salt)
        assertEquals(h, Auth.hash("rahasia1", salt))
        assertTrue(Auth.verify("rahasia1", salt, h))
        assertFalse(Auth.verify("salah", salt, h))
    }

    @Test fun saltBerbeda_hashBerbeda() {
        assertNotEquals(Auth.hash("rahasia1", Auth.newSalt()), Auth.hash("rahasia1", Auth.newSalt()))
    }

    @Test fun validasi() {
        assertTrue(Auth.validUsername("anggi_01"))
        assertFalse(Auth.validUsername("Ab"))
        assertFalse(Auth.validUsername("a b c"))
        assertTrue(Auth.validPassword("123456"))
        assertFalse(Auth.validPassword("123"))
    }
}

class GamificationTest {
    @Test fun level_naikDenganXp() {
        assertEquals(1, Gamification.level(0).level)
        assertEquals(2, Gamification.level(100).level)
        assertEquals(3, Gamification.level(400).level)
        assertEquals("Pemula", Gamification.level(50).title)
    }

    @Test fun xp_dariSesiSetVolumeRekor() {
        val sessions = listOf(WorkoutSession("s1", "2026-11-01"))
        val sets = listOf(WorkoutSet("a", "s1", "ex_01", 1, 10, 100.0))  // volume 1000
        val records = listOf(PersonalRecord("ex_01", 100.0, 133.3, "2026-11-01"))
        // 20 (sesi) + 10 (set) + 10 (volume 1000/100) + 50 (rekor)
        assertEquals(90, Gamification.xp(sessions, sets, records))
    }
}

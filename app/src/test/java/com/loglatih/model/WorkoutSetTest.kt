package com.loglatih.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutSetTest {
    private fun set(rep: Int, beban: Double) =
        WorkoutSet("s1", "se1", "ex_01", 1, rep, beban)

    @Test fun volume_adalahRepetisiKaliBeban() {
        assertEquals(500.0, set(8, 62.5).volume, 0.001)
    }

    @Test fun est1RM_memakaiRumusEpley() {
        // 62,5 x (1 + 8/30) = 79,1667
        assertEquals(79.1667, set(8, 62.5).est1RM, 0.001)
    }

    @Test fun est1RM_satuRepetisiHampirSamaDenganBeban() {
        assertEquals(103.3333, set(1, 100.0).est1RM, 0.001)
    }
}

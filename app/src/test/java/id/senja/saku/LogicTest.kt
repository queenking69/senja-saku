package id.senja.saku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun targetReached() {
        val p = Logic.evaluate(2.0, 1_200_000.0, 3.0, 1_100_000.0)
        assertEquals(Logic.Verdict.TARGET_TERCAPAI, p.verdict)
        assertEquals(2_400_000.0, p.valueIdr, 0.01)
    }
    @Test fun nearTarget() {
        val p = Logic.evaluate(1.0, 1_050_000.0, 1.0, 1_100_000.0)
        assertEquals(Logic.Verdict.DEKAT, p.verdict)
    }
    @Test fun farFromTarget() {
        val p = Logic.evaluate(1.0, 1_000_000.0, 1.0, 1_500_000.0)
        assertEquals(Logic.Verdict.MASIH_JAUH, p.verdict)
        assertEquals(50.0, p.distancePct, 0.01)
    }
    @Test fun sharpDropWinsOverTarget() {
        val p = Logic.evaluate(1.0, 1_200_000.0, -12.0, 1_100_000.0)
        assertEquals(Logic.Verdict.TURUN_TAJAM, p.verdict)
    }
    @Test fun invalidDataAbstains() {
        assertEquals(Logic.Verdict.DATA_KURANG, Logic.evaluate(1.0, 0.0, 0.0, 1_000_000.0).verdict)
        assertEquals(Logic.Verdict.DATA_KURANG, Logic.evaluate(1.0, 1_000_000.0, 0.0, 0.0).verdict)
    }
    @Test fun emptyPocketStillValued() {
        val p = Logic.evaluate(0.0, 1_047_544.0, 2.0, 1_300_000.0)
        assertEquals(0.0, p.valueIdr, 0.01)
        assertTrue(p.distancePct > 20.0)
    }
    @Test fun solNeeded() {
        assertEquals(2.0, Logic.solNeededFor(2_000_000.0, 1_000_000.0), 0.0001)
        assertEquals(0.0, Logic.solNeededFor(2_000_000.0, 0.0), 0.0001)
    }
    @Test fun delta() {
        assertEquals(10.0, Logic.deltaSinceLast(110.0, 100.0)!!, 0.001)
        assertNull(Logic.deltaSinceLast(110.0, 0.0))
    }
    @Test fun formatting() {
        assertEquals("Rp1.047.544", Logic.fmtIdr(1_047_544.0))
        assertEquals("Rp0", Logic.fmtIdr(0.0))
        assertEquals("+3.50%", Logic.fmtPct(3.5))
        assertEquals("-8.00%", Logic.fmtPct(-8.0))
    }
}

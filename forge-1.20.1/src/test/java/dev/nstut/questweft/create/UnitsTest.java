package dev.nstut.questweft.create;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UnitsTest {
    @Test void neverRoundUpToAQuestThreshold() {
        assertEquals(127, Units.whole(127.999));
        assertEquals(128, Units.whole(128));
        assertEquals(0, Units.whole(0));
    }

    @Test void unavailableSnapshotsDoNotBecomeZero() {
        assertEquals(-1, Units.whole(Double.NaN));
        assertEquals(-1, Units.whole(Double.POSITIVE_INFINITY));
        assertEquals(-1, Units.whole(-1));
        assertEquals(-1, Units.whole(0x1p63));
        assertEquals(-1, Units.utilization(1, 0));
        assertEquals(-1, Units.utilization(1, Double.POSITIVE_INFINITY));
    }

    @Test void overloadRemainsVisible() {
        assertEquals(150, Units.utilization(1536, 1024));
        assertEquals(33, Units.utilization(1, 3));
        assertEquals(100, Units.utilization(4096, 4096));
    }

    @Test void weakestBoilerConstraintDeterminesLevel() {
        assertEquals(9, Units.boiler(9, 18, 12));
        assertEquals(8, Units.boiler(10, 8, 17));
        assertEquals(2, Units.boiler(16, 18, 2));
        assertEquals(0, Units.boiler(18, 0, 18));
    }
}

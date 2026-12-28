package dev.nstut.questweft.create;

import org.junit.Test;
import static org.junit.Assert.*;

public class NetworksTest {
    @Test public void sharedIdentityExpiresOnSplitOrMissingGeneration() {
        Networks.Watch left = new Networks.Watch(), right = new Networks.Watch();
        assertNull(left.request(100));
        left.snapshot = right.snapshot = new Networks.Snapshot(101, 128, 160, false, true, 2);
        assertSame(left.request(101), right.request(101));
        assertEquals(1, left.snapshot.overloaded);
        assertEquals(125, left.snapshot.utilization);
        assertEquals(0, left.snapshot.spare);
        left.snapshot = new Networks.Snapshot(102, 128, 24, false, false, 1);
        assertNull(right.request(102));
        assertEquals(104, left.request(102).spare);
        assertEquals(18, left.snapshot.utilization);
        assertEquals(1, left.snapshot.members);
        assertTrue(left.active(142));
        assertFalse(left.active(143));
        assertFalse(left.active(100));
    }

    @Test public void infiniteSupplyDoesNotImplyFiniteCapacityOrPercentage() {
        Networks.Snapshot state = new Networks.Snapshot(5, 10, 20, true, false, 3);
        assertEquals(-1, state.capacity);
        assertEquals(-1, state.spare);
        assertEquals(-1, state.utilization);
        assertEquals(20, state.stress);
        assertEquals(0, state.overloaded);
    }
}

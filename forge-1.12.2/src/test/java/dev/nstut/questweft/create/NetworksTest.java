package dev.nstut.questweft.create;

import org.junit.Test;
import static org.junit.Assert.*;

public class NetworksTest {
    private static java.util.Map<Object, Boolean> group(Object... members) {
        java.util.Map<Object, Boolean> map = new java.util.IdentityHashMap<>();
        for (Object member : members) map.put(member, false);
        return map;
    }

    @Test public void playerTickBeforeTileUpdatePreservesContinuousIdentity() {
        Object generator = new Object(), fan = new Object();
        Networks.Watch watch = new Networks.Watch();
        watch.snapshot = new Networks.Snapshot(10, 128, 48, false, false, group(generator, fan), null);
        Object stable = watch.snapshot.identity;
        for (int tick = 11; tick <= 611; tick++) {
            assertSame(stable, watch.request(tick).identity);
            watch.snapshot = new Networks.Snapshot(tick, 128, tick % 64, false, false,
                    group(fan, generator), watch.snapshot);
            assertSame(stable, watch.request(tick).identity);
        }
        assertNull(watch.request(613));
        assertNull(watch.request(610));
        assertNotSame(stable, new Networks.Snapshot(613, 128, 48, false, false, group(generator, fan), watch.snapshot).identity);
        assertNotSame(stable, new Networks.Snapshot(612, 128, 48, false, false, group(generator, new Object()), watch.snapshot).identity);
        assertNotSame(stable, new Networks.Snapshot(612, 128, 48, false, false, group(generator, fan, new Object()), watch.snapshot).identity);
    }

    @Test public void sharedIdentityExpiresOnSplitOrMissingGeneration() {
        Networks.Watch left = new Networks.Watch(), right = new Networks.Watch();
        assertNull(left.request(100));
        left.snapshot = right.snapshot = new Networks.Snapshot(101, 128, 160, false, true, group(left, right), null);
        assertSame(left.request(101), right.request(101));
        assertEquals(1, left.snapshot.overloaded);
        assertEquals(125, left.snapshot.utilization);
        assertEquals(0, left.snapshot.spare);
        left.snapshot = new Networks.Snapshot(102, 128, 24, false, false, group(left), left.snapshot);
        assertNotSame(left.snapshot.identity, right.snapshot.identity);
        assertNull(right.request(103));
        assertEquals(104, left.request(102).spare);
        assertEquals(18, left.snapshot.utilization);
        assertEquals(1, left.snapshot.members);
        assertTrue(left.active(142));
        assertFalse(left.active(143));
        assertFalse(left.active(100));
    }

    @Test public void infiniteSupplyDoesNotImplyFiniteCapacityOrPercentage() {
        Networks.Snapshot state = new Networks.Snapshot(5, 10, 20, true, false, group(1, 2, 3), null);
        assertEquals(-1, state.capacity);
        assertEquals(-1, state.spare);
        assertEquals(-1, state.utilization);
        assertEquals(20, state.stress);
        assertEquals(0, state.overloaded);
    }
}

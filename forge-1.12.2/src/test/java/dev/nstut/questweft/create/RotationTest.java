package dev.nstut.questweft.create;

import org.junit.Test;
import static org.junit.Assert.*;

public class RotationTest {
    @Test public void directionDoesNotChangeMagnitude() {
        assertEquals(64, Rotation.rpm(-64, -1));
        assertEquals(64, Rotation.rpm(-64, 0));
        assertEquals(0, Rotation.rpm(-64, 1));
        assertEquals(0, Rotation.rpm(64, -1));
        assertEquals(0, Rotation.rpm(0, 0));
    }

    @Test public void checksWaterWheelAndFurnaceEngineRatings() {
        assertEquals(256, Rotation.stress(8, 32));
        assertEquals(16384, Rotation.stress(-64, 256));
        assertEquals(1, Rotation.stress(0.25F, 6));
        assertEquals(-1, Rotation.stress(Float.NaN, 6));
        assertEquals(-1, Rotation.stress(Float.MAX_VALUE, 6));
    }
}

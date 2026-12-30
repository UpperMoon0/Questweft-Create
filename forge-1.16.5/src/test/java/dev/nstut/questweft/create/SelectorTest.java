package dev.nstut.questweft.create;

import com.simibubi.create.content.contraptions.components.flywheel.FlywheelBlock;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.ClockworkBearingBlock;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingBlock;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.WindmillBearingBlock;
import com.simibubi.create.content.contraptions.components.waterwheel.WaterWheelBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SelectorTest {
    @Test void machineFiltersMatchReadableTileFamilies() {
        for (String id : new String[]{"bearing","moving_blocks"}) {
            assertTrue(ProviderRules.supports(id,MechanicalBearingBlock.class));
            assertTrue(ProviderRules.supports(id,WindmillBearingBlock.class));
            assertFalse(ProviderRules.supports(id,ClockworkBearingBlock.class));
        }
        assertTrue(ProviderRules.supports("windmill",WindmillBearingBlock.class));
        assertFalse(ProviderRules.supports("windmill",MechanicalBearingBlock.class));
        assertTrue(ProviderRules.supports("flywheel",FlywheelBlock.class));
        assertFalse(ProviderRules.supports("flywheel",WaterWheelBlock.class));
        assertTrue(ProviderRules.supports("water_wheel",WaterWheelBlock.class));
        assertFalse(ProviderRules.supports("water_wheel",FlywheelBlock.class));
    }
}

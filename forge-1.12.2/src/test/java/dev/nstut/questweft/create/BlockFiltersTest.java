package dev.nstut.questweft.create;

import com.melonstudios.createlegacy.block.BlockBlazeBurner;
import com.melonstudios.createlegacy.block.BlockBlazeBurnerDeco;
import com.melonstudios.createlegacy.block.kinetic.*;
import net.minecraft.block.BlockStone;
import org.junit.Test;
import static org.junit.Assert.*;

public class BlockFiltersTest {
    @Test public void kineticTargetsMustHaveKineticTiles() {
        for (String id : new String[]{"rpm", "positive_rpm", "negative_rpm", "turning", "stress", "members"}) {
            assertFalse(BlockFilters.accepts(id, BlockStone.class));
            assertFalse(BlockFilters.accepts(id, BlockDepot.class));
            assertTrue(BlockFilters.accepts(id, BlockPress.class));
        }
    }

    @Test public void specializedTargetsFollowTheActualReader() {
        assertTrue(BlockFilters.accepts("generator_rpm", BlockHandCrank.class));
        assertTrue(BlockFilters.accepts("generated_su", BlockFan.class));
        assertFalse(BlockFilters.accepts("generated_su", BlockPress.class));
        assertTrue(BlockFilters.accepts("water_wheel", BlockWaterWheel.class));
        assertTrue(BlockFilters.accepts("flywheel", BlockFurnaceEngine.class));
        assertTrue(BlockFilters.accepts("bearing", BlockBearing.class));
        assertFalse(BlockFilters.accepts("press_motion", BlockBearing.class));
        assertTrue(BlockFilters.accepts("burner_ticks", BlockBlazeBurner.class));
        assertFalse(BlockFilters.accepts("burner_ticks", BlockBlazeBurnerDeco.class));
    }
}

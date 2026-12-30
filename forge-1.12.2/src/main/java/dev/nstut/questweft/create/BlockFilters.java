package dev.nstut.questweft.create;

import com.melonstudios.createlegacy.block.BlockBlazeBurner;
import com.melonstudios.createlegacy.block.kinetic.*;
import dev.nstut.questweft.api.Objective;

/** Validate without constructing tiles or asking a world for a network. */
final class BlockFilters {
    private BlockFilters() {}

    static void register(String name) {
        Objective.blockFilter(LegacyMetrics.ID + ":" + name, block -> accepts(name, block.getClass()),
                "Choose a compatible Create block for " + name.replace('_', ' '));
    }

    static boolean accepts(String name, Class<?> type) {
        switch (name) {
            case "burner_ticks": return BlockBlazeBurner.class.isAssignableFrom(type);
            case "water_wheel": return BlockWaterWheel.class.isAssignableFrom(type);
            case "flywheel": return BlockFurnaceEngine.class.isAssignableFrom(type);
            case "bearing": return AbstractBlockBearing.class.isAssignableFrom(type);
            case "press_motion": return BlockPress.class.isAssignableFrom(type);
            case "generator_rpm":
            case "generated_su":
                return BlockWaterWheel.class.isAssignableFrom(type) || BlockFurnaceEngine.class.isAssignableFrom(type)
                        || BlockFan.class.isAssignableFrom(type) || BlockHandCrank.class.isAssignableFrom(type);
            default:
                // In 0.2.0a the depot extends the kinetic block base but its tile does not.
                return AbstractBlockKinetic.class.isAssignableFrom(type) && !BlockDepot.class.isAssignableFrom(type);
        }
    }
}

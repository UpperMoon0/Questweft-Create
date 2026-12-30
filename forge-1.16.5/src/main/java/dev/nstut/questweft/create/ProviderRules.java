package dev.nstut.questweft.create;

import com.simibubi.create.content.contraptions.components.flywheel.FlywheelBlock;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingBlock;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.WindmillBearingBlock;
import com.simibubi.create.content.contraptions.components.waterwheel.WaterWheelBlock;
import dev.nstut.questweft.api.EditorRules;
import net.minecraftforge.registries.ForgeRegistries;

final class ProviderRules {
    private ProviderRules() {}

    static void register() {
        EditorRules.flag("questweft_create:turning");
        EditorRules.flag("questweft_create:flywheel");
        EditorRules.flag("questweft_create:overstressed");
        EditorRules.flag("questweft_create:bearing");
        EditorRules.flag("questweft_create:windmill");
        EditorRules.flag("questweft_create:water_wheel");
        for (String metric : new String[]{"rpm", "positive_rpm", "negative_rpm", "generator_rpm",
                "loaded_members", "loaded_sources", "turning", "generated_su", "consumed_su", "overstressed",
                "members", "capacity", "stress", "spare_capacity", "utilization"})
            EditorRules.register("questweft_create:" + metric, EditorRules.Kind.BLOCK, true, false,
                    "questweft.editor.kinetic", id -> ForgeRegistries.BLOCKS.getValue(id) instanceof
                            com.simibubi.create.content.contraptions.base.IRotate);
        for (String metric : new String[]{"flywheel", "bearing", "moving_blocks", "water_wheel", "windmill"})
            EditorRules.register("questweft_create:" + metric, EditorRules.Kind.BLOCK, true, false,
                    "questweft.editor.kinetic", id -> {
                        net.minecraft.block.Block block = ForgeRegistries.BLOCKS.getValue(id);
                        return block != null && supports(metric, block.getClass());
                    });
    }

    static boolean supports(String metric, Class<?> block) {
        switch (metric) {
            case "flywheel": return FlywheelBlock.class.isAssignableFrom(block);
            case "water_wheel": return WaterWheelBlock.class.isAssignableFrom(block);
            case "windmill": return WindmillBearingBlock.class.isAssignableFrom(block);
            case "bearing":
            case "moving_blocks":
                // WindmillBearingTileEntity extends MechanicalBearingTileEntity, but their blocks are siblings.
                return MechanicalBearingBlock.class.isAssignableFrom(block) || WindmillBearingBlock.class.isAssignableFrom(block);
            default: return false;
        }
    }
}

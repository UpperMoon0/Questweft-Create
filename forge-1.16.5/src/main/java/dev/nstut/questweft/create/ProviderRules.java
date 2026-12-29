package dev.nstut.questweft.create;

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
                "loaded_members", "loaded_sources", "flywheel"})
            EditorRules.register("questweft_create:" + metric, EditorRules.Kind.BLOCK, true, false,
                    "questweft.editor.kinetic", id -> ForgeRegistries.BLOCKS.getValue(id) instanceof
                            com.simibubi.create.content.contraptions.base.IRotate);
    }
}

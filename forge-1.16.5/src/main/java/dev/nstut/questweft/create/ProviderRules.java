package dev.nstut.questweft.create;

import dev.nstut.questweft.api.EditorRules;
import net.minecraftforge.registries.ForgeRegistries;

final class ProviderRules {
    private ProviderRules() {}

    static void register() {
        for (String metric : new String[]{"rpm", "positive_rpm", "negative_rpm", "generator_rpm"})
            EditorRules.register("questweft_create:" + metric, EditorRules.Kind.BLOCK, true, false,
                    "questweft.editor.kinetic", id -> ForgeRegistries.BLOCKS.getValue(id) instanceof
                            com.simibubi.create.content.contraptions.base.IRotate);
    }
}

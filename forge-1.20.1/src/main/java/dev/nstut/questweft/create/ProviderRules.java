package dev.nstut.questweft.create;

import dev.nstut.questweft.api.EditorRules;
import net.minecraft.core.registries.BuiltInRegistries;

final class ProviderRules {
    private ProviderRules() {}

    static void register() {
        EditorRules.flag("questweft_create:turning");
        EditorRules.flag("questweft_create:overstressed");
        EditorRules.flag("questweft_create:bearing");
        EditorRules.flag("questweft_create:windmill");
        EditorRules.flag("questweft_create:water_wheel");
        EditorRules.register("questweft_create:rpm", EditorRules.Kind.BLOCK, true, false,
                "questweft.editor.kinetic", id -> BuiltInRegistries.BLOCK.get(id) instanceof
                        com.simibubi.create.foundation.block.IBE<?> block
                        && com.simibubi.create.content.kinetics.base.KineticBlockEntity.class.isAssignableFrom(block.getBlockEntityClass()));
    }
}

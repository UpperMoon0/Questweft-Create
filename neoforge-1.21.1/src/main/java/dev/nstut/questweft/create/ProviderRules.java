package dev.nstut.questweft.create;

import dev.nstut.questweft.api.EditorRules;
import net.minecraft.core.registries.BuiltInRegistries;

final class ProviderRules {
    private ProviderRules() {}

    static void register() {
        EditorRules.register("questweft_create:rpm", EditorRules.Kind.BLOCK, true, false,
                "questweft.editor.kinetic", id -> BuiltInRegistries.BLOCK.get(id) instanceof
                        com.simibubi.create.foundation.block.IBE<?> block
                        && com.simibubi.create.content.kinetics.base.KineticBlockEntity.class.isAssignableFrom(block.getBlockEntityClass()));
    }
}

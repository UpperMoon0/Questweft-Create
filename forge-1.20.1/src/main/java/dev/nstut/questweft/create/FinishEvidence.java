package dev.nstut.questweft.create;

import dev.nstut.questweft.api.Processing;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Match the actual returned stack by identity. A recipe probe alone cannot grant progress. */
public final class FinishEvidence {
    private static final ThreadLocal<Rolls<ItemStack, ResourceLocation>> RECENT =
            ThreadLocal.withInitial(Rolls::new);

    public static void rolled(ItemStack result, ResourceLocation parent) {
        RECENT.get().remember(result, parent);
    }

    public static void committed(BlockEntity source, String machineTask, ResourceLocation recipe,
                                 ItemStack input, ItemStack result) {
        // One physical commit can report two task types. Preserve the pre-commit quest locks for both.
        Object operation = new Object();
        ResourceLocation parent = result.isEmpty() ? null : RECENT.get().consume(result);
        if (parent != null)
            Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, result);
        Processing.record(source, machineTask, operation, recipe, input, result);
    }
}

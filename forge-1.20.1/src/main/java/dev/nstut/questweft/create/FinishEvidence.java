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

    public static void committed(BlockEntity source, ItemStack input, ItemStack result) {
        if (result.isEmpty()) return;
        ResourceLocation parent = RECENT.get().consume(result);
        if (parent != null)
            Processing.record(source, "questweft_create:sequenced_assembly", new Object(), parent, input, result);
    }
}

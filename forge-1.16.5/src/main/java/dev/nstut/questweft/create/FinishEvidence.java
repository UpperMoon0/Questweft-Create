package dev.nstut.questweft.create;

import dev.nstut.questweft.api.Processing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

/** Match the actual returned stack by identity. A recipe probe alone cannot grant progress. */
public final class FinishEvidence {
    private static final ThreadLocal<Rolls<ItemStack, ResourceLocation>> RECENT =
            ThreadLocal.withInitial(Rolls::new);

    public static void rolled(ItemStack result, ResourceLocation parent) {
        RECENT.get().remember(result, parent);
    }

    public static void committed(TileEntity source, String machineTask, ResourceLocation recipe,
                                 ItemStack input, ItemStack result) {
        committed(source, machineTask, recipe, input, result, new Object());
    }

    public static void committed(TileEntity source, String machineTask, ResourceLocation recipe,
                                 ItemStack input, ItemStack result, Object operation) {
        // One physical commit can report two task types. Preserve the pre-commit quest locks for both.
        ResourceLocation parent = result.isEmpty() ? null : RECENT.get().consume(result);
        if (parent != null)
            Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, result);
        Processing.record(source, machineTask, operation, recipe, input, result);
        if (parent != null || machineTask.equals("questweft_create:cutting"))
            dev.nstut.questweft.api.ResourceEvents.produced(source, Processing.part(operation),
                    parent == null ? recipe : parent, input, result);
    }
}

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

    public static boolean returnedContainer(ItemStack input, ItemStack output) {
        return !input.isEmpty() && !output.isEmpty() && input.hasCraftingRemainingItem()
                && ItemStack.isSameItem(input.getCraftingRemainingItem(), output);
    }

    /** Saw and crusher replace the working inventory, preserving slot zero for input. */
    private static void products(BlockEntity source, Object operation, ResourceLocation recipe, ItemStack input,
                                 net.minecraftforge.items.IItemHandler inventory) {
        if (input.hasCraftingRemainingItem()) return;
        var items = new java.util.ArrayList<ItemStack>();
        for (int slot = 1; slot < inventory.getSlots(); slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) items.add(stack.copy());
        }
        dev.nstut.questweft.api.ResourceEvents.producedBatch(source, operation, recipe, input, items);
    }

    public static void committed(BlockEntity source, String machineTask, ResourceLocation recipe,
                                 ItemStack input, ItemStack result) {
        // One physical commit can report two task types. Preserve the pre-commit quest locks for both.
        Object operation = new Object();
        ResourceLocation parent = result.isEmpty() ? null : RECENT.get().consume(result);
        if (parent != null) {
            Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, result);
            Processing.recordUnits(source, "questweft_create:assembly_output", operation, parent, input, result);
        }
        if (machineTask.equals("questweft_create:cutting"))
            Processing.recordUnits(source, "questweft_create:cutting_output", operation, recipe, input, result);
        Processing.record(source, machineTask, operation, recipe, input, result);
        if (source instanceof com.simibubi.create.content.kinetics.saw.SawBlockEntity saw)
            products(source, operation, recipe, input, saw.inventory);
        if (source instanceof com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity crusher)
            products(source, operation, recipe, input, crusher.inventory);
    }
}

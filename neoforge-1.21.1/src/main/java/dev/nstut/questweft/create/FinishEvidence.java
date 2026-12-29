package dev.nstut.questweft.create;

import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.api.ResourceEvents;
import java.util.ArrayList;
import net.neoforged.neoforge.items.IItemHandler;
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

    /** RecipeApplier can append a returned container even when every product failed its roll. */
    public static boolean remainder(ItemStack input, ItemStack output) {
        return !output.isEmpty() && input.hasCraftingRemainingItem()
                && ItemStack.isSameItemSameComponents(input.getCraftingRemainingItem(), output);
    }

    public static void committed(BlockEntity source, String machineTask, ResourceLocation recipe,
                                 ItemStack input, ItemStack result) {
        emit(source, machineTask, recipe, input, result);
    }

    /**
     * Saw and crusher clear the working inventory before writing result slots 1..n.
     * Millstone keeps prior output, so subtract its pre-operation counts. Do not
     * report crafting remainders as production or assume every rolled item fit.
     */
    public static void batch(BlockEntity source, String task, ResourceLocation recipe, ItemStack input,
                             IItemHandler inventory, int[] previous) {
        if (recipe == null || input.isEmpty() || source.isRemoved()) return;
        var products = new ArrayList<ItemStack>();
        if (!input.hasCraftingRemainingItem()) {
            for (int slot = previous == null ? 1 : 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                int gained = stack.getCount() - (previous == null ? 0 : previous[slot]);
                if (gained > 0) products.add(stack.copyWithCount(gained));
            }
        }
        // A single operation may have multiple results. Use the first changed
        // slot for the operation filter and all committed units for production.
        var result = products.isEmpty() ? ItemStack.EMPTY : products.getFirst();
        Object operation;
        if (task.equals("questweft_create:cutting")) {
            // The original result object identifies an assembly roll.
            operation = emit(source, task, recipe, input, products.isEmpty() ? ItemStack.EMPTY : inventory.getStackInSlot(1));
        } else {
            operation = new Object();
            Processing.record(source, task, operation, recipe, input, result);
        }
        if (!products.isEmpty()) ResourceEvents.producedBatch(source, operation, recipe, input, products);
    }

    private static Object emit(BlockEntity source, String machineTask, ResourceLocation recipe,
                                  ItemStack input, ItemStack result) {
        Object operation = new Object();
        ResourceLocation parent = result.isEmpty() ? null : RECENT.get().consume(result);
        if (parent != null)
            Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, result);
        Processing.record(source, machineTask, operation, recipe, input, result);
        return operation;
    }
}

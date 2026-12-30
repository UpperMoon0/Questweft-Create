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
        Object operation = new Object();
        ResourceLocation parent = result.isEmpty() ? null : RECENT.get().consume(result);
        if (parent != null)
            Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, result);
        Processing.record(source, machineTask, operation, recipe, input, result);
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
        var operation = new Object();
        if (products.isEmpty()) {
            Processing.record(source, task, operation, recipe, input, ItemStack.EMPTY);
            return;
        }
        if (task.equals("questweft_create:cutting")) {
            // Only the original result object can identify a final assembly roll.
            var parent = RECENT.get().consume(inventory.getStackInSlot(1));
            if (parent != null)
                Processing.record(source, "questweft_create:sequenced_assembly", operation, parent, input, products.getFirst());
        }
        Processing.recordRecipeBatch(source, task, operation, recipe, java.util.List.of(input), products);
        ResourceEvents.producedBatch(source, operation, recipe, input, products);
    }
}

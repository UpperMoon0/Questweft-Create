package dev.nstut.questweft.create;

import com.melonstudios.createlegacy.tileentity.TileEntityDepot;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.api.ResourceEvents;
import net.minecraft.inventory.IInventory;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

public final class PressCredit {
    public static ItemStack capture(ItemStack input) {
        ItemStack copy = input.copy();
        if (!copy.isEmpty()) copy.setCount(1);
        return copy;
    }

    public static void cut(TileEntity saw, ItemStack input, EntityItem result, boolean accepted) {
        if (accepted && !input.isEmpty() && saw.getWorld() != null && !saw.getWorld().isRemote
                && !result.isDead && !result.getItem().isEmpty())
            credit(saw, ":cutting", input, result.getItem(), ItemStack.EMPTY);
    }

    public static int[] millCounts(TileEntity mill) {
        IInventory slots = (IInventory)mill;
        int[] before = new int[3];
        for (int i = 0; i < before.length; i++) before[i] = slots.getStackInSlot(i + 1).getCount();
        return before;
    }

    public static void milled(TileEntity mill, ItemStack input, int[] before) {
        if (input.isEmpty() || mill.getWorld() == null || mill.getWorld().isRemote) return;
        ItemStack[] outputs = new ItemStack[before.length];
        java.util.Arrays.fill(outputs, ItemStack.EMPTY);
        ItemStack first = ItemStack.EMPTY;
        for (int i = 0; i < before.length; i++) {
            ItemStack result = ((IInventory)mill).getStackInSlot(i + 1);
            int made = result.getCount() - before[i];
            if (made <= 0) continue;
            ItemStack delta = result.copy();
            delta.setCount(made);
            if (first.isEmpty()) first = delta;
            outputs[i] = delta;
        }
        // All three rolls and the operation share the eligibility at input consumption.
        Object operation = new Object();
        ResourceEvents.producedBatch(mill, operation, null, input, outputs);
        Processing.record(mill, LegacyMetrics.ID + ":milling", operation, null, input, first);
    }

    public static void fanned(TileEntity fan, int catalyst, TileEntityDepot depot, ItemStack input) {
        if (fan.getWorld() == null || fan.getWorld().isRemote || fan.getWorld() != depot.getWorld()
                || catalyst < 0 || catalyst > 1 || input.isEmpty() || !depot.getStack().isEmpty()) return;
        credit(fan, catalyst == 0 ? ":washing" : ":cooking", input, depot.getOutput(), depot.getOutput2());
    }

    public static void finish(TileEntity press, ItemStack input, Object destination, boolean accepted, boolean grew) {
        if (!accepted || input.isEmpty() || press.getWorld() == null || press.getWorld().isRemote) return;
        boolean ground = destination instanceof EntityItem;
        if (ground ? ((EntityItem)destination).isDead : !(destination instanceof TileEntityDepot)) return;
        ItemStack output = ground ? ((EntityItem) destination).getItem() : ((TileEntityDepot) destination).getOutput();
        // The first depot branch calls grow(1). The other two install a new stack.
        credit(press, ground ? ":world_pressing" : ":depot_pressing", input,
                grew ? capture(output) : output, ItemStack.EMPTY);
    }

    private static void credit(TileEntity machine, String type, ItemStack input, ItemStack first, ItemStack second) {
        if (first.isEmpty() && second.isEmpty()) return;
        Object operation = new Object();
        ResourceEvents.producedBatch(machine, operation, null, input, first, second);
        Processing.record(machine, LegacyMetrics.ID + type, operation, null, input, capture(first.isEmpty() ? second : first));
    }
}

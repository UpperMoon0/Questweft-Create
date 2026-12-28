package dev.nstut.questweft.create;

import com.melonstudios.createlegacy.tileentity.TileEntityDepot;
import dev.nstut.questweft.api.Processing;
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
            Processing.record(saw, LegacyMetrics.ID + ":cutting", new Object(), null, input, capture(result.getItem()));
    }

    public static void milled(TileEntity mill, ItemStack input) {
        if (!input.isEmpty() && mill.getWorld() != null && !mill.getWorld().isRemote)
            Processing.record(mill, LegacyMetrics.ID + ":milling", new Object(), null, input, ItemStack.EMPTY);
    }

    public static void fanned(TileEntity fan, int catalyst, TileEntityDepot depot, ItemStack input) {
        if (fan.getWorld() == null || fan.getWorld().isRemote || fan.getWorld() != depot.getWorld()
                || catalyst < 0 || catalyst > 1 || input.isEmpty() || !depot.getStack().isEmpty()) return;
        ItemStack output = depot.getOutput();
        if (output.isEmpty()) output = depot.getOutput2();
        if (!output.isEmpty()) Processing.record(fan, LegacyMetrics.ID + (catalyst == 0 ? ":washing" : ":cooking"),
                new Object(), null, input, capture(output));
    }

    public static void finish(TileEntity press, ItemStack input, Object destination, boolean accepted) {
        if (!accepted || input.isEmpty() || press.getWorld() == null || press.getWorld().isRemote) return;
        boolean ground = destination instanceof EntityItem;
        if (!ground && !(destination instanceof TileEntityDepot)) return;
        ItemStack output = ground ? ((EntityItem) destination).getItem() : ((TileEntityDepot) destination).getOutput();
        if (!output.isEmpty()) Processing.record(press, LegacyMetrics.ID + (ground ? ":world_pressing" : ":depot_pressing"),
                new Object(), null, input, capture(output));
    }
}

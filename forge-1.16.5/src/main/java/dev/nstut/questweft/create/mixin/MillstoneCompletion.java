package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.millstone.MillingRecipe;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.api.ResourceEvents;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MillstoneTileEntity.class, remap = false)
abstract class MillstoneCompletion {
    @Shadow private MillingRecipe lastRecipe;
    @Unique private ItemStack questweft$grain;
    @Unique private ItemStack questweft$primary;
    @Unique private Object questweft$operation;

    @Inject(method = "process", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci) {
        questweft$primary = ItemStack.EMPTY;
        questweft$operation = new Object();
        questweft$grain = ((MillstoneTileEntity)(Object)this).inputInv.getStackInSlot(0).copy();
    }

    @Inject(method = "process", at = @At(value = "RETURN", ordinal = 0), require = 1, allow = 1)
    private void questweft$release(CallbackInfo ci) {
        questweft$grain = null;
        questweft$operation = null;
    }

    // Create discards the remainder. Credit only the units retained for each actual roll.
    @Redirect(method = "lambda$process$1", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/items/ItemHandlerHelper;insertItemStacked(Lnet/minecraftforge/items/IItemHandler;Lnet/minecraft/item/ItemStack;Z)Lnet/minecraft/item/ItemStack;"))
    private ItemStack questweft$insert(IItemHandler inventory, ItemStack stack, boolean simulate) {
        ItemStack offered = stack.copy();
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stack, simulate);
        if (!simulate && lastRecipe != null && questweft$grain != null && !questweft$grain.isEmpty()) {
            offered.shrink(remainder.getCount());
            if (questweft$primary.isEmpty()) questweft$primary = offered;
            else ResourceEvents.produced((MillstoneTileEntity)(Object)this, Processing.part(questweft$operation), lastRecipe.getId(),
                    questweft$grain, offered);
        }
        return remainder;
    }

    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci) {
        if (lastRecipe != null && !questweft$grain.isEmpty()) {
            MillstoneTileEntity mill = (MillstoneTileEntity)(Object)this;
            Object operation = questweft$operation;
            Processing.record(mill, "questweft_create:milling", operation,
                    lastRecipe.getId(), questweft$grain, questweft$primary);
            ResourceEvents.produced(mill, Processing.part(operation), lastRecipe.getId(), questweft$grain, questweft$primary);
        }
        questweft$primary = ItemStack.EMPTY;
        questweft$grain = null;
        questweft$operation = null;
    }
}

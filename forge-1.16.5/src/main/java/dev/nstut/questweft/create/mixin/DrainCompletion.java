package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.fluids.actors.ItemDrainTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.fluid.SmartFluidTankBehaviour;
import dev.nstut.questweft.api.Processing;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemDrainTileEntity.class, remap = false)
abstract class DrainCompletion {
    @Shadow SmartFluidTankBehaviour internalTank;
    @Shadow protected int processingTicks;
    @Unique private ItemStack questweft$input;
    @Unique private int questweft$before;

    @Inject(method = "continueProcessing", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfoReturnable<Boolean> ci) {
        // Other ticks only animate or simulate capacity, including full-tank retries.
        if (processingTicks != 5) return;
        ItemDrainTileEntity drain = (ItemDrainTileEntity)(Object)this;
        questweft$input = drain.getHeldItemStack().copy();
        questweft$before = internalTank.getPrimaryHandler().getFluidAmount();
    }

    @Inject(method = "continueProcessing", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finished(CallbackInfoReturnable<Boolean> ci) {
        ItemStack input = questweft$input;
        questweft$input = null;
        if (processingTicks != 5 || input == null || input.isEmpty()
                || internalTank.getPrimaryHandler().getFluidAmount() <= questweft$before) return;
        ItemDrainTileEntity drain = (ItemDrainTileEntity)(Object)this;
        Processing.record(drain, "questweft_create:draining", new Object(), null, input, drain.getHeldItemStack());
    }
}

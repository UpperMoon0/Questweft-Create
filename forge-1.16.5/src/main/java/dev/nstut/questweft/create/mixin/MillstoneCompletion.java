package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.millstone.MillingRecipe;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import dev.nstut.questweft.api.Processing;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MillstoneTileEntity.class, remap = false)
abstract class MillstoneCompletion {
    @Shadow private MillingRecipe lastRecipe;
    @Unique private ItemStack questweft$grain;

    @Inject(method = "process", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci) {
        questweft$grain = ((MillstoneTileEntity)(Object)this).inputInv.getStackInSlot(0).copy();
    }

    @Inject(method = "process", at = @At(value = "RETURN", ordinal = 0), require = 1, allow = 1)
    private void questweft$release(CallbackInfo ci) {
        questweft$grain = null;
    }

    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci) {
        if (lastRecipe != null && !questweft$grain.isEmpty())
            Processing.record((MillstoneTileEntity)(Object)this, "questweft_create:milling", new Object(),
                    lastRecipe.getId(), questweft$grain, ItemStack.EMPTY);
        questweft$grain = null;
    }
}

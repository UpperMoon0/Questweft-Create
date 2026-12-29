package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
import dev.nstut.questweft.create.FinishEvidence;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MillstoneBlockEntity.class, remap = false)
abstract class MillstoneCompletion {
    @Shadow private MillingRecipe lastRecipe;

    @Inject(method = "process", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input,
            @Share("before") LocalRef<int[]> before) {
        var mill = (MillstoneBlockEntity) (Object) this;
        input.set(mill.inputInv.getStackInSlot(0).copyWithCount(1));
        int[] counts = new int[mill.outputInv.getSlots()];
        for (int slot = 0; slot < counts.length; slot++) counts[slot] = mill.outputInv.getStackInSlot(slot).getCount();
        before.set(counts);
    }

    // The final return follows shrink, output insertion and setChanged. No-match exits earlier.
    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input,
            @Share("before") LocalRef<int[]> before) {
        var mill = (MillstoneBlockEntity) (Object) this;
        FinishEvidence.batch(mill, RecipeCompletions.MILL, RecipeCompletions.indexedId(lastRecipe),
                input.get(), mill.outputInv, before.get());
    }
}

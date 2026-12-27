package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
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
    private void questweft$capture(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input) {
        input.set(((MillstoneBlockEntity) (Object) this).inputInv.getStackInSlot(0).copyWithCount(1));
    }

    // The final return follows shrink, output insertion and setChanged. No-match exits earlier.
    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input) {
        RecipeCompletions.complete((MillstoneBlockEntity) (Object) this, RecipeCompletions.MILL, lastRecipe, input.get());
    }
}

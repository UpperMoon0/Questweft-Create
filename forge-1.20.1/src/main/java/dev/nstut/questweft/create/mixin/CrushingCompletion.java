package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CrushingWheelControllerBlockEntity.class, remap = false)
abstract class CrushingCompletion {
    @Inject(method = "applyRecipe", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$before(CallbackInfo ci, @Share("batch") LocalRef<ItemStack> batch) {
        var machine = (CrushingWheelControllerBlockEntity) (Object) this;
        batch.set(machine.inventory.getStackInSlot(0).copy());
    }

    @Inject(method = "applyRecipe", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$after(CallbackInfo ci, @Share("batch") LocalRef<ItemStack> batch,
                                 @Local Optional<Recipe<?>> recipe) {
        if (recipe.isEmpty() || batch.get().isEmpty()) return;
        var machine = (CrushingWheelControllerBlockEntity) (Object) this;
        var primary = batch.get().hasCraftingRemainingItem() ? ItemStack.EMPTY : machine.inventory.getStackInSlot(1);
        FinishEvidence.committed(machine, RecipeCompletions.CRUSH, recipe.get().getId(), batch.get(), primary);
    }
}

package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import dev.nstut.questweft.create.FinishEvidence;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SawBlockEntity.class, remap = false)
abstract class SawCompletion {
    @Shadow private int recipeIndex;

    // The package-unpacking and no-recipe paths both return before the final commit.
    @Inject(method = "applyRecipe", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, @Local(ordinal = 0) ItemStack input, @Local Recipe<?> recipe,
                                   @Local(ordinal = 1) List<RecipeHolder<?>> recipes) {
        var saw = (SawBlockEntity)(Object)this;
        if (input.isEmpty() || !saw.inventory.getStackInSlot(0).isEmpty()) return;
        // A crafting remainder can occupy the first slot even when every result roll failed.
        var primary = input.hasCraftingRemainingItem() ? ItemStack.EMPTY : saw.inventory.getStackInSlot(1);
        if (recipeIndex < 0 || recipeIndex >= recipes.size()) return;
        var holder = recipes.get(recipeIndex);
        if (holder.value() == recipe)
            FinishEvidence.committed(saw, "questweft_create:cutting", holder.id(), input, primary);
    }
}

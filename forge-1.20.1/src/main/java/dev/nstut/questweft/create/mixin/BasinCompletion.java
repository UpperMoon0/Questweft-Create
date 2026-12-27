package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BasinOperatingBlockEntity.class, remap = false)
abstract class BasinCompletion {
    @Shadow protected Recipe<?> currentRecipe;

    // Only reached after the committing BasinRecipe.apply overload returned true.
    @Inject(method = "applyBasinRecipe", require = 1, allow = 1, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/processing/basin/BasinOperatingBlockEntity;getProcessedRecipeTrigger()Ljava/util/Optional;"))
    private void questweft$committed(CallbackInfo ci) {
        var operator = (BasinOperatingBlockEntity) (Object) this;
        if (operator instanceof MechanicalMixerBlockEntity) {
            RecipeCompletions.complete(operator, RecipeCompletions.MIX, currentRecipe, ItemStack.EMPTY);
        } else if (operator instanceof MechanicalPressBlockEntity) {
            RecipeCompletions.complete(operator, RecipeCompletions.COMPACT, currentRecipe, ItemStack.EMPTY);
        }
    }
}

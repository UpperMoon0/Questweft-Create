package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import dev.nstut.questweft.create.BasinRun;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BasinOperatingBlockEntity.class, remap = false)
abstract class BasinCompletion {
    @WrapOperation(method = "applyBasinRecipe", require = 1, allow = 1, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/processing/basin/BasinRecipe;apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;)Z"))
    private boolean questweft$apply(BasinBlockEntity basin, Recipe<?> recipe, Operation<Boolean> call) {
        var operator = (BasinOperatingBlockEntity) (Object) this;
        String task = operator instanceof MechanicalMixerBlockEntity ? RecipeCompletions.MIX
                : operator instanceof MechanicalPressBlockEntity ? RecipeCompletions.COMPACT : null;
        if (task == null) return call.call(basin, recipe);
        try (var run = new BasinRun(basin, recipe)) {
            boolean applied = call.call(basin, recipe);
            if (applied) run.commit(operator, task);
            return applied;
        }
    }
}

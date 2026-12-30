package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BasinOperatingBlockEntity.class, remap = false)
abstract class BasinCompletion {
    @WrapOperation(method = "applyBasinRecipe", require = 1, allow = 1, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/processing/basin/BasinRecipe;apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;)Z"))
    private boolean questweft$apply(BasinBlockEntity basin, Recipe<?> recipe, Operation<Boolean> apply) {
        var operator = (BasinOperatingBlockEntity) (Object) this;
        String task = operator instanceof MechanicalMixerBlockEntity ? RecipeCompletions.MIX :
                operator instanceof MechanicalPressBlockEntity ? RecipeCompletions.COMPACT : null;
        if (task == null || !(operator.getLevel() instanceof ServerLevel)) return apply.call(basin, recipe);
        var before = new RecipeCompletions.BasinSnapshot(basin);
        boolean committed = apply.call(basin, recipe);
        if (committed) before.record(operator, task, recipe, basin);
        return committed;
    }
}

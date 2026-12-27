package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.RecipeCompletions;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MechanicalPressBlockEntity.class, remap = false)
abstract class PressCompletion {
    @Inject(method = "tryProcessInWorld", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(ItemEntity item, boolean simulate, CallbackInfoReturnable<Boolean> ci,
                                    @Share("input") LocalRef<ItemStack> input) {
        if (!simulate) input.set(item.getItem().copyWithCount(1));
    }

    // The first two returns are the no-recipe and simulation exits in Create 6.0.10.
    @Inject(method = "tryProcessInWorld", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(ItemEntity item, boolean simulate, CallbackInfoReturnable<Boolean> ci,
                                   @Share("input") LocalRef<ItemStack> input,
                                   @Local Optional<RecipeHolder<?>> recipe,
                                   @Local(ordinal = 1) ItemStack created) {
        if (simulate || !ci.getReturnValueZ() || recipe.isEmpty()) return;
        var machine = (MechanicalPressBlockEntity) (Object) this;
        // Empty rolls discard the entity, whose old stack would otherwise appear to be a result.
        ItemStack result = item.isRemoved() || input.get().hasCraftingRemainingItem() ? ItemStack.EMPTY : created;
        Processing.record(machine, RecipeCompletions.PRESS, new Object(), recipe.get().id(), input.get(), result);
    }

    @Inject(method = "tryProcessOnBelt", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$belt(TransportedItemStack input, List<ItemStack> results, boolean simulate,
            CallbackInfoReturnable<Boolean> ci, @Local Optional<RecipeHolder<?>> recipe) {
        // In both releases this return follows outputList.addAll, after both simulation exits.
        if (simulate || !ci.getReturnValueZ() || recipe.isEmpty()) return;
        ItemStack output = results.isEmpty() || input.stack.hasCraftingRemainingItem()
                ? ItemStack.EMPTY : results.get(0);
        dev.nstut.questweft.create.FinishEvidence.committed((MechanicalPressBlockEntity)(Object)this, input.stack, output);
        Processing.record((MechanicalPressBlockEntity)(Object)this, RecipeCompletions.BELT, new Object(),
                recipe.get().id(), input.stack, output);
    }
}

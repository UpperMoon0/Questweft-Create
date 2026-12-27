package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpoutBlockEntity.class, remap = false)
abstract class FillingCompletion {
    @Inject(method = "whenItemHeld", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
            CallbackInfoReturnable<ProcessingResult> ci, @Share("container") LocalRef<ItemStack> before) {
        before.set(transported.stack.copyWithCount(1));
    }

    @Inject(method = "whenItemHeld", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
            CallbackInfoReturnable<ProcessingResult> ci, @Share("container") LocalRef<ItemStack> before,
            @Local ItemStack filled) {
        dev.nstut.questweft.create.FinishEvidence.committed((SpoutBlockEntity)(Object)this, before.get(), filled);
        if (!filled.isEmpty()) Processing.record((SpoutBlockEntity)(Object)this, RecipeCompletions.FILL,
                new Object(), null, before.get(), filled);
    }
}

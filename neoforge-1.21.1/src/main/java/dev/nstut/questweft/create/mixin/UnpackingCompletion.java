package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PackagerBlockEntity.class, remap = false)
abstract class UnpackingCompletion {
    // Empty boxes bypass unpack() entirely, but still return true. Only this branch commits.
    @Inject(method = "unwrapBox", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;notifyUpdate()V",
            shift = At.Shift.AFTER), require = 1, allow = 1)
    private void questweft$accepted(ItemStack box, boolean simulate, CallbackInfoReturnable<Boolean> ci) {
        if (!simulate) Processing.record((PackagerBlockEntity)(Object)this, RecipeCompletions.UNPACK,
                new Object(), null, box, ItemStack.EMPTY);
    }
}

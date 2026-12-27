package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import dev.nstut.questweft.create.RailFreight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PostboxBlockEntity.class, remap = false)
abstract class RailReceipt {
    @Inject(method = "saveOfflineBuffer", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$changed(CallbackInfo ci) {
        RailFreight.changed((PostboxBlockEntity) (Object) this);
    }
}

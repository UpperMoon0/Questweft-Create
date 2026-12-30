package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.trains.entity.Carriage;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import dev.nstut.questweft.create.RailFreight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Carriage.class, remap = false)
abstract class RailTravel {
    @Inject(method = "travel", at = @At("RETURN"), require = 1, allow = 1)
    private void questweft$moved(CallbackInfoReturnable<Double> ci, @Local(argsOnly = true) Level level) {
        if (!(level instanceof ServerLevel server) || !server.getServer().isSameThread()) return;
        RailFreight.travelled((Carriage) (Object) this, ci.getReturnValueD());
    }
}

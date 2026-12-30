package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.press.BeltPressingCallbacks;
import com.simibubi.create.content.contraptions.components.press.MechanicalPressTileEntity;
import com.simibubi.create.content.contraptions.components.press.PressingRecipe;
import com.simibubi.create.content.contraptions.relays.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.TransportedItemStackHandlerBehaviour;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.*;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = BeltPressingCallbacks.class, remap = false)
abstract class BeltCompletion {
    @Inject(method = "whenItemHeld", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private static void questweft$finish(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler,
            MechanicalPressTileEntity machine, CallbackInfoReturnable<ProcessingResult> ci,
            Optional<PressingRecipe> recipe, boolean bulk, List<TransportedItemStack> converted) {
        FinishEvidence.committed(machine, "questweft_create:belt_pressing",
                recipe.get().getId(),
                input.stack, converted.isEmpty() ? ItemStack.EMPTY : converted.get(0).stack);
    }
}

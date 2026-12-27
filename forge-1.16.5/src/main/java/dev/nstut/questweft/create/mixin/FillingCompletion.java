package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.fluids.actors.SpoutTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.contraptions.relays.belt.transport.TransportedItemStack;
import dev.nstut.questweft.api.Processing;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = SpoutTileEntity.class, remap = false)
abstract class FillingCompletion {
    @Unique private ItemStack questweft$container;

    @Inject(method = "whenItemHeld", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/fluids/actors/FillingBySpout;fillItem(Lnet/minecraft/world/World;ILnet/minecraft/item/ItemStack;Lnet/minecraftforge/fluids/FluidStack;)Lnet/minecraft/item/ItemStack;"),
            require = 1, allow = 1)
    private void questweft$capture(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler,
            CallbackInfoReturnable<ProcessingResult> ci) {
        questweft$container = input.stack.copy();
    }

    @Inject(method = "whenItemHeld", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$finish(TransportedItemStack input, TransportedItemStackHandlerBehaviour handler,
            CallbackInfoReturnable<ProcessingResult> ci, FluidStack fluid, int amount, ItemStack output) {
        dev.nstut.questweft.create.FinishEvidence.committed((SpoutTileEntity)(Object)this, questweft$container, output);
        if (!output.isEmpty()) Processing.record((SpoutTileEntity)(Object)this, "questweft_create:filling",
                new Object(), null, questweft$container, output);
        questweft$container = null;
    }
}

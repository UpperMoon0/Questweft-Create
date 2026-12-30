package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = BeltDeployerCallbacks.class, remap = false)
abstract class DeployCompletion {
    @Inject(method = "activate", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private static void questweft$finish(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
            DeployerBlockEntity machine, Recipe<?> recipe, CallbackInfo ci, List<TransportedItemStack> results) {
        // The deployment executed, but a returned container alone is not a product.
        ItemStack output = results.isEmpty() ? ItemStack.EMPTY : results.get(0).stack;
        if (FinishEvidence.remainder(transported.stack, output)) output = ItemStack.EMPTY;
        FinishEvidence.committed(machine, "questweft_create:deploying",
                dev.nstut.questweft.create.RecipeCompletions.indexedId(recipe),
                transported.stack, output);
    }
}

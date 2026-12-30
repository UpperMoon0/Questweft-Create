package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.List;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = BeltDeployerCallbacks.class, remap = false)
abstract class DeployCompletion {
    @Inject(method = "activate", at = @At("HEAD"), require = 1, allow = 1)
    private static void questweft$input(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
            DeployerBlockEntity machine, Recipe<?> recipe, CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input) {
        input.set(transported.stack.copyWithCount(1));
    }

    @Inject(method = "activate", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private static void questweft$finish(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
            DeployerBlockEntity machine, Recipe<?> recipe, CallbackInfo ci, List<TransportedItemStack> results,
            @Share("ingredient") LocalRef<ItemStack> input) {
        // RecipeApplier can append a container even if every product missed its roll.
        if (results.isEmpty()) return;
        ItemStack output = results.get(0).stack;
        if (output.isEmpty() || FinishEvidence.returnedContainer(input.get(), output)) return;
        FinishEvidence.committed(machine, "questweft_create:deploying", recipe.getId(), input.get(), output);
    }
}

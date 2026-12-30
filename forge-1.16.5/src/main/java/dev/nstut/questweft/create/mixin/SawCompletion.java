package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.saw.SawTileEntity;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = SawTileEntity.class, remap = false)
abstract class SawCompletion {
    @Unique private ItemStack questweft$cut;

    @Inject(method = "applyRecipe", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci) {
        questweft$cut = ((SawTileEntity)(Object)this).inventory.getStackInSlot(0).copy();
    }

    @Inject(method = "applyRecipe", at = @At(value = "RETURN", ordinal = 0), require = 1, allow = 1)
    private void questweft$noMatch(CallbackInfo ci) {
        questweft$cut = null;
    }

    @Inject(method = "applyRecipe", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, List<?> recipes, IRecipe<?> recipe) {
        ItemStack input = questweft$cut;
        questweft$cut = null;
        SawTileEntity saw = (SawTileEntity)(Object)this;
        if (input != null && !input.isEmpty() && saw.inventory.getStackInSlot(0).isEmpty()) {
            Object operation = new Object();
            FinishEvidence.committed(saw, "questweft_create:cutting", recipe.getId(), input,
                    saw.inventory.getStackInSlot(1), operation);
            // FinishEvidence already published the first part.
            for (int slot = 2; slot < saw.inventory.getSlots(); slot++) {
                ItemStack retained = saw.inventory.getStackInSlot(slot);
                if (!retained.isEmpty()) dev.nstut.questweft.api.ResourceEvents.produced(
                        saw, Processing.part(operation), recipe.getId(), input, retained);
            }
        }
    }
}

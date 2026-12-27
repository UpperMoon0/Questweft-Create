package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import dev.nstut.questweft.api.Processing;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = MechanicalCrafterBlockEntity.class, remap = false)
abstract class CraftCompletion {
    // The first CRAFTING constant is loaded after replacing the grid. Later reads poll animation.
    @Inject(method = "tick", at = @At(value = "FIELD", ordinal = 0,
            target = "Lcom/simibubi/create/content/kinetics/crafter/MechanicalCrafterBlockEntity$Phase;CRAFTING:Lcom/simibubi/create/content/kinetics/crafter/MechanicalCrafterBlockEntity$Phase;"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$crafted(CallbackInfo ci, boolean client, boolean logic, ItemStack result) {
        MechanicalCrafterBlockEntity terminal = (MechanicalCrafterBlockEntity)(Object)this;
        if (!client && logic && !terminal.isVirtual() && !result.isEmpty())
            Processing.record(terminal, "questweft_create:mechanical_crafting", new Object(), null,
                    ItemStack.EMPTY, result);
    }
}

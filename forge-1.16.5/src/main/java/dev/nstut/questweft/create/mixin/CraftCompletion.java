package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.crafter.MechanicalCrafterTileEntity;
import dev.nstut.questweft.api.Processing;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = MechanicalCrafterTileEntity.class, remap = false)
abstract class CraftCompletion {
    // The first CRAFTING constant is loaded after replacing the grid. Later reads poll animation.
    @Inject(method = {"tick", "func_73660_a"}, at = @At(value = "FIELD", ordinal = 0,
            target = "Lcom/simibubi/create/content/contraptions/components/crafter/MechanicalCrafterTileEntity$Phase;CRAFTING:Lcom/simibubi/create/content/contraptions/components/crafter/MechanicalCrafterTileEntity$Phase;"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$crafted(CallbackInfo ci, boolean client, boolean logic, ItemStack result) {
        MechanicalCrafterTileEntity terminal = (MechanicalCrafterTileEntity)(Object)this;
        if (!client && logic && !terminal.isVirtual() && !result.isEmpty())
            Processing.record(terminal, "questweft_create:mechanical_crafting", new Object(), null,
                    ItemStack.EMPTY, result);
    }
}

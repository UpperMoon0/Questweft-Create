package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.mixer.MechanicalMixerTileEntity;
import com.simibubi.create.content.contraptions.components.press.MechanicalPressTileEntity;
import com.simibubi.create.content.contraptions.processing.BasinOperatingTileEntity;
import dev.nstut.questweft.api.Processing;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BasinOperatingTileEntity.class, remap = false)
abstract class BasinCompletion {
    @Shadow protected IRecipe<?> currentRecipe;

    @Inject(method = "applyBasinRecipe", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/processing/BasinOperatingTileEntity;getProcessedRecipeTrigger()Ljava/util/Optional;"),
            require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci) {
        BasinOperatingTileEntity machine = (BasinOperatingTileEntity)(Object)this;
        boolean mixing = machine instanceof MechanicalMixerTileEntity;
        if (!mixing && !(machine instanceof MechanicalPressTileEntity)) return;
        Processing.record(machine, mixing ? "questweft_create:mixing" : "questweft_create:compacting",
                new Object(), currentRecipe.getId(), ItemStack.EMPTY, ItemStack.EMPTY);
    }
}

package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.crusher.CrushingWheelControllerTileEntity;
import dev.nstut.questweft.api.Processing;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = CrushingWheelControllerTileEntity.class, remap = false)
abstract class CrushingCompletion {
    @Unique private ItemStack questweft$batch;

    @Inject(method = "applyRecipe", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci) {
        questweft$batch = ((CrushingWheelControllerTileEntity)(Object)this).inventory.getStackInSlot(0).copy();
    }

    @Inject(method = "applyRecipe", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, Optional<? extends IRecipe<?>> recipe) {
        if (recipe.isPresent() && !questweft$batch.isEmpty())
            Processing.record((CrushingWheelControllerTileEntity)(Object)this, "questweft_create:crushing",
                    new Object(), recipe.get().getId(), questweft$batch, ItemStack.EMPTY);
        questweft$batch = null;
    }
}

package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.press.MechanicalPressTileEntity;
import com.simibubi.create.content.contraptions.components.press.PressingRecipe;
import dev.nstut.questweft.api.Processing;
import java.util.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = MechanicalPressTileEntity.class, remap = false)
abstract class PressCompletion {
    @Inject(method = "applyPressingInWorld", at = @At(value = "FIELD",
            target = "Lcom/simibubi/create/foundation/advancement/AllTriggers;BONK:Lcom/simibubi/create/foundation/advancement/SimpleTrigger;"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, AxisAlignedBB box, boolean bulk, Iterator<?> iterator,
            Entity entity, ItemEntity source, ItemStack input, Optional<PressingRecipe> recipe) {
        // A split stack retains the old item on the source entity.
        ItemStack result = source.isAlive() && source.getItem() != input ? source.getItem() : ItemStack.EMPTY;
        Processing.record((MechanicalPressTileEntity)(Object)this, "questweft_create:world_pressing",
                new Object(), recipe.get().getId(), input, result);
    }
}

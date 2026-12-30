package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInput;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.api.ResourceEvents;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MechanicalCrafterBlockEntity.class, remap = false)
abstract class CraftCompletion {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/crafter/RecipeGridHandler;tryToApplyRecipe(Lnet/minecraft/world/level/Level;Lcom/simibubi/create/content/kinetics/crafter/RecipeGridHandler$GroupedItems;)Lnet/minecraft/world/item/ItemStack;"),
            require = 1, allow = 1)
    private ItemStack questweft$grid(Level level, GroupedItems grid, Operation<ItemStack> call,
                                     @Share("inputs") LocalRef<List<ItemStack>> inputs) {
        var result = call.call(level, grid);
        // RecipeGridHandler has computed the grid dimensions. No second recipe lookup.
        if (!level.isClientSide && result != null && !result.isEmpty())
            inputs.set(MechanicalCraftingInput.of(grid).items().stream().filter(stack -> !stack.isEmpty()).toList());
        return result;
    }

    // After replacing the grid, before animation. Only the crafted stack counts, not returned containers.
    @Inject(method = "tick", at = @At(value = "FIELD", ordinal = 0,
            target = "Lcom/simibubi/create/content/kinetics/crafter/MechanicalCrafterBlockEntity$Phase;CRAFTING:Lcom/simibubi/create/content/kinetics/crafter/MechanicalCrafterBlockEntity$Phase;"),
            require = 1, allow = 1)
    private void questweft$crafted(CallbackInfo ci, @Local(index = 3) ItemStack result,
                                   @Share("inputs") LocalRef<List<ItemStack>> inputs) {
        var terminal = (MechanicalCrafterBlockEntity)(Object)this;
        if (inputs.get() == null || terminal.isVirtual() || result.isEmpty()) return;
        var operation = new Object();
        var products = List.of(result);
        Processing.recordRecipeBatch(terminal, "questweft_create:mechanical_crafting", operation, null, inputs.get(), products);
        ResourceEvents.producedRecipeBatch(terminal, operation, null, inputs.get(), products);
    }
}

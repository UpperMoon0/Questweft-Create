package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import dev.nstut.questweft.create.BasinRun;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BasinRecipe.class, remap = false)
abstract class BasinRoll {
    private static final String APPLY = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z";

    // The first extraction is a probe. The second is the actual debit.
    @ModifyExpressionValue(method = APPLY, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/neoforged/neoforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;"),
            require = 1, allow = 1)
    private static ItemStack questweft$debit(ItemStack result, BasinBlockEntity basin, Recipe<?> recipe, boolean test) {
        BasinRun.capture(basin, recipe, test, true, result);
        return result;
    }

    // Observe the actual list before Create appends remaining containers. Never roll twice.
    @ModifyExpressionValue(method = APPLY, at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/processing/basin/BasinRecipe;rollResults(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"),
            require = 1, allow = 1)
    private static List<ItemStack> questweft$rolled(List<ItemStack> result, BasinBlockEntity basin, Recipe<?> recipe, boolean test) {
        if (!test) for (var item : result) BasinRun.capture(basin, recipe, false, false, item);
        return result;
    }

    @ModifyExpressionValue(method = APPLY, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Recipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"),
            require = 1, allow = 1)
    private static ItemStack questweft$vanilla(ItemStack result, BasinBlockEntity basin, Recipe<?> recipe, boolean test) {
        BasinRun.capture(basin, recipe, test, false, result);
        return result;
    }
}

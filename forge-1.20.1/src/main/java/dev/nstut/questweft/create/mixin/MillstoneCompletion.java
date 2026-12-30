package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import java.util.List;
import java.util.function.Consumer;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import dev.nstut.questweft.create.RecipeCompletions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MillstoneBlockEntity.class, remap = false)
abstract class MillstoneCompletion {
    @Shadow private MillingRecipe lastRecipe;

    @Inject(method = "process", at = @At("HEAD"), require = 1, allow = 1)
    private void questweft$capture(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input) {
        input.set(((MillstoneBlockEntity) (Object) this).inputInv.getStackInSlot(0).copyWithCount(1));
    }

    // Measure only rolled items accepted by the inventory. The crafting remainder is inserted later.
    @WrapOperation(method = "process", at = @At(value = "INVOKE",
            target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V"), require = 1, allow = 1)
    private void questweft$products(List<ItemStack> rolls, Consumer<ItemStack> insert, Operation<Void> each,
            @Share("products") LocalRef<List<ItemStack>> products) {
        var inventory = ((MillstoneBlockEntity) (Object) this).outputInv;
        var made = new java.util.ArrayList<ItemStack>();
        Consumer<ItemStack> measured = roll -> {
            var copy = roll.copy();
            int before = questweft$stock(inventory, copy);
            insert.accept(roll);
            int accepted = questweft$stock(inventory, copy) - before;
            if (accepted <= 0 || accepted > copy.getCount()) return;
            for (var stack : made) {
                if (ItemStack.isSameItemSameTags(copy, stack)) {
                    stack.grow(accepted);
                    return;
                }
            }
            copy.setCount(accepted);
            made.add(copy);
        };
        each.call(rolls, measured);
        products.set(made);
    }

    @org.spongepowered.asm.mixin.Unique
    private static int questweft$stock(net.minecraftforge.items.IItemHandler inventory, ItemStack item) {
        int count = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            var stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameTags(item, stack)) count += stack.getCount();
        }
        return count;
    }

    // The final return follows shrink, output insertion and setChanged. No-match exits earlier.
    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$finish(CallbackInfo ci, @Share("ingredient") LocalRef<ItemStack> input,
            @Share("products") LocalRef<List<ItemStack>> products) {
        RecipeCompletions.milled((MillstoneBlockEntity) (Object) this, lastRecipe, input.get(), products.get());
    }
}

package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerItemHandler;
import dev.nstut.questweft.api.Processing;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PackagerItemHandler.class, remap = false)
abstract class PackagePickup {
    @Shadow private PackagerBlockEntity blockEntity;

    @Inject(method = "extractItem", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$pickup(int slot, int amount, boolean simulate, CallbackInfoReturnable<ItemStack> ci) {
        ItemStack dispatched = ci.getReturnValue();
        if (simulate || slot != 0 || amount <= 0 || dispatched.isEmpty()
                || !PackageItem.isPackage(dispatched) || !blockEntity.heldBox.isEmpty()) return;
        Processing.record(blockEntity, "questweft_create:package_pickup", new Object(), null,
                dispatched, ItemStack.EMPTY);
    }
}

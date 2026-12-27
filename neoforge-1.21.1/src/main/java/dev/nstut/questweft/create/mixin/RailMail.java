package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.station.GlobalStation;
import dev.nstut.questweft.create.RailFreight;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GlobalStation.class, remap = false)
abstract class RailMail {
    @WrapOperation(method = "runMailTransfer", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/items/ItemHandlerHelper;insertItemStacked(Lnet/neoforged/neoforge/items/IItemHandler;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"),
        require = 2, allow = 2)
    private ItemStack questweft$insert(IItemHandler handler, ItemStack parcel, boolean simulate,
            Operation<ItemStack> original, @Share("to") LocalIntRef to) {
        var observer = new RailFreight.Insert(handler);
        var result = original.call(observer, parcel, simulate);
        to.set(observer.slot);
        return result;
    }

    @Inject(method = "runMailTransfer", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lcom/simibubi/create/content/logistics/packagePort/postbox/PostboxBlockEntity;spawnParticles()V"),
        require = 1, allow = 1)
    private void questweft$load(CallbackInfo ci, @Local(index = 5) Carriage carriage,
            @Local(index = 11) PostboxBlockEntity box, @Local(index = 13) int from,
            @Local(index = 14) ItemStack parcel, @Share("to") LocalIntRef to) {
        RailFreight.transferred((GlobalStation) (Object) this, carriage, box, from, to.get(), parcel, true);
    }

    @Inject(method = "runMailTransfer", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lcom/simibubi/create/content/logistics/packagePort/postbox/PostboxBlockEntity;spawnParticles()V"),
        require = 1, allow = 1)
    private void questweft$unload(CallbackInfo ci, @Local(index = 5) Carriage carriage,
            @Local(index = 13) PostboxBlockEntity box, @Local(index = 7) int from,
            @Local(index = 8) ItemStack parcel, @Share("to") LocalIntRef to) {
        RailFreight.transferred((GlobalStation) (Object) this, carriage, box, from, to.get(), parcel, false);
    }
}

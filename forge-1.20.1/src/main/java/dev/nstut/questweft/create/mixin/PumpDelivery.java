package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.simibubi.create.content.fluids.FluidNetwork;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.nstut.questweft.api.Processing;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** One source face has one network. Publish all accepting branches as one drain. */
@Mixin(value = FluidNetwork.class, remap = false)
abstract class PumpDelivery {
    @Shadow Level world;
    @Shadow BlockFace start;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/capability/IFluidHandler;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            require = 1, allow = 1)
    private int questweft$deliver(IFluidHandler destination, FluidStack offered, IFluidHandler.FluidAction action,
            Operation<Integer> fill, @Local(ordinal = 0) IFluidHandler source,
            @Local Pair<BlockFace, LazyOptional<IFluidHandler>> branch,
            @Share("accepted") LocalLongRef total, @Share("direct") LocalLongRef direct,
            @Share("kind") LocalRef<Fluid> kind) {
        if (!action.execute() || source == destination || offered.isEmpty() || !(world instanceof ServerLevel level)
                || start.getConnectedPos().equals(branch.getFirst().getConnectedPos()) || !level.hasChunkAt(start.getPos()))
            return fill.call(destination, offered, action);
        var fluid = offered.getFluid();
        int amount = offered.getAmount();
        int accepted = fill.call(destination, offered, action);
        if (accepted <= 0 || accepted > amount) return accepted;
        total.set(total.get() + accepted);
        kind.set(fluid);
        if (!(level.getBlockEntity(start.getPos()) instanceof PumpBlockEntity pump)) return accepted;
        var front = pump.getBlockState().getValue(PumpBlock.FACING);
        var inlet = start.getPos().relative(front.getOpposite());
        var outlet = start.getPos().relative(front);
        if (level.hasChunkAt(inlet) && level.hasChunkAt(outlet)
                && level.getBlockEntity(inlet) instanceof FluidTankBlockEntity from && from.isController()
                && level.getBlockEntity(outlet) instanceof FluidTankBlockEntity to && to.isController()
                && from.getTankInventory() == source && to.getTankInventory() == destination)
            direct.set(direct.get() + accepted);
        return accepted;
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$publish(CallbackInfo ci, @Share("accepted") LocalLongRef total,
            @Share("direct") LocalLongRef direct, @Share("kind") LocalRef<Fluid> kind) {
        if (total.get() <= 0 || !world.hasChunkAt(start.getPos())) return;
        var source = world.getBlockEntity(start.getPos());
        if (source == null || source.isRemoved()) return;
        var operation = new Object();
        var fluid = BuiltInRegistries.FLUID.getKey(kind.get()).toString();
        Processing.recordFluid(source, "questweft_create:fluid_transfer", operation, null, fluid, total.get());
        if (direct.get() > 0)
            Processing.recordFluid(source, "questweft_create:pumped_fluid", operation, null, fluid, direct.get());
    }
}

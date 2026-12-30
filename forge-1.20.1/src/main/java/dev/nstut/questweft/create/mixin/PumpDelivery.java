package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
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

/** Restrict attribution to the unambiguous tank -> pump -> different tank arrangement. */
@Mixin(value = FluidNetwork.class, remap = false)
abstract class PumpDelivery {
    @Shadow Level world;
    @Shadow BlockFace start;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/capability/IFluidHandler;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            require = 1, allow = 1)
    private int questweft$deliver(IFluidHandler destination, FluidStack offered, IFluidHandler.FluidAction action,
            Operation<Integer> fill, @Local(ordinal = 0) IFluidHandler source) {
        int accepted = fill.call(destination, offered, action);
        if (!action.execute() || accepted <= 0 || accepted > offered.getAmount() || source == destination
                || !(world instanceof ServerLevel level) || !level.hasChunkAt(start.getPos())
                || !(level.getBlockEntity(start.getPos()) instanceof PumpBlockEntity pump)) return accepted;
        var front = pump.getBlockState().getValue(PumpBlock.FACING);
        var inlet = start.getPos().relative(front.getOpposite());
        var outlet = start.getPos().relative(front);
        if (level.hasChunkAt(inlet) && level.hasChunkAt(outlet)
                && level.getBlockEntity(inlet) instanceof FluidTankBlockEntity from && from.isController()
                && level.getBlockEntity(outlet) instanceof FluidTankBlockEntity to && to.isController()
                && from.getTankInventory() == source && to.getTankInventory() == destination)
            Processing.recordFluid(pump, "questweft_create:pumped_fluid", new Object(), null,
                    BuiltInRegistries.FLUID.getKey(offered.getFluid()).toString(), accepted);
        return accepted;
    }
}

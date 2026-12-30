package dev.nstut.questweft.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.simibubi.create.content.fluids.FlowSource;
import com.simibubi.create.content.fluids.FluidNetwork;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.RecipeCompletions;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FluidNetwork.class, remap = false)
abstract class FluidAcceptance {
    @Shadow Level world;
    @Shadow BlockFace start;

    // Create gives each source face its own network. Attribute to that one inlet,
    // not every intermediate pipe, pump or branch along a path.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            require = 1, allow = 1)
    private int questweft$accept(IFluidHandler destination, FluidStack transfer, IFluidHandler.FluidAction action,
            Operation<Integer> original, @Local Pair<BlockFace, FlowSource> pair,
            @Local(ordinal = 0) IFluidHandler sourceCap,
            @Share("accepted") LocalLongRef total, @Share("kind") LocalRef<Fluid> kind) {
        // Separate ports on a Create multiblock may expose one controller inventory.
        if (!action.execute() || !(world instanceof ServerLevel level) || transfer.isEmpty()
                || sourceCap == destination || start.getConnectedPos().equals(pair.getFirst().getConnectedPos()) || !level.hasChunkAt(start.getPos()))
            return original.call(destination, transfer, action);
        var fluid = transfer.getFluid();
        int offered = transfer.getAmount();
        int accepted = original.call(destination, transfer, action);
        if (accepted > 0 && accepted <= offered) {
            kind.set(fluid);
            total.set(total.get() + accepted);
        }
        return accepted;
    }

    // FluidNetwork.tick distributes a single executed drain among several
    // destinations. Snapshot task eligibility once for the whole drain.
    @Inject(method = "tick", at = @At("TAIL"), require = 1, allow = 1)
    private void questweft$publish(CallbackInfo ci, @Share("accepted") LocalLongRef total,
            @Share("kind") LocalRef<Fluid> kind) {
        if (total.get() <= 0 || !world.hasChunkAt(start.getPos())) return;
        var inlet = world.getBlockEntity(start.getPos());
        if (inlet != null && !inlet.isRemoved()) {
            Processing.recordFluid(inlet, RecipeCompletions.TRANSFER, new Object(),
                    BuiltInRegistries.FLUID.getKey(kind.get()).toString(), total.get());
        }
    }
}

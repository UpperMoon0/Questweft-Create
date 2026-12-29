package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.fluids.FluidNetwork;
import com.simibubi.create.foundation.utility.BlockFace;
import dev.nstut.questweft.ProcessingTask;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The start face belongs to the source-side pipe or pump. Never attribute a whole network to each pump. */
@Mixin(value = FluidNetwork.class, remap = false)
abstract class FluidTransfer {
    @Shadow World world;
    @Shadow BlockFace start;

    @Redirect(method = "tick", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/capability/IFluidHandler;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int questweft$fill(IFluidHandler sink, FluidStack fluid, IFluidHandler.FluidAction action) {
        int accepted = sink.fill(fluid, action);
        if (action.execute() && accepted > 0 && accepted <= fluid.getAmount() && world instanceof ServerWorld) {
            BlockPos pos = start.getPos();
            TileEntity source = world.hasChunkAt(pos) ? world.getBlockEntity(pos) : null;
            if (source != null)
                ProcessingTask.quantity(source, new ResourceLocation("questweft_create:fluid_throughput"),
                        new Object(), null, ItemStack.EMPTY, ItemStack.EMPTY,
                        Registry.FLUID.getKey(fluid.getFluid()).toString(), accepted);
        }
        return accepted;
    }
}

package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.nstut.questweft.create.FinishEvidence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SequencedAssemblyRecipe.class, remap = false)
abstract class AssemblyRoll {
    // Only the first return follows rollResult. Transitional outputs use the second return.
    @Inject(method = "advance", at = @At(value = "RETURN", ordinal = 0), require = 1, allow = 1)
    private void questweft$rolled(ResourceLocation id, ItemStack input, RandomSource random,
            CallbackInfoReturnable<ItemStack> ci) {
        ItemStack result = ci.getReturnValue();
        if (!result.isEmpty()) FinishEvidence.rolled(result, id);
    }
}

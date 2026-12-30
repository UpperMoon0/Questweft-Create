package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.structureMovement.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MechanicalBearingTileEntity.class, remap = false)
public interface BearingSnapshot {
    @Accessor("movedContraption") ControlledContraptionEntity questweft$assembly();
}

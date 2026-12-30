package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read Create's synchronized totals without triggering network recomputation or loading members. */
@Mixin(value = KineticBlockEntity.class, remap = false)
public interface KineticSnapshot {
    @Accessor("capacity") float questweft$capacity();
    @Accessor("stress") float questweft$stress();
    @Accessor("networkSize") int questweft$size();
}

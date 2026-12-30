package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.TorquePropagator;
import java.util.Map;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read the live map without calling getOrCreateNetworkFor, which inserts missing networks. */
@Mixin(value = TorquePropagator.class, remap = false)
public interface TorqueNetworks {
    @Accessor("networks")
    static Map<LevelAccessor, Map<Long, KineticNetwork>> questweft$networks() {
        throw new AssertionError("Create torque accessor was not applied");
    }
}

package dev.nstut.questweft.create;

import com.simibubi.create.content.contraptions.KineticNetwork;
import com.simibubi.create.content.contraptions.TorquePropagator;
import java.lang.reflect.Field;
import java.util.Map;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.registry.Registry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;

@Mod(LegacyMetrics.ID)
public final class LegacyMetrics {
    static final String ID = "questweft_create";

    public LegacyMetrics() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(LegacyMetrics::register);
    }

    private static boolean matches(TileEntity tile, String filter) {
        return filter.isEmpty() || filter.equals(Registry.BLOCK.getKey(tile.getBlockState().getBlock()).toString());
    }

    private static void register() {
        for (String operation : new String[]{"milling", "mixing", "compacting", "crushing", "world_pressing", "belt_pressing",
                "deploying", "filling", "draining", "mechanical_crafting",
                "sequenced_assembly", "washing", "smoking", "blasting"})
            dev.nstut.questweft.api.Processing.register(ID + ":" + operation, "minecraft:item/iron_ingot");
        local("moving_blocks", t -> {
            if (!(t instanceof com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingTileEntity)) return -1;
            com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingTileEntity bearing =
                    (com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingTileEntity)t;
            com.simibubi.create.content.contraptions.components.structureMovement.ControlledContraptionEntity assembly =
                    ((dev.nstut.questweft.create.mixin.BearingSnapshot)t).questweft$assembly();
            return bearing.isRunning() && t.getSpeed() != 0 && assembly != null && assembly.isAlive()
                    && !assembly.isStalled() && assembly.getContraption() != null
                    ? assembly.getContraption().getBlocks().size() : 0;
        });
        local("rpm", t -> Math.abs((long)t.getSpeed()));
        local("positive_rpm", t -> Math.max(0, (long)t.getSpeed()));
        local("negative_rpm", t -> Math.max(0, -(long)t.getSpeed()));
        local("turning", t -> t.getSpeed() != 0 && t.isSpeedRequirementFulfilled() ? 1 : 0);
        local("generator_rpm", t -> t.isSource() && t.getSpeed() != 0 ? Math.abs((long)t.getGeneratedSpeed()) : 0);
        shared("overstressed", (t, n) -> t.isOverStressed() ? 1 : 0);
        shared("members", (t, n) -> n.getSize());
        shared("capacity", (t, n) -> Units.whole(CAPACITY.getFloat(n)));
        shared("stress", (t, n) -> Units.whole(STRESS.getFloat(n)));
        shared("spare_capacity", (t, n) -> Units.whole(Math.max(0D, (double)CAPACITY.getFloat(n) - STRESS.getFloat(n))));
        shared("utilization", (t, n) -> Units.utilization(STRESS.getFloat(n), CAPACITY.getFloat(n)));
    }

    // 0.3.2g exposes only a creating lookup and mutating recalculation methods.
    // Read the last committed network snapshot without touching unloaded machinery.
    private static final Field NETWORKS = field(TorquePropagator.class, "networks");
    private static final Field CAPACITY = field(KineticNetwork.class, "currentCapacity");
    private static final Field STRESS = field(KineticNetwork.class, "currentStress");

    private static Field field(Class<?> type, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | SecurityException missing) {
            return null;
        }
    }

    private static KineticNetwork network(TileEntity tile) {
        if (!(tile instanceof KineticTileEntity) || NETWORKS == null) return null;
        KineticTileEntity k = (KineticTileEntity) tile;
        if (!k.hasNetwork() || k.networkDirty) return null;
        try {
            Map<?, ?> worlds = (Map<?, ?>) NETWORKS.get(null);
            Map<?, ?> networks = (Map<?, ?>) worlds.get(k.getLevel());
            if (networks == null) return null;
            KineticNetwork n = (KineticNetwork) networks.get(k.network);
            return n != null && n.initialized && n.members.containsKey(k) ? n : null;
        } catch (IllegalAccessException unavailable) {
            return null;
        }
    }

    private interface Snapshot {
        long read(KineticTileEntity tile, KineticNetwork network) throws IllegalAccessException;
    }

    private static void shared(String id, Snapshot probe) {
        Metrics.register(ID + ":" + id, "minecraft:item/iron_ingot", (tile, filter) -> {
            KineticNetwork n = network(tile);
            if (n == null || CAPACITY == null || STRESS == null || !matches(tile, filter)) return -1;
            try {
                return probe.read((KineticTileEntity) tile, n);
            } catch (IllegalAccessException unavailable) {
                return -1;
            }
        }, LegacyMetrics::network);
    }

    private static void local(String name, java.util.function.ToLongFunction<KineticTileEntity> probe) {
        Metrics.register(ID + ":" + name, "minecraft:item/compass_00", (tile, filter) -> {
            if (!(tile instanceof KineticTileEntity) || !matches(tile, filter)) return -1;
            KineticTileEntity kinetic = (KineticTileEntity) tile;
            return kinetic.hasNetwork() && !kinetic.networkDirty ? probe.applyAsLong(kinetic) : -1;
        });
    }
}

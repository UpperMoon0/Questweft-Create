package dev.nstut.questweft.create;

import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity;
import com.simibubi.create.content.kinetics.KineticNetwork;

import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.server.level.ServerLevel;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.api.Metrics.Failure;
import dev.nstut.questweft.create.mixin.KineticSnapshot;
import dev.nstut.questweft.create.mixin.TorqueNetworks;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod("questweft_create")
public final class QuestweftCreate {
    public QuestweftCreate() {
        IEventBus bus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::setup);
        RecipeCompletions.listen();
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(QuestweftCreate::register);
    }

    private static void register() {
        ProviderRules.register();
        OptionalIntegrations.register();
        RecipeCompletions.register();
        RailFreight.register();
        kinetic("rpm", "compass_00", k -> Units.whole(Math.abs(k.getSpeed())));
        kinetic("positive_rpm", "arrow", k -> Units.whole(Math.max(0, k.getSpeed())));
        kinetic("negative_rpm", "spectral_arrow", k -> Units.whole(Math.max(0, -k.getSpeed())));
        kinetic("turning", "clock_00", k -> k.getSpeed() != 0 && k.isSpeedRequirementFulfilled() ? 1 : 0);
        shared("overstressed", "redstone", k -> k.isOverStressed() ? 1 : 0);
        kinetic("generator_rpm", "feather", k ->
            k.isSource() && k.getSpeed() != 0 ? Units.whole(Math.abs(k.getGeneratedSpeed())) : 0);
        network("capacity", "iron_ingot", n -> Units.whole(n.questweft$capacity()));
        network("stress", "iron_pickaxe", n -> Units.whole(n.questweft$stress()));
        network("spare_capacity", "gold_ingot", n -> Units.whole(Math.max(0,
            (double) n.questweft$capacity() - n.questweft$stress())));
        network("utilization", "comparator", n -> Units.utilization(n.questweft$stress(), n.questweft$capacity()));
        shared("sources", "feather", k -> topology(k, true));
        shared("consumers", "iron_pickaxe", k -> topology(k, false));
        shared("loaded_members", "chain", k -> {
            var current = (KineticNetwork) networkIdentity(k);
            return current == null ? -1 : current.members.keySet().stream().filter(QuestweftCreate::loaded).count();
        });
        network("members", "chain", KineticSnapshot::questweft$size);

        kinetic("moving_blocks", "stick", QuestweftCreate::movingBlocks);
        kinetic("moving_actors", "piston", t -> {
            if (!(t instanceof MechanicalBearingBlockEntity bearing)) return -1;
            if (movingBlocks(t) == 0) return 0;
            return bearing.getMovedContraption().getContraption().getActors().size();
        });
        kinetic("bearing", "stick", t -> t instanceof MechanicalBearingBlockEntity ? (movingBlocks(t) > 0 ? 1 : 0) : -1);
        kinetic("windmill", "white_wool", t -> t instanceof WindmillBearingBlockEntity
                ? (movingBlocks(t) > 0 && t.getGeneratedSpeed() != 0 ? 1 : 0) : -1);
        kinetic("water_wheel", "water_bucket", t -> t instanceof WaterWheelBlockEntity
                ? (t.getGeneratedSpeed() != 0 && t.getSpeed() != 0 ? 1 : 0) : -1);
        kinetic("generated_su", "gold_ingot", t -> localStress(t, true));
        kinetic("consumed_su", "iron_pickaxe", t -> localStress(t, false));

        task("steam_rpm", "blaze_rod", PoweredShaftBlockEntity.class, shaft ->
            shaft.enginePos != null && shaft.engineEfficiency > 0 && shaft.getSpeed() != 0
                ? Units.whole(Math.abs(shaft.getGeneratedSpeed())) : 0);
        task("boiler_level", "blaze_powder", FluidTankBlockEntity.class, tank -> {
            if (!tank.isController()) return -1;
            var boiler = tank.boiler;
            if (boiler.attachedEngines == 0 || boiler.passiveHeat) return 0;
            return Units.boiler(boiler.getMaxHeatLevelForBoilerSize(tank.getTotalTankSize()),
                boiler.getMaxHeatLevelForWaterSupply(), boiler.activeHeat);
        });
        task("boiler_water", "water_bucket", FluidTankBlockEntity.class, tank ->
            !tank.isController() ? -1 : tank.boiler.attachedEngines == 0 ? 0 : Units.whole(tank.boiler.waterSupply));
        task("attached_engines", "coal", FluidTankBlockEntity.class, tank ->
            tank.isController() ? tank.boiler.attachedEngines : -1);
        task("docked_carriages", "minecart", StationBlockEntity.class, station -> {
            var stop = station.getStation();
            if (stop == null) return -1;
            var train = stop.getPresentTrain();
            return train == null || train.derailed ? 0 : train.carriages.size();
        });
        task("stock_link", "repeater", PackagerLinkBlockEntity.class, link -> {
            if (!(link.getLevel() instanceof ServerLevel level) || link.behaviour == null) return -1;
            var source = link.getBlockPos().relative(
                link.getBulbFacing(link.getBlockState()).getOpposite());
            if (level.getChunkSource().getChunkNow(source.getX() >> 4, source.getZ() >> 4) == null) return -1;
            return link.getPackager() == null ? 0 : 1;
        });
        task("queued_batches", "leather", PackagerBlockEntity.class, packager ->
            packager.queuedExitingPackages.size());
        task("flowing_faces", "bucket", SmartBlockEntity.class, block -> {
            var pipes = block.getBehaviour(FluidTransportBehaviour.TYPE);
            if (pipes == null || pipes.interfaces == null) return -1;
            return pipes.interfaces.values().stream().filter(c -> c.hasFlow() && c.hasPressure()).count();
        });
        task("pressurized_faces", "water_bucket", SmartBlockEntity.class, block -> {
            var pipes = block.getBehaviour(FluidTransportBehaviour.TYPE);
            if (pipes == null || pipes.interfaces == null) return -1;
            int count = 0;
            for (var connection : pipes.interfaces.values()) {
                if (connection.hasPressure()) count++;
            }
            return count;
        });
        task("active_panels", "paper", FactoryPanelBlockEntity.class, gauge ->
            gauge.panels.values().stream().filter(p -> p.isActive() && !p.getFilter().isEmpty()).count());
        task("satisfied_panels", "paper", FactoryPanelBlockEntity.class, gauge ->
            gauge.panels.values().stream().filter(p -> p.isActive() && !p.waitingForNetwork &&
                p.getAmount() > 0 && !p.getFilter().isEmpty() && p.satisfied).count());
    }

    private static void network(String id, String icon, ToLongFunction<KineticSnapshot> measure) {
        shared(id, icon, k -> measure.applyAsLong((KineticSnapshot) k));
    }

    private static void shared(String id, String icon, ToLongFunction<KineticBlockEntity> measure) {
        task(id, icon, KineticBlockEntity.class, measure, QuestweftCreate::networkIdentity);
    }

    private static boolean loaded(BlockEntity target) {
        if (target.isRemoved() || !(target.getLevel() instanceof ServerLevel level)) return false;
        var pos = target.getBlockPos();
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null
                && level.getBlockEntity(pos) == target;
    }

    private static Object networkIdentity(BlockEntity entity) {
        if (!(entity instanceof KineticBlockEntity member) || !loaded(member)) return null;
        if (!member.hasNetwork() || member.networkDirty) return Metrics.absent(Failure.NETWORK);
        var networks = TorqueNetworks.questweft$networks().get(member.getLevel());
        if (networks == null) return Metrics.absent(Failure.NETWORK);
        var network = networks.get(member.network);
        return network != null && network.initialized && network.members.containsKey(member) ? network : Metrics.absent(Failure.NETWORK);
    }

    private static void kinetic(String id, String icon, ToLongFunction<KineticBlockEntity> measure) {
        task(id, icon, KineticBlockEntity.class, k ->
            k.hasNetwork() && !k.networkDirty ? measure.applyAsLong(k) : Metrics.unavailable(Failure.NETWORK));
    }

    private static <T extends BlockEntity> void task(String id, String icon, Class<T> type, ToLongFunction<T> measure) {
        task(id, icon, type, measure, target -> target);
    }

    private static <T extends BlockEntity> void task(String id, String icon, Class<T> type,
            ToLongFunction<T> measure, Function<BlockEntity, Object> identity) {
        Metrics.register("questweft_create:" + id, "minecraft:item/" + icon, (target, filter) -> {
            if (!type.isInstance(target) || !loaded(target)) return -1;
            if (!filter.isBlank() && !filter.equals(BuiltInRegistries.BLOCK.getKey(
                    target.getBlockState().getBlock()).toString())) return -1;
            return measure.applyAsLong(type.cast(target));
        }, identity);
    }

    private static long movingBlocks(KineticBlockEntity t) {
        if (!(t instanceof MechanicalBearingBlockEntity bearing)) return -1;
        var moved = bearing.getMovedContraption();
        if (!bearing.isRunning() || bearing.getSpeed() == 0 || moved == null || !moved.isAlive()
                || moved.isStalled() || moved.getContraption() == null) return 0;
        return moved.getContraption().getBlocks().size();
    }

    // Use the network's committed member coefficients without creating or recalculating a network.
    private static long topology(KineticBlockEntity tile, boolean sources) {
        KineticNetwork network = (KineticNetwork) networkIdentity(tile);
        if (network == null) return -1;
        var coefficients = sources ? network.sources : network.members;
        return coefficients.entrySet().stream().filter(entry -> entry.getValue() > 0 && loaded(entry.getKey())).count();
    }

    private static long localStress(KineticBlockEntity tile, boolean supply) {
        KineticNetwork snapshot = (KineticNetwork) networkIdentity(tile);
        if (snapshot == null || supply && !snapshot.sources.containsKey(tile)) return -1;
        return Units.whole(supply ? snapshot.getActualCapacityOf(tile) : snapshot.getActualStressOf(tile));
    }
}

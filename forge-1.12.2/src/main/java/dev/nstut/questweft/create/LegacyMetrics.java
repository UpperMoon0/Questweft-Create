package dev.nstut.questweft.create;

import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.melonstudios.createlegacy.tileentity.*;
import com.melonstudios.createlegacy.tileentity.abstractions.AbstractTileEntityBearing;
import com.melonstudios.createlegacy.tileentity.abstractions.AbstractTileEntityKinetic;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.api.Objective;
import dev.nstut.questweft.api.Objective.Picker;
import dev.nstut.questweft.api.Objective.Problem;
import java.util.function.ToLongFunction;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid = LegacyMetrics.ID, name = "Questweft Create", acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:questweft@[0.0.1,);required-after:create@[0.2.0a];required-after:ftbquests")
@Mod.EventBusSubscriber(modid = LegacyMetrics.ID)
public final class LegacyMetrics {
    static final String ID = "questweft_create";

    @SubscribeEvent
    public static void register(RegistryEvent.Register<TaskType> event) {
        dev.nstut.questweft.api.Processing.register(event, ID + ":milling", "minecraft:items/wheat");
        dev.nstut.questweft.api.Processing.register(event, ID + ":cutting", "minecraft:items/iron_axe");
        dev.nstut.questweft.api.Processing.register(event, ID + ":washing", "minecraft:items/bucket_water");
        dev.nstut.questweft.api.Processing.register(event, ID + ":cooking", "minecraft:items/beef_cooked");
        dev.nstut.questweft.api.Processing.register(event, ID + ":world_pressing", "minecraft:items/iron_ingot");
        dev.nstut.questweft.api.Processing.register(event, ID + ":depot_pressing", "minecraft:items/iron_ingot");
        network(event, "capacity", s -> s.capacity);
        network(event, "stress", s -> s.stress);
        network(event, "spare_capacity", s -> s.spare);
        network(event, "utilization", s -> s.utilization);
        network(event, "members", s -> s.members);
        network(event, "overstressed", s -> s.overloaded);
        kinetic(event, "rpm", t -> Rotation.rpm(t.speed(), 0));
        kinetic(event, "positive_rpm", t -> Rotation.rpm(t.speed(), 1));
        kinetic(event, "negative_rpm", t -> Rotation.rpm(t.speed(), -1));
        kinetic(event, "turning", t -> t.speed() == 0 ? 0 : 1);
        Objective.flag(ID + ":turning");
        Objective.flag(ID + ":overstressed");
        kinetic(event, "generator_rpm", t -> generator(t) ? Rotation.rpm(t.generatedRPM(), 0) : -1);
        kinetic(event, "generated_su", t -> generator(t)
                ? Rotation.stress(t.generatedRPM(), t.generatedSUMarkiplier()) : -1);
        kinetic(event, "consumed_su", t -> t instanceof TileEntityFan && !neighbors(t) ? -1
                : Rotation.stress(t.speed(), t.consumedStressMarkiplier()));
        kinetic(event, "water_wheel", t -> t instanceof TileEntityWaterWheel
                ? (t.generatedRPM() != 0 && t.speed() != 0 ? 1 : 0) : -1);
        kinetic(event, "flywheel", t -> t instanceof TileEntityFlywheel && neighbors(t)
                ? (t.generatedRPM() != 0 && t.speed() != 0 ? 1 : 0) : -1);
        kinetic(event, "bearing", t -> t instanceof AbstractTileEntityBearing
                ? (((AbstractTileEntityBearing)t).isAssembled() && t.speed() != 0 ? 1 : 0) : -1);
        kinetic(event, "press_motion", t -> t instanceof TileEntityPress
                ? (((TileEntityPress)t).getProgress() > 0 && t.speed() != 0 ? 1 : 0) : -1);
        Objective.register(ID + ":burner_ticks", Picker.BLOCK, "ticks", tile -> Problem.UNKNOWN);
        BlockFilters.register("burner_ticks");
        Metrics.register(event, ID + ":burner_ticks", "minecraft:items/blaze_powder", (tile, filter) -> {
            if (!(tile instanceof TileEntityBlazeBurner) || !matches(tile, filter)) return -1;
            TileEntityBlazeBurner burner = (TileEntityBlazeBurner)tile;
            return burner.isLockedState() ? -1 : Math.max(0, burner.getTicksRemaining());
        });
    }

    @SubscribeEvent
    public static void endTick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) Networks.expire();
    }

    private static boolean generator(AbstractTileEntityKinetic tile) {
        if (tile instanceof TileEntityFlywheel || tile instanceof TileEntityFan) return neighbors(tile);
        return tile instanceof TileEntityWaterWheel || tile instanceof TileEntityHandCrank;
    }

    // Legacy flywheels read the furnace three blocks away. Avoid touching unloaded neighbors.
    private static boolean neighbors(TileEntity tile) {
        return tile.getWorld().isAreaLoaded(tile.getPos(), 3, false);
    }

    private static boolean matches(TileEntity tile, String filter) {
        return Networks.current(tile) && (filter.isEmpty() || filter.equals(String.valueOf(tile.getBlockType().getRegistryName())));
    }

    private static void network(RegistryEvent.Register<TaskType> event, String name,
                                ToLongFunction<Networks.Snapshot> read) {
        Objective.register(ID + ":" + name, Picker.BLOCK, "", tile -> Problem.UNKNOWN);
        BlockFilters.register(name);
        Metrics.register(event, ID + ":" + name, "minecraft:items/compass_16", (tile, filter) -> {
            if (!(tile instanceof AbstractTileEntityKinetic) || !matches(tile, filter)) return -1;
            Networks.Snapshot state = Networks.request(tile);
            return state == null ? -1 : read.applyAsLong(state);
        }, Networks::identity);
    }

    private static void kinetic(RegistryEvent.Register<TaskType> event, String name,
                                ToLongFunction<AbstractTileEntityKinetic> read) {
        Objective.register(ID + ":" + name, Picker.BLOCK, name.endsWith("rpm") ? "RPM"
                : name.endsWith("_su") ? "SU" : "", tile -> Problem.UNKNOWN);
        BlockFilters.register(name);
        Metrics.register(event, ID + ":" + name, "minecraft:items/compass_16", (tile, filter) -> {
            if (!(tile instanceof AbstractTileEntityKinetic) || !matches(tile, filter)) return -1;
            AbstractTileEntityKinetic kinetic = (AbstractTileEntityKinetic)tile;
            return Float.isFinite(kinetic.speed()) ? read.applyAsLong(kinetic) : -1;
        });
    }
}

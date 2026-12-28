package dev.nstut.questweft.create;

import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import net.createmod.catnip.data.Couple;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.TrackMaterial;
import net.minecraft.world.phys.Vec3;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.GlobalPackagePort;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ftb.mods.ftbquests.quest.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("questweft_create")
@PrefixGameTestTemplate(false)
public final class RailGameTest {
    private static void bind(MinecraftServer server, UUID team, BlockEntity target) {
        try {
            var type = Class.forName("dev.nstut.questweft.Bindings");
            var of = type.getDeclaredMethod("of", MinecraftServer.class);
            var bind = type.getDeclaredMethod("bind", UUID.class, BlockEntity.class);
            of.setAccessible(true);
            bind.setAccessible(true);
            if (!(boolean) bind.invoke(of.invoke(null, server), team, target) && target != null)
                throw new AssertionError("Binding rejected");
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    private static dev.ftb.mods.ftbquests.quest.task.Task operation(Quest quest, long id,
            String key, String output, String recipe) {
        var task = TaskTypes.TYPES.get(ResourceLocation.parse("questweft_create:" + key)).createTask(id, quest);
        var settings = new CompoundTag();
        settings.putLong("count", 3);
        settings.putString("recipe", recipe);
        settings.putString("output", output);
        task.readData(settings);
        task.onCreated();
        return task;
    }

    private static PostboxBlockEntity postbox(GameTestHelper helper, BlockPos pos, String address, GlobalStation station) {
        var level = helper.getLevel();
        level.setBlock(pos, AllBlocks.PACKAGE_POSTBOXES.get(net.minecraft.world.item.DyeColor.WHITE).getDefaultState(), 3);
        var box = (PostboxBlockEntity) level.getBlockEntity(pos);
        station.id = UUID.randomUUID();
        station.blockEntityDimension = level.dimension();
        station.blockEntityPos = pos.above();
        box.trackedGlobalStation = new java.lang.ref.WeakReference<>(station);
        var port = new GlobalPackagePort();
        port.address = address;
        station.connectedPorts.put(pos, port);
        return box;
    }
    @GameTest(template = "empty")
    public static void scheduledDelivery(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var stranger = file.getOrCreateTeamData(UUID.randomUUID());
        var chapter = new Chapter(51702, file, file.getDefaultChapterGroup());
        chapter.onCreated();
        var quest = new Quest(51701, chapter);
        quest.onCreated();
        var task = operation(quest, 51704, "rail_delivery", "minecraft:bread", "");
        file.refreshIDMap();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
        var graph = new TrackGraph();
        var up = new Vec3(0, 1, 0);
        var start = new TrackNode(new TrackNodeLocation(0, 1, 0).in(level), 1, up);
        var end = new TrackNode(new TrackNodeLocation(64, 1, 0).in(level), 2, up);
        graph.addNode(start);
        graph.addNode(end);
        var edge = new TrackEdge(start, end, null, TrackMaterial.ANDESITE);
        graph.putConnection(start, end, edge);
        graph.putConnection(end, start, new TrackEdge(end, start, null, TrackMaterial.ANDESITE));
        var bogey = AllBlocks.SMALL_BOGEY.get();
        var front = new TravellingPoint(start, end, edge, 4 + bogey.getWheelPointSpacing(), false);
        var rear = new TravellingPoint(start, end, edge, 4, false);
        var carriage = new Carriage(new CarriageBogey(bogey, false, new CompoundTag(), front, rear), null, 0) {
            @Override public void manageEntities(net.minecraft.world.level.Level level) {}
        };
        carriage.storage.addBlock(level, level.getBlockState(pos), pos, BlockPos.ZERO, level.getBlockEntity(pos));
        carriage.storage.initialize();
        carriage.presentConductors = Couple.create(true, false);
        var train = new Train(UUID.randomUUID(), UUID.randomUUID(), graph, List.of(carriage), List.of(), false);
        var origin = EdgePointType.STATION.create();
        var target = EdgePointType.STATION.create();
        var source = postbox(helper, pos.east(), "source", origin);
        var destination = postbox(helper, pos.south(), "questweft:bakery", target);
        origin.name = "Farm";
        target.name = "Bakery";
        origin.setLocation(Couple.create(start.getLocation(), end.getLocation()), front.position);
        target.setLocation(Couple.create(start.getLocation(), end.getLocation()), 32);
        graph.addPoint(EdgePointType.STATION, origin);
        graph.addPoint(EdgePointType.STATION, target);
        try {
            bind(level.getServer(), owner.getTeamId(), destination);
            // A manual deposit, excess parcel, mixed parcel and wildcard all stay in inventory.
            var parcel = PackageItem.containing(List.of(new ItemStack(Items.BREAD, 3)));
            PackageItem.addAddress(parcel, "questweft:bakery");
            destination.inventory.setStackInSlot(0, parcel.copy());
            for (int i = 0; i < 4; i++) {
                var mail = switch (i) {
                    case 0 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD, 4)));
                    case 1 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD), new ItemStack(Items.PAPER)));
                    case 2 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD)));
                    default -> parcel.copy();
                };
                PackageItem.addAddress(mail, i == 2 ? "questweft:bak*" : "questweft:bakery");
                source.inventory.setStackInSlot(i, mail);
            }
            origin.reserveFor(train);
            train.arriveAt(origin);
            helper.assertTrue(owner.getProgress(task) == 0 && source.inventory.isEmpty(), "Incorrect dispatch");
            var instruction = new DestinationInstruction();
            instruction.getData().putString("Text", target.name);
            var schedule = new Schedule();
            schedule.cyclic = false;
            var entry = new ScheduleEntry();
            entry.instruction = instruction;
            schedule.entries.add(entry);
            train.runtime.setSchedule(schedule, true);
            for (int i = 0; i < 500 && train.getCurrentStation() != target; i++) train.tick(level);
            helper.assertTrue(train.getCurrentStation() == target && rear.position > 26, "Scheduled train never reached bakery");
            helper.assertTrue(owner.getProgress(task) == 3 && stranger.getProgress(task) == 0, "Incorrect team delivery");
            var mirror = target.connectedPorts.get(destination.getBlockPos()).offlineBuffer;
            for (int i = 0; i <= 4; i++) {
                var actual = destination.inventory.getStackInSlot(i);
                helper.assertTrue(actual.isEmpty() == (i == 4) && ItemStack.matches(actual, mirror.getStackInSlot(i)),
                    "Incorrect inventory or mirror in slot " + i);
            }
            helper.assertTrue(RailFreight.retained(destination, "", true) == 3, "Consumed or manual parcel counted as retained");
            owner.setProgress(task, 0);
            target.runMailTransfer();
            helper.assertTrue(owner.getProgress(task) == 0, "Consumed parcel was credited again");
            System.out.println("Questweft scheduled train delivered three bread and preserved ineligible parcels");
        } finally {
            bind(level.getServer(), owner.getTeamId(), null);
            task.deleteSelf();
            quest.deleteSelf();
            chapter.deleteSelf();
            file.refreshIDMap();
        }
        helper.succeed();
    }
}

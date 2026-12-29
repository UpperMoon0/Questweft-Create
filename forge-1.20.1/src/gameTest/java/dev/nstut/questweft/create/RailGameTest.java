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
import com.simibubi.create.AllItems;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.ftb.mods.ftbquests.quest.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import dev.nstut.questweft.api.EditorRules;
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
        var rule = EditorRules.forMetric(ResourceLocation.parse("questweft_create:rpm"));
        helper.assertTrue(rule.problem("create:millstone").isEmpty(), "Valid kinetic target rejected");
        helper.assertTrue(rule.problem("minecraft:stone").equals("questweft.editor.kinetic"), "Invalid kinetic target accepted");
        helper.assertTrue(rule.problem("create:millstone@up").equals("questweft.editor.unsided"), "Side accepted");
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
        // Build a carriage in the world. The Create assembly pass must find the burner,
        // controls and mounted barrel through the bogey and honey attachments.
        level.setBlock(pos, AllBlocks.SMALL_BOGEY.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X), 3);
        level.setBlock(pos.west(), Blocks.HONEY_BLOCK.defaultBlockState(), 3);
        level.setBlock(pos.east(), Blocks.HONEY_BLOCK.defaultBlockState(), 3);
        level.setBlock(pos.east().above(), Blocks.HONEY_BLOCK.defaultBlockState(), 3);
        level.setBlock(pos.east().above(2), Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(pos.west().above(), AllBlocks.TRAIN_CONTROLS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
        level.setBlock(pos.above(), AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                        com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SMOULDERING), 3);
        var assembly = new com.simibubi.create.content.trains.entity.CarriageContraption(Direction.EAST);
        try {
            helper.assertTrue(assembly.assemble(level, pos) && assembly.hasForwardControls()
                    && assembly.blockConductors.getFirst(), "Missing mounted conductor or controls");
        } catch (com.simibubi.create.content.contraptions.AssemblyException error) {
            throw new AssertionError("Carriage assembly rejected", error);
        }
        var bogeyData = ((com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity)
                level.getBlockEntity(pos)).getBogeyData();
        assembly.removeBlocksFromWorld(level, BlockPos.ZERO);
        assembly.expandBoundsAroundAxis(Direction.Axis.Y);
        // Keep the travelled part of the isolated graph in the test's entity-ticking chunk.
        int edgeX = (pos.getX() & ~15) - 3;
        var graph = new TrackGraph();
        var up = new Vec3(0, 1, 0);
        var start = new TrackNode(new TrackNodeLocation(edgeX, pos.getY(), pos.getZ() + .5).in(level), 1, up);
        var end = new TrackNode(new TrackNodeLocation(edgeX + 32, pos.getY(), pos.getZ() + .5).in(level), 2, up);
        graph.addNode(start);
        graph.addNode(end);
        var edge = new TrackEdge(start, end, null, TrackMaterial.ANDESITE);
        graph.putConnection(start, end, edge);
        graph.putConnection(end, start, new TrackEdge(end, start, null, TrackMaterial.ANDESITE));
        var bogey = AllBlocks.SMALL_BOGEY.get();
        var front = new TravellingPoint(start, end, edge, 4 + bogey.getWheelPointSpacing(), false);
        var rear = new TravellingPoint(start, end, edge, 4, false);
        var carriage = new Carriage(new CarriageBogey(bogey, false, bogeyData, front, rear), null, 0);
        var train = new Train(UUID.randomUUID(), UUID.randomUUID(), graph, List.of(carriage), List.of(), false);
        carriage.setContraption(level, assembly);
        carriage.manageEntities(level);
        var entity = carriage.anyAvailableEntity();
        helper.assertTrue(entity != null && entity.isAlive(), "Train did not spawn in the test chunk");
        var initialX = entity.getX();
        carriage.updateConductors();
        helper.assertTrue(carriage.presentConductors.getFirst(), "Blaze conductor was lost on spawn");
        var origin = EdgePointType.STATION.create();
        var target = EdgePointType.STATION.create();
        var source = postbox(helper, pos.east(), "source", origin);
        var destination = postbox(helper, pos.south(), "questweft:bakery", target);
        origin.name = "Farm";
        target.name = "Bakery";
        origin.setLocation(Couple.create(start.getLocation(), end.getLocation()), front.position);
        target.setLocation(Couple.create(start.getLocation(), end.getLocation()), 15);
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
            helper.assertTrue(train.getCurrentStation() == target && rear.position > 9, "Scheduled train never reached bakery");
            helper.assertTrue(entity.isAlive() && carriage.anyAvailableEntity() == entity
                    && entity.getX() > initialX + 5, "Carriage entity did not travel with the train");
            System.out.println("Questweft assembled and moved a carriage entity with a blaze conductor");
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
            entity.discard();
            bind(level.getServer(), owner.getTeamId(), null);
            task.deleteSelf();
            quest.deleteSelf();
            chapter.deleteSelf();
            file.refreshIDMap();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 330)
    public static void interruptedShaftProduction(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var stranger = file.getOrCreateTeamData(UUID.randomUUID());
        var chapter = new Chapter(51902, file, file.getDefaultChapterGroup());
        chapter.onCreated();
        var quest = new Quest(51901, chapter);
        quest.onCreated();
        var cutting = operation(quest, 51904, "cutting", "create:shaft", "create:cutting/andesite_alloy");
        file.refreshIDMap();
        var motorPos = helper.absolutePos(new BlockPos(0, 1, 1));
        var shaftPos = motorPos.east();
        var machinePos = shaftPos.east();
        var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        level.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        level.setBlock(shaftPos, shaft, 3);
        level.setBlock(machinePos, AllBlocks.MECHANICAL_SAW.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP)
                .setValue(com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true), 3);
        var saw = (com.simibubi.create.content.kinetics.saw.SawBlockEntity) level.getBlockEntity(machinePos);
        var motor = (com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) level.getBlockEntity(motorPos);
        bind(level.getServer(), owner.getTeamId(), saw);
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(saw.hasNetwork() && saw.getSpeed() == 16, "Disconnected or reversed saw");
            saw.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE)
                    .setFilter(new ItemStack(AllBlocks.SHAFT.get()));
            var alloy = new ItemStack(AllItems.ANDESITE_ALLOY.get());
            helper.assertTrue(saw.inventory.insertItem(0, alloy, false).isEmpty(), "Saw rejected alloy");
            helper.assertTrue(saw.inventory.recipeDuration == 200, "Unexpected shaft recipe");
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(saw.inventory.remainingTime > 160 && saw.inventory.remainingTime < 200, "Saw timer did not advance");
            level.removeBlock(shaftPos, false);
        });
        float[] paused = new float[1];
        helper.runAtTickTime(40, () -> paused[0] = saw.inventory.remainingTime);
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(saw.getSpeed() == 0 && saw.inventory.remainingTime == paused[0], "Unpowered saw ran");
            helper.assertTrue(owner.getProgress(cutting) == 0 && !saw.inventory.appliedRecipe, "Paused operation got credit");
            level.setBlock(shaftPos, shaft, 3);
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(saw.getSpeed() == 16 && saw.inventory.remainingTime < paused[0], "Disconnected shaft after rebuild");
            helper.assertTrue(owner.getProgress(cutting) == 0, "Early sawing credit");
        });
        helper.runAtTickTime(246, () -> {
            var product = saw.inventory.getStackInSlot(1);
            helper.assertTrue(saw.inventory.appliedRecipe && saw.inventory.getStackInSlot(0).isEmpty()
                    && product.is(AllBlocks.SHAFT.get().asItem()) && product.getCount() == 6, "Missing six shafts");
            helper.assertTrue(owner.getProgress(cutting) == 1 && stranger.getProgress(cutting) == 0, "Incorrect saw attribution");
        });
        helper.runAtTickTime(275, () -> motor.generatedSpeed.setValue(-32));
        helper.runAtTickTime(290, () -> {
            try {
                helper.assertTrue(saw.getSpeed() == -32 && saw.inventory.isEmpty(), "Reverse rotation or ejection failed");
                helper.assertTrue(owner.getProgress(cutting) == 1 && stranger.getProgress(cutting) == 0, "Saw credited twice");
                System.out.println("Questweft powered saw 200 tick recipe, shaft split, rebuild, reversal, six shafts and one credit passed");
            } finally {
                bind(level.getServer(), owner.getTeamId(), null);
                cutting.deleteSelf();
                quest.deleteSelf();
                chapter.deleteSelf();
                file.refreshIDMap();
            }
            helper.succeed();
        });
    }
}

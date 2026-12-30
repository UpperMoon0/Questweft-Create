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
    static void bind(MinecraftServer server, UUID team, BlockEntity target) {
        try {
            var type = Class.forName("dev.nstut.questweft.Bindings");
            var of = type.getDeclaredMethod("of", MinecraftServer.class);
            var bind = type.getDeclaredMethod(target == null ? "bind" : "add", UUID.class, BlockEntity.class);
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
        var task = TaskTypes.TYPES.get(ResourceLocation.parse(key.startsWith("questweft:") ? key : "questweft_create:" + key)).createTask(id, quest);
        var settings = new CompoundTag();
        settings.putLong("count", key.equals("pumped_fluid") ? 2000 : key.equals("cutting_output") ? 6 : key.startsWith("questweft:") ? 128 : key.startsWith("mill") ? 64 : 3);
        settings.putString("scope", "LINKED");
        settings.putString("recipe", recipe);
        if (key.equals("pumped_fluid")) {
            settings.putString("recipe", "example:old_pump");
            settings.putString("input", "minecraft:stone");
        }
        settings.putString("output", output);
        task.readData(settings);
        task.onCreated();
        return task;
    }

    private static void staleFilters(GameTestHelper test, Quest quest) {
        var saved = new CompoundTag();
        saved.putString("recipe", "example:old");
        saved.putString("input", "minecraft:iron_ingot");
        saved.putString("output", "minecraft:diamond");
        saved.putLong("count", 5);
        var sender = TaskTypes.TYPES.get(ResourceLocation.parse("questweft_create:deploying")).createTask(51930, quest);
        sender.readData(saved);
        for (var id : List.of("mechanical_crafting", "washing", "blasting", "smoking", "haunting",
                "draining", "filling", "package_pickup", "unpacking", "pumped_fluid", "fluid_transfer", "deploying",
                "filling_output", "mechanical_crafting_output", "mixing", "compacting")) {
            boolean recipeOnly = id.equals("mixing") || id.equals("compacting");
            if (recipeOnly) {
                var key = ResourceLocation.parse("questweft_create:" + id);
                test.assertTrue(EditorRules.recipeSupported(key) && !EditorRules.inputSupported(key)
                        && !EditorRules.outputSupported(key), "Impossible basin selectors for " + id);
            }
            var target = TaskTypes.TYPES.get(ResourceLocation.parse("questweft_create:" + id)).createTask(51931, quest);
            var expectedInput = recipeOnly || id.startsWith("mechanical_crafting") || id.equals("pumped_fluid") || id.equals("fluid_transfer") ? "" : "minecraft:iron_ingot";
            for (boolean wire : new boolean[]{false, true}) {
                if (wire) {
                    var packet = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
                    try {
                        sender.writeNetData(packet);
                        target.readNetData(packet);
                        test.assertTrue(!packet.isReadable(), "Unexpected processing data");
                    } finally {
                        packet.release();
                    }
                } else target.readData(saved);
                var data = new CompoundTag();
                target.writeData(data);
                test.assertTrue(data.getString("recipe").equals(recipeOnly || id.equals("deploying") ? "example:old" : "")
                        && data.getString("input").equals(expectedInput)
                        && data.getString("output").equals(recipeOnly ? "" : "minecraft:diamond") && data.getLong("count") == 5,
                        "Incorrect filters on " + id + " wire=" + wire);
            }
        }
        System.out.println("Questweft 13 recipe-free selectors, mixing/compacting recipe only, deploying control passed NBT and wire");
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
            for (int i = 0; i < 6; i++) {
                var mail = switch (i) {
                    case 0 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD, 4)));
                    case 1 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD), new ItemStack(Items.PAPER)));
                    case 2 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD)));
                    case 3 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD)));
                    case 4 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD, 2)));
                    default -> parcel.copy();
                };
                PackageItem.addAddress(mail, i == 2 ? "questweft:bak*" : i == 5 ? "questweft:elsewhere" : "questweft:bakery");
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
            train.runtime.paused = true;
            for (int i = 0; i < 40; i++) train.tick(level);
            helper.assertTrue(train.getCurrentStation() == origin && owner.getProgress(task) == 0,
                    "Interrupted departure delivered a package");
            train.runtime.paused = false;
            for (int i = 0; i < 500 && train.getCurrentStation() != target; i++) train.tick(level);
            helper.assertTrue(train.getCurrentStation() == target && rear.position > 9, "Scheduled train never reached bakery");
            helper.assertTrue(entity.isAlive() && carriage.anyAvailableEntity() == entity
                    && entity.getX() > initialX + 5, "Carriage entity did not travel with the train");
            System.out.println("Questweft assembled and moved a carriage entity with a blaze conductor");
            helper.assertTrue(owner.getProgress(task) == 3 && stranger.getProgress(task) == 0, "Incorrect team delivery");
            var cargo = carriage.storage.getAllItems();
            int undelivered = 0;
            for (int i = 0; i < cargo.getSlots(); i++) {
                var remaining = cargo.getStackInSlot(i);
                if (remaining.isEmpty()) continue;
                helper.assertTrue(PackageItem.isPackage(remaining)
                        && "questweft:elsewhere".equals(PackageItem.getAddress(remaining)), "Unexpected freight");
                undelivered++;
            }
            helper.assertTrue(undelivered == 1, "Wrong destination delivered");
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
            System.out.println("Questweft scheduled train paused 40 ticks, delivered 1+2 bread, kept wrong destination aboard and preserved ineligible parcels");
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

    @GameTest(template = "empty", timeoutTicks = 660)
    public static void interruptedShaftProduction(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var stranger = file.getOrCreateTeamData(UUID.randomUUID());
        var workshop = new WorkshopChecks(helper);
        FlowChecks.install(helper);
        var chapter = new Chapter(51902, file, file.getDefaultChapterGroup());
        chapter.onCreated();
        var quest = new Quest(51901, chapter);
        quest.onCreated();
        var flour = operation(quest, 51909, "milling_output", "create:wheat_flour", "create:milling/wheat");
        var seeds = operation(quest, 51910, "milling_extra", "minecraft:wheat_seeds", "create:milling/wheat");
        var milled = operation(quest, 51911, "milling", "", "create:milling/wheat");
        var returns = operation(quest, 51912, "milling_output", "minecraft:bucket", "");
        var missed = operation(quest, 51913, "milling_output", "", "questweft_create:failed_milk_roll");
        var shafts = operation(quest, 51905, "cutting_output", "create:shaft", "create:cutting/andesite_alloy");
        var wrong = operation(quest, 51906, "cutting_output", "minecraft:stick", "");
        var water = operation(quest, 51907, "pumped_fluid", "minecraft:water", "");
        var lava = operation(quest, 51908, "pumped_fluid", "minecraft:lava", "");
        var cutting = operation(quest, 51904, "cutting", "create:shaft", "create:cutting/andesite_alloy");
        var coreMilk = operation(quest, 51921, "questweft:item_production", "", "questweft_create:failed_milk_roll");
        var coreWheat = operation(quest, 51922, "questweft:item_production", "", "create:milling/wheat");
        var coreSeeds = operation(quest, 51923, "questweft:item_production", "minecraft:wheat_seeds", "create:milling/wheat");
        var dependent = new Quest(51914, chapter);
        dependent.onCreated();
        dependent.addDependency(shafts);
        var locked = operation(dependent, 51915, "cutting", "create:shaft", "");
        var coreLocked = operation(dependent, 51924, "questweft:item_production", "create:shaft", "create:cutting/andesite_alloy");
        file.refreshIDMap();
        helper.assertTrue(!dependent.areDependenciesComplete(owner), "Dependent task started unlocked");
        OptionalChecks.install(helper, quest);
        staleFilters(helper, quest);
        var diamonds = operation(quest, 51929, "deploying_output", "minecraft:diamond", "");
        var deployed = operation(quest, 51925, "deploying", "", "");
        var washed = operation(quest, 51926, "washing", "", "example:old_fan");
        var deployBucket = operation(quest, 51927, "deploying", "minecraft:bucket", "");
        var fanBucket = operation(quest, 51928, "washing", "minecraft:bucket", "");
        file.refreshIDMap();
        var deployPos = new BlockPos(0, 6, 1);
        var fanPos = new BlockPos(2, 6, 1);
        helper.setBlock(deployPos, AllBlocks.DEPLOYER.getDefaultState());
        helper.setBlock(fanPos, AllBlocks.ENCASED_FAN.getDefaultState());
        var deployer = (com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity) helper.getBlockEntity(deployPos);
        var fan = (com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity) helper.getBlockEntity(fanPos);
        bind(level.getServer(), owner.getTeamId(), deployer);
        bind(level.getServer(), owner.getTeamId(), fan);
        helper.runAtTickTime(35, () -> {
            for (int expected = 0; expected < 2; expected++) {
                RemainderChecks.run(helper, deployer, fan, expected == 1);
                helper.assertTrue(owner.getProgress(diamonds) == expected && owner.getProgress(deployed) == expected && owner.getProgress(washed) == expected
                        && owner.getProgress(deployBucket) == 0 && owner.getProgress(fanBucket) == 0
                        && stranger.getProgress(deployed) == 0 && stranger.getProgress(washed) == 0,
                        "Incorrect deploy/fan progress " + owner.getProgress(deployed) + "/" + owner.getProgress(washed));
                System.out.println("Questweft deployed and splashed container inputs, wildcard=" + expected + " bucket=0 rival=0");
            }
        });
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
        var original = level.getBlockEntity(shaftPos);
        var topology = OptionalChecks.probe(quest, ResourceLocation.parse("questweft_create:loaded_members"));
        var rpm = OptionalChecks.probe(quest, ResourceLocation.parse("questweft_create:rpm"));
        var generator = OptionalChecks.probe(quest, ResourceLocation.parse("questweft_create:generator_rpm"));
        var millPos = motorPos.north();
        level.setBlock(millPos.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(millPos, AllBlocks.MILLSTONE.getDefaultState(), 3);
        var mill = (com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity) level.getBlockEntity(millPos);
        var drive = (com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) level.getBlockEntity(millPos.below());
        bind(level.getServer(), owner.getTeamId(), mill);
        helper.runAtTickTime(5, () -> {
            drive.generatedSpeed.setValue(256);
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.BARRIER));
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(mill.getSpeed() == 256 && owner.getProgress(milled) == 0, "Invalid recipe credited or mill stalled");
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT, 16));
            mill.outputInv.setStackInSlot(0, new ItemStack(Items.STONE, 64));
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(mill.inputInv.getStackInSlot(0).getCount() == 16 && owner.getProgress(milled) == 0,
                    "Blocked mill consumed or credited wheat");
            mill.outputInv.setStackInSlot(0, ItemStack.EMPTY);
        });
        helper.runAtTickTime(130, () -> {
            var before = owner.getProgress(milled);
            helper.assertTrue(before > 0 && before < 16, "Reload must interrupt active milling");
            var server = level.getServer();
            var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
            server.managedBlock(reload::isDone);
            reload.join();
            helper.assertTrue(owner.getProgress(milled) == before, "Reload changed completed milling progress");
            System.out.println("Questweft reloaded datapacks during milling after " + before + " wheat");
        });
        helper.runAtTickTime(285, () -> {
            int meal = 0, seed = 0;
            for (int i = 0; i < mill.outputInv.getSlots(); i++) {
                var stack = mill.outputInv.getStackInSlot(i);
                if (stack.is(AllItems.WHEAT_FLOUR.get())) meal += stack.getCount();
                if (stack.is(Items.WHEAT_SEEDS)) seed += stack.getCount();
            }
            helper.assertTrue(meal >= 16 && owner.getProgress(milled) == 16 && owner.getProgress(flour) == meal
                    && owner.getProgress(seeds) == seed && owner.getProgress(coreSeeds) == seed
                    && owner.getProgress(coreWheat) == meal + seed && stranger.getProgress(coreWheat) == 0 && stranger.getProgress(milled) == 0
                    && stranger.getProgress(flour) == 0 && stranger.getProgress(seeds) == 0,
                    "Incorrect wheat credits " + owner.getProgress(milled) + "/" + owner.getProgress(flour) + "/" + owner.getProgress(seeds));
            for (int i = 0; i < mill.outputInv.getSlots(); i++) mill.outputInv.setStackInSlot(i, ItemStack.EMPTY);
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.MILK_BUCKET));
            System.out.println("Questweft blocked mill and 16 wheat -> " + meal + " flour, " + seed + " seeds, rival 0");
        });
        helper.runAtTickTime(310, () -> {
            helper.assertTrue(mill.inputInv.getStackInSlot(0).isEmpty() && mill.outputInv.getStackInSlot(0).is(Items.BUCKET),
                    "Failed roll did not return the milk bucket");
            helper.assertTrue(owner.getProgress(returns) == 0 && owner.getProgress(missed) == 0 && owner.getProgress(coreMilk) == 0,
                    "Container remainder counted as production");
            System.out.println("Questweft failed milk roll returned one bucket, filtered and unfiltered production 0");
        });
        var pumpPos = shaftPos.above(3);
        level.setBlock(pumpPos.below().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        level.setBlock(pumpPos.below(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X), 3);
        level.setBlock(pumpPos.west(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        level.setBlock(pumpPos.east(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        level.setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        var pump = (com.simibubi.create.content.fluids.pump.PumpBlockEntity) level.getBlockEntity(pumpPos);
        var from = (com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pumpPos.west());
        var to = (com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pumpPos.east());
        bind(level.getServer(), owner.getTeamId(), pump);
        var flow = OptionalChecks.probe(quest, ResourceLocation.parse("questweft_create:flowing_faces"));
        long[] faces = {0};
        for (int tick = 11; tick < 140; tick++)
            helper.runAtTickTime(tick, () -> faces[0] = Math.max(faces[0], flow.read(pump, "")));
        helper.runAtTickTime(10, () -> {
            var fluid = new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500);
            from.getTankInventory().fill(fluid, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(pump.getSpeed() != 0, "Disconnected pump");
            helper.assertTrue(saw.hasNetwork() && saw.getSpeed() == 16, "Disconnected or reversed saw");
            saw.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE)
                    .setFilter(new ItemStack(AllBlocks.SHAFT.get()));
            var alloy = new ItemStack(AllItems.ANDESITE_ALLOY.get());
            helper.assertTrue(saw.inventory.insertItem(0, alloy, false).isEmpty(), "Saw rejected alloy");
            helper.assertTrue(saw.inventory.recipeDuration == 200, "Unexpected shaft recipe");
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(saw.inventory.remainingTime > 160 && saw.inventory.remainingTime < 200, "Saw timer did not advance");
            helper.assertTrue(topology.read(motor, "") == 3 && topology.read(saw, "") == 3
                    && generator.read(motor, "") == 16 && generator.read(saw, "") == 0, "Connected topology");
            level.removeBlock(shaftPos, false);
        });
        float[] paused = new float[1];
        helper.runAtTickTime(40, () -> paused[0] = saw.inventory.remainingTime);
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(topology.read(motor, "") == 1 && topology.read(saw, "") < 0
                    && rpm.read(original, "") < 0, "Detached members retained");
            helper.assertTrue(saw.getSpeed() == 0 && saw.inventory.remainingTime == paused[0], "Unpowered saw ran");
            helper.assertTrue(owner.getProgress(cutting) == 0 && !saw.inventory.appliedRecipe, "Paused operation got credit");
            level.setBlock(shaftPos, shaft, 3);
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(topology.read(motor, "") == 3 && topology.read(saw, "") == 3
                    && rpm.read(original, "") < 0 && rpm.read(level.getBlockEntity(shaftPos), "") == 16,
                    "Stale or duplicated shaft after merge");
            System.out.println("Questweft motor topology 3/1/3, stale shaft unavailable, new shaft 16 RPM");
            helper.assertTrue(saw.getSpeed() == 16 && saw.inventory.remainingTime < paused[0], "Disconnected shaft after rebuild");
            helper.assertTrue(owner.getProgress(cutting) == 0, "Early sawing credit");
        });
        helper.runAtTickTime(246, () -> {
            var product = saw.inventory.getStackInSlot(1);
            helper.assertTrue(saw.inventory.appliedRecipe && saw.inventory.getStackInSlot(0).isEmpty()
                    && product.is(AllBlocks.SHAFT.get().asItem()) && product.getCount() == 6, "Missing six shafts");
            helper.assertTrue(owner.getProgress(cutting) == 1 && stranger.getProgress(cutting) == 0, "Incorrect saw attribution");
            helper.assertTrue(owner.getProgress(shafts) == 6 && stranger.getProgress(shafts) == 0 && owner.getProgress(wrong) == 0,
                    "Incorrect saw output units " + owner.getProgress(shafts));
            helper.assertTrue(dependent.areDependenciesComplete(owner) && owner.getProgress(locked) == 0 && owner.getProgress(coreLocked) == 0,
                    "Saw credited the dependent task on the same commit");
            if (java.nio.file.Files.isRegularFile(java.nio.file.Path.of("config/ftbquests/quests/chapters/create_sawmill.snbt"))) {
                var first = file.getTask(0x5C20010000000021L);
                var second = file.getTask(0x5C20010000000022L);
                helper.assertTrue(first != null && second != null && owner.getProgress(first) == 6
                        && owner.getProgress(second) == 0 && stranger.getProgress(second) == 0,
                        "Imported chapter progress mismatch at operation 1");
                System.out.println("Questweft imported create_sawmill progress 6/0, rival 0");
            }
            System.out.println("Questweft saw unlocked dependent cutting task at 0 while existing cutting task reached 1");
            int amount = to.getTankInventory().getFluidAmount();
            helper.assertTrue(amount == 500 && from.getTankInventory().getFluidAmount() == 0
                    && owner.getProgress(water) == amount && stranger.getProgress(water) == 0 && owner.getProgress(lava) == 0,
                    "Pumped " + amount + " credited " + owner.getProgress(water));
            workshop.power.verify(faces[0] > 0 && faces[0] <= 2, "Direct pump reported no flow");
            System.out.println("Questweft peak flowing faces=" + faces[0]);
            System.out.println("Questweft pump 500 mB water and saw 6 shaft units, zero wrong resource or rival progress");
        });
        helper.runAtTickTime(275, () -> motor.generatedSpeed.setValue(-128));
        helper.runAtTickTime(290, () -> {
            helper.assertTrue(saw.getSpeed() == -128 && saw.inventory.isEmpty(), "Reverse rotation or ejection failed");
            helper.assertTrue(saw.inventory.insertItem(0, new ItemStack(AllItems.ANDESITE_ALLOY.get()), false).isEmpty(),
                    "Saw rejected second alloy");
        });
        helper.runAtTickTime(420, () -> {
            helper.assertTrue(owner.getProgress(locked) == 1 && owner.getProgress(cutting) == 2
                    && owner.getProgress(coreLocked) == 6 && stranger.getProgress(coreLocked) == 0
                    && stranger.getProgress(locked) == 0, "Second batch credits " + owner.getProgress(locked) + "/" + owner.getProgress(cutting) + " remaining " + saw.inventory.remainingTime);
            if (java.nio.file.Files.isRegularFile(java.nio.file.Path.of("config/ftbquests/quests/chapters/create_sawmill.snbt"))) {
                var first = file.getTask(0x5C20010000000021L);
                var second = file.getTask(0x5C20010000000022L);
                helper.assertTrue(first != null && second != null && owner.getProgress(first) == 6
                        && owner.getProgress(second) == 1 && stranger.getProgress(second) == 0,
                        "Imported chapter progress mismatch at operation 2");
                System.out.println("Questweft imported create_sawmill progress 6/1, rival 0");
            }
            System.out.println("Questweft second saw batch advanced dependent to 1, existing to 2, rival 0");
            level.removeBlock(motorPos, false);
            level.setBlock(shaftPos, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
            level.setBlock(motorPos, AllBlocks.HAND_CRANK.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.WEST), 3);
        });
        helper.runAtTickTime(430, () -> {
            var crank = (com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity) level.getBlockEntity(motorPos);
            crank.turn(false);
        });
        helper.runAtTickTime(434, () -> {
            helper.assertTrue(saw.isOverStressed() && saw.getSpeed() == 0, "Crank should stall under 12 SU/RPM");
            var id = ResourceLocation.parse("questweft_create:consumers");
            var network = dev.nstut.questweft.api.Metrics.identity(id, saw);
            helper.assertTrue(network != null && network == dev.nstut.questweft.api.Metrics.identity(id, level.getBlockEntity(motorPos)),
                    "Merged consumers were counted twice");
            level.setBlock(shaftPos, shaft, 3);
        });
        helper.runAtTickTime(445, () -> {
            var crank = (com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity) level.getBlockEntity(motorPos);
            crank.turn(false);
        });
        helper.runAtTickTime(449, () -> {
            try {
                helper.assertTrue(!saw.isOverStressed() && saw.getSpeed() != 0, "Crank failed to recover after load reduction");
                System.out.println("Questweft real hand crank stalled on press + saw and recovered on saw alone");
                helper.assertTrue(owner.getProgress(cutting) == 2 && stranger.getProgress(cutting) == 0, "Saw overcredited");
                System.out.println("Questweft powered saw 200 tick recipe, shaft split, rebuild, reversal and two separate credits passed");
            } finally {
                bind(level.getServer(), owner.getTeamId(), null);
                coreLocked.deleteSelf();
                locked.deleteSelf();
                dependent.deleteSelf();
                for (var task : List.of(cutting, shafts, wrong, water, lava, milled, flour, seeds, returns, missed, coreMilk, coreWheat, coreSeeds, diamonds, deployed, washed, deployBucket, fanBucket)) task.deleteSelf();
                quest.deleteSelf();
                chapter.deleteSelf();
                file.refreshIDMap();
            }
        });
        helper.runAtTickTime(565, () -> {
            workshop.finish();
            helper.succeed();
        });
    }
}

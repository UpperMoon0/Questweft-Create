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
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.ftb.mods.ftbquests.quest.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.create.mixin.KineticSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("questweft_create")
@PrefixGameTestTemplate(false)
public final class MillstoneGameTest {
    @GameTest(template = "empty", timeoutTicks = 1450)
    public static void millWheatThenDisconnect(GameTestHelper helper) {
        if (!TaskTypes.TYPES.containsKey(ResourceLocation.parse(RecipeCompletions.MILL))) {
            helper.fail("FTB Quests did not register milling");
        }
        BlockPos motor = helper.absolutePos(new BlockPos(1, 1, 1));
        var level = helper.getLevel();
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(motor.above(), AllBlocks.MILLSTONE.getDefaultState(), 3);
        var mill = (MillstoneBlockEntity) level.getBlockEntity(motor.above());
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(52101, new Chapter(52102, file, new ChapterGroup(52103, file)));
        var ops = operation(helper, quest, 52104, "milling", "create:wheat_flour", "create:milling/wheat", 100);
        var flour = operation(helper, quest, 52105, "questweft:item_production", "create:wheat_flour", "create:milling/wheat", 100);
        var seeds = operation(helper, quest, 52106, "questweft:item_production", "minecraft:wheat_seeds", "create:milling/wheat", 100);
        var all = operation(helper, quest, 52107, "questweft:item_production", "", "create:milling/wheat", 100);
        var started = new Quest(52108, quest.getChapter());
        var options = new CompoundTag();
        options.putString("dependency_requirement", "all_started");
        started.readData(options, level.registryAccess());
        started.addDependency(quest);
        var dependent = operation(helper, started, 52109, "questweft:item_production", "", "create:milling/wheat", 100);
        helper.assertTrue(!owner.canStartTasks(started), "Mill dependency started before input");
        bind(level.getServer(), owner.getTeamId(), mill);
        mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
        helper.runAtTickTime(210, () -> {
            System.out.println("CREATE_STARTED operations=" + owner.getProgress(ops) + " open=" + owner.getProgress(all)
                    + " dependent=" + owner.getProgress(dependent) + " unlocked=" + owner.canStartTasks(started));
            helper.assertTrue(owner.getProgress(ops) == 1 && owner.getProgress(all) > 0 && owner.getProgress(dependent) == 0
                    && owner.canStartTasks(started), "First mill batch advanced a newly started dependency");
            var network = (KineticSnapshot) mill;
            if (!mill.hasNetwork() || Units.whole(Math.abs(mill.getSpeed())) != 16
                    || network.questweft$capacity() <= 0 || network.questweft$stress() <= 0
                    || network.questweft$size() < 2) helper.fail("Invalid powered mill snapshot");
            if (!mill.inputInv.getStackInSlot(0).isEmpty()
                    || !mill.outputInv.getStackInSlot(0).is(AllItems.WHEAT_FLOUR.get())) {
                helper.fail("The powered mill did not consume wheat and produce flour");
            }
            var source = (com.simibubi.create.content.kinetics.base.KineticBlockEntity) level.getBlockEntity(motor);
            helper.assertTrue(QuestweftCreate.localStress(source, true) == Units.whole(network.questweft$capacity())
                            && QuestweftCreate.localStress(mill, false) == Units.whole(network.questweft$stress())
                            && QuestweftCreate.localStress(mill, true) == -1,
                    "Local motor capacity or mill stress differs from the two-block network");
            for (String name : new String[]{"capacity", "stress", "spare_capacity", "utilization", "members", "overstressed"}) {
                var metric = ResourceLocation.parse("questweft_create:" + name);
                var scope = Metrics.identity(metric, mill);
                if (scope == null || scope != Metrics.identity(metric, source)) {
                    helper.fail("Network identity differs between motor and mill for " + name);
                }
            }
            var rpm = ResourceLocation.parse("questweft_create:rpm");
            if (Metrics.identity(rpm, mill) == Metrics.identity(rpm, source)) {
                helper.fail("Local shaft speeds must remain independent");
            }
            level.removeBlock(motor, false);
        });
        helper.runAtTickTime(235, () -> {
            if (mill.getSpeed() != 0) helper.fail("The disconnected mill was still turning");
            if (Metrics.identity(ResourceLocation.parse("questweft_create:capacity"), mill) != null) {
                helper.fail("The disconnected mill retained a live network identity");
            }
            level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP), 3);
            var replacement = (com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) level.getBlockEntity(motor);
            replacement.generatedSpeed.setValue(-128);
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.BARRIER));
        });
        var held = new ArrayList<ItemStack>();
        helper.runAtTickTime(300, () -> {
            helper.assertTrue(mill.getSpeed() == -128 && mill.inputInv.getStackInSlot(0).is(Items.BARRIER)
                    && owner.getProgress(ops) == 1, "Replacement motor or no-recipe path");
            // NeoForge's absolute slot limit exceeds stone's stack size. All nine
            // stacks are full but Create still consumes the input and discards excess.
            for (int i = 0; i < mill.outputInv.getSlots(); i++) {
                held.add(mill.outputInv.getStackInSlot(i).copy());
                mill.outputInv.setStackInSlot(i, new ItemStack(Items.STONE, 64));
            }
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
        });
        helper.runAtTickTime(350, () -> {
            helper.assertTrue(mill.inputInv.getStackInSlot(0).isEmpty() && owner.getProgress(ops) == 1
                    && owner.getProgress(all) == held.stream().mapToInt(ItemStack::getCount).sum(),
                    "Rejected results counted as products");
            for (int i = 0; i < held.size(); i++) mill.outputInv.setStackInSlot(i, held.get(i).copy());
        });
        // Defer reload until the other fixtures have finished. Leave the mill
        // continuously powered with an uninterrupted stack and a cached recipe.
        helper.runAtTickTime(780, () -> mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT, 11)));
        int[] previous = {1};
        for (int tick : new int[]{835, 916}) helper.runAtTickTime(tick, () -> {
            var server = level.getServer();
            var wheat = ResourceLocation.parse("create:milling/wheat");
            var old = server.getRecipeManager().byKey(wheat).orElseThrow().value();
            int before = (int) owner.getProgress(ops);
            helper.assertTrue(before > previous[0] && before < 12 && !mill.inputInv.getStackInSlot(0).isEmpty(),
                    "Reload outside active production or lost credit: " + before);
            var reload = server.reloadResources(server.getPackRepository().getSelectedIds());
            server.managedBlock(reload::isDone);
            reload.join();
            var current = server.getRecipeManager().byKey(wheat).orElseThrow().value();
            helper.assertTrue(old != current && wheat.equals(RecipeCompletions.indexedId(old))
                    && wheat.equals(RecipeCompletions.indexedId(current)) && owner.getProgress(ops) == before,
                    "Recipe identity lost or reload credited progress");
            previous[0] = before;
            System.out.println("CREATE_MILL_RELOAD tick=" + tick + " operations=" + before
                    + " input=" + mill.inputInv.getStackInSlot(0).getCount() + " retained=true");

        });
        helper.runAtTickTime(1110, () -> {
            try {
                int f = 0, s = 0;
                for (int i = 0; i < mill.outputInv.getSlots(); i++) {
                    var stack = mill.outputInv.getStackInSlot(i);
                    if (stack.is(AllItems.WHEAT_FLOUR.get())) f += stack.getCount();
                    if (stack.is(Items.WHEAT_SEEDS)) s += stack.getCount();
                }
                helper.assertTrue(mill.inputInv.getStackInSlot(0).isEmpty() && owner.getProgress(ops) == 12
                        && f >= 12 && owner.getProgress(flour) == f && owner.getProgress(seeds) == s
                        && owner.getProgress(all) == f + s && rival.getProgress(all) == 0 && rival.getProgress(ops) == 0,
                        "Roll mismatch ops=" + owner.getProgress(ops) + " flour=" + f + "/" + owner.getProgress(flour)
                                + " seeds=" + s + "/" + owner.getProgress(seeds) + " total=" + owner.getProgress(all));
                int initial = held.stream().mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(owner.getProgress(dependent) == f + s - initial, "Missed later batches initial=" + initial + " open=" + owner.getProgress(all) + " dependent=" + owner.getProgress(dependent));
                System.out.println("CREATE_NEXT initial=" + initial + " open=" + owner.getProgress(all)
                        + " dependent=" + owner.getProgress(dependent));
                System.out.println("CREATE_MILL rpm=16/0/-128 no_recipe=0 full_yield=0 flour_ops=12 flour=" + f
                        + " seeds=" + s + " credited=" + owner.getProgress(all) + " rival=0");
            } finally {
                bind(level.getServer(), owner.getTeamId(), null);
                for (var task : List.of(ops, flour, seeds, all, dependent)) task.deleteSelf();
            }
            for (int i = 0; i < mill.outputInv.getSlots(); i++) mill.outputInv.setStackInSlot(i, ItemStack.EMPTY);
            level.removeBlock(motor.above(), false);
            level.removeBlock(motor, false);
            crushGravel(helper, motor);
        });
    }

    private static void crushGravel(GameTestHelper helper, BlockPos center) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(52201, new Chapter(52202, file, new ChapterGroup(52203, file)));
        var ops = operation(helper, quest, 52204, "crushing", "minecraft:sand", "create:crushing/gravel", 100);
        var sand = operation(helper, quest, 52205, "questweft:item_production", "minecraft:sand", "create:crushing/gravel", 100);
        var all = operation(helper, quest, 52206, "questweft:item_production", "", "create:crushing/gravel", 100);
        for (var side : List.of(Direction.WEST, Direction.EAST)) {
            var wheel = center.relative(side);
            level.setBlock(wheel.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.SOUTH), 3);
            var drive = (com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) level.getBlockEntity(wheel.north());
            drive.generatedSpeed.setValue(side == Direction.WEST ? -128 : 128);
            level.setBlock(wheel, AllBlocks.CRUSHING_WHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z), 3);
        }
        helper.runAfterDelay(30, () -> {
            var machine = (com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity) level.getBlockEntity(center);
            helper.assertTrue(machine != null && machine.crushingspeed > 0, "Counter-rotating wheels failed to form");
            bind(level.getServer(), owner.getTeamId(), machine);
            helper.assertTrue(machine.inventory.insertItem(0, new ItemStack(Items.GRAVEL, 16), false).isEmpty(),
                    "Rejected gravel");
            helper.succeedWhen(() -> {
                helper.assertTrue(machine.inventory.appliedRecipe, "No crushing commit");
                int total = 0;
                for (int i = 1; i < machine.inventory.getSlots(); i++) total += machine.inventory.getStackInSlot(i).getCount();
                helper.assertTrue(owner.getProgress(ops) == 1 && owner.getProgress(sand) == 16
                                && machine.inventory.getStackInSlot(1).is(Items.SAND)
                                && machine.inventory.getStackInSlot(1).getCount() == 16
                                && owner.getProgress(all) == total && rival.getProgress(all) == 0,
                        "Crushing count mismatch");
                System.out.println("CREATE_CRUSH input=16 ops=1 sand=16 all=" + total + " rival=0");
                bind(level.getServer(), owner.getTeamId(), null);
                for (var task : List.of(ops, sand, all)) task.deleteSelf();
            });
        });
    }

    // Simulate the operator command without adding any public binding bypass to the core.
    private static void bind(MinecraftServer server, UUID team, BlockEntity target) {
        bind(server, team, target, "bind");
    }

    private static void bind(MinecraftServer server, UUID team, BlockEntity target, String method) {
        try {
            var type = Class.forName("dev.nstut.questweft.Bindings");
            var of = type.getDeclaredMethod("of", MinecraftServer.class);
            var bind = type.getDeclaredMethod(method, UUID.class, BlockEntity.class);
            of.setAccessible(true);
            bind.setAccessible(true);
            if (!(boolean) bind.invoke(of.invoke(null, server), team, target) && target != null)
                throw new AssertionError("Binding rejected");
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 880)
    public static void unpackingAndPressing(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var other = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51201, new Chapter(51202, file, new ChapterGroup(51203, file)));
        for (String name : List.of("mechanical_crafting", "washing", "smoking", "blasting", "haunting", "draining",
                "filling", "package_pickup", "unpacking")) {
            helper.assertTrue(dev.nstut.questweft.api.Processing.withoutRecipe(ResourceLocation.parse("questweft_create:" + name)),
                    "Unobservable recipe field for " + name);
        }
        helper.assertTrue(!dev.nstut.questweft.api.Processing.withoutRecipe(ResourceLocation.parse(RecipeCompletions.MILL)),
                "Mill lost recipe filter");
        var unpack = TaskTypes.TYPES.get(ResourceLocation.parse(RecipeCompletions.UNPACK)).createTask(51204, quest);
        var pickup = operation(helper, quest, 51206, "package_pickup", "", "");
        var belt = TaskTypes.TYPES.get(ResourceLocation.parse(RecipeCompletions.BELT)).createTask(51205, quest);
        var config = new CompoundTag();
        config.putLong("count", 3);
        unpack.readData(config, level.registryAccess());
        config.putString("input", "minecraft:iron_ingot");
        config.putString("output", "create:iron_sheet");
        belt.readData(config, level.registryAccess());
        unpack.onCreated();
        belt.onCreated();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        try {
            level.setBlock(pos.below(), Blocks.BARREL.defaultBlockState(), 3);
            level.setBlock(pos, AllBlocks.PACKAGER.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
            var packager = (PackagerBlockEntity) level.getBlockEntity(pos);
            var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.below());
            bind(level.getServer(), data.getTeamId(), packager);
            var box = PackageItem.containing(List.of(new ItemStack(Items.BREAD, 3)));
            packager.unwrapBox(PackageItem.containing(List.of()), false);
            helper.assertTrue(packager.unwrapBox(box, true), "Unpacking simulation failed");
            helper.assertTrue(barrel.isEmpty() && data.getProgress(unpack) == 0, "Simulation or empty box counted");
            helper.assertTrue(packager.unwrapBox(box, false), "Package not accepted");
            helper.assertTrue(!packager.unwrapBox(box, false), "Busy packager accepted a second box");
            helper.assertTrue(barrel.countItem(Items.BREAD) == 3 && data.getProgress(unpack) == 1,
                    "Expected exactly one receipt for three loaves");
            helper.assertTrue(other.getProgress(unpack) == 0, "Receipt escaped its team");
            var handler = new com.simibubi.create.content.logistics.packager.PackagerItemHandler(packager);
            packager.heldBox = PackageItem.containing(List.of(new ItemStack(Items.PAPER)));
            helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "Busy packager allowed pickup");
            packager.animationTicks = 0;
            handler.extractItem(0, 1, true);
            helper.assertTrue(data.getProgress(pickup) == 0, "Simulated pickup counted");
            helper.assertTrue(!handler.extractItem(0, 1, false).isEmpty(), "Real pickup failed");
            handler.extractItem(0, 1, false);
            helper.assertTrue(data.getProgress(pickup) == 1, "Wrong package pickup count");

            level.setBlock(pos, AllBlocks.MECHANICAL_PRESS.getDefaultState(), 3);
            var press = (MechanicalPressBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), press);
            var iron = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
            var results = new ArrayList<ItemStack>();
            helper.assertTrue(press.tryProcessOnBelt(iron, null, true), "No pressing recipe");
            helper.assertTrue(data.getProgress(belt) == 0, "Simulated pressing counted");
            helper.assertTrue(press.tryProcessOnBelt(iron, results, false), "Pressing failed");
            helper.assertTrue(!results.isEmpty() && data.getProgress(belt) == 1, "Iron sheet credit missing");
            helper.assertTrue(other.getProgress(belt) == 0, "Pressing escaped its team");
            level.setBlock(pos, AllBlocks.SPOUT.getDefaultState(), 3);
            helper.assertTrue(level.getBlockEntity(pos) != null, "Spout failed to load");
        } finally {
            bind(level.getServer(), data.getTeamId(), null);
            belt.deleteSelf();
            pickup.deleteSelf();
            unpack.deleteSelf();
        }
        compactAndMix(helper, pos);
    }

    private static void compactAndMix(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(52501, new Chapter(52502, file, new ChapterGroup(52503, file)));
        var compact = filtered(helper, quest, 52504, "compacting", "minecraft:gravel", "minecraft:andesite", "create:compacting/andesite_from_flint");
        var mix = filtered(helper, quest, 52505, "mixing", "minecraft:iron_nugget", "create:andesite_alloy", "create:mixing/andesite_alloy");
        var wrong = operation(helper, quest, 52506, "mixing", "", "create:mixing/andesite_alloy_from_zinc");
        level.removeBlock(pos, false);
        level.removeBlock(pos.below(), false);
        level.setBlock(pos.below(), AllBlocks.BASIN.getDefaultState(), 3);
        var basin = (com.simibubi.create.content.processing.basin.BasinBlockEntity) level.getBlockEntity(pos.below());
        var operator = pos.above();
        level.setBlock(operator, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
        var press = (MechanicalPressBlockEntity) level.getBlockEntity(operator);
        bind(level.getServer(), owner.getTeamId(), press);
        var input = basin.getInputInventory();
        var output = basin.getOutputInventory();
        input.setStackInSlot(0, new ItemStack(Items.FLINT, 2));
        input.setStackInSlot(1, new ItemStack(Items.GRAVEL));
        var tank = basin.inputTank.getPrimaryHandler();
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var lava = net.minecraft.world.level.material.Fluids.LAVA;
        tank.fill(new net.neoforged.neoforge.fluids.FluidStack(lava, 99), execute);
        helper.runAtTickTime(10, () -> level.setBlock(operator.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST), 3));
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(Math.abs(press.getSpeed()) == 16 && tank.getFluidAmount() == 99 && output.isEmpty()
                    && owner.getProgress(compact) == 0, "Incomplete compaction counted");
            tank.fill(new net.neoforged.neoforge.fluids.FluidStack(lava, 1), execute);
        });
        helper.runAtTickTime(230, () -> {
            helper.assertTrue(tank.getFluidAmount() == 0 && input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty() && output.getStackInSlot(0).is(Items.ANDESITE)
                    && owner.getProgress(compact) == 1, "Compaction input=" + input.getStackInSlot(0)
                    + " fluid=" + tank.getFluidAmount() + " output=" + output.getStackInSlot(0) + " ops=" + owner.getProgress(compact));
            // Feed the actual result back into the basin after changing the operator.
            var product = output.extractItem(0, 1, false);
            level.removeBlock(operator.west(), false);
            level.setBlock(operator, AllBlocks.MECHANICAL_MIXER.getDefaultState(), 3);
            bind(level.getServer(), owner.getTeamId(), level.getBlockEntity(operator));
            level.setBlock(operator.west(), AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
            level.setBlock(pos.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP), 3);
            input.setStackInSlot(0, product);
            input.setStackInSlot(1, new ItemStack(Items.IRON_NUGGET));
        });
        helper.runAtTickTime(305, () -> {
            var mixer = (com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity) level.getBlockEntity(operator);
            helper.assertTrue(Math.abs(mixer.getSpeed()) == 16 && output.isEmpty() && owner.getProgress(mix) == 0,
                    "Slow mixer completed");
            var motor = (com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) level.getBlockEntity(pos.west());
            motor.generatedSpeed.setValue(128);
        });
        helper.runAtTickTime(495, () -> {
            try {
                var mixer = (com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity) level.getBlockEntity(operator);
                helper.assertTrue(Math.abs(mixer.getSpeed()) == 128 && input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty() && output.getStackInSlot(0).getCount() == 1
                        && AllItems.ANDESITE_ALLOY.isIn(output.getStackInSlot(0)) && owner.getProgress(compact) == 1
                        && owner.getProgress(mix) == 1 && owner.getProgress(wrong) == 0 && rival.getProgress(mix) == 0
                        && rival.getProgress(compact) == 0, "Mixer rpm=" + mixer.getSpeed() + " output=" + output.getStackInSlot(0)
                        + " ops=" + owner.getProgress(mix));
                System.out.println("CREATE_BASIN lava=99/100 compact=0/1 mixerRPM=16/128 mix=0/1 alloy=1 wrong=0 rival=0");
                output.extractItem(0, 1, false);
            } finally {
                for (var task : List.of(compact, mix, wrong)) task.deleteSelf();
            }
            String id = "questweft_create:basin_trial";
            var secondary = filtered(helper, quest, 52507, "mixing", "minecraft:paper", "minecraft:stick", id);
            var units = filtered(helper, quest, 52508, "questweft:item_production", "minecraft:water_bucket", "minecraft:stick", id);
            var total = filtered(helper, quest, 52509, "questweft:item_production", "", "", id);
            var remainder = filtered(helper, quest, 52510, "mixing", "", "minecraft:bucket", id);
            var rolled = filtered(helper, quest, 52511, "questweft:item_production", "", "minecraft:diamond", id);
            var other = filtered(helper, quest, 52512, "mixing", "minecraft:bread", "", id);
            var tasks = List.of(secondary, units, total, remainder, rolled, other);
            input.setStackInSlot(0, new ItemStack(Items.WATER_BUCKET));
            input.setStackInSlot(1, new ItemStack(Items.PAPER));
            helper.runAtTickTime(735, () -> {
                int sticks = 0, bricks = 0, buckets = 0, diamonds = 0;
                for (int i = 0; i < output.getSlots(); i++) {
                    var stack = output.getStackInSlot(i);
                    if (stack.is(Items.STICK)) sticks += stack.getCount();
                    else if (stack.is(Items.BRICK)) bricks += stack.getCount();
                    else if (stack.is(Items.BUCKET)) buckets += stack.getCount();
                    else if (stack.is(Items.DIAMOND)) diamonds += stack.getCount();
                }
                System.out.println("CREATE_BASIN_BATCH bricks=" + bricks + " sticks=" + sticks + " buckets=" + buckets
                        + " secondary=" + owner.getProgress(secondary) + " stickUnits=" + owner.getProgress(units)
                        + " total=" + owner.getProgress(total) + " returned=" + owner.getProgress(remainder)
                        + " diamonds=" + diamonds + "/" + owner.getProgress(rolled) + " wrong=" + owner.getProgress(other));
                helper.assertTrue(sticks == 3 && bricks == 2 && buckets == 0 && owner.getProgress(secondary) == 1
                        && owner.getProgress(units) == 3 && owner.getProgress(total) == 5 + diamonds && owner.getProgress(remainder) == 0
                        && owner.getProgress(rolled) == diamonds && owner.getProgress(other) == 0
                        && tasks.stream().allMatch(task -> rival.getProgress(task) == 0), "Incorrect credited batch");
                bind(level.getServer(), owner.getTeamId(), null);
                tasks.forEach(task -> task.deleteSelf());
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 615)
    public static void drainBucketAndRetryWhenFull(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var other = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51301, new Chapter(51302, file, new ChapterGroup(51303, file)));
        var task = TaskTypes.TYPES.get(ResourceLocation.parse("questweft_create:draining")).createTask(51304, quest);
        var config = new CompoundTag();
        config.putLong("count", 3);
        config.putString("input", "minecraft:water_bucket");
        config.putString("output", "minecraft:bucket");
        task.readData(config, level.registryAccess());
        task.onCreated();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        try {
            level.setBlock(pos, AllBlocks.ITEM_DRAIN.getDefaultState(), 3);
            var drain = (com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), drain);
            // Drive the real drain through its transport and processing phases.
            drain.setHeldItem(new TransportedItemStack(new ItemStack(Items.WATER_BUCKET)), Direction.NORTH);
            for (int i = 0; i < 12; i++) drain.tick();
            helper.assertTrue(data.getProgress(task) == 0, "Drain capacity simulation counted");
            for (int i = 0; i < 9; i++) drain.tick();
            helper.assertTrue(drain.getHeldItemStack().is(Items.BUCKET) && data.getProgress(task) == 1,
                    "Expected one drained bucket");
            // 1000 mB already occupy a 1500 mB tank. Another bucket cannot fit.
            drain.setHeldItem(new TransportedItemStack(new ItemStack(Items.WATER_BUCKET)), Direction.NORTH);
            for (int i = 0; i < 45; i++) drain.tick();
            helper.assertTrue(drain.getHeldItemStack().is(Items.WATER_BUCKET) && data.getProgress(task) == 1,
                    "A full-tank retry counted");
            helper.assertTrue(other.getProgress(task) == 0, "Drain credit escaped team");
            Class.forName("com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks");
        } catch (ClassNotFoundException failure) {
            throw new AssertionError(failure);
        } finally {
            bind(level.getServer(), data.getTeamId(), null);
            task.deleteSelf();
        }
        var motor = pos.above().west();
        level.setBlock(pos.west(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        level.setBlock(pos.east(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        level.setBlock(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        level.setBlock(pos.above(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), 3);
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        var pump = (com.simibubi.create.content.fluids.pump.PumpBlockEntity) level.getBlockEntity(pos);
        var source = ((com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pos.west())).getTankInventory();
        var sink = ((com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pos.east())).getTankInventory();
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var water = net.minecraft.world.level.material.Fluids.WATER;
        var transferred = operation(helper, quest, 51305, "fluid_transfer", "minecraft:water", "", 1000);
        var wrong = operation(helper, quest, 51306, "fluid_transfer", "minecraft:lava", "", 1000);
        bind(level.getServer(), data.getTeamId(), pump);
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(Math.abs(pump.getSpeed()) == 16, "Pump not driven by cogwheel");
            source.fill(new net.neoforged.neoforge.fluids.FluidStack(water, 321), execute);
            sink.fill(new net.neoforged.neoforge.fluids.FluidStack(water, sink.getCapacity()), execute);
        });
        helper.runAtTickTime(75, () -> {
            helper.assertTrue(source.getFluidAmount() == 321 && data.getProgress(transferred) == 0, "Full tank retry counted");
            sink.drain(13, execute);
        });
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(source.getFluidAmount() == 308 && sink.getFluidAmount() == sink.getCapacity()
                    && data.getProgress(transferred) == 13, "Partial flow mismatch source=" + source.getFluidAmount()
                    + " credited=" + data.getProgress(transferred));
            sink.drain(308, execute);
        });
        helper.runAtTickTime(225, () -> {
            helper.assertTrue(source.isEmpty() && sink.getFluidAmount() == sink.getCapacity()
                    && data.getProgress(transferred) == 321 && data.getProgress(wrong) == 0
                    && other.getProgress(transferred) == 0, "Incorrect flow balance or credit");
            System.out.println("CREATE_PUMP rpm=" + pump.getSpeed() + " blocked=0 partial=13 total="
                    + data.getProgress(transferred) + " lava=0 rival=0");

            bind(level.getServer(), data.getTeamId(), null);
        });
        helper.runAtTickTime(226, () -> {
            var sequence = new Quest(51307, quest.getChapter());
            var options = new CompoundTag();
            options.putBoolean("require_sequential_tasks", true);
            sequence.readData(options, level.registryAccess());
            var first = operation(helper, sequence, 51308, "fluid_transfer", "minecraft:water", "", 1);
            var second = operation(helper, sequence, 51309, "fluid_transfer", "minecraft:water", "", 1000);
            var open = operation(helper, quest, 51310, "fluid_transfer", "minecraft:water", "", 1000);
            var tee = pos.east();
            level.removeBlock(tee, false);
            for (var end : List.of(tee.north(), tee.south())) level.setBlock(end, AllBlocks.FLUID_TANK.getDefaultState(), 3);
            level.setBlock(tee, AllBlocks.FLUID_PIPE.getDefaultState()
                    .setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true)
                    .setValue(BlockStateProperties.EAST, false).setValue(BlockStateProperties.WEST, true)
                    .setValue(BlockStateProperties.UP, false).setValue(BlockStateProperties.DOWN, false), 3);
            bind(level.getServer(), data.getTeamId(), pump);
            var north = ((com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(tee.north())).getTankInventory();
            var south = ((com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(tee.south())).getTankInventory();
            for (var end : List.of(north, south)) end.fill(new net.neoforged.neoforge.fluids.FluidStack(water, end.getCapacity()), execute);
            source.fill(new net.neoforged.neoforge.fluids.FluidStack(water, 4), execute);
            helper.runAtTickTime(331, () -> {
                helper.assertTrue(data.getProgress(open) == 0 && source.getFluidAmount() == 4, "Blocked branches counted");
                for (var end : List.of(north, south)) end.drain(1, execute);
            });
            helper.runAtTickTime(380, () -> {
                helper.assertTrue(data.getProgress(open) == 2 && data.getProgress(first) == 1 && data.getProgress(second) == 0
                        && source.getFluidAmount() == 2 && north.getFluidAmount() == north.getCapacity() && south.getFluidAmount() == south.getCapacity(),
                        "Split debit first=" + data.getProgress(first) + " dependent=" + data.getProgress(second) + " open=" + data.getProgress(open));
                for (var end : List.of(north, south)) end.drain(1, execute);
            });
            helper.runAtTickTime(430, () -> {
                helper.assertTrue(data.getProgress(open) == 4 && data.getProgress(second) == 2 && source.isEmpty(),
                        "Second drain lost or repeated");
                System.out.println("CREATE_SPLIT sinks=2 open=2/4 dependent=0/2");
                first.deleteSelf();
                second.deleteSelf();
                open.deleteSelf();
            });
        });
        helper.runAtTickTime(445, () -> {
            // Two distinct tank faces on a three-high multiblock share one fluid handler.
            for (var old : List.of(motor, pos.above(), pos, pos.east(), pos.west(), pos.east().north(), pos.east().south())) level.removeBlock(old, false);
            for (var tank : List.of(pos.west().below(), pos.west(), pos.west().above()))
                level.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState(), 3);
            level.setBlock(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
            level.setBlock(pos.east(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
            level.setBlock(pos.east().above(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.DOWN), 3);
            var elbow = AllBlocks.FLUID_PIPE.getDefaultState()
                    .setValue(BlockStateProperties.NORTH, false).setValue(BlockStateProperties.SOUTH, false)
                    .setValue(BlockStateProperties.EAST, false).setValue(BlockStateProperties.WEST, true)
                    .setValue(BlockStateProperties.UP, false).setValue(BlockStateProperties.DOWN, false);
            level.setBlock(pos.above(), elbow.setValue(BlockStateProperties.DOWN, true), 3);
            level.setBlock(pos.below(), elbow.setValue(BlockStateProperties.UP, true), 3);
            bind(level.getServer(), data.getTeamId(), level.getBlockEntity(pos.above()));
            bind(level.getServer(), data.getTeamId(), level.getBlockEntity(pos.below()), "add");
        });
        helper.runAtTickTime(465, () -> {
            var tower = (com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pos.west().below());
            tower.getControllerBE().getTankInventory().fill(new net.neoforged.neoforge.fluids.FluidStack(water, 512), execute);
        });
        helper.runAtTickTime(585, () -> {
            try {
                var ability = net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK;
                System.out.println("CREATE_PORTS lower=" + level.getBlockState(pos.below()) + " upper=" + level.getBlockState(pos.above())
                        + " delta=" + (data.getProgress(transferred) - 325));
                var lower = level.getCapability(ability, pos.west().below(), Direction.EAST);
                var upper = level.getCapability(ability, pos.west().above(), Direction.EAST);
                helper.assertTrue(lower != null && lower == upper && lower.getFluidInTank(0).getAmount() == 512,
                        "Tank mismatch lower=" + lower + " upper=" + upper + " lower stack=" + (lower == null ? "none" : lower.getFluidInTank(0)));
                for (var pipe : List.of(pos.above(), pos.below())) {
                    var transport = com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour.get(level, pipe,
                            com.simibubi.create.content.fluids.FluidTransportBehaviour.TYPE);
                    var flow = transport.getFlow(Direction.WEST);
                    helper.assertTrue(flow != null && flow.complete && !flow.fluid.isEmpty(), "Incomplete loop at " + pipe + " " + level.getBlockState(pipe) + " flow=" + flow);
                }
                System.out.println("CREATE_LOOP ports=2 shared=1 stored=512 extra=" + (data.getProgress(transferred) - 325));
                helper.assertTrue(data.getProgress(transferred) == 325, "Multiport tank return credited");
            } finally {
                bind(level.getServer(), data.getTeamId(), null);
                transferred.deleteSelf();
                wrong.deleteSelf();
            }
            helper.succeed();
        });
    }

    private static dev.ftb.mods.ftbquests.quest.task.Task operation(GameTestHelper test, Quest quest, long id,
            String key, String output, String recipe) {
        return operation(test, quest, id, key, output, recipe, 3);
    }

    private static dev.ftb.mods.ftbquests.quest.task.Task operation(GameTestHelper test, Quest quest, long id,
            String key, String output, String recipe, long count) {
        return filtered(test, quest, id, key, "", output, recipe, count);
    }

    private static dev.ftb.mods.ftbquests.quest.task.Task filtered(GameTestHelper test, Quest quest, long id,
            String key, String input, String output, String recipe, long... target) {
        long count = target.length == 0 ? 100L : target[0];
        var task = TaskTypes.TYPES.get(ResourceLocation.parse(key.contains(":") ? key : "questweft_create:" + key)).createTask(id, quest);
        var settings = new CompoundTag();
        settings.putLong("count", count);
        settings.putString("input", input);
        settings.putString("recipe", recipe);
        settings.putString("output", output);
        task.readData(settings, test.getLevel().registryAccess());
        var saved = new CompoundTag();
        task.writeData(saved, test.getLevel().registryAccess());
        var reopened = TaskTypes.TYPES.get(ResourceLocation.parse(key.contains(":") ? key : "questweft_create:" + key)).createTask(id, quest);
        reopened.readData(saved, test.getLevel().registryAccess());
        reopened.onCreated();
        return reopened;
    }

    @GameTest(template = "empty", timeoutTicks = 580)
    public static void finalAssemblyAndCrafter(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51401, new Chapter(51402, file, new ChapterGroup(51403, file)));
        var parent = ResourceLocation.parse("create:sequenced_assembly/sturdy_sheet");
        var assembly = operation(helper, quest, 51404, "sequenced_assembly", "", parent.toString());
        var crafting = filtered(helper, quest, 51405, "mechanical_crafting", "minecraft:oak_log", "minecraft:oak_planks", "");
        var planks = filtered(helper, quest, 51411, "questweft:item_production", "minecraft:oak_log", "minecraft:oak_planks", "");
        var wrongLog = filtered(helper, quest, 51412, "mechanical_crafting", "minecraft:birch_log", "", "");
        var sequence = new Quest(51406, quest.getChapter());
        var options = new CompoundTag();
        options.putBoolean("require_sequential_tasks", true);
        sequence.readData(options, level.registryAccess());
        var prerequisite = operation(helper, sequence, 51407, "sequenced_assembly", "", parent.toString());
        var dependent = operation(helper, sequence, 51408, "belt_pressing", "", "");
        data.setProgress(prerequisite, 2);
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        try {
            level.setBlock(pos, AllBlocks.MECHANICAL_PRESS.getDefaultState(), 3);
            var press = (MechanicalPressBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), press);
            var recipe = (com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe)
                    level.getRecipeManager().byKey(parent).orElseThrow().value();
            var interim = recipe.getTransitionalItem().copy();
            interim.set(com.simibubi.create.AllDataComponents.SEQUENCED_ASSEMBLY,
                    new com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly(parent, 1, 1f / 3));
            var results = new ArrayList<ItemStack>();
            helper.assertTrue(press.tryProcessOnBelt(new TransportedItemStack(interim), results, false), "Missing intermediate press");
            helper.assertTrue(data.getProgress(assembly) == 0, "Intermediate step counted as assembly");
            var finalStep = new TransportedItemStack(results.getFirst());
            results.clear();
            helper.assertTrue(press.tryProcessOnBelt(finalStep, null, true), "Final step simulation failed");
            helper.assertTrue(data.getProgress(assembly) == 0, "Simulation counted");
            helper.assertTrue(press.tryProcessOnBelt(finalStep, results, false), "Final press failed");
            helper.assertTrue(AllItems.STURDY_SHEET.isIn(results.getFirst()) && data.getProgress(assembly) == 1,
                    "Wrong output or assembly count");
            helper.assertTrue(data.isCompleted(prerequisite) && data.getProgress(dependent) == 0,
                    "Final press also credited the task it just unlocked");
            FinishEvidence.committed(press, RecipeCompletions.BELT, null, interim, results.getFirst());
            helper.assertTrue(data.getProgress(dependent) == 1, "Next operation did not credit the unlocked task");
            helper.assertTrue(data.getProgress(assembly) == 1, "Final roll replayed");

            level.setBlock(pos, AllBlocks.MECHANICAL_CRAFTER.getDefaultState(), 3);
            var terminal = (com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), terminal);
            // Restore an assembled single-cell grid. The machine must run its own recipe lookup and commit.
            var saved = terminal.saveWithoutMetadata(level.registryAccess());
            var grid = new CompoundTag();
            new com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems(new ItemStack(Items.OAK_LOG))
                    .write(grid, level.registryAccess());
            saved.put("GroupedItems", grid);
            saved.putString("Phase", "ASSEMBLING");
            saved.putInt("CountDown", -1);
            terminal.loadWithComponents(saved, level.registryAccess());
            terminal.tick();
            terminal.tick();
            helper.assertTrue(data.getProgress(crafting) == 1 && data.getProgress(planks) == 4
                    && data.getProgress(wrongLog) == 0, "Crafting animation repeated or missed the output");
            System.out.println("CREATE_CRAFTER log=1 ops=1 planks=4 wrong=0");
            var crafted = filtered(helper, quest, 51417, "mechanical_crafting", "minecraft:water_bucket", "minecraft:stick", "");
            var bucketUnits = filtered(helper, quest, 51418, "questweft:item_production", "", "minecraft:bucket", "");
            var allUnits = filtered(helper, quest, 51419, "questweft:item_production", "minecraft:water_bucket", "", "");
            var fresh = new CompoundTag();
            new com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems(new ItemStack(Items.WATER_BUCKET))
                    .write(fresh, level.registryAccess());
            saved.put("GroupedItems", fresh);
            terminal.loadWithComponents(saved, level.registryAccess());
            terminal.tick();
            var actual = terminal.saveWithoutMetadata(level.registryAccess()).getCompound("GroupedItems").getList("Grid", 10);
            int sticks = 0, buckets = 0;
            for (int slot = 0; slot < actual.size(); slot++) {
                var stack = ItemStack.parseOptional(level.registryAccess(), actual.getCompound(slot).getCompound("item"));
                if (stack.is(Items.STICK)) sticks += stack.getCount();
                if (stack.is(Items.BUCKET)) buckets += stack.getCount();
            }
            System.out.println("CREATE_CRAFTER_BATCH sticks=" + sticks + " buckets=" + buckets + " ops="
                    + data.getProgress(crafted) + " units=" + data.getProgress(allUnits) + " returned=" + data.getProgress(bucketUnits));
            helper.assertTrue(sticks == 2 && buckets == 1 && data.getProgress(crafted) == 1
                    && data.getProgress(allUnits) == 2 && data.getProgress(bucketUnits) == 0, "Returned container counted");
            for (var task : List.of(crafted, bucketUnits, allUnits)) task.deleteSelf();
        } finally {
            bind(level.getServer(), data.getTeamId(), null);
            dependent.deleteSelf();
            prerequisite.deleteSelf();
            crafting.deleteSelf();
            planks.deleteSelf();
            wrongLog.deleteSelf();
            assembly.deleteSelf();
        }
        level.setBlock(pos, AllBlocks.DEPLOYER.getDefaultState(), 3);
        var deployer = (DeployerBlockEntity) level.getBlockEntity(pos);
        var bucket = operation(helper, quest, 51409, "deploying", "minecraft:bucket", "");
        var diamond = operation(helper, quest, 51410, "deploying", "minecraft:diamond", "");
        try {
            bind(level.getServer(), data.getTeamId(), deployer);
            deployer.initialize();
            deployer.getPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
            for (boolean success : new boolean[]{false, true}) {
                var roll = new ProcessingOutput(new ItemStack(Items.DIAMOND), 0.5F) {
                    @Override public ItemStack rollOutput(net.minecraft.util.RandomSource random) {
                        return success ? new ItemStack(Items.DIAMOND) : ItemStack.EMPTY;
                    }
                };
                var application = new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new,
                        ResourceLocation.parse("questweft_create:bucket_test"))
                        .require(Items.WATER_BUCKET).require(Items.STICK).output(roll).build();
                var firstId = ResourceLocation.parse("questweft_create:first");
                RecipeCompletions.remember(application, firstId);
                RecipeCompletions.remember(application, firstId);
                helper.assertTrue(firstId.equals(RecipeCompletions.indexedId(application)), "Repeated mapping lost");
                RecipeCompletions.remember(application, ResourceLocation.parse("questweft_create:duplicate"));
                RecipeCompletions.remember(application, firstId);
                helper.assertTrue(RecipeCompletions.indexedId(application) == null, "Ambiguous holder guessed");
                var transport = new TransportedItemStack(new ItemStack(Items.WATER_BUCKET));
                var actual = new ArrayList<TransportedItemStack>();
                var handler = new TransportedItemStackHandlerBehaviour(deployer,
                        (distance, apply) -> actual.addAll(apply.apply(transport).getOutputs()));
                BeltDeployerCallbacks.activate(transport, handler, deployer, application);
                helper.assertTrue(actual.size() == (success ? 2 : 1) && actual.getLast().stack.is(Items.BUCKET),
                        "Expected native water bucket remainder");
                System.out.println("CREATE_DEPLOY success=" + success + " returned=1 bucketCredit="
                        + data.getProgress(bucket) + " diamondCredit=" + data.getProgress(diamond));
                helper.assertTrue(data.getProgress(bucket) == 0 && data.getProgress(diamond) == (success ? 1 : 0),
                        "Returned container counted as product or missed actual drop");
            }
        } finally {
            bind(level.getServer(), data.getTeamId(), null);
            bucket.deleteSelf();
            diamond.deleteSelf();
        }
        level.removeBlock(pos, false);
        fullAssembly(helper, pos, quest, data);
    }

    private static void fullAssembly(GameTestHelper helper, BlockPos pos, Quest quest,
                                     dev.ftb.mods.ftbquests.quest.TeamData data) {
        var level = helper.getLevel();
        var rival = ServerQuestFile.INSTANCE.getOrCreateTeamData(UUID.randomUUID());
        var operator = pos.above();
        level.setBlock(pos.below(), AllBlocks.DEPOT.getDefaultState(), 3);
        level.setBlock(operator, AllBlocks.SPOUT.getDefaultState(), 3);
        var depot = (com.simibubi.create.content.logistics.depot.DepotBlockEntity) level.getBlockEntity(pos.below());
        var tank = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, operator, Direction.UP);
        bind(level.getServer(), data.getTeamId(), level.getBlockEntity(operator));
        var fill = filtered(helper, quest, 51413, "filling", "create:powdered_obsidian", "create:unprocessed_obsidian_sheet", "");
        var presses = operation(helper, quest, 51414, "belt_pressing", "", "");
        var finalSheet = operation(helper, quest, 51415, "sequenced_assembly", "create:sturdy_sheet", "create:sequenced_assembly/sturdy_sheet");
        var wrong = operation(helper, quest, 51416, "sequenced_assembly", "create:sturdy_sheet", "create:sequenced_assembly/precision_mechanism");
        var tasks = List.of(fill, presses, finalSheet, wrong);
        var lava = net.minecraft.world.level.material.Fluids.LAVA;
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        tank.fill(new net.neoforged.neoforge.fluids.FluidStack(lava, 499), execute);
        depot.setHeldItem(AllItems.POWDERED_OBSIDIAN.asStack());
        helper.runAtTickTime(55, () -> {
            helper.assertTrue(AllItems.POWDERED_OBSIDIAN.isIn(depot.getHeldItem()) && tank.getFluidInTank(0).getAmount() == 499
                    && tasks.stream().allMatch(task -> data.getProgress(task) == 0), "Incomplete assembly counted");
            tank.fill(new net.neoforged.neoforge.fluids.FluidStack(lava, 1), execute);
        });
        helper.runAtTickTime(125, () -> {
            var step = depot.getHeldItem().get(com.simibubi.create.AllDataComponents.SEQUENCED_ASSEMBLY);
            helper.assertTrue(step != null && step.step() == 1 && tank.getFluidInTank(0).isEmpty() && data.getProgress(fill) == 1
                    && data.getProgress(finalSheet) == 0, "Fill result=" + depot.getHeldItem() + " fills=" + data.getProgress(fill));
            level.setBlock(operator, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
            level.setBlock(operator.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST), 3);
            bind(level.getServer(), data.getTeamId(), level.getBlockEntity(operator));
        });
        helper.runAtTickTime(465, () -> {
            try {
                System.out.println("CREATE_ASSEMBLY lava=499/500 fill=" + data.getProgress(fill)
                        + " presses=" + data.getProgress(presses) + " sheet=" + data.getProgress(finalSheet)
                        + " wrong=" + data.getProgress(wrong) + " rival=" + rival.getProgress(finalSheet));
                helper.assertTrue(AllItems.STURDY_SHEET.isIn(depot.getHeldItem()) && data.getProgress(fill) == 1
                        && data.getProgress(presses) == 2 && data.getProgress(finalSheet) == 1
                        && data.getProgress(wrong) == 0 && tasks.stream().allMatch(task -> rival.getProgress(task) == 0),
                        "Expected one finished sturdy sheet, got " + depot.getHeldItem());
            } finally {
                tasks.forEach(task -> task.deleteSelf());
                bind(level.getServer(), data.getTeamId(), null);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 780)
    public static void fanSmoking(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51501, new Chapter(51502, file, new ChapterGroup(51503, file)));
        var smoke = operation(helper, quest, 51504, "smoking", "minecraft:cooked_beef", "");
        var wash = operation(helper, quest, 51505, "washing", "", "");
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var beef = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + .5, pos.getY() + 2.2,
                pos.getZ() + .5, new ItemStack(Items.BEEF, 2));
        try {
            level.setBlock(pos, AllBlocks.ENCASED_FAN.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
            level.setBlock(pos.above(), Blocks.CAMPFIRE.defaultBlockState(), 3);
            var fan = (com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), fan);
            fan.setSpeed(256);
            if (fan.getAirFlowDirection() != Direction.UP) fan.setSpeed(-256);
            level.addFreshEntity(beef);
            fan.airCurrent.rebuild();
            fan.airCurrent.findEntities();
            fan.airCurrent.tick();
            helper.assertTrue(data.getProgress(smoke) == 0, "First exposure granted credit");
            for (int i = 0; i < 300; i++) fan.airCurrent.tick();
            helper.assertTrue(beef.getItem().is(Items.COOKED_BEEF), "Smoke did not convert beef");
            helper.assertTrue(data.getProgress(smoke) == 1 && data.getProgress(wash) == 0,
                    "Wrong fan operation count or processing type");
        } finally {
            beef.discard();
            bind(level.getServer(), data.getTeamId(), null);
            smoke.deleteSelf();
            wash.deleteSelf();
        }
        var fan = (com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity) level.getBlockEntity(pos);
        bind(level.getServer(), data.getTeamId(), fan);
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        record Case(String key, net.minecraft.world.level.block.Block catalyst,
                    net.minecraft.world.item.Item input, net.minecraft.world.item.Item output) {}
        int index = 51506;
        for (var trial : List.of(new Case("washing", Blocks.WATER, Items.MAGMA_BLOCK, Items.OBSIDIAN),
                new Case("haunting", Blocks.SOUL_CAMPFIRE, Items.SAND, Items.SOUL_SAND),
                new Case("blasting", Blocks.LAVA, Items.RAW_IRON, Items.IRON_INGOT))) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(trial.output()).toString();
            var task = operation(helper, quest, index++, trial.key(), id, "");
            var wrong = operation(helper, quest, index++, trial.key(), "minecraft:bread", "");
            var entity = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + .5, pos.getY() + 2.2,
                    pos.getZ() + .5, new ItemStack(trial.input(), 2));
            try {
                level.setBlock(pos.above(), trial.catalyst().defaultBlockState(), 3);
                level.addFreshEntity(entity);
                fan.airCurrent.rebuild();
                fan.airCurrent.findEntities();
                fan.airCurrent.tick();
                helper.assertTrue(data.getProgress(task) == 0, trial.key() + " advanced on first exposure");
                for (int tick = 0; tick < 300 && entity.getItem().is(trial.input()); tick++) fan.airCurrent.tick();
                helper.assertTrue(!entity.isRemoved() && entity.getItem().is(trial.output()) && entity.getItem().getCount() == 2
                        && data.getProgress(task) == 1 && data.getProgress(wrong) == 0 && rival.getProgress(task) == 0,
                        trial.key() + " output=" + entity.getItem() + " ops=" + data.getProgress(task));
                System.out.println("CREATE_FAN mode=" + trial.key() + " output=" + id + " units=2 ops=1 wrong=0 rival=0");
            } finally {
                task.deleteSelf();
                wrong.deleteSelf();
                entity.discard();
            }
        }
        level.removeBlock(pos, false);
        level.removeBlock(pos.above(), false);
        var operator = pos.above();
        var base = pos.below();
        level.setBlock(base, AllBlocks.DEPOT.getDefaultState(), 3);
        level.setBlock(operator, AllBlocks.SPOUT.getDefaultState(), 3);
        var depot = (com.simibubi.create.content.logistics.depot.DepotBlockEntity) level.getBlockEntity(base);
        var spout = level.getBlockEntity(operator);
        bind(level.getServer(), data.getTeamId(), spout);
        var tank = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, operator, Direction.UP);
        var water = net.minecraft.world.level.material.Fluids.WATER;
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var filling = operation(helper, quest, 51512, "filling", "minecraft:water_bucket", "");
        var beltPress = operation(helper, quest, 51513, "belt_pressing", "create:iron_sheet", "");
        var worldPress = operation(helper, quest, 51514, "world_pressing", "create:iron_sheet", "");
        tank.fill(new net.neoforged.neoforge.fluids.FluidStack(water, 999), execute);
        depot.setHeldItem(new ItemStack(Items.BUCKET));
        helper.runAtTickTime(55, () -> {
            helper.assertTrue(depot.getHeldItem().is(Items.BUCKET) && tank.getFluidInTank(0).getAmount() == 999
                    && data.getProgress(filling) == 0, "Spout consumed an incomplete bucket");
            tank.fill(new net.neoforged.neoforge.fluids.FluidStack(water, 1), execute);
        });
        helper.runAtTickTime(115, () -> {
            helper.assertTrue(depot.getHeldItem().is(Items.WATER_BUCKET) && tank.getFluidInTank(0).isEmpty()
                    && data.getProgress(filling) == 1, "Spout held=" + depot.getHeldItem() + " ops=" + data.getProgress(filling));
            level.setBlock(operator, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
            level.setBlock(operator.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST), 3);
            bind(level.getServer(), data.getTeamId(), level.getBlockEntity(operator));
            depot.setHeldItem(new ItemStack(Items.IRON_INGOT));
        });
        var ingot = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + .5, pos.getY() + .1,
                pos.getZ() + .5, new ItemStack(Items.IRON_INGOT));
        ingot.setDeltaMovement(Vec3.ZERO);
        helper.runAtTickTime(260, () -> {
            helper.assertTrue(AllItems.IRON_SHEET.isIn(depot.getHeldItem()) && data.getProgress(beltPress) == 1
                    && data.getProgress(worldPress) == 0, "Depot held=" + depot.getHeldItem() + " ops=" + data.getProgress(beltPress));
            depot.clearContent();
            level.setBlock(base, Blocks.STONE.defaultBlockState(), 3);
            level.addFreshEntity(ingot);
        });
        helper.runAtTickTime(435, () -> {
            try {
                helper.assertTrue(AllItems.IRON_SHEET.isIn(ingot.getItem()) && data.getProgress(worldPress) == 1
                        && data.getProgress(beltPress) == 1 && data.getProgress(filling) == 1,
                        "World press result=" + ingot.getItem() + " ops=" + data.getProgress(worldPress));
                for (var task : List.of(filling, beltPress, worldPress))
                    helper.assertTrue(rival.getProgress(task) == 0, "Processing escaped team");
                System.out.println("CREATE_DEPOT water=999/1000 filled=0/1 depotPress=1 worldPress=1 rival=0");
            } finally {
                ingot.discard();
                bind(level.getServer(), data.getTeamId(), null);
                for (var task : List.of(filling, beltPress, worldPress)) task.deleteSelf();
            }
            level.removeBlock(operator.west(), false);
            level.removeBlock(operator, false);
            optionalMachines(helper, pos);
        });
    }

    private static void optionalMachines(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(52521, new Chapter(52522, file, new ChapterGroup(52523, file)));
        var rpm = ResourceLocation.parse("questweft_create:tier_rpm");
        var workers = ResourceLocation.parse("questweft_create:crank_workers");
        boolean tiers = net.neoforged.fml.ModList.get().isLoaded("createtiers");
        boolean horses = net.neoforged.fml.ModList.get().isLoaded("createhorsepower");
        helper.assertTrue(TaskTypes.TYPES.containsKey(rpm) == tiers && TaskTypes.TYPES.containsKey(workers) == horses,
                "Optional registrations disagree with loaded mods");
        System.out.println("CREATE_ADDONS tiers=" + tiers + " horses=" + horses);
        if (!tiers && !horses) {
            helper.succeed();
            return;
        }
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        if (tiers && net.neoforged.fml.ModList.get().isLoaded("wefttierfixture")) {
            var shaft = net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream()
                    .filter(block -> block.getClass().getName().equals("com.createtiers.content.kinetics.TieredShaftBlock"))
                    .findFirst().orElseThrow();
            level.setBlock(pos.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
            level.setBlock(pos, shaft.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), 3);
            var tile = (com.simibubi.create.content.kinetics.base.KineticBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), owner.getTeamId(), tile);
            helper.runAtTickTime(475, () -> {
                try {
                    var tier = tile.getClass().getMethod("getTier").invoke(tile);
                    var id = Class.forName("com.createtiers.api.TierRegistry").getMethod("getId",
                            Class.forName("com.createtiers.api.Tier")).invoke(null, tier).toString();
                    var correct = measure(helper, quest, 52524, rpm, id, 16);
                    var wrong = measure(helper, quest, 52525, rpm, "createtiers:missing", 16);
                    for (var task : List.of(correct, wrong)) {
                        task.submitTask(owner, fake, ItemStack.EMPTY);
                        task.submitTask(rival, fake, ItemStack.EMPTY);
                    }
                    System.out.println("CREATE_TIERS id=" + id + " rpm=" + tile.getSpeed() + " matched=" + owner.getProgress(correct)
                            + " wrong=" + owner.getProgress(wrong) + " rival=" + rival.getProgress(correct));
                    helper.assertTrue(Math.abs(tile.getSpeed()) == 16 && owner.isCompleted(correct)
                            && owner.getProgress(wrong) == 0 && rival.getProgress(correct) == 0, "Tier match failed");
                    correct.deleteSelf();
                    wrong.deleteSelf();
                    level.removeBlock(pos, false);
                    level.removeBlock(pos.west(), false);
                } catch (ReflectiveOperationException ex) {
                    throw new AssertionError(ex);
                }
            });
        }
        helper.runAtTickTime(490, () -> {
            bind(level.getServer(), owner.getTeamId(), null);
            if (!horses) {
                helper.succeed();
                return;
            }
            var crank = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createhorsepower:horse_crank"));
            var center = pos.above(12);
            for (var block : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)))
                level.setBlock(block, Blocks.ICE.defaultBlockState(), 3);
            level.setBlock(center, crank.defaultBlockState(), 3);
            level.setBlock(center.below(), AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
            var tile = (com.simibubi.create.content.kinetics.base.KineticBlockEntity) level.getBlockEntity(center);
            bind(level.getServer(), owner.getTeamId(), tile);
            var occupied = measure(helper, quest, 52526, workers, "", 1);
            occupied.submitTask(owner, fake, ItemStack.EMPTY);
            helper.assertTrue(owner.getProgress(occupied) == 0, "Empty crank counted");
            var horse = net.minecraft.world.entity.EntityType.HORSE.create(level);
            horse.moveTo(center.getX() + 3.0, center.getY(), center.getZ() + .5, 0, 0);
            horse.setPersistenceRequired();
            horse.setTamed(true);
            level.addFreshEntity(horse);
            horse.setLeashedTo(net.minecraft.world.entity.decoration.LeashFenceKnotEntity.getOrCreateKnot(level, center), false);
            try {
                var mob = net.minecraft.world.entity.Mob.class;
                var resolver = Class.forName("net.steampn.createhorsepower.content.stats.WorkerResolver");
                var worker = resolver.getMethod("resolve", mob).invoke(null, horse);
                var arm = tile.getClass().getMethod("vacantArm").invoke(tile);
                arm.getClass().getMethod("attachWorker", mob, worker.getClass()).invoke(arm, horse, worker);
                helper.runAtTickTime(545, () -> {
                    try {
                        occupied.submitTask(owner, fake, ItemStack.EMPTY);
                        occupied.submitTask(rival, fake, ItemStack.EMPTY);
                        int count = (int) tile.getClass().getMethod("occupied").invoke(tile);
                        System.out.println("CREATE_HORSE arms=" + count + " rpm=" + tile.getSpeed() + " progress="
                                + owner.getProgress(occupied) + " rival=" + rival.getProgress(occupied));
                        helper.assertTrue(count == 1 && tile.getSpeed() != 0 && owner.isCompleted(occupied)
                                && rival.getProgress(occupied) == 0, "Working horse not counted");
                        arm.getClass().getMethod("detachWorker", boolean.class).invoke(arm, false);
                        horse.discard();
                    } catch (ReflectiveOperationException ex) {
                        throw new AssertionError(ex);
                    }
                });
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
            helper.runAtTickTime(645, () -> {
                var idle = measure(helper, quest, 52527, workers, "", 1);
                idle.submitTask(owner, fake, ItemStack.EMPTY);
                helper.assertTrue(owner.getProgress(idle) == 0 && tile.getSpeed() == 0, "Stopped horse counted");
                System.out.println("CREATE_HORSE_DETACH rpm=0 progress=0");
                level.removeBlock(center, false);
                idle.deleteSelf();
                occupied.deleteSelf();
                bind(level.getServer(), owner.getTeamId(), null);
                for (var block : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)))
                    level.removeBlock(block, false);
                helper.succeed();
            });
        });
    }

    private static dev.nstut.questweft.MeasurementTask measure(GameTestHelper helper, Quest quest,
            long id, ResourceLocation key, String filter, int threshold) {
        var task = (dev.nstut.questweft.MeasurementTask) TaskTypes.TYPES.get(key).createTask(id, quest);
        var tag = new CompoundTag();
        tag.putString("scope", "LINKED");
        tag.putString("filter", filter);
        tag.putLong("threshold", threshold);
        task.readData(tag, helper.getLevel().registryAccess());
        task.onCreated();
        return task;
    }

    @GameTest(template = "empty")
    public static void railPostboxTransfer(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
        var graph = new TrackGraph();
        var up = new Vec3(0, 1, 0);
        var start = new TrackNode(new TrackNodeLocation(0, 1, 0).in(level), 1, up);
        var end = new TrackNode(new TrackNodeLocation(64, 1, 0).in(level), 2, up);
        var edge = new TrackEdge(start, end, null, TrackMaterial.ANDESITE);
        var bogey = AllBlocks.SMALL_BOGEY.get();
        var front = new TravellingPoint(start, end, edge, 4 + bogey.getWheelPointSpacing(), false);
        var rear = new TravellingPoint(start, end, edge, 4, false);
        var carriage = new Carriage(new CarriageBogey(bogey, false, new CompoundTag(), front, rear), null, 0) {
            @Override public void manageEntities(net.minecraft.world.level.Level level) {}
        };
        carriage.storage.addBlock(level, level.getBlockState(pos), pos, BlockPos.ZERO, level.getBlockEntity(pos));
        carriage.storage.initialize();
        // Supply docking explicitly. Create moves both wheels and handles both postbox transfers.
        var dock = new GlobalStation[1];
        var train = new Train(UUID.randomUUID(), UUID.randomUUID(), graph, List.of(carriage), List.of(), false, 0) {
            @Override public GlobalStation getCurrentStation() { return dock[0]; }
        };
        var origin = new GlobalStation();
        var target = new GlobalStation();
        var source = postbox(helper, pos.east(), "source", origin);
        var destination = postbox(helper, pos.south(), "destination", target);
        var parcel = PackageItem.containing(List.of(new ItemStack(Items.BREAD, 5), new ItemStack(Items.PAPER)));
        PackageItem.addAddress(parcel, "destination");
        source.inventory.setStackInSlot(0, parcel);
        for (int i = 0; i < destination.inventory.getSlots(); i++)
            destination.inventory.setStackInSlot(i, parcel.copy());
        dock[0] = origin;
        train.setCurrentStation(origin);
        dock[0].reserveFor(train);
        dock[0].runMailTransfer();
        if (!source.inventory.getStackInSlot(0).isEmpty() || carriage.storage.getAllItems().getStackInSlot(0).isEmpty())
            helper.fail("Source mail did not reach the mounted barrel");
        train.leaveStation();
        dock[0] = null;
        if (carriage.travel(level, graph, 24, null, null, 3) < 23.9 || rear.position < 27.9)
            helper.fail("Loaded carriage did not travel along the test edge");
        dock[0] = target;
        train.setCurrentStation(target);
        dock[0].reserveFor(train);
        dock[0].runMailTransfer();
        if (carriage.storage.getAllItems().getStackInSlot(0).isEmpty()
                || RailFreight.retained(destination, "", true) >= 0)
            helper.fail("Full destination credited a rejected transfer");
        destination.inventory.setStackInSlot(1, ItemStack.EMPTY);
        dock[0].runMailTransfer();
        if (!carriage.storage.getAllItems().getStackInSlot(0).isEmpty()
                || RailFreight.retained(destination, "", true) != 1
                || RailFreight.retained(destination, "", false) != 6
                || RailFreight.retained(destination, "minecraft:bread", false) != 5
                || RailFreight.retained(destination, "minecraft:iron_ingot", true) != 0)
            helper.fail("Incorrect destination credit for one delivered parcel alongside manual deposits");
        destination.inventory.setStackInSlot(1, parcel.copy());
        if (RailFreight.retained(destination, "", false) >= 0)
            helper.fail("A manual replacement retained the original receipt");
        // Inbound travel can return after the station has already loaded a package for the next stop.
        var reverse = parcel.copy();
        PackageItem.addAddress(reverse, "source");
        destination.inventory.setStackInSlot(1, reverse);
        target.runMailTransfer();
        if (carriage.storage.getAllItems().getStackInSlot(0).isEmpty())
            helper.fail("Return parcel was not loaded");
        carriage.travel(level, graph, 1, null, null, 3);
        train.leaveStation();
        dock[0] = origin;
        train.setCurrentStation(origin);
        origin.reserveFor(train);
        origin.runMailTransfer();
        if (source.inventory.getStackInSlot(0).isEmpty() || RailFreight.retained(source, "", true) >= 0)
            helper.fail("Movement while docked credited a return shipment");
        helper.succeed();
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
        var quest = new Quest(51701, new Chapter(51702, file, new ChapterGroup(51703, file)));
        var task = operation(helper, quest, 51704, "rail_delivery", "minecraft:bread", "", 6);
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
        var train = new Train(UUID.randomUUID(), UUID.randomUUID(), graph, List.of(carriage), List.of(), false, 0);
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
                    case 0 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD, 7)));
                    case 1 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD), new ItemStack(Items.PAPER)));
                    case 2 -> PackageItem.containing(List.of(new ItemStack(Items.BREAD)));
                    default -> parcel.copy();
                };
                PackageItem.addAddress(mail, switch (i) {
                    case 2 -> "questweft:bak*";
                    case 5 -> "questweft:elsewhere";
                    default -> "questweft:bakery";
                });
                source.inventory.setStackInSlot(i, mail);
            }
            origin.reserveFor(train);
            train.arriveAt(origin);
            helper.assertTrue(owner.getProgress(task) == 0 && source.inventory.isEmpty(), "Incorrect dispatch");
            var instruction = new DestinationInstruction();
            instruction.getData().putString("Text", target.name);
            var schedule = new Schedule(List.of(new ScheduleEntry(instruction, List.of())), false, 0);
            train.runtime.setSchedule(schedule, true);
            train.runtime.paused = true;
            double atFarm = rear.position;
            for (int i = 0; i < 40; i++) train.tick(level);
            helper.assertTrue(atFarm == rear.position && owner.getProgress(task) == 0,
                    "Paused train moved or credited mail");
            train.runtime.paused = false;
            for (int i = 0; i < 500 && train.getCurrentStation() != target; i++) train.tick(level);
            helper.assertTrue(train.getCurrentStation() == target && rear.position > 9, "Scheduled train never reached bakery");
            helper.assertTrue(entity.isAlive() && carriage.anyAvailableEntity() == entity
                    && entity.getX() > initialX + 5, "Carriage entity did not travel with the train");
            System.out.println("Questweft assembled and moved a carriage entity with a blaze conductor");
            var cargo = carriage.storage.getAllItems();
            int left = 0;
            for (int i = 0; i < cargo.getSlots(); i++) {
                var mail = cargo.getStackInSlot(i);
                if (mail.isEmpty()) continue;
                helper.assertTrue(PackageItem.getAddress(mail).equals("questweft:elsewhere"), "Unexpected undelivered parcel");
                left++;
            }
            System.out.println("CREATE_MAIL paused=40 identical=2 wrongRemaining=" + left + " credited=" + owner.getProgress(task)
                    + " rival=" + stranger.getProgress(task));
            helper.assertTrue(left == 1 && owner.getProgress(task) == 6 && stranger.getProgress(task) == 0, "Incorrect team delivery");
            var mirror = target.connectedPorts.get(destination.getBlockPos()).offlineBuffer;
            for (int i = 0; i <= 5; i++) {
                var actual = destination.inventory.getStackInSlot(i);
                helper.assertTrue(actual.isEmpty() == (i >= 4) && ItemStack.matches(actual, mirror.getStackInSlot(i)),
                    "Incorrect inventory or mirror in slot " + i);
            }
            helper.assertTrue(RailFreight.retained(destination, "", true) == 3, "Consumed or manual parcel counted as retained");
            owner.setProgress(task, 0);
            target.runMailTransfer();
            helper.assertTrue(owner.getProgress(task) == 0, "Consumed parcel was credited again");
            System.out.println("Questweft scheduled train delivered six bread and preserved ineligible parcels");
        } finally {
            entity.discard();
            bind(level.getServer(), owner.getTeamId(), null);
            task.deleteSelf();
        }
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void mechanicalSaw(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var other = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51801, new Chapter(51802, file, new ChapterGroup(51803, file)));
        var cutting = operation(helper, quest, 51804, "cutting", "create:shaft", "create:cutting/andesite_alloy");
        var all = operation(helper, quest, 51805, "cutting", "", "");
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        try {
            level.setBlock(pos, AllBlocks.MECHANICAL_SAW.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP), 3);
            var saw = (com.simibubi.create.content.kinetics.saw.SawBlockEntity) level.getBlockEntity(pos);
            bind(level.getServer(), data.getTeamId(), saw);
            // First-tick kinetic validation clears speed on isolated tile entities.
            // Let it run before driving the saw, then use Create's actual recipe and inventory code.
            saw.tick();
            // Alloy has multiple cutting recipes, so select shafts with the saw’s native filter.
            saw.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE)
                    .setFilter(new ItemStack(AllBlocks.SHAFT.get()));
            var stacks = List.of(new ItemStack(Items.BREAD), PackageItem.containing(
                    List.of(new ItemStack(AllBlocks.SHAFT.get()))), new ItemStack(AllItems.ANDESITE_ALLOY.get()));
            for (int i = 0; i < stacks.size(); i++) {
                saw.setSpeed(128);
                saw.inventory.clear();
                saw.inventory.setStackInSlot(0, stacks.get(i));
                saw.start(stacks.get(i));
                saw.inventory.remainingTime = 1;
                saw.tick();
                saw.tick();
                helper.assertTrue(saw.inventory.appliedRecipe, "Saw did not reach its processing tick");
                if (i == 0) helper.assertTrue(saw.inventory.getStackInSlot(0).is(Items.BREAD), "Invalid input lost");
                if (i == 1) helper.assertTrue(saw.inventory.getStackInSlot(1).is(AllBlocks.SHAFT.get().asItem()),
                        "Package did not unpack");
                int expected = i == 2 ? 1 : 0;
                helper.assertTrue(data.getProgress(cutting) == expected && data.getProgress(all) == expected,
                        "Invalid saw credit at step " + i + " filtered=" + data.getProgress(cutting)
                                + " all=" + data.getProgress(all) + " input=" + saw.inventory.getStackInSlot(0)
                                + " result=" + saw.inventory.getStackInSlot(1) + " speed=" + saw.getSpeed());
                helper.assertTrue(other.getProgress(all) == 0, "Saw operation escaped its team");
            }
            var product = saw.inventory.getStackInSlot(1);
            helper.assertTrue(product.is(AllBlocks.SHAFT.get().asItem()) && product.getCount() == 6, "Incorrect saw yield");
            System.out.println("Questweft saw recipe, package bypass and no-match passed");
        } finally {
            bind(level.getServer(), data.getTeamId(), null);
            cutting.deleteSelf();
            all.deleteSelf();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 880)
    public static void interruptedShaftProduction(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var stranger = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51901, new Chapter(51902, file, new ChapterGroup(51903, file)));
        var cutting = operation(helper, quest, 51904, "cutting", "create:shaft", "create:cutting/andesite_alloy");
        var units = operation(helper, quest, 51905, "questweft:item_production", "create:shaft", "create:cutting/andesite_alloy", 100);
        var sequence = new Quest(51906, quest.getChapter());
        var options = new CompoundTag();
        options.putBoolean("require_sequential_tasks", true);
        sequence.readData(options, level.registryAccess());
        var prerequisite = operation(helper, sequence, 51907, "cutting", "create:shaft", "", 1);
        var locked = operation(helper, sequence, 51908, "questweft:item_production", "create:shaft", "", 100);
        var motorPos = helper.absolutePos(new BlockPos(0, 1, 1));
        var shaftPos = motorPos.east();
        var machinePos = shaftPos.east();
        steamBearing(helper, shaftPos.above(22));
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
                helper.assertTrue(owner.getProgress(units) == 6 && stranger.getProgress(units) == 0, "Wrong saw manufacturing quantity");
                helper.assertTrue(owner.getProgress(prerequisite) == 1 && owner.getProgress(locked) == 0,
                        "Same cut unlocked and advanced dependent production");
                System.out.println("CREATE_SAW operations=1 shafts=6 locked=0 units=" + owner.getProgress(units) + " rival=0");
                System.out.println("Questweft powered saw 200 tick recipe, shaft split, rebuild, reversal, six shafts and one credit passed");
            } finally {
                bind(level.getServer(), owner.getTeamId(), null);
                cutting.deleteSelf();
                locked.deleteSelf();
                prerequisite.deleteSelf();
                units.deleteSelf();
            }
        });
    }

    private static void steamBearing(GameTestHelper helper, BlockPos base) {
        var level = helper.getLevel();
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(52601, new Chapter(52602, file, new ChapterGroup(52603, file)));
        var engine = base.east();
        var axle = engine.east(2);
        var bearingPos = axle.south();
        var load = axle.south(2);
        var burner = AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SMOULDERING);
        level.setBlock(base.below(), burner, 3);
        var coal = new ItemStack(Items.COAL);
        com.simibubi.create.content.processing.burner.BlazeBurnerBlock.tryInsert(
                burner, level, base.below(), coal, false, false, false);
        helper.assertTrue(coal.isEmpty(), "Blaze burner refused coal");
        for (int i = 0; i < 4; i++) level.setBlock(base.above(i), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        var tank = (com.simibubi.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(base);
        level.setBlock(axle, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z), 3);
        level.setBlock(engine, AllBlocks.STEAM_ENGINE.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
        var shaft = (com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity) level.getBlockEntity(axle);
        level.setBlock(bearingPos, AllBlocks.MECHANICAL_BEARING.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH), 3);
        var bearing = (com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity) level.getBlockEntity(bearingPos);
        level.setBlock(load, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        bind(level.getServer(), owner.getTeamId(), tank);
        bind(level.getServer(), owner.getTeamId(), shaft, "add");
        bind(level.getServer(), owner.getTeamId(), bearing, "add");
        var power = measure(helper, quest, 52604, ResourceLocation.parse("questweft_create:steam_rpm"), "", 64);
        var heat = measure(helper, quest, 52605, ResourceLocation.parse("questweft_create:boiler_level"), "", 1);
        var drives = measure(helper, quest, 52606, ResourceLocation.parse("questweft_create:attached_engines"), "", 1);
        var rotating = measure(helper, quest, 52607, ResourceLocation.parse("questweft_create:moving_blocks"), "", 1);
        var tasks = List.of(power, heat, drives, rotating);
        helper.runAfterDelay(60, () -> {
            power.submitTask(owner, fake, ItemStack.EMPTY);
            helper.assertTrue(shaft.getSpeed() == 0 && owner.getProgress(power) == 0, "Dry engine ran");
        });
        for (int t = 65; t < 230; t += 20) helper.runAfterDelay(t, () -> {
            var water = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, base, Direction.WEST);
            water.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 250),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        });
        helper.runAfterDelay(145, () -> {
            System.out.println("CREATE_STEAM tanks=" + tank.getTotalTankSize() + " heat=" + tank.boiler.activeHeat
                    + " water=" + tank.boiler.waterSupply + " engines=" + tank.boiler.attachedEngines + " rpm=" + shaft.getSpeed());
            helper.assertTrue(tank.getTotalTankSize() == 4 && Math.abs(shaft.getSpeed()) == 64
                    && Math.abs(bearing.getSpeed()) == 64, "Steam bearing did not run");
            if (!bearing.isRunning()) bearing.assemble();
        });
        helper.runAfterDelay(190, () -> {
            for (var task : tasks) {
                task.submitTask(owner, fake, ItemStack.EMPTY);
                task.submitTask(rival, fake, ItemStack.EMPTY);
            }
            System.out.println("CREATE_BEARING steam=" + owner.getProgress(power) + " level=" + owner.getProgress(heat)
                    + " attached=" + owner.getProgress(drives) + " moving=" + owner.getProgress(rotating));
            helper.assertTrue(level.isEmptyBlock(load) && tasks.stream().allMatch(task -> owner.isCompleted(task)
                    && rival.getProgress(task) == 0), "Steam bearing totals mismatch");
            bearing.disassemble();
        });
        helper.runAfterDelay(365, () -> {
            var stopped = measure(helper, quest, 52608, ResourceLocation.parse("questweft_create:steam_rpm"), "", 64);
            stopped.submitTask(owner, fake, ItemStack.EMPTY);
            helper.assertTrue(shaft.getSpeed() == 0 && owner.getProgress(stopped) == 0
                    && level.getBlockState(load).is(Blocks.OAK_PLANKS), "Water cutoff or disassembly failed");
            System.out.println("CREATE_CUTOFF rpm=0 stopped=0 restored=1 rival=0");
            stopped.deleteSelf();
            tasks.forEach(task -> task.deleteSelf());
            bind(level.getServer(), owner.getTeamId(), null);
            for (var spot : List.of(load, bearingPos, engine, axle, base.above(3), base.above(2), base.above(), base, base.below()))
                level.removeBlock(spot, false);
            helper.succeed();
        });
    }
}

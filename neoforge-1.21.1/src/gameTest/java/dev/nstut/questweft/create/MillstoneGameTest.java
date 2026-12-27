package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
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
    @GameTest(template = "empty", timeoutTicks = 300)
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
        mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
        helper.runAtTickTime(210, () -> {
            var network = (KineticSnapshot) mill;
            if (!mill.hasNetwork() || Units.whole(Math.abs(mill.getSpeed())) != 16
                    || network.questweft$capacity() <= 0 || network.questweft$stress() <= 0
                    || network.questweft$size() < 2) helper.fail("Invalid powered mill snapshot");
            if (!mill.inputInv.getStackInSlot(0).isEmpty()
                    || !mill.outputInv.getStackInSlot(0).is(AllItems.WHEAT_FLOUR.get())) {
                helper.fail("The powered mill did not consume wheat and produce flour");
            }
            var source = level.getBlockEntity(motor);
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
            helper.succeed();
        });
    }

    // Simulate the operator command without adding any public binding bypass to the core.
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

    @GameTest(template = "empty")
    public static void unpackingAndPressing(GameTestHelper helper) {
        var level = helper.getLevel();
        var file = ServerQuestFile.INSTANCE;
        var data = file.getOrCreateTeamData(UUID.randomUUID());
        var other = file.getOrCreateTeamData(UUID.randomUUID());
        var quest = new Quest(51201, new Chapter(51202, file, new ChapterGroup(51203, file)));
        var unpack = TaskTypes.TYPES.get(ResourceLocation.parse(RecipeCompletions.UNPACK)).createTask(51204, quest);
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
            unpack.deleteSelf();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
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
        helper.succeed();
    }
}

package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

final class WorkshopChecks {
    private final GameTestHelper helper;
    private final ServerLevel level;
    private final ServerQuestFile file = ServerQuestFile.INSTANCE;
    private final TeamData owner = file.getOrCreateTeamData(UUID.randomUUID());
    private final TeamData rival = file.getOrCreateTeamData(UUID.randomUUID());
    private final Chapter chapter = new Chapter(52900, file, file.getDefaultChapterGroup());
    private final Quest quest = new Quest(52901, chapter);
    private final List<Task> tasks = new ArrayList<>();
    private boolean crushed;
    final PowerChecks power;

    WorkshopChecks(GameTestHelper helper) {
        this.helper = helper;
        level = helper.getLevel();
        chapter.onCreated();
        quest.onCreated();
        power = new PowerChecks(helper, quest);
        compactAndMix(helper.absolutePos(new BlockPos(1, 11, 1)).north(5));
        crushGravel(helper.absolutePos(new BlockPos(1, 17, 1)));
        packagesAndPress(helper.absolutePos(new BlockPos(1, 22, 1)));
        drainAndFill(helper.absolutePos(new BlockPos(1, 25, 1)));
        assemblyAndCraft(helper.absolutePos(new BlockPos(1, 28, 1)));
    }

    private Task task(String id, String result, String recipe) {
        return task(id, result, recipe, "");
    }

    private Task task(String id, String result, String recipe, String input) {
        var key = ResourceLocation.parse(id.contains(":") ? id : "questweft_create:" + id);
        var task = TaskTypes.TYPES.get(key).createTask(52910 + tasks.size(), quest);
        var tag = new CompoundTag();
        tag.putString("scope", "LINKED");
        tag.putLong("count", 100);
        tag.putString("output", result);
        tag.putString("input", input);
        tag.putString("recipe", recipe);
        if (id.equals("mixing") || id.equals("compacting")) {
            tag.putLong("count", 1);
            tag.putString("input", "minecraft:diamond");
            tag.putString("output", "minecraft:emerald");
            task.readData(tag);
            var saved = new CompoundTag();
            task.writeData(saved);
            helper.assertTrue(saved.getString("input").isEmpty() && saved.getString("output").isEmpty()
                    && saved.getString("recipe").equals(recipe), "Stale item filters survived on " + id);
            task = TaskTypes.TYPES.get(key).createTask(52910 + tasks.size(), quest);
            tag = saved;
        }
        task.readData(tag);
        task.onCreated();
        tasks.add(task);
        file.refreshIDMap();
        return task;
    }

    private void bind(BlockEntity machine) {
        RailGameTest.bind(level.getServer(), owner.getTeamId(), machine);
    }

    void finish() {
        power.finish();
        helper.assertTrue(crushed, "No crushing commit observed");
        for (var task : tasks) helper.assertTrue(rival.getProgress(task) == 0, "Workshop credit crossed teams");
        bind(null);
        for (var task : tasks) task.deleteSelf();
        quest.deleteSelf();
        chapter.deleteSelf();
        file.refreshIDMap();
    }

    private void compactAndMix(BlockPos pos) {
        var blocks = task("compacting_output", "minecraft:andesite", "create:compacting/andesite_from_flint", "minecraft:flint");
        var alloy = task("mixing_output", "create:andesite_alloy", "create:mixing/andesite_alloy", "minecraft:andesite");
        var other = task("mixing_output", "create:andesite_alloy", "", "minecraft:dirt");
        var compact = task("compacting", "", "create:compacting/andesite_from_flint");
        var mix = task("mixing", "", "create:mixing/andesite_alloy");
        var wrong = task("mixing", "", "create:mixing/andesite_alloy_from_zinc");
        level.setBlock(pos.below(), AllBlocks.BASIN.getDefaultState(), 3);
        var basin = (com.simibubi.create.content.processing.basin.BasinBlockEntity) level.getBlockEntity(pos.below());
        var operator = pos.above();
        level.setBlock(operator, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
        var press = (MechanicalPressBlockEntity) level.getBlockEntity(operator);
        bind(press);
        var input = basin.getInputInventory();
        var output = basin.getOutputInventory();
        input.setStackInSlot(0, new ItemStack(Items.FLINT, 2));
        input.setStackInSlot(1, new ItemStack(Items.GRAVEL));
        var tank = basin.inputTank.getPrimaryHandler();
        var execute = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        var lava = net.minecraft.world.level.material.Fluids.LAVA;
        tank.fill(new net.minecraftforge.fluids.FluidStack(lava, 99), execute);
        helper.runAtTickTime(10, () -> level.setBlock(operator.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST), 3));
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(Math.abs(press.getSpeed()) == 16 && tank.getFluidAmount() == 99 && output.isEmpty()
                    && owner.getProgress(compact) == 0, "Incomplete compaction counted");
            tank.fill(new net.minecraftforge.fluids.FluidStack(lava, 1), execute);
        });
        helper.runAtTickTime(230, () -> {
            helper.assertTrue(tank.getFluidAmount() == 0 && input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty() && output.getStackInSlot(0).is(Items.ANDESITE)
                    && owner.getProgress(blocks) == 1 && owner.getProgress(compact) == 1
                    && owner.isCompleted(compact), "Compaction input=" + input.getStackInSlot(0)
                    + " fluid=" + tank.getFluidAmount() + " output=" + output.getStackInSlot(0) + " ops=" + owner.getProgress(compact)
                    + " items=" + owner.getProgress(blocks));
            // Feed the actual result back into the basin after changing the operator.
            var product = output.extractItem(0, 1, false);
            bind(null);
            level.removeBlock(operator.west(), false);
            level.setBlock(operator, AllBlocks.MECHANICAL_MIXER.getDefaultState(), 3);
            bind(level.getBlockEntity(operator));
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
            var mixer = (com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity) level.getBlockEntity(operator);
            helper.assertTrue(Math.abs(mixer.getSpeed()) == 128 && input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty() && output.getStackInSlot(0).getCount() == 1
                    && AllItems.ANDESITE_ALLOY.isIn(output.getStackInSlot(0)) && owner.getProgress(compact) == 1
                    && owner.getProgress(alloy) == 1 && owner.getProgress(other) == 0
                    && owner.isCompleted(mix) && owner.getProgress(mix) == 1 && owner.getProgress(wrong) == 0 && rival.getProgress(mix) == 0
                    && rival.getProgress(compact) == 0, "Mixer rpm=" + mixer.getSpeed() + " output=" + output.getStackInSlot(0)
                    + " ops=" + owner.getProgress(mix) + " items=" + owner.getProgress(alloy));
            System.out.println("CREATE_BASIN staleInputOutput=cleared reopened=2 completed=2 lava=99/100 compact=0/1 andesite=1 mixerRPM=16/128 mix=0/1 alloy=1 wrong=0 rival=0");
        });
    }

    private void crushGravel(BlockPos center) {
        // Keep ejected sand and bonus flint away from the separate basin below.
        for (var floor : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, -2, 3)))
            level.setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
        var ops = task("crushing", "minecraft:sand", "create:crushing/gravel");
        var primary = task("crushing_output", "minecraft:sand", "create:crushing/gravel");
        var sand = task("questweft:item_production", "minecraft:sand", "create:crushing/gravel");
        var all = task("questweft:item_production", "", "create:crushing/gravel");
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
            bind(machine);
            helper.assertTrue(machine.inventory.insertItem(0, new ItemStack(Items.GRAVEL, 16), false).isEmpty(),
                    "Rejected gravel");
        });
        for (int tick = 31; tick < 380; tick++) helper.runAtTickTime(tick, () -> {
            var machine = (com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity) level.getBlockEntity(center);
            if (crushed || !machine.inventory.appliedRecipe) return;
            crushed = true;
            int total = 0;
            for (int i = 1; i < machine.inventory.getSlots(); i++) total += machine.inventory.getStackInSlot(i).getCount();
            helper.assertTrue(owner.getProgress(ops) == 1 && owner.getProgress(sand) == 16
                            && owner.getProgress(primary) == 16
                            && machine.inventory.getStackInSlot(1).is(Items.SAND)
                            && machine.inventory.getStackInSlot(1).getCount() == 16
                            && owner.getProgress(all) == total && rival.getProgress(all) == 0,
                    "Crushing count mismatch");
            System.out.println("CREATE_CRUSH input=16 ops=1 sand=16 all=" + total + " rival=0");
        });
    }

    private void packagesAndPress(BlockPos pos) {
        var unpack = task("unpacking", "", "");
        var pickup = task("package_pickup", "", "");
        var sheets = task("belt_pressing_output", "create:iron_sheet", "");
        var belt = task("belt_pressing", "create:iron_sheet", "");
        level.setBlock(pos.below(), Blocks.BARREL.defaultBlockState(), 3);
        level.setBlock(pos, AllBlocks.PACKAGER.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
        var packager = (PackagerBlockEntity) level.getBlockEntity(pos);
        var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.below());
        bind(packager);
        var box = PackageItem.containing(List.of(new ItemStack(Items.BREAD, 3)));
        packager.unwrapBox(PackageItem.containing(List.of()), false);
        helper.assertTrue(packager.unwrapBox(box, true), "Unpacking simulation failed");
        helper.assertTrue(barrel.isEmpty() && owner.getProgress(unpack) == 0, "Simulation or empty box counted");
        helper.assertTrue(packager.unwrapBox(box, false), "Package not accepted");
        helper.assertTrue(!packager.unwrapBox(box, false), "Busy packager accepted a second box");
        helper.assertTrue(barrel.countItem(Items.BREAD) == 3 && owner.getProgress(unpack) == 1,
                "Expected exactly one receipt for three loaves");
        helper.assertTrue(rival.getProgress(unpack) == 0, "Receipt escaped its team");
        var handler = new com.simibubi.create.content.logistics.packager.PackagerItemHandler(packager);
        packager.heldBox = PackageItem.containing(List.of(new ItemStack(Items.PAPER)));
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "Busy packager allowed pickup");
        packager.animationTicks = 0;
        handler.extractItem(0, 1, true);
        helper.assertTrue(owner.getProgress(pickup) == 0, "Simulated pickup counted");
        helper.assertTrue(!handler.extractItem(0, 1, false).isEmpty(), "Real pickup failed");
        handler.extractItem(0, 1, false);
        helper.assertTrue(owner.getProgress(pickup) == 1, "Wrong package pickup count");

        pos = pos.east();
        level.setBlock(pos, AllBlocks.MECHANICAL_PRESS.getDefaultState(), 3);
        var press = (MechanicalPressBlockEntity) level.getBlockEntity(pos);
        bind(press);
        var iron = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
        var results = new ArrayList<ItemStack>();
        helper.assertTrue(press.tryProcessOnBelt(iron, null, true), "No pressing recipe");
        helper.assertTrue(owner.getProgress(belt) == 0, "Simulated pressing counted");
        helper.assertTrue(press.tryProcessOnBelt(iron, results, false), "Pressing failed");
        helper.assertTrue(!results.isEmpty() && owner.getProgress(belt) == 1 && owner.getProgress(sheets) == 1, "Iron sheet credit missing");
        helper.assertTrue(rival.getProgress(belt) == 0, "Pressing escaped its team");
        var world = task("world_pressing", "create:golden_sheet", "");
        var plates = task("world_pressing_output", "create:golden_sheet", "");
        var entity = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + .5,
                pos.getY() - 1, pos.getZ() + .5, new ItemStack(Items.GOLD_INGOT));
        level.addFreshEntity(entity);
        helper.assertTrue(press.tryProcessInWorld(entity, true) && owner.getProgress(world) == 0,
                "Simulated world press");
        helper.assertTrue(press.tryProcessInWorld(entity, false) && owner.getProgress(world) == 1
                && owner.getProgress(plates) == 1, "Missing world press");
        entity.discard();
        System.out.println("Questweft 3 loaves unpacked, paper parcel extracted once, iron ingot pressed to one sheet");
    }

    private void drainAndFill(BlockPos pos) {
        var task = task("draining", "minecraft:bucket", "");
        level.setBlock(pos, AllBlocks.ITEM_DRAIN.getDefaultState(), 3);
        var drain = (com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity) level.getBlockEntity(pos);
        bind(drain);
        // Drive the real drain through its transport and processing phases.
        drain.setHeldItem(new TransportedItemStack(new ItemStack(Items.WATER_BUCKET)), Direction.NORTH);
        for (int i = 0; i < 12; i++) drain.tick();
        helper.assertTrue(owner.getProgress(task) == 0, "Drain capacity simulation counted");
        for (int i = 0; i < 9; i++) drain.tick();
        helper.assertTrue(drain.getHeldItemStack().is(Items.BUCKET) && owner.getProgress(task) == 1,
                "Expected one drained bucket");
        // 1000 mB already occupy a 1500 mB tank. Another bucket cannot fit.
        drain.setHeldItem(new TransportedItemStack(new ItemStack(Items.WATER_BUCKET)), Direction.NORTH);
        for (int i = 0; i < 45; i++) drain.tick();
        helper.assertTrue(drain.getHeldItemStack().is(Items.WATER_BUCKET) && owner.getProgress(task) == 1,
                "A full-tank retry counted");
        helper.assertTrue(rival.getProgress(task) == 0, "Drain credit escaped team");
        var filled = task("filling_output", "minecraft:water_bucket", "");
        var filling = task("filling", "minecraft:water_bucket", "");
        var bucket = fill(pos.east(), new ItemStack(Items.BUCKET), net.minecraft.world.level.material.Fluids.WATER, 1000, filling);
        helper.assertTrue(bucket.is(Items.WATER_BUCKET) && owner.getProgress(filling) == 1
                && owner.getProgress(filled) == 1, "Bucket fill missing " + bucket);
        System.out.println("Questweft drain full retry=0 and spout 999/1000 mB = 0/1 bucket");
    }

    private ItemStack fill(BlockPos pos, ItemStack input, net.minecraft.world.level.material.Fluid fluid,
                           int required, Task task) {
        level.setBlock(pos, AllBlocks.SPOUT.getDefaultState(), 3);
        var spout = (com.simibubi.create.content.fluids.spout.SpoutBlockEntity) level.getBlockEntity(pos);
        bind(spout);
        var supply = spout.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                .resolve().orElseThrow();
        var empty = new TransportedItemStack(input);
        var made = new ArrayList<ItemStack>();
        var handler = new TransportedItemStackHandlerBehaviour(spout, (distance, process) -> {
            var converted = process.apply(empty);
            if (!converted.doesNothing())
                for (var output : converted.getOutputs()) made.add(output.stack.copy());
        });
        try {
            var held = spout.getClass().getDeclaredMethod("whenItemHeld", TransportedItemStack.class,
                    TransportedItemStackHandlerBehaviour.class);
            held.setAccessible(true);
            supply.fill(new FluidStack(fluid, required - 1), IFluidHandler.FluidAction.EXECUTE);
            held.invoke(spout, empty, handler);
            helper.assertTrue(made.isEmpty() && owner.getProgress(task) == 0, "Short fill credited");
            supply.fill(new FluidStack(fluid, 1), IFluidHandler.FluidAction.EXECUTE);
            for (int i = 0; i < 25 && made.isEmpty(); i++) {
                held.invoke(spout, empty, handler);
                spout.tick();
            }
            helper.assertTrue(made.size() == 1, "Spout output missing " + input);
            return made.get(0);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Spout failed", failure);
        }
    }

    private void assemblyAndCraft(BlockPos pos) {
        var parent = ResourceLocation.parse("create:sequenced_assembly/sturdy_sheet");
        var assembly = task("sequenced_assembly", "", parent.toString());
        var sheets = task("assembly_output", "create:sturdy_sheet", parent.toString());
        var planks = task("mechanical_crafting_output", "minecraft:oak_planks", "");
        var crafting = task("mechanical_crafting", "minecraft:oak_planks", "");
        level.setBlock(pos, AllBlocks.MECHANICAL_PRESS.getDefaultState(), 3);
        var press = (MechanicalPressBlockEntity) level.getBlockEntity(pos);
        bind(press);
        var interim = fill(pos.west(), AllItems.POWDERED_OBSIDIAN.asStack(),
                net.minecraft.world.level.material.Fluids.LAVA, 500, assembly);
        helper.assertTrue(owner.getProgress(assembly) == 0, "Spout credited assembly before the press");
        var results = new ArrayList<ItemStack>();
        helper.assertTrue(press.tryProcessOnBelt(new TransportedItemStack(interim), results, false), "Missing intermediate press");
        helper.assertTrue(owner.getProgress(assembly) == 0, "Intermediate step counted as assembly");
        var finalStep = new TransportedItemStack(results.get(0));
        results.clear();
        helper.assertTrue(press.tryProcessOnBelt(finalStep, null, true), "Final step simulation failed");
        helper.assertTrue(owner.getProgress(assembly) == 0, "Simulation counted");
        helper.assertTrue(press.tryProcessOnBelt(finalStep, results, false), "Final press failed");
        helper.assertTrue(AllItems.STURDY_SHEET.isIn(results.get(0)) && owner.getProgress(assembly) == 1,
                "Wrong output or assembly count");
        helper.assertTrue(owner.getProgress(sheets) == 1, "Missing assembly units");
        pos = pos.east();
        level.setBlock(pos, AllBlocks.MECHANICAL_CRAFTER.getDefaultState(), 3);
        var terminal = (com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity) level.getBlockEntity(pos);
        bind(terminal);
        // Restore an assembled single-cell grid. The machine must run its own recipe lookup and commit.
        var saved = terminal.saveWithoutMetadata();
        var grid = new CompoundTag();
        new com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems(new ItemStack(Items.OAK_LOG))
                .write(grid);
        saved.put("GroupedItems", grid);
        saved.putString("Phase", "ASSEMBLING");
        saved.putInt("CountDown", -1);
        terminal.load(saved);
        terminal.tick();
        terminal.tick();
        helper.assertTrue(owner.getProgress(crafting) == 1 && owner.getProgress(planks) == 4, "Crafting animation repeated or missed the output");
        System.out.println("Questweft powdered obsidian + lava 499/500 mB, interim and simulation 0, final sturdy sheet 1 operation / 1 unit, oak log -> 4 planks once");
    }
}

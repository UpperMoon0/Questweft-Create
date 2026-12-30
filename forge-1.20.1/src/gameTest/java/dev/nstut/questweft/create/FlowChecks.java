package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

final class FlowChecks {
    private static Task transfer(Quest quest, long id, String output, long count) {
        var task = TaskTypes.TYPES.get(ResourceLocation.parse("questweft_create:fluid_transfer")).createTask(id, quest);
        var data = new CompoundTag();
        data.putString("scope", "LINKED");
        data.putString("output", output);
        data.putLong("count", count);
        task.readData(data);
        task.onCreated();
        return task;
    }

    static void install(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var file = ServerQuestFile.INSTANCE;
        var owner = file.getOrCreateTeamData(UUID.randomUUID());
        var rival = file.getOrCreateTeamData(UUID.randomUUID());
        var chapter = new Chapter(53900, file, file.getDefaultChapterGroup());
        chapter.onCreated();
        var open = new Quest(53901, chapter);
        var dependent = new Quest(53902, chapter);
        open.onCreated();
        dependent.onCreated();
        var first = transfer(open, 53903, "minecraft:water", 1);
        var total = transfer(open, 53904, "minecraft:water", 2000);
        var wrong = transfer(open, 53905, "minecraft:lava", 2000);
        dependent.addDependency(first);
        var next = transfer(dependent, 53906, "minecraft:water", 2000);
        file.refreshIDMap();
        var pos = helper.absolutePos(new BlockPos(1, 65, 1));
        var tee = pos.east();
        level.setBlock(pos.west(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        level.setBlock(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        level.setBlock(pos.above(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), 3);
        level.setBlock(pos.above().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        for (var end : List.of(tee.north(), tee.south())) level.setBlock(end, AllBlocks.FLUID_TANK.getDefaultState(), 3);
        var elbow = AllBlocks.FLUID_PIPE.getDefaultState()
                .setValue(BlockStateProperties.NORTH, false).setValue(BlockStateProperties.SOUTH, false)
                .setValue(BlockStateProperties.EAST, false).setValue(BlockStateProperties.WEST, true)
                .setValue(BlockStateProperties.UP, false).setValue(BlockStateProperties.DOWN, false);
        level.setBlock(tee, elbow.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true), 3);
        RailGameTest.bind(server, owner.getTeamId(), level.getBlockEntity(pos));
        var source = ((FluidTankBlockEntity) level.getBlockEntity(pos.west())).getTankInventory();
        var north = ((FluidTankBlockEntity) level.getBlockEntity(tee.north())).getTankInventory();
        var south = ((FluidTankBlockEntity) level.getBlockEntity(tee.south())).getTankInventory();
        helper.runAtTickTime(10, () -> {
            for (var end : List.of(north, south)) end.fill(new FluidStack(Fluids.WATER, end.getCapacity()), EXECUTE);
            source.fill(new FluidStack(Fluids.WATER, 4), EXECUTE);
        });
        helper.runAtTickTime(140, () -> {
            helper.assertTrue(owner.getProgress(total) == 0 && source.getFluidAmount() == 4, "Blocked outlets credited");
            for (var end : List.of(north, south)) end.drain(1, EXECUTE);
        });
        helper.runAtTickTime(205, () -> {
            helper.assertTrue(owner.getProgress(total) == 2 && owner.getProgress(first) == 1 && owner.getProgress(next) == 0
                    && source.getFluidAmount() == 2 && north.getFluidAmount() == north.getCapacity()
                    && south.getFluidAmount() == south.getCapacity(), "Split " + owner.getProgress(total)
                    + " dependent " + owner.getProgress(next));
            for (var end : List.of(north, south)) end.drain(1, EXECUTE);
        });
        helper.runAtTickTime(260, () -> {
            helper.assertTrue(owner.getProgress(total) == 4 && owner.getProgress(next) == 2 && source.isEmpty(),
                    "Second split lost");
            System.out.println("CREATE_SPLIT blocked=0 sinks=2 open=2/4 dependent=0/2");
        });
        var loop = pos.above(8);
        helper.runAtTickTime(270, () -> {
            for (var tank : List.of(loop.west().below(), loop.west(), loop.west().above()))
                level.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState(), 3);
            level.setBlock(loop, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
            level.setBlock(loop.east(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
            level.setBlock(loop.east().above(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.DOWN), 3);
            level.setBlock(loop.above(), elbow.setValue(BlockStateProperties.DOWN, true), 3);
            level.setBlock(loop.below(), elbow.setValue(BlockStateProperties.UP, true), 3);
            for (var pipe : List.of(loop.above(), loop.below()))
                RailGameTest.bind(server, owner.getTeamId(), level.getBlockEntity(pipe));
        });
        helper.runAtTickTime(300, () -> {
            var tower = (FluidTankBlockEntity) level.getBlockEntity(loop.west().below());
            tower.getControllerBE().getTankInventory().fill(new FluidStack(Fluids.WATER, 512), EXECUTE);
        });
        helper.runAtTickTime(505, () -> {
            var lower = level.getBlockEntity(loop.west().below()).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).resolve().orElseThrow();
            var upper = level.getBlockEntity(loop.west().above()).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).resolve().orElseThrow();
            helper.assertTrue(lower == upper && lower.getFluidInTank(0).getAmount() == 512, "Tank mismatch");
            for (var pipe : List.of(loop.above(), loop.below())) {
                var transport = BlockEntityBehaviour.get(level, pipe, FluidTransportBehaviour.TYPE);
                var flow = transport.getFlow(Direction.WEST);
                helper.assertTrue(flow != null && flow.complete && !flow.fluid.isEmpty(), "Incomplete return through " + pipe);
            }
            helper.assertTrue(owner.getProgress(total) == 4 && owner.getProgress(next) == 2 && owner.getProgress(wrong) == 0
                    && rival.getProgress(total) == 0, "Recirculation or unrelated progress");
            System.out.println("CREATE_LOOP ports=2 shared=1 stored=512 extra=0 wrong=0 rival=0");
            RailGameTest.bind(server, owner.getTeamId(), null);
            for (var task : List.of(first, total, wrong, next)) task.deleteSelf();
            dependent.deleteSelf();
            open.deleteSelf();
            chapter.deleteSelf();
            file.refreshIDMap();
        });
    }
}

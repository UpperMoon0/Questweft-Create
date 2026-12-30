package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.contraptions.components.crusher.CrushingWheelControllerTileEntity;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import com.simibubi.create.content.contraptions.components.saw.SawTileEntity;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

/** Test-only recipes have two guaranteed outputs in separate slots. */
final class SplitCheck {
    private static final boolean STARTED = Boolean.getBoolean("q16.started");
    private static final BlockPos MILL = new BlockPos(10, 100, 2), SAW = MILL.south(11), CRUSH = new BlockPos(4, 100, 11);
    private static final SplitCheck[] CHECKS = {
        new SplitCheck("milling", MILL, 0x761100),
        new SplitCheck("cutting", SAW, 0x761200),
        new SplitCheck("crushing", CRUSH, 0x761300)
    };

    private final String process;
    private final BlockPos pos;
    private final long base;
    private Task open, first, dependent, operations;
    private int runs, next = 75;

    private SplitCheck(String process, BlockPos pos, long base) {
        this.process = process;
        this.pos = pos;
        this.base = base;
    }

    private Task make(Quest q, int offset, boolean countOperations) {
        Task task = TaskType.createTask(q, countOperations ? "questweft_create:" + process : "questweft:item_production");
        task.id = base + offset;
        CompoundNBT tag = new CompoundNBT();
        tag.putLong("count", offset == 3 && !STARTED ? 1 : 1000);
        tag.putString("scope", "LINKED");
        tag.putString("recipe", "questweft_create:test_" + process);
        task.readData(tag);
        task.onCreated();
        return task;
    }

    static void build(ServerWorld w, Chapter ch, Quest controls) {
        for (SplitCheck test : CHECKS) {
            Quest gate = new Quest(ch);
            gate.id = test.base + 1;
            gate.onCreated();
            Quest locked = new Quest(ch);
            locked.id = test.base + 2;
            locked.dependencies.add(gate);
            if (STARTED) locked.dependencyRequirement = DependencyRequirement.ALL_STARTED;
            locked.onCreated();
            test.first = test.make(gate, 3, false);
            test.open = test.make(controls, 4, false);
            test.dependent = test.make(locked, 5, false);
            test.operations = test.make(controls, 6, true);
        }
        motor(w, MILL.below(), Direction.UP);
        w.setBlockAndUpdate(MILL, AllBlocks.MILLSTONE.getDefaultState());
        motor(w, SAW.west(), Direction.EAST);
        w.setBlockAndUpdate(SAW, AllBlocks.MECHANICAL_SAW.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        motor(w, CRUSH.west().north(), Direction.SOUTH);
        motor(w, CRUSH.east().south(), Direction.NORTH);
        for (BlockPos wheel : new BlockPos[]{CRUSH.west(), CRUSH.east()})
            w.setBlockAndUpdate(wheel, AllBlocks.CRUSHING_WHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
    }

    private static void motor(ServerWorld w, BlockPos pos, Direction d) {
        w.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, d));
    }

    private void feed(ServerWorld w) {
        ItemStack remainder;
        if (pos.equals(MILL)) {
            MillstoneTileEntity mill = (MillstoneTileEntity)w.getBlockEntity(MILL);
            remainder = mill.inputInv.insertItem(0, new ItemStack(Items.PAPER), false);
        } else if (pos.equals(SAW)) {
            SawTileEntity saw = (SawTileEntity)w.getBlockEntity(SAW);
            remainder = saw.inventory.insertItem(0, new ItemStack(Items.BRICK), false);
        } else {
            CrushingWheelControllerTileEntity crusher = (CrushingWheelControllerTileEntity)w.getBlockEntity(CRUSH);
            if (crusher.crushingspeed <= 0) throw new AssertionError("stationary wheels");
            remainder = crusher.inventory.insertItem(0, new ItemStack(Items.CLAY_BALL), false);
        }
        if (!remainder.isEmpty()) throw new AssertionError(process + " rejected input");
    }

    static boolean tick(ServerWorld w, int time, TeamData owner, TeamData rival) {
        boolean complete = true;
        for (SplitCheck test : CHECKS) {
            if (time == 75 && !Bindings.of(w.getServer()).add(owner.uuid, w.getBlockEntity(test.pos)))
                throw new AssertionError("link " + test.process);
            if (time == test.next) test.feed(w);
            long count = owner.getProgress(test.operations);
            if (STARTED && (owner.isCompleted(test.first) || owner.canStartTasks(test.dependent.quest) != (count > 0)))
                throw new AssertionError(test.process + " partial progress gate");
            if (count > test.runs) {
                test.runs++;
                test.next = test.runs == 1 ? time + 50 : -1;
                System.out.println("Q16_SPLIT " + test.process + " started=" + STARTED + " operations=" + count + " open=" + owner.getProgress(test.open)
                        + " prerequisite=" + owner.getProgress(test.first) + " dependent=" + owner.getProgress(test.dependent)
                        + " rival=" + rival.getProgress(test.open));
            }
            if (count != test.runs || owner.getProgress(test.open) != 3 * count
                    || owner.getProgress(test.dependent) != Math.max(0, 3 * (count - 1))
                    || owner.getProgress(test.first) != (STARTED ? 3 * count : Math.min(1, count))
                    || rival.getProgress(test.open) + rival.getProgress(test.first)
                    + rival.getProgress(test.dependent) + rival.getProgress(test.operations) != 0)
                throw new AssertionError(test.process + " crossed prerequisite or team");
            complete &= test.runs == 2;
        }
        return complete;
    }
}

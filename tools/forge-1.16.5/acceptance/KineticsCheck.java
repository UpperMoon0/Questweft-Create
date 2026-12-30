package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import com.simibubi.create.content.contraptions.components.crank.HandCrankTileEntity;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.MechanicalBearingTileEntity;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.TaskType;
import dev.nstut.questweft.api.EditorRules;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import java.util.*;

final class KineticsCheck {
    private static final BlockPos CRANK = new BlockPos(2,125,2), WHEEL = CRANK.east(3), BEARING = CRANK.south(6);
    private static final Map<String,MeasurementTask> tasks = new LinkedHashMap<>();
    private static KineticTileEntity oldShaft;
    private static float original;

    private static void check(boolean ok,String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static void goal(Quest q, String key, String block) {
        String name = "questweft_create:" + key;
        MeasurementTask t = (MeasurementTask)TaskType.createTask(q,name);
        t.id = 0x761400 + tasks.size();
        CompoundNBT tag = new CompoundNBT();
        tag.putString("scope","LINKED");
        tag.putLong("threshold",100000);
        tag.putString("filter",block);
        EditorRules.Rule rule = EditorRules.forMetric(new ResourceLocation(name));
        check(rule.problem(block).isEmpty() && !rule.problem("minecraft:stone").isEmpty(),"block selector "+key);
        t.readData(tag);
        t.onCreated();
        tasks.put(key,t);
    }

    private static void shaft(ServerWorld w) {
        w.setBlockAndUpdate(CRANK.east(2),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
    }

    static void build(ServerWorld w,Quest q) {
        for (String key : new String[]{"overstressed","positive_rpm","negative_rpm","loaded_sources","loaded_members"})
            goal(q,key,"create:hand_crank");
        goal(q,"bearing","create:mechanical_bearing");
        goal(q,"moving_blocks","create:mechanical_bearing");
        // The shaft immediately behind the crank is its physical support.
        w.setBlockAndUpdate(CRANK.east(),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
        w.setBlockAndUpdate(CRANK,AllBlocks.HAND_CRANK.getDefaultState().setValue(BlockStateProperties.FACING,Direction.WEST));
        shaft(w);
        w.setBlockAndUpdate(WHEEL,AllBlocks.CRUSHING_WHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
        w.setBlockAndUpdate(BEARING.below(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,Direction.UP));
        w.setBlockAndUpdate(BEARING,AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BlockStateProperties.FACING,Direction.UP));
        w.setBlockAndUpdate(BEARING.above(),Blocks.OAK_PLANKS.defaultBlockState());
    }

    static void tick(ServerWorld w,int tick,TeamData owner,TeamData rival) {
        HandCrankTileEntity crank=(HandCrankTileEntity)w.getBlockEntity(CRANK);
        KineticTileEntity wheel=(KineticTileEntity)w.getBlockEntity(WHEEL);
        MechanicalBearingTileEntity bearing=(MechanicalBearingTileEntity)w.getBlockEntity(BEARING);
        if (tick==75) {
            for (BlockPos p : new BlockPos[]{CRANK,BEARING})
                check(Bindings.of(w.getServer()).add(owner.uuid,w.getBlockEntity(p)),"kinetic link");
            bearing.assemble();
            oldShaft=(KineticTileEntity)w.getBlockEntity(CRANK.east(2));
        }
        if (tick<260) crank.turn(tick>=210);
        if (tick==105) w.setBlockAndUpdate(WHEEL.east(),w.getBlockState(WHEEL));
        if (tick==135) w.removeBlock(WHEEL.east(),false);
        if (tick==155) w.removeBlock(CRANK.east(2),false);
        if (tick==180) shaft(w);
        if (tick==245) bearing.disassemble();
        if (tick!=95 && tick!=125 && tick!=170 && tick!=200 && tick!=235 && tick!=290) return;
        Map<String,Long> progress = new LinkedHashMap<>();
        for (Map.Entry<String,MeasurementTask> entry : tasks.entrySet()) {
            MeasurementTask task=entry.getValue();
            task.measure(owner,w.getServer());
            task.measure(rival,w.getServer());
            progress.put(entry.getKey(),owner.getProgress(task));
            check(rival.getProgress(task)==0,"kinetic rival");
        }
        ResourceLocation id=new ResourceLocation("questweft_create:loaded_members");
        Object network=Metrics.identity(id,crank);
        boolean joined=network!=null && network==Metrics.identity(id,wheel);
        System.out.println("Q16_KINETIC tick="+tick+" crank="+crank.getSpeed()+" wheel="+wheel.getSpeed()+
                " joined="+joined+" owner="+progress+" rival=0");
        if (tick==95) {
            original=wheel.getSpeed();
            check(original!=0 && joined && progress.get("loaded_sources")==1 && progress.get("loaded_members")==4,"initial network");
            check(bearing.isRunning() && progress.get("bearing")==1 && progress.get("moving_blocks")==1,"contraption");
        }
        if (tick==125) check(joined && crank.isOverStressed() && wheel.getSpeed()==0 && progress.get("overstressed")==1,"overload");
        if (tick==170) check(!joined && wheel.getSpeed()==0 && oldShaft.isRemoved(),"split");
        if (tick==200) check(joined && wheel.getSpeed()==original && w.getBlockEntity(CRANK.east(2))!=oldShaft,"replace");
        if (tick==235) check(joined && wheel.getSpeed()==-original && progress.get("positive_rpm")-progress.get("negative_rpm")==crank.getSpeed(),"reversed");
        if (tick==290) check(wheel.getSpeed()==0 && !bearing.isRunning() && progress.get("moving_blocks")==0,"stopped");
    }
}

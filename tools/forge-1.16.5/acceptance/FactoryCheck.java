package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.FurnaceTileEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.items.IItemHandler;

/** Native recipes and vanilla furnace fuel. Every block is in forced chunk (0,0). */
@Mod.EventBusSubscriber(modid="questweft_create")
public final class FactoryCheck {
    private static int ticks;
    private static TeamData a,b;
    private static Quest controls;

    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:"+name).getBytes(StandardCharsets.UTF_8));
    }

    @SubscribeEvent public static void run(TickEvent.ServerTickEvent e) {
        if (!Boolean.getBoolean("q16.factory") || e.phase!=TickEvent.Phase.END) return;
        ServerWorld w=ServerLifecycleHooks.getCurrentServer().overworld();
        if (++ticks==5) {
            check(w.getServer().isDedicatedServer() && !w.getServer().usesAuthentication()
                    && Files.isRegularFile(Paths.get("disposable-only")),"sandbox");
            w.setChunkForced(0,0,true);
        }
        if (ticks==35) {
            ServerQuestFile file=ServerQuestFile.INSTANCE;
            a=file.getData(id("WeftA"));
            b=file.getData(id("WeftB"));
            Chapter ch=new Chapter(file,file.defaultChapterGroup);
            ch.id=0x762550;
            ch.onCreated();
            controls=new Quest(ch);
            controls.id=0x762551;
            controls.onCreated();
            build(w,controls);
            file.refreshIDMap();
            file.save();
        }
        if (ticks>=75 && tick(w,ticks,a,b)) {
            System.out.println("Q16_PASS factory");
            w.getServer().halt(false);
        }
        check(ticks<1100,"factory timeout");
    }

    private static final BlockPos FURNACE=new BlockPos(3,130,4), FLY=FURNACE.east(3),
            PRESS=new BlockPos(4,150,4), SPOUT=PRESS.south(4), DRAIN=SPOUT.south(4),
            FAN=new BlockPos(2,165,5), CRAFTER=FAN.south(5), WASH=FAN.above(29), BLAST=WASH.south(5);
    private static final Task[] tasks=new Task[10];
    private static MeasurementTask fly;
    private static void check(boolean ok,String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static void goal(int index,String type,String input,String output) {
        Task t=tasks[index]=TaskType.createTask(controls,type);
        t.id=0x762600+index;
        CompoundNBT n=new CompoundNBT();
        n.putLong("count",1000);
        n.putString("scope","LINKED");
        n.putString("input",input);
        n.putString("output",output);
        t.readData(n);
        t.onCreated();
    }

    private static BlockPos mill(int n) {
        return new BlockPos(2+(n%6)*2,180,2+(n/6)*2);
    }

    private static void motor(ServerWorld w,BlockPos p,Direction d) {
        w.setBlockAndUpdate(p,AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,d));
    }

    static void build(ServerWorld w,Quest quest) {
        goal(0,"questweft_create:milling","minecraft:wheat","");
        goal(1,"questweft:item_production","minecraft:wheat","create:wheat_flour");
        goal(2,"questweft:item_production","minecraft:wheat","minecraft:wheat_seeds");
        goal(3,"questweft_create:belt_pressing","minecraft:iron_ingot","create:iron_sheet");
        goal(4,"questweft_create:filling","minecraft:bucket","minecraft:water_bucket");
        goal(5,"questweft_create:draining","minecraft:water_bucket","minecraft:bucket");
        goal(6,"questweft_create:smoking","minecraft:potato","minecraft:baked_potato");
        goal(7,"questweft_create:mechanical_crafting","","minecraft:oak_planks");
        goal(8,"questweft_create:washing","minecraft:black_concrete_powder","minecraft:black_concrete");
        goal(9,"questweft_create:blasting","minecraft:iron_ore","minecraft:iron_ingot");
        fly=(MeasurementTask)TaskType.createTask(quest,"questweft_create:flywheel");
        fly.id=0x762610;
        CompoundNBT tag=new CompoundNBT();
        tag.putString("scope","LINKED");
        tag.putLong("threshold",100000);
        tag.putString("filter","create:flywheel");
        fly.readData(tag);
        fly.onCreated();
        for (int i=0;i<36;i++) {
            motor(w,mill(i).below(),Direction.UP);
            w.setBlockAndUpdate(mill(i),AllBlocks.MILLSTONE.getDefaultState());
        }
        w.setBlockAndUpdate(FURNACE,Blocks.FURNACE.defaultBlockState());
        w.setBlockAndUpdate(FLY,AllBlocks.FLYWHEEL.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        w.setBlockAndUpdate(FURNACE.east(),AllBlocks.FURNACE_ENGINE.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        motor(w,PRESS.west(),Direction.EAST);
        w.setBlockAndUpdate(PRESS,AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
        w.setBlockAndUpdate(SPOUT,AllBlocks.SPOUT.getDefaultState());
        w.setBlockAndUpdate(DRAIN,AllBlocks.ITEM_DRAIN.getDefaultState());
        motor(w,FAN.west(),Direction.EAST);
        w.setBlockAndUpdate(FAN,AllBlocks.ENCASED_FAN.getDefaultState().setValue(BlockStateProperties.FACING,Direction.EAST));
        w.setBlockAndUpdate(FAN.east().below(),Blocks.STONE.defaultBlockState());
        w.setBlockAndUpdate(FAN.east(),Blocks.CAMPFIRE.defaultBlockState());
        for (BlockPos p : new BlockPos[]{PRESS.below(2),SPOUT.below(2),FAN.east(2).below()})
            w.setBlockAndUpdate(p,AllBlocks.DEPOT.getDefaultState());
        for (BlockPos p:new BlockPos[]{WASH,BLAST}) {
            motor(w,p.west(),Direction.EAST);
            w.setBlockAndUpdate(p,AllBlocks.ENCASED_FAN.getDefaultState().setValue(BlockStateProperties.FACING,Direction.EAST));
            for (Direction d : new Direction[]{Direction.DOWN,Direction.NORTH,Direction.SOUTH})
                w.setBlockAndUpdate(p.east().relative(d),Blocks.STONE.defaultBlockState());
            w.setBlockAndUpdate(p.east(2),Blocks.IRON_BARS.defaultBlockState());
            w.setBlockAndUpdate(p.east(),(p.equals(WASH) ? Blocks.WATER : Blocks.LAVA).defaultBlockState());
            w.setBlockAndUpdate(p.east(3).below(),AllBlocks.DEPOT.getDefaultState());
        }
        motor(w,CRAFTER.north().west(),Direction.EAST);
        w.setBlockAndUpdate(CRAFTER.north(),AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
        w.setBlockAndUpdate(CRAFTER,AllBlocks.MECHANICAL_CRAFTER.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
    }

    private static IItemHandler inventory(ServerWorld w,BlockPos p) {
        return w.getBlockEntity(p).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,p.equals(DRAIN) ? Direction.WEST : Direction.UP)
                .orElseThrow(()->new AssertionError("inventory "+p));
    }

    private static void add(ServerWorld w,BlockPos p,Item item) {
        check(inventory(w,p).insertItem(0,new ItemStack(item),false).isEmpty(),"insert "+p);
    }

    private static int count(IItemHandler h,Item target) {
        int n=0;
        for (int i=0;i<h.getSlots();i++) if (h.getStackInSlot(i).getItem()==target) n+=h.getStackInSlot(i).getCount();
        return n;
    }

    private static boolean tick(ServerWorld w,int t,TeamData owner,TeamData rival) {
        if (t==75) {
            for (int i=0;i<36;i++) {
                MillstoneTileEntity m=(MillstoneTileEntity)w.getBlockEntity(mill(i));
                check(Bindings.of(w.getServer()).add(owner.uuid,m),"mill "+i);
                check(m.inputInv.insertItem(0,new ItemStack(Items.WHEAT),false).isEmpty(),"wheat");
            }
            for (BlockPos p : new BlockPos[]{FLY,PRESS,SPOUT,DRAIN,FAN,CRAFTER,WASH,BLAST})
                check(Bindings.of(w.getServer()).add(owner.uuid,w.getBlockEntity(p)),"link "+p);
            FurnaceTileEntity furnace=(FurnaceTileEntity)w.getBlockEntity(FURNACE);
            furnace.setItem(0,new ItemStack(Items.COBBLESTONE,3));
            furnace.setItem(1,new ItemStack(Items.COAL));
            add(w,PRESS.below(2),Items.IRON_INGOT);
            add(w,SPOUT.below(2),Items.BUCKET);
            add(w,DRAIN,Items.WATER_BUCKET);
            add(w,FAN.east(2).below(),Items.POTATO);
            add(w,CRAFTER,Items.OAK_LOG);
            add(w,WASH.east(3).below(),Items.BLACK_CONCRETE_POWDER);
            add(w,BLAST.east(3).below(),Items.IRON_ORE);
        }
        if (t==175) {
            check(owner.getProgress(tasks[4])==0,"empty spout");
            int fill=w.getBlockEntity(SPOUT).getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,Direction.UP)
                    .orElseThrow(()->new AssertionError("spout")).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
            check(fill==1000,"supply");
        }
        if (t%50!=0) return false;
        int flour=0,seeds=0,wheat=0;
        for (int i=0;i<36;i++) {
            MillstoneTileEntity m=(MillstoneTileEntity)w.getBlockEntity(mill(i));
            wheat+=count(m.inputInv,Items.WHEAT);
            flour+=count(m.outputInv,AllItems.WHEAT_FLOUR.get());
            seeds+=count(m.outputInv,Items.WHEAT_SEEDS);
        }
        fly.measure(owner,w.getServer());
        fly.measure(rival,w.getServer());
        java.util.List<Long> scores=new java.util.ArrayList<>();
        for (Task task:tasks) {
            scores.add(owner.getProgress(task));
            check(rival.getProgress(task)==0,"rival");
        }
        check(rival.getProgress(fly)==0,"rival flywheel");
        System.out.println("Q16_FACTORY tick="+t+" wheat="+wheat+" flour="+flour+" seeds="+seeds+
                " fly="+owner.getProgress(fly)+" owner="+scores+" rival=0"+
                " crafterRPM="+((KineticTileEntity)w.getBlockEntity(CRAFTER)).getSpeed()+
                " wash="+inventory(w,WASH.east(3).below()).getStackInSlot(0)+
                " blast="+inventory(w,BLAST.east(3).below()).getStackInSlot(0)+
                " press="+inventory(w,PRESS.below(2)).getStackInSlot(0)+
                " spout="+inventory(w,SPOUT.below(2)).getStackInSlot(0)+
                " fan="+inventory(w,FAN.east(2).below()).getStackInSlot(0));
        check(scores.get(0)==36-wheat && scores.get(1)==flour && scores.get(2)==seeds,"retained rolls");
        if (t<550) return false;
        check(wheat==0 && flour>=36 && flour<=108 && seeds<=36,"wheat rolls");
        for (int i=3;i<tasks.length;i++) check(scores.get(i)==1,"task "+i);
        check(owner.getProgress(fly)==1,"flywheel");
        return true;
    }
}

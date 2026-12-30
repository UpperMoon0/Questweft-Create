package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import com.simibubi.create.content.contraptions.processing.BasinTileEntity;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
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

/** Exercise two unmodified 0.3.2g basin recipes. No direct recipe calls or shortened timers. */
@Mod.EventBusSubscriber(modid="questweft_create")
public final class BasinCheck {
    private static int ticks;
    private static TeamData a,b;
    private static Quest controls;

    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:"+name).getBytes(StandardCharsets.UTF_8));
    }

    @SubscribeEvent public static void run(TickEvent.ServerTickEvent e) {
        if (!Boolean.getBoolean("q16.basins") || e.phase!=TickEvent.Phase.END) return;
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
            ch.id=0x761550;
            ch.onCreated();
            controls=new Quest(ch);
            controls.id=0x761551;
            controls.onCreated();
            build(w,controls);
            file.refreshIDMap();
            file.save();
        }
        if (ticks>=75 && tick(w,ticks,a,b)) {
            System.out.println("Q16_PASS basins");
            w.getServer().halt(false);
        }
        check(ticks<850,"basin timeout");
    }

    private static void stale(ServerWorld w) {
        int rejected=0;
        for (String name : new String[]{"mixing","compacting","mechanical_crafting","fluid_throughput",
                "washing","smoking","blasting","filling","draining"}) {
            ResourceLocation type=new ResourceLocation("questweft_create",name);
            Task task=TaskType.createTask(controls,type.toString());
            task.id=0x761600+rejected;
            task.onCreated();
            ServerQuestFile.INSTANCE.refreshIDMap();
            boolean basin=name.equals("mixing") || name.equals("compacting");
            String[] unsupported=basin ? new String[]{"input","output"} :
                    name.equals("mechanical_crafting") || name.equals("fluid_throughput") ?
                    new String[]{"recipe","input"} : new String[]{"recipe"};
            for (String field : unsupported) {
                CompoundNBT tag=new CompoundNBT();
                tag.putString("scope","LINKED");
                tag.putLong("count",20);
                tag.putString(field,field.equals("recipe") ? "questweft_create:test_guard" : "minecraft:bread");
                task.readData(tag);
                ProcessingTask.quantity(w.getBlockEntity(MIX),type,new Object(),new ResourceLocation("questweft_create:test_guard"),
                        new ItemStack(Items.BREAD),new ItemStack(Items.BREAD),
                        name.equals("fluid_throughput") ? "minecraft:water" : null,1);
                check(a.getProgress(task)==0 && b.getProgress(task)==0,"stale "+name+" "+field);
                rejected++;
            }
            CompoundNBT clear=new CompoundNBT();
            clear.putString("scope","LINKED");
            clear.putLong("count",20);
            task.readData(clear);
            ProcessingTask.quantity(w.getBlockEntity(MIX),type,new Object(),null,ItemStack.EMPTY,ItemStack.EMPTY,
                    name.equals("fluid_throughput") ? "minecraft:water" : null,1);
            check(a.getProgress(task)==1 && b.getProgress(task)==0,"cleared "+name);
        }
        System.out.println("Q16_STALE matching unsupported fields rejected="+rejected);
    }

    private static final BlockPos MIX = new BlockPos(4,145,4), PRESS = MIX.south(6);
    private static final String ALLOY = "create:mixing/andesite_alloy", ROCK = "create:compacting/andesite_from_flint";
    private static final Task[] goals = new Task[4];
    private static int completed;

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static void goal(Quest quest, int i, String process, String recipe) {
        Task task = TaskType.createTask(quest,"questweft_create:" + process);
        task.id = 0x761500 + i;
        CompoundNBT tag = new CompoundNBT();
        tag.putLong("count",1000);
        tag.putString("scope","LINKED");
        tag.putString("recipe",recipe);
        task.readData(tag);
        task.onCreated();
        goals[i] = task;
    }

    static void build(ServerWorld w, Quest quest) {
        goal(quest,0,"mixing",ALLOY);
        goal(quest,1,"compacting",ROCK);
        goal(quest,2,"mixing",ROCK);
        goal(quest,3,"compacting",ALLOY);
        for (BlockPos pos : new BlockPos[]{MIX,PRESS})
            w.setBlockAndUpdate(pos.below(2),AllBlocks.BASIN.getDefaultState());
        BlockPos gear = MIX.north().west();
        w.setBlockAndUpdate(gear.below(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,Direction.UP));
        w.setBlockAndUpdate(gear,AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y));
        w.setBlockAndUpdate(MIX,AllBlocks.MECHANICAL_MIXER.getDefaultState());
        w.setBlockAndUpdate(PRESS.west(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,Direction.EAST));
        w.setBlockAndUpdate(PRESS,AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
    }

    private static int count(IItemHandler inventory, Item target) {
        int amount = 0;
        for (int i=0; i<inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.getItem()==target) amount += stack.getCount();
        }
        return amount;
    }

    private static void supply(BasinTileEntity basin,int slot,Item item,int amount) {
        check(basin.inputInventory.insertItem(slot,new ItemStack(item,amount),false).isEmpty(),"input "+item);
        basin.notifyChangeOfContents();
    }

    static boolean tick(ServerWorld w,int time,TeamData owner,TeamData rival) {
        BasinTileEntity first=(BasinTileEntity)w.getBlockEntity(MIX.below(2));
        BasinTileEntity second=(BasinTileEntity)w.getBlockEntity(PRESS.below(2));
        KineticTileEntity mixer=(KineticTileEntity)w.getBlockEntity(MIX);
        KineticTileEntity press=(KineticTileEntity)w.getBlockEntity(PRESS);
        if (time==75) {
            check(Bindings.of(w.getServer()).add(owner.uuid,mixer) && Bindings.of(w.getServer()).add(owner.uuid,press),"basin links");
            if (Boolean.getBoolean("q16.stale")) stale(w);
            System.out.println("Q16_BASIN mixer="+mixer.getSpeed()+" press="+press.getSpeed());
            check(mixer.isSpeedRequirementFulfilled() && mixer.getSpeed()!=0 && press.getSpeed()!=0,"basin rotation");
            supply(first,0,Items.ANDESITE,1);
            supply(second,0,Items.FLINT,2);
            supply(second,1,Items.GRAVEL,1);
        }
        if (time==175) {
            check(count(first.inputInventory,Items.ANDESITE)==1 && count(second.inputInventory,Items.GRAVEL)==1,"premature consumption");
            supply(first,1,Items.IRON_NUGGET,1);
            check(second.inputTank.getPrimaryHandler().fill(new FluidStack(Fluids.LAVA,100),FluidAction.EXECUTE)==100,"100 mB lava");
            second.notifyChangeOfContents();
        }
        int alloy=count(first.getOutputInventory(),AllItems.ANDESITE_ALLOY.get());
        int rock=count(second.getOutputInventory(),Items.ANDESITE);
        if (time%100==0) System.out.println("Q16_BASIN tick="+time+" alloy="+alloy+" credit="+owner.getProgress(goals[0])
                +" andesite="+rock+" credit="+owner.getProgress(goals[1]));
        check(owner.getProgress(goals[0])==alloy && owner.getProgress(goals[1])==rock,"physical versus recipe credit");
        check(owner.getProgress(goals[2])+owner.getProgress(goals[3])==0,"wrong recipe");
        for (Task task : goals) check(rival.getProgress(task)==0,"basin rival");
        if (time<=175) check(alloy+rock==0,"premature basin credit");
        if (alloy==1 && rock==1 && ++completed==1) {
            check(count(first.inputInventory,Items.ANDESITE)+count(first.inputInventory,Items.IRON_NUGGET)==0,"mixing inputs");
            check(count(second.inputInventory,Items.GRAVEL)+count(second.inputInventory,Items.FLINT)==0
                    && second.inputTank.isEmpty(),"compacting inputs");
            System.out.println("Q16_BASIN_PASS incomplete=0 mixing=1 compacting=1 wrongRecipe=0 rival=0");
        }
        return completed>20;
    }
}

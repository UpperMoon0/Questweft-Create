package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.components.saw.SawTileEntity;
import com.simibubi.create.content.contraptions.base.DirectionalAxisKineticBlock;
import net.minecraftforge.items.CapabilityItemHandler;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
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
import net.minecraftforge.items.IItemHandler;

/** Run the four-loop Create cogwheel assembly with actual depot, deployer and saw. */
@Mod.EventBusSubscriber(modid="questweft_create")
public final class AssemblyCheck {
    private static int ticks;
    private static TeamData a,b;
    private static Quest controls;

    private static UUID id(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:"+name).getBytes(StandardCharsets.UTF_8));
    }

    @SubscribeEvent public static void run(TickEvent.ServerTickEvent e) {
        if (!Boolean.getBoolean("q16.assembly") || e.phase!=TickEvent.Phase.END) return;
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
            ch.id=0x763550;
            ch.onCreated();
            controls=new Quest(ch);
            controls.id=0x763551;
            controls.onCreated();
            build(w,controls);
            file.refreshIDMap();
            file.save();
        }
        if (ticks>=75 && tick(w,ticks,a,b)) {
            System.out.println("Q16_PASS assembly");
            w.getServer().halt(false);
        }
        check(ticks<1900,"assembly timeout");
    }

    private static final BlockPos DEPLOY=new BlockPos(4,150,4), DEPOT=DEPLOY.below(2), SAW=DEPLOY.south(5);
    private static final Task[] tasks=new Task[4];
    private static int loads, cuts, ended;
    private static void check(boolean ok,String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static void goal(int index,String type,String recipe) {
        Task t=tasks[index]=TaskType.createTask(controls,type);
        t.id=0x763600+index;
        CompoundNBT n=new CompoundNBT();
        n.putLong("count",1000);
        n.putString("scope","LINKED");
        n.putString("recipe",recipe);
        t.readData(n);
        t.onCreated();
    }

    static void build(ServerWorld w,Quest quest) {
        goal(0,"questweft_create:deploying","");
        goal(1,"questweft_create:cutting","");
        goal(2,"questweft_create:sequenced_assembly","create:sequenced_assembly/cogwheel");
        goal(3,"questweft_create:sequenced_assembly","create:sequenced_assembly/large_cogwheel");
        w.setBlockAndUpdate(DEPOT,AllBlocks.DEPOT.getDefaultState());
        for (BlockPos p : new BlockPos[]{DEPLOY,SAW}) {
            w.setBlockAndUpdate(p.west(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,Direction.EAST));
            w.setBlockAndUpdate(p,(p.equals(DEPLOY) ? AllBlocks.DEPLOYER.getDefaultState() : AllBlocks.MECHANICAL_SAW.getDefaultState())
                    .setValue(BlockStateProperties.FACING,p.equals(DEPLOY) ? Direction.DOWN : Direction.UP)
                    .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE,true));
        }
    }

    private static IItemHandler inventory(ServerWorld w,BlockPos p) {
        return w.getBlockEntity(p).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.UP)
                .orElseThrow(()->new AssertionError("inventory "+p));
    }

    private static boolean tick(ServerWorld w,int t,TeamData owner,TeamData rival) {
        IItemHandler depot=inventory(w,DEPOT);
        SawTileEntity saw=(SawTileEntity)w.getBlockEntity(SAW);
        if (t==75) {
            for (BlockPos p : new BlockPos[]{DEPLOY,SAW})
                check(Bindings.of(w.getServer()).add(owner.uuid,w.getBlockEntity(p)),"link "+p);
            check(depot.insertItem(0,new ItemStack(AllItems.ANDESITE_ALLOY.get()),false).isEmpty(),"alloy");
            check(inventory(w,DEPLOY).insertItem(0,new ItemStack(Items.OAK_BUTTON,4),false).isEmpty(),"buttons");
        }
        for (Task task:tasks) check(rival.getProgress(task)==0,"rival");
        check(owner.getProgress(tasks[3])==0,"wrong assembly");
        if (t%100==0) System.out.println("Q16_STATUS t="+t+" deploy="+owner.getProgress(tasks[0])+" depot="+depot.getStackInSlot(0)+
                " saw="+saw.inventory.getStackInSlot(0)+" cut="+owner.getProgress(tasks[1])+" final="+owner.getProgress(tasks[2]));
        if (owner.getProgress(tasks[0])>loads) {
            for (int i=0;i<depot.getSlots();i++) {
                ItemStack next=depot.extractItem(i,1,false);
                if (next.isEmpty()) continue;
                check(next.hasTag() && saw.inventory.insertItem(0,next,false).isEmpty(),"deployed part");
                loads++;
                break;
            }
        }
        if (owner.getProgress(tasks[1])>cuts) {
            ItemStack next=saw.inventory.getStackInSlot(1);
            check(!next.isEmpty(),"missing saw result");
            cuts++;
            System.out.println("Q16_STEP loop="+cuts+" result="+next+" assembly="+owner.getProgress(tasks[2])+" rival=0");
            if (cuts<4) {
                check(next.hasTag() && depot.insertItem(0,next.copy(),false).isEmpty(),"saw output");
                saw.inventory.setStackInSlot(1,ItemStack.EMPTY);
            } else ended=t;
        }
        check(owner.getProgress(tasks[2])==(cuts==4 ? 1 : 0),"final roll only");
        return ended>0 && t-ended>20 && loads==4 && cuts==4;
    }
}

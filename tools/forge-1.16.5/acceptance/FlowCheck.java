package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.contraptions.components.saw.SawTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import com.simibubi.create.content.contraptions.fluids.PumpTileEntity;
import com.simibubi.create.content.contraptions.fluids.tank.FluidTankTileEntity;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;

/** Test subscriber included only in the temporary project. */
@Mod.EventBusSubscriber(modid = "questweft_create")
public final class FlowCheck {
    private static final BlockPos PUMP = new BlockPos(5, 100, 5), MILL = PUMP.east(5), SAW = MILL.south(4);
    private static final UUID A = id("WeftA"), B = id("WeftB");
    private static final Task[] tasks = new Task[8];
    private static int time, injected, drained, stopped, finished, firstFlow, returned;
    private static boolean done;
    private static UUID id(String s) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + s).getBytes(StandardCharsets.UTF_8));
    }
    private static void check(boolean valid, String why) {
        if (!valid) throw new AssertionError(why);
    }
    private static void task(Quest quest, int i, String key, String output) {
        Task t = tasks[i] = TaskType.createTask(quest, key);
        t.id = 0x761010L+i;
        CompoundNBT tag = new CompoundNBT();
        tag.putLong("count", i == 6 ? 1 : 10000);
        tag.putString("scope", "LINKED");
        tag.putString("output", output);
        t.readData(tag);
        t.onCreated();
    }
    private static IFluidTank tank(ServerWorld w, BlockPos pos) {
        return ((FluidTankTileEntity)w.getBlockEntity(pos)).getTankInventory();
    }
    private static void cog(ServerWorld w) {
        w.setBlock(PUMP.east(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
    }
    private static void build(ServerWorld w, ServerQuestFile f) {
        Chapter ch = new Chapter(f, f.defaultChapterGroup);
        ch.id = 0x761001;
        ch.onCreated();
        Quest q = new Quest(ch);
        q.id = 0x761002;
        q.onCreated();
        task(q, 0, "questweft_create:fluid_throughput", "minecraft:water");
        task(q, 1, "questweft_create:fluid_throughput", "minecraft:lava");
        task(q, 2, "questweft_create:milling", "minecraft:gravel");
        task(q, 3, "questweft:item_production", "minecraft:gravel");
        task(q, 4, "questweft_create:cutting", "create:shaft");
        task(q, 5, "questweft:item_production", "create:shaft");
        Quest gate = new Quest(ch);
        gate.id = 0x761020;
        gate.onCreated();
        Quest locked = new Quest(ch);
        locked.id = 0x761021;
        locked.dependencies.add(gate);
        locked.onCreated();
        task(gate, 6, "questweft_create:fluid_throughput", "minecraft:water");
        task(locked, 7, "questweft_create:fluid_throughput", "minecraft:water");
        SplitCheck.build(w, ch, q);
        KineticsCheck.build(w, q);
        f.refreshIDMap();
        f.save();
        // Seal the unused arms so an open pipe cannot also discharge into the world.
        for (Direction dir : new Direction[]{Direction.UP, Direction.WEST, Direction.EAST})
            w.setBlockAndUpdate(PUMP.above().relative(dir), net.minecraft.block.Blocks.STONE.defaultBlockState());
        w.setBlock(PUMP.above().north(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        w.setBlock(PUMP.above().south(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        w.setBlock(PUMP.above(), AllBlocks.FLUID_PIPE.getDefaultState()
                .setValue(BlockStateProperties.DOWN, true).setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true), 3);
        w.setBlock(PUMP.below(), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        w.setBlock(PUMP, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.DOWN), 3);
        w.setBlock(PUMP.east().below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
        cog(w);
        w.setBlock(MILL.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
        w.setBlock(MILL, AllBlocks.MILLSTONE.getDefaultState(), 3);
        w.setBlock(SAW.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST), 3);
        w.setBlock(SAW, AllBlocks.MECHANICAL_SAW.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true), 3);
        Bindings links = Bindings.of(w.getServer());
        check(links.add(A, w.getBlockEntity(PUMP)) && links.add(A, w.getBlockEntity(MILL)) && links.add(A, w.getBlockEntity(SAW)), "link");
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (Boolean.getBoolean("q16.factory") || Boolean.getBoolean("q16.assembly") || Boolean.getBoolean("q16.basins") || done || event.phase != TickEvent.Phase.END || (time == 0 && !Files.isRegularFile(Paths.get("disposable-only")))) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        check(server.isDedicatedServer() && !server.usesAuthentication() && server.getPlayerCount() == 0, "offline fixture only");
        if (++time == 5) server.overworld().setChunkForced(0, 0, true);
        if (time < 35) return;
        ServerWorld w = server.overworld();
        ServerQuestFile f = ServerQuestFile.INSTANCE;
        TeamData owner = f.getData(A), rival = f.getData(B);
        if (time == 35) build(w, f);
        if (time < 75) return;
        boolean split = SplitCheck.tick(w, time, owner, rival);
        KineticsCheck.tick(w,time,owner,rival);
        PumpTileEntity p = (PumpTileEntity)w.getBlockEntity(PUMP);
        MillstoneTileEntity mill = (MillstoneTileEntity)w.getBlockEntity(MILL);
        IFluidTank src = tank(w, PUMP.below()), dst = tank(w, PUMP.above().north()), other = tank(w, PUMP.above().south());
        ResourceLocation key = new ResourceLocation("questweft_create:loaded_members");
        if (time == 75) {
            System.out.println("Q16_PIPE " + w.getBlockState(PUMP.above()));
            System.out.println("Q16_START pump=" + p.getSpeed() + " mill=" + mill.getSpeed() + " frontPull=" + p.isPullingOnSide(true));
            check(p.getSpeed() < 0 && mill.getSpeed() > 0 && p.isPullingOnSide(true), "unexpected direction");
            check(Metrics.identity(key, p) != null && Metrics.identity(key, p) == Metrics.identity(key, w.getBlockEntity(PUMP.east())), "network");
            injected = src.fill(new FluidStack(Fluids.WATER, 1200), FluidAction.EXECUTE);
            check(injected == 1200, "source");
            dst.fill(new FluidStack(Fluids.WATER, dst.getCapacity()), FluidAction.EXECUTE);
            other.fill(new FluidStack(Fluids.WATER, other.getCapacity()), FluidAction.EXECUTE);
            SawTileEntity saw = (SawTileEntity) w.getBlockEntity(SAW);
            saw.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(AllBlocks.SHAFT.get()));
            check(saw.inventory.insertItem(0, new ItemStack(AllItems.ANDESITE_ALLOY.get()), false).isEmpty(), "input");
            check(saw.inventory.recipeDuration == 200, "saw timing");
            mill.inputInv.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 2));
        }
        long credited = owner.getProgress(tasks[0]);
        if (time <= 115) {
            check(credited == 0 && src.getFluidAmount() == injected, "full tank");
            if (time == 115) {
                drained = dst.drain(dst.getCapacity(), FluidAction.EXECUTE).getAmount();
                drained += other.drain(other.getCapacity(), FluidAction.EXECUTE).getAmount();
                check(drained == 16000, "full receivers");
                System.out.println("Q16_BLOCKED capacity=" + drained + " credit=" + credited);
            }
        } else {
            int retained = dst.getFluidAmount() + other.getFluidAmount();
            int moved = retained + returned;
            long dependent = owner.getProgress(tasks[7]);
            if (moved > 0 && firstFlow == 0) {
                check(dst.getFluidAmount() > 0 && other.getFluidAmount() > 0, "single sink");
                firstFlow = moved;
                System.out.println("Q16_FORK north=" + dst.getFluidAmount() + " south=" + other.getFluidAmount()
                        + " open=" + credited + " prerequisite=" + owner.getProgress(tasks[6]) + " dependent=" + dependent);
            }
            check(owner.getProgress(tasks[6]) == Math.min(1, moved) && dependent == moved - firstFlow, "split flow credit");
            check(src.getFluidAmount() + retained == injected && credited == moved, "flow mismatch " + credited + "/" + moved);
            if (Boolean.getBoolean("q16.recycle") && returned == 0 && retained == injected) {
                // Return both receiver contents externally. Only subsequent executed fills count.
                for (IFluidTank receiver : new IFluidTank[]{dst, other}) {
                    FluidStack water = receiver.drain(injected, FluidAction.EXECUTE);
                    returned += src.fill(water, FluidAction.EXECUTE);
                }
                check(returned == injected && src.getFluidAmount() == injected, "return");
                check(owner.getProgress(tasks[0]) == moved, "refill credited");
                System.out.println("Q16_RETURN returned=" + returned + " net=0 gross=" + moved);
                return;
            }
            if (moved >= 100 && stopped == 0) {
                w.removeBlock(PUMP.east(), false);
                stopped = time;
            }
            if (time == stopped + 20 && stopped > 0) {
                check(p.getSpeed() == 0, "still running");
                System.out.println("Q16_STOPPED rpm=" + p.getSpeed() + " moved=" + moved + " credit=" + credited);
                cog(w);
            }
            int gravel = 0;
            for (int i = 0; i < mill.outputInv.getSlots(); i++) {
                ItemStack stack = mill.outputInv.getStackInSlot(i);
                if (stack.getItem() == Items.GRAVEL) gravel += stack.getCount();
            }
            check(owner.getProgress(tasks[1]) == 0, "wrong fluid");
            check(owner.getProgress(tasks[2]) == gravel && owner.getProgress(tasks[3]) == gravel, "production");
            for (Task t : tasks) check(rival.getProgress(t) == 0, "rival");
            if (time % 100 == 0) System.out.println("Q16_TICK " + time + " rpm=" + p.getSpeed() + " moved=" + moved + " gravel=" + gravel);
            if (time == 350) {
                System.out.println("Q16_SAW operations=" + owner.getProgress(tasks[4]) + " shafts=" + owner.getProgress(tasks[5]));
                check(owner.getProgress(tasks[4]) == 1 && owner.getProgress(tasks[5]) == 6, "saw");
            }
            if (split && time > 350 && gravel == 2 && retained == injected && ++finished > 20) {
                check(p.getSpeed() < 0 && stopped > 0, "restart");
                if (Boolean.getBoolean("q16.recycle")) {
                    check(moved == 2 * injected && returned == injected, "recirculation");
                    System.out.println("Q16_LOOP net=" + retained + " gross=" + moved + " returned=" + returned);
                }
                System.out.println("Q16_FLOW open=" + credited + " dependent=" + dependent + " rival=0");
                System.out.println("Q16_PASS rpm=" + p.getSpeed() + " moved=" + moved + " credit=" + credited + " lava=0 milling=2 gravel=2 rival=0");
                for (long id = 0x763110; id < 0x763115; id++) {
                    Task example = f.getTask(id);
                    check(example != null && owner.isCompleted(example) && !rival.isCompleted(example), "example " + id);
                    System.out.println("Q16_EXAMPLE " + example.getCodeString() + " " + example.getType().id
                            + " progress=" + owner.getProgress(example) + "/" + example.getMaxProgress() + " rival=0");
                }
                done = true;
                server.halt(false);
            }
        }
        check(time < 1100, "timeout");
    }
}

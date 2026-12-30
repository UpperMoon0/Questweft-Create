package dev.nstut.questweft;

import com.feed_the_beast.ftblib.lib.data.ForgeTeam;
import com.feed_the_beast.ftblib.lib.data.TeamType;
import com.feed_the_beast.ftblib.lib.data.Universe;
import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.ServerQuestFile;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.melonstudios.createlegacy.block.ModBlocks;
import com.melonstudios.createlegacy.block.kinetic.BlockHandCrank;
import com.melonstudios.createlegacy.tileentity.TileEntityHandCrank;
import com.melonstudios.createlegacy.tileentity.TileEntityMillstone;
import net.minecraft.util.EnumFacing;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "weftmillfixture", version = "0.0.1", serverSideOnly = true, dependencies = "required-after:questweft_create")
@Mod.EventBusSubscriber(modid = "weftmillfixture")
public final class MillFixture {

    private static final BlockPos POS = new BlockPos(2049, 80, 2049);
    private static final short TEAM = 41, RIVAL = 42;
    private static final int TASK = 0x771003;
    private static TileEntityMillstone machine;
    private static int ticks;
    private static int firstUnits;

    private static Quest goal(Chapter chapter, int index, String type, int count, Quest prerequisite) {
        Quest quest = new Quest(chapter);
        quest.id = TASK + 100 + index;
        if (prerequisite != null) quest.dependencies.add(prerequisite);
        chapter.quests.add(quest);
        Task task = TaskType.createTask(quest, type);
        task.id = TASK + index;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("input", "minecraft:wool");
        tag.setLong("count", count);
        task.readData(tag);
        quest.tasks.add(task);
        return quest;
    }

    private static boolean finished;
    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    private static void setup(MinecraftServer server, WorldServer world) {
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        check(file.chapters.size() == 1, "sample chapter");
        for (int i = 0; i < 3; i++) check(file.getTask(0x00c11203 + i) != null, "missing sample task " + i);
        System.out.println("PARITY sample chapter loaded with three tasks");
        Chapter chapter = new Chapter(file);
        chapter.id = TASK - 2;
        Quest quest = new Quest(chapter);
        quest.id = TASK - 1;
        Task task = TaskType.createTask(quest, "questweft_create:milling");
        task.id = TASK;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("count", 1000);
        tag.setString("input", "minecraft:wool");
        task.readData(tag);
        file.chapters.add(chapter);
        chapter.quests.add(quest);
        quest.tasks.add(task);
        for (int i = 1; i <= 3; i++) {
            Task extra = TaskType.createTask(quest, i == 1 ? "questweft_create:milling" : "questweft:item_production");
            extra.id = TASK + i;
            tag.setString("output", i == 3 ? "minecraft:stick" : "minecraft:string");
            extra.readData(tag);
            quest.tasks.add(extra);
        }
        String units = "questweft:item_production", milling = "questweft_create:milling";
        Quest made = goal(chapter, 4, units, 1, null);
        Quest milled = goal(chapter, 5, milling, 1, null);
        goal(chapter, 6, milling, 1000, made);
        goal(chapter, 7, units, 1000, made);
        goal(chapter, 8, units, 1000, milled);
        goal(chapter, 9, units, 1000, null);
        file.refreshIDMap();
        file.saveNow();
        for (short id : new short[]{TEAM, RIVAL}) {
            Universe u = Universe.get();
            ForgeTeam team = new ForgeTeam(u, id, "factory" + id, TeamType.SERVER);
            u.addTeam(team);
            team.markDirty();
            for (Quest q : chapter.quests) for (Task t : q.tasks) file.getData(id).createTaskData(t);
        }
        world.setBlockState(POS, ModBlocks.MILLSTONE.getDefaultState());
        world.setBlockState(POS.down(), ModBlocks.HAND_CRANK.getDefaultState()
                .withProperty(BlockHandCrank.FACING, EnumFacing.DOWN));
        machine = (TileEntityMillstone) world.getTileEntity(POS);
        machine.setInventorySlotContents(0, new ItemStack(Blocks.WOOL, 2));
        machine.setInventorySlotContents(1, new ItemStack(Blocks.DIRT, 64));
        machine.markDirty();
        check(Bindings.of(server).bind(TEAM, machine, true), "Binding rejected");
    }

    private static long progress(short team, int index) {
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        return file.getData(team).getTaskData(file.getTask(TASK + index)).progress;
    }

    private static long rpm(TileEntityMillstone tile) throws Exception {
        Task task = TaskType.createTask(ServerQuestFile.INSTANCE.getTask(TASK).quest, "questweft_create:rpm");
        java.lang.reflect.Field field = MeasurementTask.class.getDeclaredField("probe");
        field.setAccessible(true);
        return ((dev.nstut.questweft.api.Metrics.Probe)field.get(task)).read(tile, "");
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) throws Exception {
        if (finished || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        WorldServer world = server.getWorld(0);
        if (machine == null) {
            world.getChunk(POS);
            setup(server, world);
        }
        if (ticks > 200) {
            if (ticks == 211) {
                check(!world.isBlockLoaded(POS,false) && rpm(machine)==-1 && !world.isBlockLoaded(POS,false), "unloaded");
                System.out.println("PARITY unloaded rpm=-1 forced="+world.getPersistentChunks().size());
                world.getChunk(POS);
                TileEntityMillstone reloaded = (TileEntityMillstone)world.getTileEntity(POS);
                check(reloaded!=machine && rpm(machine)==-1 && rpm(reloaded)>=0, "stale on reload");
                world.setBlockToAir(POS.down());
                world.setBlockToAir(POS);
                world.setBlockState(POS, ModBlocks.MILLSTONE.getDefaultState());
                machine = (TileEntityMillstone)world.getTileEntity(POS);
                check(rpm(reloaded)==-1 && rpm(machine)==0,"replacement");
                System.out.println("PARITY retired=-1 replacement=0");
            }
            if (++ticks > 240) {
                check(rpm(machine)==0 && progress(TEAM,0)==2 && progress(RIVAL,0)==0, "stopped credit");
                System.out.println("PARITY PASS");
                finished=true;
                server.initiateShutdown();
            }
            return;
        }
        if (ticks == 15) {
            check(Math.abs(machine.speed()) == 16 && progress(TEAM, 0) == 0, "blocked");
            machine.setInventorySlotContents(1, ItemStack.EMPTY);
        }
        if (ticks == 30) world.setBlockToAir(POS.down());
        if (ticks == 50) {
            check(machine.speed() == 0, "did not stop");
            world.setBlockState(POS.down(), ModBlocks.HAND_CRANK.getDefaultState()
                    .withProperty(BlockHandCrank.FACING, EnumFacing.DOWN));
        }
        if (ticks % 5 == 0 && (ticks < 30 || ticks >= 50))
            ((TileEntityHandCrank) world.getTileEntity(POS.down())).resetTimer();
        ItemStack out = machine.getStackInSlot(1);
        int string = out.getItem() == Items.STRING ? out.getCount() : 0;
        int secondary = 0;
        for (int slot = 2; slot <= 3; slot++) {
            ItemStack extra = machine.getStackInSlot(slot);
            if (extra.getItem() == Items.STRING) secondary += extra.getCount();
        }
        long ops = progress(TEAM, 0);
        check(machine.getStackInSlot(0).getCount() + ops == 2 && ops * 2 == string
                && progress(TEAM, 1) == ops && progress(TEAM, 2) == string + secondary && progress(TEAM, 3) == 0, "output ledger t=" + ticks + " wool=" + machine.getStackInSlot(0) + " string=" + string + " ops=" + ops + " filtered=" + progress(TEAM,1) + " units=" + progress(TEAM,2) + " secondary=" + secondary + " stick=" + progress(TEAM,3));
        for (int i = 0; i < 10; i++) check(progress(RIVAL, i) == 0, "rival credit");
        int units = string + secondary;
        if (ops == 1) firstUnits = units;
        check(progress(TEAM, 4) == Math.min(1, ops) && progress(TEAM, 5) == Math.min(1, ops), "prerequisites");
        check(progress(TEAM, 9) == units, "unfiltered units");
        int unlocked = ops > 1 ? units - firstUnits : 0;
        String chain = " afterProductionOps=" + progress(TEAM, 6) + " afterProductionUnits=" + progress(TEAM, 7)
                + " afterMillingUnits=" + progress(TEAM, 8) + " allUnits=" + progress(TEAM, 9);
        check(progress(TEAM, 6) == Math.max(0, ops - 1) && progress(TEAM, 7) == unlocked
                && progress(TEAM, 8) == unlocked, "prerequisite leakage ops=" + ops + chain);
        if (ticks % 10 == 0 || ticks == 15)
            System.out.println("PARITY tick=" + ticks + " rpm=" + machine.speed() + " string=" + string
                    + " secondary=" + secondary + " operations=" + ops + " filtered=" + progress(TEAM, 1) + " units=" + progress(TEAM, 2) + chain);
        if (++ticks > 200) {
            check(ops == 2, "no output");
            check(rpm(machine)==16,"active rpm");
            world.getChunkProvider().queueUnload(world.getChunk(POS));
        }
    }
}

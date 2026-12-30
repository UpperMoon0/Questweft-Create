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
import com.melonstudios.createlegacy.block.kinetic.BlockCreativeMotor;
import com.melonstudios.createlegacy.block.kinetic.BlockHandCrank;
import com.melonstudios.createlegacy.block.kinetic.BlockPress;
import com.melonstudios.createlegacy.recipe.SawingRecipes;
import com.melonstudios.createlegacy.tileentity.TileEntityHandCrank;
import com.melonstudios.createlegacy.tileentity.TileEntitySaw;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "weftsawfixture", version = "0.0.1", serverSideOnly = true, dependencies = "required-after:questweft_create")
@Mod.EventBusSubscriber(modid = "weftsawfixture")
public final class SawTrial {
    private static final BlockPos SAW = new BlockPos(9,81,9), LINE = new BlockPos(4,80,4);
    private static FakePlayer player;
    private static boolean cancel, interacting, finished;
    private static int ticks, spawns, units;
    private static final short TEAM = 41, RIVAL = 42;
    private static final int TASK = 0x771003;
    private static Quest goal(Chapter chapter, int index, String type, int count, Quest prerequisite) {
        Quest quest = new Quest(chapter);
        quest.id = TASK + 100 + index;
        if (prerequisite != null) quest.dependencies.add(prerequisite);
        chapter.quests.add(quest);
        Task task = TaskType.createTask(quest, type);
        task.id = TASK + index;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("count", count);
        task.readData(tag);
        quest.tasks.add(task);
        return quest;
    }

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

        file.chapters.add(chapter);
        Quest first = goal(chapter, 0, "questweft_create:cutting", 1, null);
        goal(chapter, 1, "questweft_create:cutting", 100, first);
        goal(chapter, 2, "questweft_create:cutting", 100, null);
        Quest produced = goal(chapter, 3, "questweft:item_production", 1, null);
        goal(chapter, 4, "questweft_create:cutting", 100, produced);
        goal(chapter, 5, "questweft:item_production", 100, null);
        file.refreshIDMap();
        for (short id : new short[]{TEAM, RIVAL}) {
            Universe u = Universe.get();
            ForgeTeam team = new ForgeTeam(u, id, "factory" + id, TeamType.SERVER);
            u.addTeam(team);
            team.markDirty();
            for (Quest q : chapter.quests) for (Task t : q.tasks) file.getData(id).createTaskData(t);
        }

        world.setBlockState(SAW, ModBlocks.SAW.getDefaultState());
        check(Bindings.of(server).bind(TEAM, world.getTileEntity(SAW), true), "link");
        java.util.UUID uuid = java.util.UUID.nameUUIDFromBytes("OfflinePlayer:WeftSaw".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        player = new FakePlayer(world, new com.mojang.authlib.GameProfile(uuid, "WeftSaw"));
        ItemStack sample = SawingRecipes.getRecipesMap().keySet().stream()
                .filter(s -> !s.isEmpty() && SawingRecipes.hasResult(s) && s.getMetadata() < 32767)
                .min(java.util.Comparator.comparing(s -> s.getItem().getRegistryName().toString() + "@" + s.getMetadata()))
                .orElseThrow(AssertionError::new).copy();
        sample.setCount(3);
        player.setHeldItem(EnumHand.MAIN_HAND, sample);
        System.out.println("PARITY saw input=" + sample);
        world.setBlockState(LINE, ModBlocks.PRESS.getDefaultState()
                .withProperty(BlockPress.AXIS, EnumFacing.Axis.X));
        world.setBlockState(LINE.west(), ModBlocks.HAND_CRANK.getDefaultState()
                .withProperty(BlockHandCrank.FACING, EnumFacing.WEST));
    }

    private static long progress(short team, int index) {
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        return file.getData(team).getTaskData(file.getTask(TASK + index)).progress;
    }


    @SubscribeEvent public static void spawn(EntityJoinWorldEvent event) {
        if (!interacting || !(event.getEntity() instanceof EntityItem)) return;
        System.out.println("PARITY spawned=" + ((EntityItem)event.getEntity()).getItem() + " cancelled=" + cancel);
        if (cancel) event.setCanceled(true);
        else { spawns++; units += ((EntityItem)event.getEntity()).getItem().getCount(); }
    }

    private static void cut(WorldServer world, int held, int committed, boolean reject) {
        TileEntitySaw saw = (TileEntitySaw)world.getTileEntity(SAW);
        cancel = reject;
        interacting = true;
        try {
            ModBlocks.SAW.onBlockActivated(world, SAW, world.getBlockState(SAW), player,
                    EnumHand.MAIN_HAND, EnumFacing.UP, 0.5f, 1f, 0.5f);
        } finally { interacting = false; }
        System.out.println("PARITY saw tick=" + ticks + " rpm=" + saw.speed() + " held=" + player.getHeldItemMainhand().getCount()
                + " accepted=" + spawns + " first=" + progress(TEAM, 0) + " dependent=" + progress(TEAM, 1)
                + " open=" + progress(TEAM, 2) + " rival=" + progress(RIVAL, 2)
                + " spawnedUnits=" + units + " produced=" + progress(TEAM, 5)
                + " gatedByUnits=" + progress(TEAM, 4));
        check(player.getHeldItemMainhand().getCount() == held && spawns == committed, "saw commit");
        check(progress(TEAM, 0) == Math.min(1, committed) && progress(TEAM, 1) == Math.max(0, committed - 1)
                && progress(TEAM, 2) == committed, "credit");
        check(progress(TEAM, 3) == Math.min(1, units) && progress(TEAM, 4) == Math.max(0, committed - 1)
                && progress(TEAM, 5) == units, "production lock and units");
        for (int i = 0; i < 6; i++) check(progress(RIVAL, i) == 0, "rival");
    }

    private static long metric(WorldServer world, String id) throws Exception {
        Task task = TaskType.createTask(ServerQuestFile.INSTANCE.getTask(TASK).quest, "questweft_create:" + id);
        java.lang.reflect.Field field = MeasurementTask.class.getDeclaredField("probe");
        field.setAccessible(true);
        return ((dev.nstut.questweft.api.Metrics.Probe)field.get(task)).read(world.getTileEntity(LINE), "");
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) throws Exception {
        if (finished || event.phase != TickEvent.Phase.END || !new java.io.File("saw-test").exists()) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!server.isDedicatedServer() || server.isServerInOnlineMode()) return;
        WorldServer world = server.getWorld(0);
        if (++ticks == 1) { world.getChunk(SAW); setup(server, world); }
        if (ticks % 5 == 1) ((TileEntityHandCrank)world.getTileEntity(LINE.west())).resetTimer();
        long overload = metric(world, "overstressed");
        if (ticks == 10) {
            cut(world, 3, 0, false);
            world.setBlockState(SAW.down(), ModBlocks.CREATIVE_MOTOR.getDefaultState()
                    .withProperty(BlockCreativeMotor.FACING, EnumFacing.UP));
        }
        if (ticks == 30) cut(world, 2, 0, true);
        if (ticks == 31) cut(world, 1, 1, false);
        if (ticks == 32) cut(world, 0, 2, false);
        if (ticks == 40 || ticks == 80 || ticks == 120) {
            long capacity = metric(world, "capacity"), stress = metric(world, "stress"), rpm = metric(world, "rpm");
            System.out.println("PARITY line tick=" + ticks + " capacity=" + capacity + " stress=" + stress
                    + " rpm=" + rpm + " overloaded=" + overload + " members=" + metric(world, "members"));
            boolean high = ticks == 80;
            check(capacity == 256 && stress == (high ? 512 : 256) && rpm == (high ? 0 : 16)
                    && overload == (high ? 1 : 0), "network");
            if (ticks == 40) world.setBlockState(LINE.east(), ModBlocks.PRESS.getDefaultState()
                    .withProperty(BlockPress.AXIS, EnumFacing.Axis.X));
            if (ticks == 80) world.setBlockToAir(LINE.east());
            if (ticks == 120) {
                System.out.println("PARITY PASS");
                finished = true;
                server.initiateShutdown();
            }
        }
    }
}

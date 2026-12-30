package dev.nstut.questweft;

import com.feed_the_beast.ftbquests.quest.Chapter;
import com.feed_the_beast.ftbquests.quest.Quest;
import com.feed_the_beast.ftbquests.quest.QuestData;
import com.feed_the_beast.ftbquests.quest.ServerQuestFile;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.melonstudios.createlegacy.block.ModBlocks;
import com.melonstudios.createlegacy.block.kinetic.BlockHandCrank;
import com.melonstudios.createlegacy.tileentity.TileEntityHandCrank;
import com.melonstudios.createlegacy.tileentity.TileEntityMillstone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Test-only, opt-in integrated client. Exercise the legacy crank and actual millstone ticks. */
@Mod.EventBusSubscriber(modid = "questweft_create", value = Side.CLIENT)
public final class LegacyCreateFixture {
    private static int clientTicks, ticks;
    private static volatile String world;
    private static volatile boolean done;
    private static Task task;
    private static QuestData data;
    private static BlockPos millPos;

    @SubscribeEvent public static void client(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("questweft.createLegacyTest") || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (done) {
            mc.shutdown();
            return;
        }
        if (!(mc.currentScreen instanceof GuiMainMenu) || ++clientTicks != 60) return;
        mc.gameSettings.pauseOnLostFocus = false;
        mc.gameSettings.renderDistanceChunks = 3;
        world = "questweft-mill-" + java.util.UUID.randomUUID();
        mc.launchIntegratedServer(world, world, new WorldSettings(42L, GameType.SURVIVAL, false, false, WorldType.FLAT));
    }

    @SubscribeEvent public static void server(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || world == null) return;
        MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || !world.equals(server.getFolderName()) || server.getPlayerList().getPlayers().isEmpty()) return;
        EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
        if (++ticks < 40 || ticks > 160) return;
        if (ticks == 40) {
            player.world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
            ServerQuestFile file = ServerQuestFile.INSTANCE;
            data = file.getData(player);
            Chapter chapter = new Chapter(file);
            chapter.id = 0x65120001;
            Quest quest = new Quest(chapter);
            quest.id = 0x65120002;
            task = TaskType.createTask(quest, "questweft_create:milling");
            task.id = 0x65120003;
            NBTTagCompound settings = new NBTTagCompound();
            settings.setString("input", "minecraft:wool");
            settings.setLong("count", 4L);
            task.readData(settings);
            file.chapters.add(chapter);
            chapter.quests.add(quest);
            quest.tasks.add(task);
            file.refreshIDMap();
            data.createTaskData(task);
            millPos = player.getPosition().up(4);
            player.world.setBlockState(millPos, ModBlocks.MILLSTONE.getDefaultState());
            player.world.setBlockState(millPos.down(), ModBlocks.HAND_CRANK.getDefaultState()
                    .withProperty(BlockHandCrank.FACING, EnumFacing.DOWN));
            TileEntityMillstone mill = (TileEntityMillstone) player.world.getTileEntity(millPos);
            if (!Bindings.of(server).bind(data.getTeamUID(), mill, true)) throw new AssertionError("Mill binding");
            mill.setInventorySlotContents(0, new ItemStack(Blocks.WOOL));
        }
        TileEntityMillstone mill = (TileEntityMillstone) player.world.getTileEntity(millPos);
        if (ticks == 55 && (mill.speed() != 0 || data.getTaskData(task).progress != 0))
            throw new AssertionError("Idle mill counted");
        if (ticks >= 55 && ticks < 110 && ticks % 5 == 0)
            ((TileEntityHandCrank) player.world.getTileEntity(millPos.down())).resetTimer();
        if (ticks == 65 && Math.abs(mill.speed()) != 16) throw new AssertionError("Expected 16 RPM, got " + mill.speed());
        if (ticks == 110) {
            if (!mill.getStackInSlot(0).isEmpty() || mill.getStackInSlot(1).getItem() != Items.STRING
                    || mill.getStackInSlot(1).getCount() != 2 || data.getTaskData(task).progress != 1)
                throw new AssertionError("Expected two string and one operation, got " + mill.getStackInSlot(1)
                        + " and " + data.getTaskData(task).progress);
            player.world.setBlockToAir(millPos.down());
        }
        if (ticks == 135) {
            if (mill.speed() != 0 || data.getTaskData(task).progress != 1) throw new AssertionError("Stale credit after removal");
            Bindings.of(server).unbind(data.getTeamUID());
            System.out.println("QUESTWEFT_CREATE_LEGACY_OK idle, 16 RPM crank, two string, one operation and stopped mill");
            done = true;
        }
    }
}

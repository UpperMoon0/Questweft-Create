package dev.nstut.questweft;

import com.feed_the_beast.ftblib.lib.data.*;
import com.feed_the_beast.ftbquests.quest.*;
import com.feed_the_beast.ftbquests.quest.task.Task;
import com.feed_the_beast.ftbquests.quest.task.TaskType;
import com.melonstudios.createlegacy.block.ModBlocks;
import com.melonstudios.createlegacy.block.kinetic.*;
import com.melonstudios.createlegacy.recipe.PressingRecipes;
import com.melonstudios.createlegacy.tileentity.*;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Native machine ticks in a disposable Forge 2864 world. No simulated production callbacks. */
@Mod(modid = "weftdrivefixture", version = "0.0.1", serverSideOnly = true, dependencies = "required-after:questweft_create")
@Mod.EventBusSubscriber(modid = "weftdrivefixture")
public final class DriveTrial {
    static final BlockPos SHAFT = new BlockPos(6, 81, 5), ROTOR = new BlockPos(10, 81, 7);
    static final BlockPos PRESS = new BlockPos(5, 82, 9), GROUND = new BlockPos(5, 82, 12);
    static final BlockPos FAN = new BlockPos(10, 81, 11), WASH = new BlockPos(9, 81, 3);
    static final short OWNER = 41, OTHER = 42;
    static final int BASE = 0x778100;
    static final String KEY = "questweft_create:";
    static final java.util.Map<String, Metrics.Probe> probes = new java.util.HashMap<>();
    static int tick, failures;
    static FakePlayer player;
    static WorldServer world;
    static ServerQuestFile file;
    static Chapter chapter;
    static ItemStack blank, plate;

    static void require(boolean condition, String what) {
        if (!condition) {
            ++failures;
            System.out.println("DRIVE FAIL " + what);
        }
    }

    static void task(int n, String type, String in, String out) {
        Quest q = new Quest(chapter);
        q.id = BASE + 100 + n;
        chapter.quests.add(q);
        Task t = TaskType.createTask(q, type.contains(":") ? type : KEY + type);
        t.id = BASE + n;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("scope", "LINKED");
        tag.setString("input", in);
        tag.setString("output", out);
        tag.setLong("count", 100);
        t.readData(tag);
        q.tasks.add(t);
    }

    static long credit(short team, int n) {
        return file.getData(team).getTaskData(file.getTask(BASE + n)).progress;
    }

    static long read(BlockPos pos, String name) {
        return probes.get(name).read(world.getTileEntity(pos), "");
    }

    static void motor(BlockPos pos) {
        world.setBlockState(pos.west(), ModBlocks.CREATIVE_MOTOR.getDefaultState()
                .withProperty(BlockCreativeMotor.FACING, EnumFacing.EAST));
    }

    static void shaft(BlockPos pos) {
        world.setBlockState(pos, ModBlocks.SHAFT_ENCASED.getDefaultState()
                .withProperty(BlockEncasedShaft.AXIS, EnumFacing.Axis.X));
    }

    static void press(BlockPos pos) {
        world.setBlockState(pos, ModBlocks.PRESS.getDefaultState().withProperty(BlockPress.AXIS, EnumFacing.Axis.X));
        motor(pos);
    }

    static TileEntityDepot depot(BlockPos pos) { return (TileEntityDepot)world.getTileEntity(pos); }

    static void setup(MinecraftServer server) throws Exception {
        world = server.getWorld(0);
        world.getChunk(SHAFT);
        file = ServerQuestFile.INSTANCE;
        chapter = new Chapter(file);
        chapter.id = BASE - 1;
        file.chapters.add(chapter);
        java.util.UUID id = java.util.UUID.nameUUIDFromBytes("OfflinePlayer:WeftDrive".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        player = new FakePlayer(world, new com.mojang.authlib.GameProfile(id, "WeftDrive"));
        blank = PressingRecipes.getRecipesMap().keySet().stream()
                .filter(s -> !s.isEmpty() && PressingRecipes.hasResult(s) && s.getMetadata() < 32767)
                .min(java.util.Comparator.comparing(s -> s.getItem().getRegistryName().toString() + "@" + s.getMetadata()))
                .orElseThrow(AssertionError::new).copy();
        blank.setCount(1);
        plate = PressingRecipes.getResult(blank).copy();
        String in = blank.getItem().getRegistryName().toString(), out = plate.getItem().getRegistryName().toString();
        System.out.println("DRIVE pressing " + in + " -> " + out);
        for (int i = 0; i < 3; ++i) {
            String type = new String[]{"depot_pressing", "world_pressing", "cooking"}[i];
            task(i, type, i == 2 ? "minecraft:iron_ore" : in, i == 2 ? "minecraft:iron_ingot" : out);
            task(i + 3, type, "", "minecraft:bedrock");
            task(i + 6, type, "minecraft:bedrock", "");
            task(i + 9, type, "", "");
        }
        task(12, "questweft:item_production", in, out);
        task(13, "questweft:item_production", "minecraft:iron_ore", "minecraft:iron_ingot");
        task(14, "washing", "minecraft:stained_glass", "minecraft:glass");
        task(15, "questweft:item_production", "minecraft:stained_glass", "minecraft:glass");
        task(16, "questweft:item_production", "", "");
        task(17, "questweft:item_production", "minecraft:bedrock", "");
        task(18, "questweft:item_production", "minecraft:sand", "minecraft:gold_nugget");
        task(19, "questweft:item_production", "minecraft:sand", "minecraft:deadbush");
        task(20, "washing", "minecraft:sand", "");
        file.refreshIDMap();
        for (short team : new short[]{OWNER, OTHER}) {
            Universe u = Universe.get();
            u.addTeam(new ForgeTeam(u, team, "drive" + team, TeamType.SERVER));
            for (Quest q : chapter.quests) for (Task t : q.tasks) file.getData(team).createTaskData(t);
        }
        java.lang.reflect.Field probe = MeasurementTask.class.getDeclaredField("probe");
        probe.setAccessible(true);
        for (String name : new String[]{"members", "positive_rpm", "negative_rpm", "rpm", "bearing", "press_motion"})
            probes.put(name, (Metrics.Probe)probe.get(TaskType.createTask(file.getTask(BASE).quest, KEY + name)));
        shaft(SHAFT.west()); shaft(SHAFT); shaft(SHAFT.east()); motor(SHAFT.west());
        world.setBlockState(ROTOR, ModBlocks.BEARING.getDefaultState().withProperty(AbstractBlockBearing.FACING, EnumFacing.EAST));
        world.setBlockState(ROTOR.east(), Blocks.STONE.getDefaultState());
        motor(ROTOR);
        press(PRESS); press(GROUND);
        world.setBlockState(PRESS.down(2), ModBlocks.DEPOT.getDefaultState());
        depot(PRESS.down(2)).setStack(blank.copy());
        depot(PRESS.down(2)).setOutput(new ItemStack(Blocks.BEDROCK, 64));
        world.setBlockState(GROUND.down(2), Blocks.STONE.getDefaultState());
        world.setBlockState(FAN, ModBlocks.FAN.getDefaultState().withProperty(BlockFan.FACING, EnumFacing.EAST));
        motor(FAN);
        for (BlockPos p : new BlockPos[]{FAN.east().north(), FAN.east().south(), FAN.east().down()})
            world.setBlockState(p, Blocks.STONE.getDefaultState());
        world.setBlockState(FAN.east(2).down(), ModBlocks.DEPOT.getDefaultState());
        depot(FAN.east(2).down()).setStack(new ItemStack(Blocks.IRON_ORE, 3));
        depot(FAN.east(2).down()).setOutput(new ItemStack(Blocks.BEDROCK, 64));
        world.setBlockState(FAN.east(), Blocks.LAVA.getDefaultState());
        world.setBlockState(WASH, ModBlocks.FAN.getDefaultState().withProperty(BlockFan.FACING, EnumFacing.EAST));
        motor(WASH);
        for (BlockPos p : new BlockPos[]{WASH.east().north(), WASH.east().south(), WASH.east().down()})
            world.setBlockState(p, Blocks.STONE.getDefaultState());
        world.setBlockState(WASH.east(2).down(), ModBlocks.DEPOT.getDefaultState());
        depot(WASH.east(2).down()).setStack(new ItemStack(Blocks.STAINED_GLASS, 2));
        depot(WASH.east(2).down()).setOutput(new ItemStack(Blocks.BEDROCK, 64));
        world.setBlockState(WASH.east(), Blocks.WATER.getDefaultState());
        for (BlockPos p : new BlockPos[]{PRESS, GROUND, FAN, WASH})
            require(Bindings.of(server).bind(OWNER, world.getTileEntity(p), false), "bind " + p);
    }

    static void click(BlockPos pos) {
        require(world.getBlockState(pos).getBlock().onBlockActivated(world, pos, world.getBlockState(pos),
                player, EnumHand.MAIN_HAND, EnumFacing.WEST, 0.5f, 0.5f, 0.5f), "activation " + pos);
    }

    static void inspect() {
        long members = read(SHAFT.east(), "members");
        if (tick % 40 != 0) return;
        TileEntityDepot pressed = depot(PRESS.down(2)), cooked = depot(FAN.east(2).down());
        long positive = read(SHAFT.east(), "positive_rpm"), negative = read(SHAFT.east(), "negative_rpm");
        long bearing = read(ROTOR, "bearing");
        System.out.println("DRIVE tick=" + tick + " shaftMembers=" + members + " pos=" + positive + " neg=" + negative
                + " bearing=" + bearing + " bearingRPM=" + read(ROTOR, "rpm") + " pressRPM=" + read(PRESS, "rpm")
                + " fanRPM=" + read(FAN, "rpm") + " depot=" + pressed.getStack() + "/" + pressed.getOutput()
                + " fan=" + cooked.getStack() + "/" + cooked.getOutput()
                + " credits=" + credit(OWNER, 0) + "," + credit(OWNER, 1) + "," + credit(OWNER, 2));
        if (tick == 40) {
            require(positive == 64 && negative == 0 && members == 4 && bearing == 0, "forward");
            click(ROTOR);
            player.setSneaking(true);
            for (int i = 0; i < 8; i++) click(SHAFT.west(2));
            player.setSneaking(false);
        }
        if (tick == 80) {
            require(positive == 0 && negative == 64 && members == 4, "reverse");
            TileEntityBearing rotor = (TileEntityBearing)world.getTileEntity(ROTOR);
            System.out.println("DRIVE bearing assembled=" + rotor.isAssembled() + " structure=" + rotor.getStructure()
                    + " contraption=" + rotor.getContraption() + " front=" + world.getBlockState(ROTOR.east()));
            // FLd6AfVl's empty-hand action toggles ACTIVE but never attaches a structure.
            require(bearing == 0 && !rotor.isAssembled() && rotor.getContraption() == null
                    && world.getBlockState(ROTOR.east()).getBlock() == Blocks.STONE, "bare bearing false positive");
            world.setBlockToAir(SHAFT);
            click(ROTOR);
            require(pressed.getStack().getCount() == 1 && cooked.getStack().getCount() == 3, "buffered inputs");
            for (int i = 0; i < 21; i++) require(credit(OWNER, i) == 0, "buffered progress " + i);
            pressed.setOutput(ItemStack.EMPTY);
            cooked.setOutput(ItemStack.EMPTY);
            depot(WASH.east(2).down()).setOutput(ItemStack.EMPTY);
            EntityItem drop = new EntityItem(world, GROUND.getX() + .5, GROUND.getY() - .95, GROUND.getZ() + .5, blank.copy());
            drop.motionX = drop.motionY = drop.motionZ = 0;
            require(world.spawnEntity(drop), "drop");
        }
        if (tick == 120) {
            require(positive == 0 && negative == 0 && members == -1 && bearing == 0, "split");
            shaft(SHAFT);
        }
        if (tick == 160) {
            require(positive == 0 && negative == 64 && members == 4, "merged");
            require(credit(OWNER, 12) == 2 && pressed.getOutput().getCount() == 1, "two new press stacks");
            pressed.setStack(blank.copy());
        }
        if (tick == 240) {
            TileEntityDepot washed = depot(WASH.east(2).down());
            System.out.println("DRIVE washed=" + washed.getOutput() + " cooked=" + cooked.getOutput()
                    + " pressed=" + pressed.getOutput());
            require(pressed.getOutput().getCount() == 2 && washed.getOutput().getCount() == 2, "growth and wash");
            int[] expected = {2, 1, 1, 0, 0, 0, 0, 0, 0, 2, 1, 1, 3, 3, 1, 2, 8, 0};
            for (int i = 0; i < expected.length; ++i) {
                long actual = credit(OWNER, i), rival = credit(OTHER, i);
                System.out.println("DRIVE task=" + i + " owner=" + actual + " rival=" + rival);
                require(actual == expected[i] && rival == 0, "filter " + i);
            }
            require(pressed.getStack().isEmpty() && pressed.getOutput().isItemEqual(plate), "press output");
            require(cooked.getStack().isEmpty() && cooked.getOutput().getCount() == 3, "fan output");
            // RecipeInit uses two independent rolls for red sand. Observe both actual slots.
            washed.setOutput(ItemStack.EMPTY);
            washed.setOutput2(ItemStack.EMPTY);
            washed.setStack(new ItemStack(Blocks.SAND, 32, 1));
        }
        if (tick == 480) {
            TileEntityDepot washed = depot(WASH.east(2).down());
            int gold = washed.getOutput().getCount(), bush = washed.getOutput2().getCount();
            System.out.println("DRIVE random wash inputsLeft=" + washed.getStack().getCount()
                    + " slots=" + washed.getOutput() + "," + washed.getOutput2()
                    + " gold=" + credit(OWNER, 18) + " bush=" + credit(OWNER, 19)
                    + " units=" + credit(OWNER, 16) + " operations=" + credit(OWNER, 20));
            require(washed.getStack().isEmpty(), "red sand was not consumed");
            require(credit(OWNER, 18) == gold && credit(OWNER, 19) == bush, "random outputs");
            require(credit(OWNER, 16) == 8 + gold + bush, "random total");
            require(credit(OWNER, 20) == (gold + bush > 0 ? 1 : 0), "random operation");
            for (int i = 0; i < 21; ++i) require(credit(OTHER, i) == 0, "rival " + i);
            if (failures != 0) throw new AssertionError("DRIVE failures=" + failures);
            System.out.println("PARITY PASS drive");
            FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }

    @SubscribeEvent public static void run(TickEvent.ServerTickEvent event) throws Exception {
        if (event.phase != TickEvent.Phase.END || !new java.io.File("saw-test").isFile()) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (!server.isDedicatedServer() || server.isServerInOnlineMode()) return;
        if (++tick == 1) setup(server);
        world.resetUpdateEntityTick(); // Keep vanilla ticking past 300 ticks with no real player online.
        inspect();
    }
}

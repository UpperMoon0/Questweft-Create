package dev.nstut.questweft;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.contraptions.components.saw.SawTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.filtering.FilteringBehaviour;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import dev.nstut.questweft.api.EditorRules;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import java.util.UUID;

/** Test-only integrated world. Let the actual saw inventory advance once per server tick. */
@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class LegacySawFixture {
    private static volatile boolean started;
    private static volatile boolean done;
    private static int clientTicks, ticks;
    private static TeamData owner, other;
    private static Task task;
    private static BlockPos motor;
    private static SawTileEntity saw;
    private static float paused;
    private static boolean produced;

    @SubscribeEvent public static void client(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (done) {
            mc.stop();
            return;
        }
        if (!started && mc.screen instanceof MainMenuScreen && ++clientTicks > 40) {
            started = true;
            net.minecraft.util.registry.DynamicRegistries.Impl regs = net.minecraft.util.registry.DynamicRegistries.builtin();
            java.util.Properties props = new java.util.Properties();
            props.setProperty("level-type", "flat");
            props.setProperty("generate-structures", "false");
            mc.createLevel("questweft-create-" + System.currentTimeMillis(),
                    new WorldSettings("Factory", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                            new GameRules(), net.minecraft.util.datafix.codec.DatapackCodec.DEFAULT),
                    regs, net.minecraft.world.gen.settings.DimensionGeneratorSettings.create(regs, props));
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void connect(ServerWorld level) {
        level.setBlockAndUpdate(motor.east(), AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
    }

    @SubscribeEvent public static void server(TickEvent.WorldTickEvent e) {
        if (!started || done || !(e.world instanceof ServerWorld) || e.phase != TickEvent.Phase.END
                || e.world.dimension() != World.OVERWORLD || e.world.players().isEmpty()) return;
        ServerWorld level = (ServerWorld) e.world;
        if (++ticks == 1) {
            ServerQuestFile file = ServerQuestFile.INSTANCE;
            owner = file.getData(new UUID(16, 1));
            other = file.getData(new UUID(16, 2));
            Chapter chapter = new Chapter(file, file.defaultChapterGroup);
            chapter.id = file.newID();
            chapter.onCreated();
            Quest quest = new Quest(chapter);
            quest.id = file.newID();
            quest.onCreated();
            task = TaskType.createTask(quest, "questweft_create:cutting");
            task.id = file.newID();
            CompoundNBT config = new CompoundNBT();
            config.putLong("count", 3);
            config.putString("output", "create:shaft");
            config.putString("recipe", "create:cutting/andesite_alloy");
            task.readData(config);
            task.onCreated();
            file.refreshIDMap();
            motor = level.players().get(0).blockPosition().above(18);
            level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
            connect(level);
            level.setBlockAndUpdate(motor.east(2), AllBlocks.MECHANICAL_SAW.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP)
                    .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
            saw = (SawTileEntity) level.getBlockEntity(motor.east(2));
            check(Bindings.of(level.getServer()).bind(owner.uuid, saw), "Failed to bind saw");
        }
        if (ticks == 10) {
            check(EditorRules.isFlag(new ResourceLocation("questweft_create:turning"))
                    && !EditorRules.isFlag(new ResourceLocation("questweft_create:rpm")), "Boolean target constraints");
            EditorRules.Rule rpm = EditorRules.forMetric(new ResourceLocation("questweft_create:rpm"));
            check(rpm.problem("create:mechanical_saw").isEmpty() && rpm.problem("create:shaft").isEmpty()
                    && rpm.problem("minecraft:stone").equals("questweft.editor.kinetic"), "Kinetic target filter");
            check(Metrics.identity(new ResourceLocation("questweft_create:members"), saw) != null, "Missing saw network");
            check(saw.getSpeed() == 16, "Expected 16 RPM but measured " + saw.getSpeed());
            saw.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(AllBlocks.SHAFT.get()));
            check(saw.inventory.insertItem(0, new ItemStack(AllItems.ANDESITE_ALLOY.get()), false).isEmpty(), "Input rejected");
            check(saw.inventory.recipeDuration == 200, "Unexpected recipe duration " + saw.inventory.recipeDuration);
            System.out.println("Questweft placed 16 RPM saw and started native 200 tick recipe");
        }
        if (ticks == 30) {
            check(saw.inventory.remainingTime < 200 && saw.inventory.remainingTime > 160, "Saw timer did not advance");
            level.removeBlock(motor.east(), false);
        }
        if (ticks == 40) paused = saw.inventory.remainingTime;
        if (ticks == 60) {
            check(saw.getSpeed() == 0 && paused == saw.inventory.remainingTime && owner.getProgress(task) == 0, "Idle credit");
            Metrics.Result<Object> stopped = Metrics.inspect(() ->
                    Metrics.identity(new ResourceLocation("questweft_create:members"), saw));
            check(stopped.value() == null && stopped.reason() == Metrics.Failure.NETWORK, "Missing disconnect reason");
            connect(level);
            System.out.println("Questweft reconnected idle saw with " + paused + " work remaining");
        }
        if (ticks == 80) {
            Metrics.Result<Object> reconnected = Metrics.inspect(() ->
                    Metrics.identity(new ResourceLocation("questweft_create:members"), saw));
            check(reconnected.value() != null && reconnected.reason() == Metrics.Failure.UNKNOWN, "Stale disconnect reason");
        }
        ItemStack result = saw.inventory.getStackInSlot(1);
        if (result.getItem() == AllBlocks.SHAFT.get().asItem() && result.getCount() == 6) produced = true;
        if (ticks == 300) {
            check(produced && owner.getProgress(task) == 1 && other.getProgress(task) == 0,
                    "Six shafts, one owner credit expected. Produced=" + produced + ", progress=" + owner.getProgress(task));
            System.out.println("QUESTWEFT_CREATE_16_OK saw interrupted, resumed, six shafts and one owner credit");
            done = true;
        }
    }
}

package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.create.mixin.KineticSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("questweft_create")
@PrefixGameTestTemplate(false)
public final class MillstoneGameTest {
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void millWheatThenDisconnect(GameTestHelper helper) {
        if (!TaskTypes.TYPES.containsKey(ResourceLocation.parse(RecipeCompletions.MILL))) {
            helper.fail("FTB Quests did not register milling");
        }
        BlockPos motor = helper.absolutePos(new BlockPos(1, 1, 1));
        var level = helper.getLevel();
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(motor.above(), AllBlocks.MILLSTONE.getDefaultState(), 3);
        var mill = (MillstoneBlockEntity) level.getBlockEntity(motor.above());
        mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
        helper.runAtTickTime(210, () -> {
            var network = (KineticSnapshot) mill;
            if (!mill.hasNetwork() || Units.whole(Math.abs(mill.getSpeed())) != 16
                    || network.questweft$capacity() <= 0 || network.questweft$stress() <= 0
                    || network.questweft$size() < 2) helper.fail("Invalid powered mill snapshot");
            if (!mill.inputInv.getStackInSlot(0).isEmpty()
                    || !mill.outputInv.getStackInSlot(0).is(AllItems.WHEAT_FLOUR.get())) {
                helper.fail("The powered mill did not consume wheat and produce flour");
            }
            var source = level.getBlockEntity(motor);
            for (String name : new String[]{"capacity", "stress", "spare_capacity", "utilization", "members", "overstressed"}) {
                var metric = ResourceLocation.parse("questweft_create:" + name);
                var scope = Metrics.identity(metric, mill);
                if (scope == null || scope != Metrics.identity(metric, source)) {
                    helper.fail("Network identity differs between motor and mill for " + name);
                }
            }
            var rpm = ResourceLocation.parse("questweft_create:rpm");
            if (Metrics.identity(rpm, mill) == Metrics.identity(rpm, source)) {
                helper.fail("Local shaft speeds must remain independent");
            }
            level.removeBlock(motor, false);
        });
        helper.runAtTickTime(235, () -> {
            if (mill.getSpeed() != 0) helper.fail("The disconnected mill was still turning");
            if (Metrics.identity(ResourceLocation.parse("questweft_create:capacity"), mill) != null) {
                helper.fail("The disconnected mill retained a live network identity");
            }
            helper.succeed();
        });
    }
}

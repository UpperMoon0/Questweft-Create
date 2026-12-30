package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.task.TaskTypes;
import dev.nstut.questweft.api.EditorRules;
import dev.nstut.questweft.api.Metrics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.fml.ModList;

final class OptionalChecks {
    private static Metrics.Probe probe(Quest quest, ResourceLocation key) {
        try {
            var task = TaskTypes.TYPES.get(key).createTask(51919, quest);
            var field = task.getClass().getDeclaredField("probe");
            field.setAccessible(true);
            return (Metrics.Probe) field.get(task);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    static void install(GameTestHelper helper, Quest quest) {
        var tier = ResourceLocation.parse("questweft_create:tier_rpm");
        var crank = ResourceLocation.parse("questweft_create:crank_workers");
        boolean tiers = ModList.get().isLoaded("createtiers");
        boolean horses = ModList.get().isLoaded("createhorsepower");
        helper.assertTrue(tiers == TaskTypes.TYPES.containsKey(tier) && horses == TaskTypes.TYPES.containsKey(crank),
                "Optional objective registered without provider or missing");
        System.out.println("Questweft optional registrations tiers=" + tiers + " horse power=" + horses);
        if (tiers) {
            // The released library registers no materials without an add-on. Use its own
            // disposable GameTest tier on a real shaft rather than assuming native tier blocks.
            var shaft = AllBlocks.SHAFT.get();
            var pos = new BlockPos(1, 3, 2);
            helper.setBlock(pos.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST));
            helper.setBlock(pos, shaft.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            try {
                var fixture = Class.forName("com.createtiers.gametest.GameTestSupport")
                        .getDeclaredMethod("ensureAttachmentTier");
                fixture.setAccessible(true);
                var material = fixture.invoke(null);
                Class.forName("com.createtiers.api.IAttachedTierBlockEntity")
                        .getMethod("setAttachedTier", Class.forName("com.createtiers.api.Tier"))
                        .invoke(helper.getBlockEntity(pos), material);
            } catch (ReflectiveOperationException failure) {
                throw new AssertionError("Could not attach upstream GameTest tier", failure);
            }
            helper.runAtTickTime(30, () -> {
                var target = helper.getBlockEntity(pos);
                var metric = probe(quest, tier);
                var matches = EditorRules.choicesFor(tier).stream().filter(id -> metric.read(target, id) == 16).toList();
                helper.assertTrue(matches.size() == 1 && metric.read(target, "minecraft:stone") < 0,
                        "Expected one moving tier " + matches);
                System.out.println("Questweft moving tier " + matches + " at 16 RPM");
            });
        }
        if (horses) {
            var pos = new BlockPos(2, 1, 2);
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createhorsepower:horse_crank"));
            helper.setBlock(pos, block);
            helper.runAtTickTime(30, () -> {
                var target = helper.getBlockEntity(pos);
                helper.assertTrue(probe(quest, crank).read(target, "") <= 0, "Empty crank counted a worker");
                System.out.println("Questweft empty horse crank grants no worker credit");
            });
        }
    }
}

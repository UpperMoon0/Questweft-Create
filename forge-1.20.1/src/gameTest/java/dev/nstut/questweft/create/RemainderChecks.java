package dev.nstut.questweft.create;

import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.apache.commons.lang3.tuple.Pair;

/** Run Create's real handlers with a test belt and a fan at its final processing tick. */
final class RemainderChecks {
    private static TransportedItemStackHandlerBehaviour handler(SmartBlockEntity source, TransportedItemStack item,
                                                               List<ItemStack> results) {
        return new TransportedItemStackHandlerBehaviour(source, (distance, process) -> {
            var converted = process.apply(item);
            if (!converted.doesNothing())
                for (var stack : converted.getOutputs()) results.add(stack.stack.copy());
        });
    }

    static void run(GameTestHelper test, DeployerBlockEntity deployer, EncasedFanBlockEntity fan, boolean hit) {
        var input = new ItemStack(hit ? Items.WATER_BUCKET : Items.MILK_BUCKET);
        var deployment = new TransportedItemStack(input.copy());
        var wash = new TransportedItemStack(input.copy());
        var deployed = new ArrayList<ItemStack>();
        var washed = new ArrayList<ItemStack>();
        var id = ResourceLocation.parse("questweft_create:deploying_" + (hit ? "hit" : "miss"));
        var recipe = test.getLevel().getRecipeManager().byKey(id).orElseThrow();
        deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
        BeltDeployerCallbacks.activate(deployment, handler(deployer, deployment, deployed), deployer, recipe);
        wash.processedBy = AllFanProcessingTypes.SPLASHING;
        wash.processingTime = 0;
        var current = new AirCurrent(fan) {{
            affectedItemHandlers.add(Pair.of(handler(fan, wash, washed), AllFanProcessingTypes.SPLASHING));
        }};
        current.tickAffectedHandlers();
        for (var outputs : List.of(deployed, washed)) {
            test.assertTrue(outputs.stream().filter(s -> s.is(Items.BUCKET)).mapToInt(ItemStack::getCount).sum() == 1
                    && outputs.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum() == (hit ? 1 : 0),
                    "Unexpected deployer/fan output " + deployed + "/" + washed);
        }
    }
}

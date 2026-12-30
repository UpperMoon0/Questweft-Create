package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.create.FinishEvidence;
import java.util.function.Function;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = AirCurrent.class, remap = false)
abstract class FanCompletion {
    @Unique
    private void questweft$fan(FanProcessingType type, ItemStack input, ItemStack output) {
        AirCurrent air = (AirCurrent)(Object)this;
        if (!(air.source instanceof EncasedFanBlockEntity) || output.isEmpty()) return;
        if ((type == AllFanProcessingTypes.SPLASHING || type == AllFanProcessingTypes.HAUNTING)
                && FinishEvidence.remainder(input, output)) return;
        String id;
        if (type == AllFanProcessingTypes.SPLASHING) id = "washing";
        else if (type == AllFanProcessingTypes.SMOKING) id = "smoking";
        else if (type == AllFanProcessingTypes.BLASTING) id = "blasting";
        else if (type == AllFanProcessingTypes.HAUNTING) id = "haunting";
        else return;
        Processing.record((EncasedFanBlockEntity)air.source, "questweft_create:" + id, new Object(),
                null, input, output);
    }

    @Redirect(method = "tickAffectedEntities", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessing;applyProcessing(Lnet/minecraft/world/entity/item/ItemEntity;Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;)Z"), require = 1, allow = 1)
    private boolean questweft$ground(ItemEntity item, FanProcessingType type) {
        ItemStack input = item.getItem();
        boolean converted = FanProcessing.applyProcessing(item, type);
        if (converted && !item.isRemoved()) questweft$fan(type, input, item.getItem());
        return converted;
    }

    @Redirect(method = "tickAffectedHandlers", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/kinetics/belt/behaviour/TransportedItemStackHandlerBehaviour;handleProcessingOnAllItems(Ljava/util/function/Function;)V"),
            require = 1, allow = 1)
    private void questweft$transport(TransportedItemStackHandlerBehaviour handler,
            Function<TransportedItemStack, TransportedResult> process) {
        handler.handleProcessingOnAllItems(item -> {
            TransportedResult converted = process.apply(item);
            if (!converted.doesNothing() && !converted.getOutputs().isEmpty()
                    && !converted.didntChangeFrom(item.stack))
                questweft$fan(item.processedBy, item.stack, converted.getOutputs().get(0).stack);
            return converted;
        });
    }
}

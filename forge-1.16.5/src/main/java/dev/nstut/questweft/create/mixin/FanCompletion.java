package dev.nstut.questweft.create.mixin;

import com.simibubi.create.content.contraptions.components.fan.AirCurrent;
import com.simibubi.create.content.contraptions.components.fan.EncasedFanTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.foundation.tileEntity.behaviour.belt.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.contraptions.relays.belt.transport.TransportedItemStack;
import com.simibubi.create.content.contraptions.processing.InWorldProcessing;
import dev.nstut.questweft.api.Processing;
import java.util.function.Function;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = AirCurrent.class, remap = false)
abstract class FanCompletion {
    @Unique
    private void questweft$fan(InWorldProcessing.Type type, ItemStack input, ItemStack output) {
        AirCurrent air = (AirCurrent)(Object)this;
        if (!(air.source instanceof EncasedFanTileEntity) || output.isEmpty()) return;
        String id;
        if (type == InWorldProcessing.Type.SPLASHING) id = "washing";
        else if (type == InWorldProcessing.Type.SMOKING) id = "smoking";
        else if (type == InWorldProcessing.Type.BLASTING) id = "blasting";
        else return;
        Processing.record((EncasedFanTileEntity)air.source, "questweft_create:" + id, new Object(),
                null, input, output);
    }

    @Redirect(method = "tickAffectedEntities", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/processing/InWorldProcessing;applyProcessing(Lnet/minecraft/entity/item/ItemEntity;Lcom/simibubi/create/content/contraptions/processing/InWorldProcessing$Type;)V"), require = 1, allow = 1)
    private void questweft$ground(ItemEntity item, InWorldProcessing.Type type) {
        ItemStack input = item.getItem();
        InWorldProcessing.applyProcessing(item, type);
        if (item.isAlive() && item.getItem() != input) questweft$fan(type, input, item.getItem());
    }

    @Redirect(method = "tickAffectedHandlers", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/tileEntity/behaviour/belt/TransportedItemStackHandlerBehaviour;handleProcessingOnAllItems(Ljava/util/function/Function;)V"),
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

package dev.nstut.questweft.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.api.EditorRules;
import java.util.Optional;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.ModList;

/** Resolve optional APIs once, without loading either extension on packs that omit it. */
final class OptionalIntegrations {
    private static final System.Logger LOG = System.getLogger("questweft_create");

    static void register() {
        if (ModList.get().isLoaded("createtiers")) {
            try {
                var tierOf = Class.forName("com.createtiers.api.CreateTiersAPI")
                    .getMethod("tierOf", BlockEntity.class);
                var id = Class.forName("com.createtiers.api.TierRegistry")
                    .getMethod("getId", Class.forName("com.createtiers.api.Tier"));
                var tiers = Class.forName("com.createtiers.api.TierRegistry").getMethod("getAllTierIds");
                EditorRules.choices("questweft_create:tier_rpm", () -> {
                    try {
                        return ((java.util.Set<?>) tiers.invoke(null)).stream().map(Object::toString).toList();
                    } catch (ReflectiveOperationException error) {
                        return java.util.List.of();
                    }
                });
                Metrics.register("questweft_create:tier_rpm", "minecraft:item/diamond", (target, filter) -> {
                    if (!(target instanceof KineticBlockEntity k) || k.isRemoved()
                            || !k.hasNetwork() || k.networkDirty || filter.isBlank()) return -1;
                    try {
                        var tier = (Optional<?>) tierOf.invoke(null, k);
                        if (tier.isEmpty()) return -1;
                        Object key = id.invoke(null, tier.get());
                        return key != null && key.toString().equals(filter) ? Units.whole(Math.abs(k.getSpeed())) : -1;
                    } catch (ReflectiveOperationException e) {
                        return -1;
                    }
                });
            } catch (ReflectiveOperationException | LinkageError e) {
                LOG.log(System.Logger.Level.WARNING, "Create Tiers API unavailable", e);
            }
        }
        if (ModList.get().isLoaded("createhorsepower")) {
            try {
                var crank = Class.forName("net.steampn.createhorsepower.blocks.crank.AbstractHorseCrankBlockEntity");
                var occupied = crank.getMethod("occupied");
                Metrics.register("questweft_create:crank_workers", "minecraft:item/saddle", (target, filter) -> {
                    if (!(target instanceof KineticBlockEntity k) || !crank.isInstance(k) || k.isRemoved()
                            || !filter.isBlank() || !k.hasNetwork() || k.networkDirty) return -1;
                    if (k.getSpeed() == 0 || !k.isSource()) return 0;
                    try {
                        return (int) occupied.invoke(k);
                    } catch (ReflectiveOperationException e) {
                        return -1;
                    }
                });
            } catch (ReflectiveOperationException | LinkageError e) {
                LOG.log(System.Logger.Level.WARNING, "Create Horse Power CE API unavailable", e);
            }
        }
    }
}

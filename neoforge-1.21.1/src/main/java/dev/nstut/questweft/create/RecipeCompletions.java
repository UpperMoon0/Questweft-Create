package dev.nstut.questweft.create;

import dev.nstut.questweft.api.Processing;
import com.google.common.collect.MapMaker;
import java.util.Optional;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Create discards the recipe holder for milling and basin operations. Resolve by object identity. */
public final class RecipeCompletions {
    public static final String TRANSFER = "questweft_create:fluid_transfer";
    public static final String MILL = "questweft_create:milling";
    public static final String MIX = "questweft_create:mixing";
    public static final String COMPACT = "questweft_create:compacting";
    public static final String CRUSH = "questweft_create:crushing";
    public static final String PRESS = "questweft_create:world_pressing";

    public static final String BELT = "questweft_create:belt_pressing";
    public static final String FILL = "questweft_create:filling";
    public static final String UNPACK = "questweft_create:unpacking";

    // Cached machine recipes outlive a data reload. Weak keys compare by identity and
    // discard entries when neither the manager nor any machine retains the old recipe.
    private static final Map<Recipe<?>, Optional<ResourceLocation>> IDS = new MapMaker().weakKeys().makeMap();

    static void register() {
        Processing.registerWithoutRecipe("questweft_create:mechanical_crafting", "minecraft:item/stick");
        Processing.register("questweft_create:sequenced_assembly", "minecraft:item/clock_00");
        Processing.registerWithoutRecipe("questweft_create:washing", "minecraft:item/water_bucket");
        Processing.registerWithoutRecipe("questweft_create:blasting", "minecraft:item/blaze_powder");
        Processing.registerWithoutRecipe("questweft_create:smoking", "minecraft:item/coal");
        Processing.registerWithoutRecipe("questweft_create:haunting", "minecraft:item/bone");
        Processing.register("questweft_create:cutting", "minecraft:item/iron_axe");
        Processing.registerOutput(TRANSFER, "minecraft:item/water_bucket", true);
        Processing.register(MILL, "minecraft:item/wheat");
        Processing.register(MIX, "minecraft:item/bowl");
        Processing.register(COMPACT, "minecraft:item/brick");
        Processing.register(CRUSH, "minecraft:item/flint");
        Processing.register(BELT, "minecraft:item/iron_ingot");
        Processing.registerWithoutRecipe("questweft_create:draining", "minecraft:item/bucket");
        Processing.register("questweft_create:deploying", "minecraft:item/redstone");
        Processing.registerWithoutRecipe(FILL, "minecraft:item/water_bucket");
        Processing.registerWithoutRecipe("questweft_create:package_pickup", "minecraft:item/string");
        Processing.registerWithoutRecipe(UNPACK, "minecraft:item/paper");
        Processing.register(PRESS, "minecraft:item/iron_nugget");
    }

    static void listen() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> index(event.getServer()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) index(event.getPlayerList().getServer());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> IDS.clear());
    }

    private static void index(MinecraftServer server) {
        for (var holder : server.getRecipeManager().getRecipes()) {
            remember(holder.value(), holder.id());
        }
    }

    // Duplicate value objects cannot identify which holder actually matched.
    static void remember(Recipe<?> recipe, ResourceLocation id) {
        IDS.merge(recipe, Optional.of(id), (first, next) -> first.equals(next) ? first : Optional.empty());
    }

    /** Synthetic deployer steps may have no unique ID. Preserve the operation without guessing one. */
    public static ResourceLocation indexedId(Recipe<?> recipe) {
        return recipe == null ? null : IDS.getOrDefault(recipe, Optional.empty()).orElse(null);
    }

    public static void complete(BlockEntity machine, String task, Recipe<?> recipe, ItemStack input) {
        if (!(machine.getLevel() instanceof ServerLevel)) return;
        ResourceLocation id = indexedId(recipe);
        if (id != null) record(machine, task, id, input);
    }

    public static void record(BlockEntity machine, String task, ResourceLocation id, ItemStack input) {
        if (machine.getLevel() instanceof ServerLevel && !machine.isRemoved()) {
            Processing.record(machine, task, new Object(), id, input, ItemStack.EMPTY);
        }
    }
}

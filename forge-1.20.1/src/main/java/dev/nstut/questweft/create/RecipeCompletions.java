package dev.nstut.questweft.create;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraftforge.items.IItemHandler;
import dev.nstut.questweft.api.EditorRules;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Create discards the recipe holder for milling and basin operations. Resolve by object identity. */
public final class RecipeCompletions {
    public static final String MILL = "questweft_create:milling";
    public static final String MIX = "questweft_create:mixing";
    public static final String COMPACT = "questweft_create:compacting";
    public static final String CRUSH = "questweft_create:crushing";
    public static final String PRESS = "questweft_create:world_pressing";

    public static final String BELT = "questweft_create:belt_pressing";
    public static final String FILL = "questweft_create:filling";
    public static final String UNPACK = "questweft_create:unpacking";

    // Machines can retain a registered recipe across datapack reloads. Guava weak keys
    // compare by identity and retire each mapping when its last machine releases it.
    private static final Map<Recipe<?>, Optional<ResourceLocation>> IDS = new MapMaker().weakKeys().makeMap();

    static void register() {
        // These callbacks publish a commit but never a recipe identifier. Only the
        // pump and completed crafter also lack an individually observable input item.
        for (String id : java.util.List.of("washing", "blasting", "smoking", "haunting",
                "draining", "filling", "package_pickup", "unpacking"))
            EditorRules.noRecipe("questweft_create:" + id, true);
        // Basin operations include fluid-only recipes and outputs ejected to a side.
        // Retained-item observations use separate quantity objectives.
        EditorRules.recipeOnly(MIX);
        EditorRules.recipeOnly(COMPACT);
        EditorRules.noRecipe("questweft_create:mechanical_crafting", false);
        EditorRules.noRecipe("questweft_create:pumped_fluid", false);
        EditorRules.noRecipe("questweft_create:fluid_transfer", false);
        Processing.registerFluid("questweft_create:fluid_transfer", "minecraft:item/water_bucket");
        Processing.registerFluid("questweft_create:pumped_fluid", "minecraft:item/water_bucket");
        EditorRules.noRecipe("questweft_create:filling_output", true);
        EditorRules.noRecipe("questweft_create:mechanical_crafting_output", false);
        Processing.registerUnits("questweft_create:mechanical_crafting_output", "minecraft:item/stick");
        Processing.registerUnits("questweft_create:filling_output", "minecraft:item/water_bucket");
        Processing.registerUnits("questweft_create:crushing_output", "minecraft:item/flint");
        Processing.registerUnits("questweft_create:deploying_output", "minecraft:item/redstone");
        Processing.registerUnits("questweft_create:belt_pressing_output", "minecraft:item/iron_ingot");
        Processing.registerUnits("questweft_create:world_pressing_output", "minecraft:item/iron_nugget");
        Processing.registerUnits("questweft_create:cutting_output", "minecraft:item/iron_axe");
        Processing.registerUnits("questweft_create:assembly_output", "minecraft:item/clock_00");
        Processing.register("questweft_create:mechanical_crafting", "minecraft:item/stick");
        Processing.register("questweft_create:sequenced_assembly", "minecraft:item/clock_00");
        Processing.register("questweft_create:washing", "minecraft:item/water_bucket");
        Processing.register("questweft_create:blasting", "minecraft:item/blaze_powder");
        Processing.register("questweft_create:smoking", "minecraft:item/coal");
        Processing.register("questweft_create:haunting", "minecraft:item/bone");
        Processing.register("questweft_create:cutting", "minecraft:item/iron_axe");
        Processing.registerUnits("questweft_create:milling_output", "minecraft:item/wheat");
        Processing.registerUnits("questweft_create:milling_extra", "minecraft:item/wheat_seeds");
        Processing.register(MILL, "minecraft:item/wheat");
        Processing.registerUnits("questweft_create:mixing_output", "minecraft:item/bowl");
        Processing.registerUnits("questweft_create:compacting_output", "minecraft:item/brick");
        Processing.register(MIX, "minecraft:item/bowl");
        Processing.register(COMPACT, "minecraft:item/brick");
        Processing.register(CRUSH, "minecraft:item/flint");
        Processing.register(BELT, "minecraft:item/iron_ingot");
        Processing.register("questweft_create:draining", "minecraft:item/bucket");
        Processing.register("questweft_create:deploying", "minecraft:item/redstone");
        Processing.register(FILL, "minecraft:item/water_bucket");
        Processing.register("questweft_create:package_pickup", "minecraft:item/string");
        Processing.register(UNPACK, "minecraft:item/paper");
        Processing.register(PRESS, "minecraft:item/iron_nugget");
    }

    static void listen() {
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> index(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) index(event.getPlayerList().getServer());
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> IDS.clear());
    }

    private static void index(MinecraftServer server) {
        for (var recipe : server.getRecipeManager().getRecipes()) {
            IDS.merge(recipe, Optional.of(recipe.getId()), (first, next) ->
                    first.equals(next) ? first : Optional.empty());
        }
    }

    private static ResourceLocation registeredId(Recipe<?> recipe) {
        return recipe == null ? null : IDS.getOrDefault(recipe, Optional.empty()).orElse(null);
    }

    public static void milled(BlockEntity machine, Recipe<?> recipe, ItemStack input, java.util.List<ItemStack> made) {
        if (!(machine.getLevel() instanceof ServerLevel) || machine.isRemoved()) return;
        var id = registeredId(recipe);
        if (id == null) return;
        var operation = new Object();
        Processing.record(machine, MILL, operation, id, input, ItemStack.EMPTY);
        dev.nstut.questweft.api.ResourceEvents.producedBatch(machine, operation, id, input, made);
        if (!made.isEmpty())
            Processing.recordUnits(machine, "questweft_create:milling_output", operation, id, input, made.get(0));
        if (made.size() > 1)
            Processing.recordUnits(machine, "questweft_create:milling_extra", operation, id, input, made.get(1));
    }

    /** Compare net changes in the basin's own slots, excluding moved stacks and container returns.
     * Outputs sent directly to other inventories have no observable retained quantity here. */
    public static final class BasinSnapshot {
        private final ItemStack[] inputs, outputs;

        public BasinSnapshot(BasinBlockEntity basin) {
            inputs = snapshot(basin.getInputInventory());
            outputs = snapshot(basin.getOutputInventory());
        }

        private static ItemStack[] snapshot(IItemHandler inventory) {
            var stacks = new ItemStack[inventory.getSlots()];
            for (int i = 0; i < stacks.length; i++) stacks[i] = inventory.getStackInSlot(i).copy();
            return stacks;
        }

        private static int quantity(ItemStack[] stacks, ItemStack type) {
            int count = 0;
            for (var stack : stacks)
                if (ItemStack.isSameItemSameTags(type, stack)) count += stack.getCount();
            return count;
        }

        public void record(BlockEntity operator, String task, Recipe<?> recipe, BasinBlockEntity basin) {
            var id = registeredId(recipe);
            if (id == null || operator.isRemoved() || basin.isRemoved()) return;
            var left = snapshot(basin.getInputInventory());
            var after = snapshot(basin.getOutputInventory());
            var consumed = ItemStack.EMPTY;
            boolean container = false;
            for (var item : inputs) {
                if (item.isEmpty() || quantity(left, item) >= quantity(inputs, item)) continue;
                container |= item.hasCraftingRemainingItem();
                if (consumed.isEmpty()) consumed = item.copyWithCount(1);
            }
            var made = new java.util.ArrayList<ItemStack>();
            if (!container) for (var item : after) {
                if (item.isEmpty() || made.stream().anyMatch(old -> ItemStack.isSameItemSameTags(old, item))) continue;
                int gain = quantity(after, item) - quantity(outputs, item);
                if (gain > 0) made.add(item.copyWithCount(gain));
            }
            var operation = new Object();
            var first = made.isEmpty() ? ItemStack.EMPTY : made.get(0);
            Processing.record(operator, task, operation, id, ItemStack.EMPTY, ItemStack.EMPTY);
            if (!made.isEmpty()) {
                Processing.recordUnits(operator, task + "_output", operation, id, consumed, first);
                dev.nstut.questweft.api.ResourceEvents.producedBatch(operator, operation, id, consumed, made);
            }
        }
    }

    public static void complete(BlockEntity machine, String task, Recipe<?> recipe, ItemStack input) {
        if (!(machine.getLevel() instanceof ServerLevel)) return;
        ResourceLocation id = registeredId(recipe);
        if (id != null) record(machine, task, id, input);
    }

    public static void record(BlockEntity machine, String task, ResourceLocation id, ItemStack input) {
        if (machine.getLevel() instanceof ServerLevel && !machine.isRemoved()) {
            Processing.record(machine, task, new Object(), id, input, ItemStack.EMPTY);
        }
    }
}

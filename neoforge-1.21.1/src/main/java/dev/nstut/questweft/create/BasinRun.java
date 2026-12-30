package dev.nstut.questweft.create;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.nstut.questweft.api.Processing;
import dev.nstut.questweft.api.ResourceEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Confine recipe evidence to the operator's synchronous apply call, including nested calls. */
public final class BasinRun implements AutoCloseable {
    private static final ThreadLocal<BasinRun> ACTIVE = new ThreadLocal<>();
    private final BasinRun previous = ACTIVE.get();
    private final BasinBlockEntity basin;
    private final Recipe<?> recipe;
    private final List<ItemStack> inputs = new ArrayList<>();
    private final List<ItemStack> outputs = new ArrayList<>();

    public BasinRun(BasinBlockEntity basin, Recipe<?> recipe) {
        this.basin = basin;
        this.recipe = recipe;
        ACTIVE.set(this);
    }

    public static void capture(BasinBlockEntity basin, Recipe<?> recipe, boolean test, boolean input, ItemStack stack) {
        if (test || stack.isEmpty()) return;
        var run = ACTIVE.get();
        if (run != null && run.basin == basin && run.recipe == recipe) {
            (input ? run.inputs : run.outputs).add(stack.copy());
        }
    }

    public void commit(BlockEntity source, String task) {
        if (!(source.getLevel() instanceof ServerLevel) || source.isRemoved()) return;
        var id = RecipeCompletions.indexedId(recipe);
        if (id == null) return;
        if (inputs.isEmpty() && outputs.isEmpty()) {
            Processing.record(source, task, this, id, ItemStack.EMPTY, ItemStack.EMPTY);
            return;
        }
        Processing.recordRecipeBatch(source, task, this, id, inputs, outputs);
        if (!outputs.isEmpty()) ResourceEvents.producedRecipeBatch(source, this, id, inputs, outputs);
    }

    @Override public void close() {
        if (previous == null) ACTIVE.remove();
        else ACTIVE.set(previous);
    }
}

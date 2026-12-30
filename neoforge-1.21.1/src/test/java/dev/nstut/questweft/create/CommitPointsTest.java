package dev.nstut.questweft.create;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import static org.junit.jupiter.api.Assertions.*;

/** Verify injection assumptions against the actual resolved Create binary without starting a client. */
class CommitPointsTest {
    private MethodNode read(String path, String name) throws IOException {
        String resource = "/com/simibubi/create/content/" + path + ".class";
        try (var stream = getClass().getResourceAsStream(resource)) {
            assertNotNull(stream, resource);
            var type = new ClassNode();
            new ClassReader(stream).accept(type, 0);
            var methods = type.methods.stream().filter(m -> name.equals(m.name)).toList();
            assertEquals(1, methods.size());
            return methods.getFirst();
        }
    }

    private List<String> trace(MethodNode method, String... names) {
        List<String> result = new ArrayList<>();
        for (var insn : method.instructions) {
            if (insn.getOpcode() == Opcodes.RETURN || insn.getOpcode() == Opcodes.IRETURN) result.add("return");
            if (insn instanceof MethodInsnNode call && List.of(names).contains(call.name)) result.add(call.name);
        }
        return result;
    }

    @Test void fluidNetworkUsesOneDestinationFillAfterBothDrainPaths() throws IOException {
        var method = read("fluids/FluidNetwork", "tick");
        var calls = trace(method, "drain", "fill").stream().filter(s -> !s.equals("return")).toList();
        assertEquals(List.of("drain", "drain", "fill"), calls);
    }

    @Test void millstoneExitsEarlyBeforeConsumption() throws IOException {
        var method = read("kinetics/millstone/MillstoneBlockEntity", "process");
        assertEquals(List.of("return", "shrink", "rollResults", "setChanged", "return"),
            trace(method, "shrink", "rollResults", "setChanged"));
    }

    @Test void basinProductsPrecedeContainerRemaindersAndActualAcceptance() throws IOException {
        var type = new ClassNode();
        try (var stream = getClass().getResourceAsStream("/com/simibubi/create/content/processing/basin/BasinRecipe.class")) {
            assertNotNull(stream);
            new ClassReader(stream).accept(type, 0);
        }
        var method = type.methods.stream().filter(m -> m.name.equals("apply") && m.desc.endsWith(";Z)Z"))
                .findFirst().orElseThrow();
        var events = trace(method, "extractItem", "rollResults", "getResultItem", "getRemainingItems", "acceptOutputs");
        assertEquals(List.of("extractItem", "extractItem", "rollResults", "getRemainingItems", "getResultItem",
                        "getRemainingItems", "acceptOutputs"),
                events.stream().filter(s -> !s.equals("return")).toList());
    }

    @Test void basinFailureExitsBeforeCompletionSignal() throws IOException {
        var method = read("processing/basin/BasinOperatingBlockEntity", "applyBasinRecipe");
        assertEquals(List.of("return", "return", "apply", "return", "getProcessedRecipeTrigger", "return"),
            trace(method, "apply", "getProcessedRecipeTrigger"));
    }

    @Test void worldPressExcludesNoMatchAndSimulation() throws IOException {
        var method = read("kinetics/press/MechanicalPressBlockEntity", "tryProcessInWorld");
        assertEquals(List.of("return", "return", "applyRecipeOn", "applyRecipeOn", "return"),
            trace(method, "applyRecipeOn"));
        assertEquals(1, method.localVariables.stream().filter(v -> v.desc.equals("Ljava/util/Optional;")).count());
        assertEquals(2, method.localVariables.stream().filter(v -> v.index <= 5 &&
            v.desc.equals("Lnet/minecraft/world/item/ItemStack;")).count());
    }

    @Test void crushingHasOneBatchExitAndOneRecipeHolder() throws IOException {
        var method = read("kinetics/crusher/CrushingWheelControllerBlockEntity", "applyRecipe");
        assertEquals(List.of("findRecipe", "rollResults", "setStackInSlot", "return"),
            trace(method, "findRecipe", "rollResults", "setStackInSlot"));
        assertEquals(1, method.localVariables.stream().filter(v -> v.desc.equals("Ljava/util/Optional;")).count());
    }

    @Test void beltSkipsNoMatchAndSimulationBeforeOutputCommit() throws IOException {
        var method = read("kinetics/press/MechanicalPressBlockEntity", "tryProcessOnBelt");
        assertEquals(List.of("return", "return", "applyRecipeOn", "addAll", "return"),
            trace(method, "applyRecipeOn", "addAll"));
        assertEquals(1, method.localVariables.stream().filter(v -> v.desc.equals("Ljava/util/Optional;")).count());
    }

    @Test void emptyPackagesSkipReceiptAndUnpackingHasOneCommit() throws IOException {
        var method = read("logistics/packager/PackagerBlockEntity", "unwrapBox");
        assertEquals(List.of("return", "return", "unpack", "notifyUpdate", "return"),
            trace(method, "unpack", "notifyUpdate"));
    }

    @Test void spoutCommitsItemAndTankBeforeFinalReturn() throws IOException {
        var method = read("fluids/spout/SpoutBlockEntity", "whenItemHeld");
        var events = trace(method, "fillItem", "handleProcessingOnItem", "setFluid", "notifyUpdate");
        assertEquals(List.of("fillItem", "handleProcessingOnItem", "setFluid", "notifyUpdate"),
            events.subList(events.indexOf("fillItem"), events.size()));
        assertEquals(1, method.localVariables.stream()
            .filter(v -> v.desc.equals("Lnet/minecraft/world/item/ItemStack;")).count());
    }

    @Test void deployerCompletionFollowsBothConversionPaths() throws IOException {
        var method = read("kinetics/deployer/BeltDeployerCallbacks", "activate");
        assertEquals(List.of("applyRecipeOn", "handleProcessingOnItem", "handleProcessingOnItem", "notifyUpdate", "return"),
                trace(method, "applyRecipeOn", "handleProcessingOnItem", "notifyUpdate"));
        assertTrue(method.localVariables.stream().anyMatch(v -> v.index == 4 && v.desc.equals("Ljava/util/List;")));
    }

    @Test void drainExitsBeforeExecutionOnFullTank() throws IOException {
        var method = read("fluids/drain/ItemDrainBlockEntity", "continueProcessing");
        assertEquals(List.of("return", "return", "return", "emptyItem", "fill", "return", "return",
                "emptyItem", "fill", "notifyUpdate", "return"), trace(method, "emptyItem", "fill", "notifyUpdate"));
    }

    @Test void finalRollPrecedesFirstReturnOnly() throws Exception {
        MethodNode advance = read("processing/sequenced/SequencedAssemblyRecipe", "advance");
        List<String> steps = new ArrayList<>();
        for (org.objectweb.asm.tree.AbstractInsnNode node : advance.instructions.toArray()) {
            if (node.getOpcode() == Opcodes.ARETURN) steps.add("exit");
            if (node instanceof MethodInsnNode) {
                String call = ((MethodInsnNode)node).name;
                if ("rollResult".equals(call) || "getTransitionalItem".equals(call)) steps.add(call);
            }
        }
        assertEquals(Arrays.asList("rollResult", "exit", "getTransitionalItem", "exit"), steps);
    }

    @Test void terminalCraftReplacesGridBeforeFirstCraftingPhase() throws Exception {
        MethodNode tick = read("kinetics/crafter/MechanicalCrafterBlockEntity", "tick");
        boolean matched = false, replaced = false;
        int phases = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode node : tick.instructions.toArray()) {
            if (node instanceof MethodInsnNode && "tryToApplyRecipe".equals(((MethodInsnNode)node).name))
                matched = true;
            if (node instanceof org.objectweb.asm.tree.FieldInsnNode) {
                org.objectweb.asm.tree.FieldInsnNode field = (org.objectweb.asm.tree.FieldInsnNode)node;
                if (matched && node.getOpcode() == Opcodes.PUTFIELD && "groupedItems".equals(field.name))
                    replaced = true;
                if ("CRAFTING".equals(field.name)) {
                    assertTrue(replaced);
                    phases++;
                }
            }
        }
        assertEquals(2, phases);
        assertTrue(tick.localVariables.stream().anyMatch(v -> v.index == 3 && v.desc.endsWith("/ItemStack;")));
    }

    @Test void fanDelegatesEachPathThroughOneCallSite() throws Exception {
        MethodNode entities = read("kinetics/fan/AirCurrent", "tickAffectedEntities");
        MethodNode belts = read("kinetics/fan/AirCurrent", "tickAffectedHandlers");
        assertEquals(1, Arrays.stream(entities.instructions.toArray())
                .filter(i -> i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("applyProcessing")).count());
        assertEquals(1, Arrays.stream(belts.instructions.toArray())
                .filter(i -> i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("handleProcessingOnAllItems")).count());
    }

    @Test void extractionSkipsBusySlotBeforeSourceClearing() throws Exception {
        var pickup = read("logistics/packager/PackagerItemHandler", "extractItem");
        List<String> calls = new ArrayList<>();
        for (var node : pickup.instructions) {
            if (node.getOpcode() == Opcodes.ARETURN) calls.add("return");
            if (node instanceof MethodInsnNode call && call.name.equals("setStackInSlot")) calls.add("clear");
        }
        assertEquals(List.of("return", "clear", "return"), calls);
    }

    @Test void bothMailDirectionsClearSourceBeforeLoadedPostboxEffect() throws IOException {
        var mail = read("trains/station/GlobalStation", "runMailTransfer");
        assertEquals(List.of("return", "insertItemStacked", "setStackInSlot", "spawnParticles",
                "insertItemStacked", "setStackInSlot", "spawnParticles", "return"),
            trace(mail, "insertItemStacked", "setStackInSlot", "spawnParticles"));
        for (int slot : new int[]{11, 13}) assertTrue(mail.localVariables.stream()
                .anyMatch(v -> v.index == slot && v.desc.endsWith("/PostboxBlockEntity;")));
        for (int slot : new int[]{14, 8}) assertTrue(mail.localVariables.stream()
                .anyMatch(v -> v.index == slot && v.desc.endsWith("/ItemStack;")));
        for (int slot : new int[]{13, 7}) assertTrue(mail.localVariables.stream()
                .anyMatch(v -> v.index == slot && v.desc.equals("I")));
        assertTrue(mail.localVariables.stream().anyMatch(v -> v.index == 5 && v.desc.endsWith("/Carriage;")));
        var travel = read("trains/entity/Carriage", "travel");
        assertEquals(1, Arrays.stream(travel.instructions.toArray()).filter(i -> i.getOpcode() == Opcodes.DRETURN).count());
    }

    @Test void finalStepAndAssemblyPublishOneOperationIdentity() throws Exception {
        ClassNode type = new ClassNode();
        try (java.io.InputStream in = getClass().getResourceAsStream("FinishEvidence.class")) {
            new ClassReader(in).accept(type, 0);
        }
        MethodNode commit = type.methods.stream().filter(m -> m.name.equals("committed")).findFirst().get();
        List<Integer> tokens = new ArrayList<>();
        int allocations = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode instruction : commit.instructions) {
            if (instruction.getOpcode() == Opcodes.NEW) allocations++;
            if (!(instruction instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) instruction;
            if (!call.name.equals("record") || !call.owner.endsWith("/api/Processing")) continue;
            // The operation is immediately below recipe, input and output on the operand stack.
            org.objectweb.asm.tree.AbstractInsnNode token = call.getPrevious().getPrevious().getPrevious().getPrevious();
            assertEquals(Opcodes.ALOAD, token.getOpcode());
            tokens.add(((org.objectweb.asm.tree.VarInsnNode) token).var);
        }
        assertEquals(1, allocations);
        assertEquals(2, tokens.size());
        assertEquals(tokens.get(0), tokens.get(1));
    }

    @Test void sawPackageAndNoRecipeBypassFinalReturn() throws IOException {
        var saw = read("kinetics/saw/SawBlockEntity", "applyRecipe");
        assertEquals(List.of("clear", "setStackInSlot", "return", "getRecipes", "return", "clear",
                "rollResults", "setStackInSlot", "award", "return"),
                trace(saw, "clear", "setStackInSlot", "getRecipes", "rollResults", "award"));
        assertTrue(saw.localVariables.stream().anyMatch(v -> v.index == 1 && v.desc.equals("Lnet/minecraft/world/item/ItemStack;")));
        assertEquals(1, saw.localVariables.stream().filter(v -> v.desc.equals("Lnet/minecraft/world/item/crafting/Recipe;")).count());
    }
}

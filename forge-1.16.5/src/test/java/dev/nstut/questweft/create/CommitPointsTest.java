package dev.nstut.questweft.create;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import static org.junit.jupiter.api.Assertions.*;

class CommitPointsTest {
    private MethodNode method(String path, String name) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = getClass().getResourceAsStream(
                "/com/simibubi/create/content/contraptions/" + path + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        return node.methods.stream().filter(m -> name.equals(m.name)).findFirst().get();
    }

    private void check(MethodNode method, String... expected) {
        List<String> actual = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.RETURN || insn.getOpcode() == Opcodes.ARETURN || insn.getOpcode() == Opcodes.IRETURN) actual.add("return");
            if (insn instanceof MethodInsnNode) {
                String name = ((MethodInsnNode)insn).name;
                if (Arrays.asList(expected).contains(name)) actual.add(name);
            }
            if (insn instanceof FieldInsnNode && ((FieldInsnNode)insn).name.equals("BONK")) actual.add("BONK");
        }
        assertEquals(Arrays.asList(expected), actual);
    }

    private void recipe(MethodNode method, int slot) {
        assertTrue(method.localVariables.stream().anyMatch(v -> v.index == slot && v.desc.equals("Ljava/util/Optional;")));
    }

    @Test void oneSinkFillAndOneMillInsertionCallSite() throws Exception {
        MethodNode network = method("fluids/FluidNetwork", "tick");
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : network.instructions.toArray()) {
            if (!(i instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)i;
            if (call.owner.endsWith("/IFluidHandler") && (call.name.equals("drain") || call.name.equals("fill")))
                calls.add(call.name);
        }
        assertEquals(Arrays.asList("drain", "drain", "fill"), calls);
        check(method("components/millstone/MillstoneTileEntity", "lambda$process$1"), "insertItemStacked", "return");
    }

    @Test void millNoRecipeDoesNotReachTail() throws Exception {
        check(method("components/millstone/MillstoneTileEntity", "process"), "return", "shrink", "rollResults", "return");
    }

    @Test void basinFailureBypassesAdvancement() throws Exception {
        check(method("processing/BasinOperatingTileEntity", "applyBasinRecipe"),
                "return", "return", "apply", "return", "getProcessedRecipeTrigger", "return");
    }

    @Test void crusherHasOneExitWithRecipeOptional() throws Exception {
        MethodNode crusher = method("components/crusher/CrushingWheelControllerTileEntity", "applyRecipe");
        recipe(crusher, 1);
        check(crusher, "findRecipe", "rollResults", "setStackInSlot", "return");
    }

    @Test void bothWorldPressPathsConvergeOnOneCallback() throws Exception {
        MethodNode press = method("components/press/MechanicalPressTileEntity", "applyPressingInWorld");
        recipe(press, 7);
        check(press, "return", "getRecipe", "applyRecipeOn", "applyRecipeOn", "BONK", "return");
    }

    @Test void beltPressCreditFollowsAllConversionPaths() throws Exception {
        MethodNode press = method("components/press/BeltPressingCallbacks", "whenItemHeld");
        recipe(press, 3);
        check(press, "return", "return", "return", "getRecipe", "return", "applyRecipeOn",
                "handleProcessingOnItem", "handleProcessingOnItem", "handleProcessingOnItem",
                "handleProcessingOnItem", "BONK", "return");
    }

    @Test void deployerActivationFollowsOneOfTwoBeltConversions() throws Exception {
        check(method("components/deployer/BeltDeployerCallbacks", "activate"), "applyRecipeOn",
                "handleProcessingOnItem", "handleProcessingOnItem", "sendData", "return");
    }

    @Test void drainExitsBeforeExecutionOnFullTank() throws Exception {
        check(method("fluids/actors/ItemDrainTileEntity", "continueProcessing"),
                "return", "return", "return", "emptyItem", "fill", "return", "return",
                "emptyItem", "fill", "notifyUpdate", "return");
    }

    @Test void spoutEarlyExitsPrecedeFilling() throws Exception {
        check(method("fluids/actors/SpoutTileEntity", "whenItemHeld"),
                "return", "return", "return", "return", "return", "notifyUpdate", "return",
                "fillItem", "handleProcessingOnItem", "setFluid", "notifyUpdate", "return");
    }

    @Test void finalRollPrecedesFirstReturnOnly() throws Exception {
        MethodNode advance = method("itemAssembly/SequencedAssemblyRecipe", "advance");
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
        MethodNode tick = method("components/crafter/MechanicalCrafterTileEntity", "tick");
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
        MethodNode entities = method("components/fan/AirCurrent", "tickAffectedEntities");
        MethodNode belts = method("components/fan/AirCurrent", "tickAffectedHandlers");
        assertEquals(1, Arrays.stream(entities.instructions.toArray())
                .filter(i -> i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("applyProcessing")).count());
        assertEquals(1, Arrays.stream(belts.instructions.toArray())
                .filter(i -> i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("handleProcessingOnAllItems")).count());
    }

    @Test void finalStepAndAssemblyPublishOneOperationIdentity() throws Exception {
        ClassNode type = new ClassNode();
        try (java.io.InputStream in = getClass().getResourceAsStream("FinishEvidence.class")) {
            new ClassReader(in).accept(type, 0);
        }
        MethodNode wrapper = type.methods.stream().filter(m -> m.name.equals("committed")
                && org.objectweb.asm.Type.getArgumentTypes(m.desc).length == 5).findFirst().get();
        assertEquals(1, Arrays.stream(wrapper.instructions.toArray()).filter(i -> i.getOpcode() == Opcodes.NEW).count());
        MethodNode commit = type.methods.stream().filter(m -> m.name.equals("committed")
                && org.objectweb.asm.Type.getArgumentTypes(m.desc).length == 6).findFirst().get();
        List<Integer> tokens = new ArrayList<>();
        int allocations = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode instruction : commit.instructions) {
            if (instruction.getOpcode() == Opcodes.NEW) allocations++;
            if (!(instruction instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) instruction;
            if (call.name.equals("part") && call.owner.endsWith("/api/Processing")) {
                assertEquals(Opcodes.ALOAD, call.getPrevious().getOpcode());
                tokens.add(((org.objectweb.asm.tree.VarInsnNode) call.getPrevious()).var);
            }
            if (!call.name.equals("record") || !call.owner.endsWith("/api/Processing")) continue;
            // The operation is immediately below recipe, input and output on the operand stack.
            org.objectweb.asm.tree.AbstractInsnNode token = call.getPrevious().getPrevious().getPrevious().getPrevious();
            assertEquals(Opcodes.ALOAD, token.getOpcode());
            tokens.add(((org.objectweb.asm.tree.VarInsnNode) token).var);
        }
        assertEquals(0, allocations);
        assertEquals(Arrays.asList(5, 5, 5), tokens);
    }

    @Test void outputPartsAreGroupedAtEveryRetainedOutputSite() throws Exception {
        for (String hook : Arrays.asList("MillstoneCompletion", "CrushingCompletion", "SawCompletion", "FluidTransfer")) {
            ClassNode type = new ClassNode();
            try (java.io.InputStream in = getClass().getResourceAsStream("mixin/" + hook + ".class")) {
                new ClassReader(in).accept(type, 0);
            }
            int parts = 0, outputs = 0;
            for (MethodNode method : type.methods) {
                for (org.objectweb.asm.tree.AbstractInsnNode instruction : method.instructions) {
                    if (!(instruction instanceof MethodInsnNode)) continue;
                    MethodInsnNode call = (MethodInsnNode) instruction;
                    if (call.owner.endsWith("/api/Processing") && call.name.equals("part")) parts++;
                    if (call.name.equals("produced") || call.name.equals("quantity")) outputs++;
                }
            }
            assertEquals(hook.equals("MillstoneCompletion") ? 2 : 1, outputs, hook);
            assertEquals(outputs, parts, hook);
        }
    }

    @Test void sawRecipeLocalSurvivesUntilOutputCommit() throws Exception {
        MethodNode saw = method("components/saw/SawTileEntity", "applyRecipe");
        check(saw, "getRecipes", "return", "clear", "rollResults", "setStackInSlot", "return");
        assertTrue(saw.localVariables.stream().anyMatch(v -> v.index == 1 && v.desc.equals("Ljava/util/List;")));
        assertTrue(saw.localVariables.stream().anyMatch(v -> v.index == 2 && v.desc.equals("Lnet/minecraft/item/crafting/IRecipe;")));
    }
}

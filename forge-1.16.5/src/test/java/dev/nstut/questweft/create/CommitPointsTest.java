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
}

package dev.nstut.questweft.create;

import java.io.IOException;
import java.util.ArrayList;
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
            return methods.get(0);
        }
    }

    private List<String> trace(MethodNode method, String... names) {
        List<String> result = new ArrayList<>();
        for (var insn : method.instructions) {
            if (insn.getOpcode() == Opcodes.RETURN || insn.getOpcode() == Opcodes.IRETURN) result.add("return");
            if (insn instanceof MethodInsnNode call) {
                // Official Forge binaries use SRG names. ForgeGradle exposes Mojang names in development.
                String methodName = switch (call.name) {
                    case "m_41774_" -> "shrink";
                    case "m_6596_" -> "setChanged";
                    default -> call.name;
                };
                if (List.of(names).contains(methodName)) result.add(methodName);
            }
        }
        return result;
    }

    @Test void millstoneExitsEarlyBeforeConsumption() throws IOException {
        var method = read("kinetics/millstone/MillstoneBlockEntity", "process");
        assertEquals(List.of("return", "shrink", "rollResults", "setChanged", "return"),
            trace(method, "shrink", "rollResults", "setChanged"));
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
}

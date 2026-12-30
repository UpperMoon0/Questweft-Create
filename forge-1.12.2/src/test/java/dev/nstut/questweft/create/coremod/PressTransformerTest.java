package dev.nstut.questweft.create.coremod;

import java.io.IOException;
import java.io.InputStream;
import org.junit.Test;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
import static org.junit.Assert.*;

public class PressTransformerTest {
    @Test public void pinnedPressVerifiesAfterInstrumentingBothDepotBranchesAndSpawn() throws Exception {
        ClassNode node = press();
        byte[] before = write(node);
        byte[] result = patch(before);
        assertNotSame(before, result);
        new ClassReader(result).accept(node = new ClassNode(), 0);
        int captures = 0, finishes = 0, effects = 0;
        for (MethodNode m : node.methods) if (m.name.equals("tick")) {
            new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode)i;
                if (call.name.equals("capture")) captures++;
                if (call.name.equals("finish")) {
                    assertEquals(++finishes, captures);
                    assertTrue(call.desc.endsWith(";ZZ)V"));
                    assertEquals(finishes == 1 ? Opcodes.ICONST_1 : Opcodes.ICONST_0, i.getPrevious().getOpcode());
                    assertEquals(finishes == 3 ? Opcodes.ILOAD : Opcodes.ICONST_1, i.getPrevious().getPrevious().getOpcode());
                }
                if (call.name.equals("playPressingSFX")) assertEquals(++effects, finishes);
            }
        }
        assertEquals(3, effects);
        assertSame(result, patch(result));
    }

    @Test public void missingSpawnAcceptanceDisablesHook() throws IOException {
        ClassNode node = press();
        for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
            if (!(i instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode)i;
            if (call.desc.equals("(Lnet/minecraft/entity/Entity;)Z")) call.name = "unknown";
        }
        byte[] changed = write(node);
        assertSame(changed, patch(changed));
    }

    private static ClassNode press() throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream stream = PressTransformerTest.class.getResourceAsStream("/" + PressTransformer.PRESS.replace('.', '/') + ".class")) {
            new ClassReader(stream).accept(node, 0);
        }
        return node;
    }

    private static byte[] patch(byte[] bytes) {
        return new PressTransformer().transform(null, PressTransformer.PRESS, bytes);
    }

    private static byte[] write(ClassNode node) {
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    @Test public void millRecordsOnceAfterConsumptionAndRequiresRollEvidence() throws Exception {
        MillingTransformer hook = new MillingTransformer();
        ClassNode node = new ClassNode();
        try (InputStream in = getClass().getResourceAsStream("/" + MillingTransformer.MILL.replace('.', '/') + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        byte[] before = write(node);
        byte[] after = hook.transform(null, MillingTransformer.MILL, before);
        assertNotSame(before, after);
        assertSame(after, hook.transform(null, MillingTransformer.MILL, after));
        ClassNode instrumented = new ClassNode();
        new ClassReader(after).accept(instrumented, 0);
        int recorded = 0;
        for (MethodNode m : instrumented.methods) if (m.name.equals("tick")) {
            new Analyzer<>(new BasicVerifier()).analyze(instrumented.name, m);
            boolean consumed = false, snapshot = false;
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof MethodInsnNode) {
                String method = ((MethodInsnNode)i).name;
                if (method.equals("shrink") || method.equals("func_190918_g")) consumed = true;
                if (method.equals("millCounts")) {
                    assertFalse(consumed || snapshot);
                    snapshot = true;
                }
                if (method.equals("milled")) {
                    assertTrue(snapshot);
                    assertTrue(consumed);
                    recorded++;
                }
            }
        }
        assertEquals(1, recorded);
        for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("getResults"))
                ((MethodInsnNode)i).name = "unknown";
        }
        byte[] changed = write(node);
        assertSame(changed, hook.transform(null, MillingTransformer.MILL, changed));
    }

    @Test public void bothFanBranchesRequireOutputAndCommittedDepotClear() throws Exception {
        FanTransformer hook = new FanTransformer();
        ClassNode node = new ClassNode();
        try (InputStream in = getClass().getResourceAsStream("/" + FanTransformer.AIR.replace('.', '/') + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        byte[] before = write(node);
        byte[] after = hook.transform(null, FanTransformer.AIR, before);
        assertNotSame(before, after);
        assertSame(after, hook.transform(null, FanTransformer.AIR, after));
        ClassNode instrumented = new ClassNode();
        new ClassReader(after).accept(instrumented, 0);
        int captures = 0, clears = 0, credits = 0;
        for (MethodNode m : instrumented.methods) if (m.name.equals("depotFunc")) {
            new Analyzer<>(new BasicVerifier()).analyze(instrumented.name, m);
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof MethodInsnNode) {
                String method = ((MethodInsnNode)i).name;
                if (method.equals("capture")) captures++;
                if (method.equals("setStack")) assertEquals(++clears, captures);
                if (method.equals("fanned")) assertEquals(++credits, clears);
            }
        }
        assertEquals(2, credits);
        for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("setOutput"))
                ((MethodInsnNode)i).name = "unknown";
        }
        byte[] changed = write(node);
        assertSame(changed, hook.transform(null, FanTransformer.AIR, changed));
    }

    @Test public void networkSnapshotRequiresAllThreePhasesInOrder() throws Exception {
        NetworkTransformer hook = new NetworkTransformer();
        ClassNode node = new ClassNode();
        String name = NetworkTransformer.CONTEXT;
        try (InputStream in = getClass().getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        byte[] before = write(node);
        byte[] after = hook.transform(null, name, before);
        assertNotSame(before, after);
        assertSame(after, hook.transform(null, name, after));
        ClassNode instrumented = new ClassNode();
        new ClassReader(after).accept(instrumented, 0);
        int phase = 0;
        for (MethodNode m : instrumented.methods) if (m.name.equals("start")) {
            new Analyzer<>(new BasicVerifier()).analyze(instrumented.name, m);
            for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof MethodInsnNode) {
                assertEquals(++phase == 4 ? "completed" : "phase" + phase, ((MethodInsnNode)i).name);
            }
        }
        assertEquals(4, phase);
        for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("phase3"))
                ((MethodInsnNode)i).name = "unknown";
        }
        byte[] changed = write(node);
        assertSame(changed, hook.transform(null, name, changed));
    }
    @Test public void pinnedSawVerifiesAndFailsClosedIfDebitChanges() throws Exception {
        String name = SawTransformer.BLOCK;
        SawTransformer hook = new SawTransformer();
        ClassNode node = new ClassNode();
        try (InputStream in = getClass().getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        byte[] before = write(node);
        byte[] after = hook.transform(null, name, before);
        assertNotSame(before, after);
        assertSame(after, hook.transform(null, name, after));
        ClassNode checked = new ClassNode();
        new ClassReader(after).accept(checked, 0);
        int hooks = 0;
        for (MethodNode method : checked.methods) {
            new Analyzer<>(new BasicVerifier()).analyze(checked.name, method);
            for (AbstractInsnNode i : method.instructions.toArray()) if (i instanceof MethodInsnNode) {
                MethodInsnNode call = (MethodInsnNode)i;
                if (call.name.equals("cut")) {
                    assertEquals(Opcodes.ILOAD, i.getPrevious().getOpcode());
                    hooks++;
                }
            }
        }
        assertEquals(1, hooks);
        for (MethodNode method : node.methods) for (AbstractInsnNode i : method.instructions.toArray()) {
            if (i instanceof MethodInsnNode && ((MethodInsnNode)i).name.equals("increaseIndex"))
                ((MethodInsnNode)i).name = "changed";
        }
        byte[] changed = write(node);
        assertSame(changed, hook.transform(null, name, changed));
    }
}

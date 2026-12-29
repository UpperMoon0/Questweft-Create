package dev.nstut.questweft.create.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Only the committed server consumption in Create Legacy FLd6AfVl. */
public final class MillingTransformer implements IClassTransformer, Opcodes {
    static final String MILL = "com.melonstudios.createlegacy.tileentity.TileEntityMillstone";
    private static final String STACK = "net/minecraft/item/ItemStack";

    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !MILL.equals(transformedName)) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, ClassReader.EXPAND_FRAMES);
        for (MethodNode method : type.methods) {
            if (!method.name.equals("tick") || !method.desc.equals("()V")) continue;
            MethodInsnNode roll = null;
            MethodInsnNode commit = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals(PressTransformer.HOOK)) return bytes;
                if (call.owner.equals("com/melonstudios/createlegacy/recipe/MillingRecipes")
                        && call.name.equals("getResults")) {
                    if (roll != null) return bytes;
                    roll = call;
                }
                if (!call.owner.equals(STACK) || !call.desc.equals("(I)V")
                        || !(call.name.equals("func_190918_g") || call.name.equals("shrink"))) continue;
                if (roll == null || commit != null || call.getPrevious().getOpcode() != ICONST_1) return bytes;
                commit = call;
            }
            if (commit == null) return bytes;
            // Snapshot before random draws. Carry the local through the three
            // conditional writes without resolving mod classes in COMPUTE_FRAMES.
            int snapshot = method.maxLocals++;
            for (AbstractInsnNode n = roll.getNext(); n != commit; n = n.getNext()) {
                if (!(n instanceof FrameNode)) continue;
                FrameNode frame = (FrameNode)n;
                frame.local = new java.util.ArrayList<>(frame.local);
                if (frame.local.contains(LONG) || frame.local.contains(DOUBLE)) return bytes;
                while (frame.local.size() < snapshot) frame.local.add(TOP);
                frame.local.add("[I");
            }
            InsnList start = new InsnList();
            start.add(new VarInsnNode(ALOAD, 0));
            start.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "millCounts",
                    "(Lnet/minecraft/tileentity/TileEntity;)[I", false));
            start.add(new VarInsnNode(ASTORE, snapshot));
            method.instructions.insert(roll, start);
            int input = method.maxLocals++;
            InsnList before = new InsnList();
            before.add(new InsnNode(DUP2));
            before.add(new InsnNode(POP));
            before.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "capture",
                    "(L" + STACK + ";)L" + STACK + ";", false));
            before.add(new VarInsnNode(ASTORE, input));
            method.instructions.insertBefore(commit, before);
            InsnList after = new InsnList();
            after.add(new VarInsnNode(ALOAD, 0));
            after.add(new VarInsnNode(ALOAD, input));
            after.add(new VarInsnNode(ALOAD, snapshot));
            after.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "milled",
                    "(Lnet/minecraft/tileentity/TileEntity;L" + STACK + ";[I)V", false));
            method.instructions.insert(commit, after);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

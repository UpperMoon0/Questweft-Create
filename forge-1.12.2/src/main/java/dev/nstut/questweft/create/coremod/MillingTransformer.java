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
        new ClassReader(bytes).accept(type, 0);
        for (MethodNode method : type.methods) {
            if (!method.name.equals("tick") || !method.desc.equals("()V")) continue;
            boolean rolled = false;
            MethodInsnNode commit = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals(PressTransformer.HOOK)) return bytes;
                if (call.owner.equals("com/melonstudios/createlegacy/recipe/MillingRecipes")
                        && call.name.equals("getResults")) rolled = true;
                if (!call.owner.equals(STACK) || !call.desc.equals("(I)V")
                        || !(call.name.equals("func_190918_g") || call.name.equals("shrink"))) continue;
                if (!rolled || commit != null || call.getPrevious().getOpcode() != ICONST_1) return bytes;
                commit = call;
            }
            if (commit == null) return bytes;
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
            after.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "milled",
                    "(Lnet/minecraft/tileentity/TileEntity;L" + STACK + ";)V", false));
            method.instructions.insert(commit, after);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

package dev.nstut.questweft.create.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Only Create Legacy FLd6AfVl. Preserve all original instructions, including consumption. */
public final class PressTransformer implements IClassTransformer, Opcodes {
    static final String PRESS = "com.melonstudios.createlegacy.tileentity.TileEntityPress";
    static final String HOOK = "dev/nstut/questweft/create/PressCredit";
    private static final String STACK = "net/minecraft/item/ItemStack";

    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (!PRESS.equals(transformedName) || bytes == null) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (MethodNode method : type.methods) {
            if (!method.name.equals("tick") || !method.desc.equals("()V")) continue;
            int input = method.maxLocals++;
            int spawned = method.maxLocals++;
            int shrinks = 0, spawns = 0;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals(HOOK)) return bytes;
                if (call.owner.equals("net/minecraft/world/World") &&
                        (call.name.equals("func_72838_d") || call.name.equals("spawnEntity"))
                        && call.desc.equals("(Lnet/minecraft/entity/Entity;)Z")) {
                    if (shrinks != 2 || ++spawns != 1) return bytes;
                    InsnList save = new InsnList();
                    save.add(new InsnNode(DUP));
                    save.add(new VarInsnNode(ISTORE, spawned));
                    method.instructions.insert(call, save);
                }
                if (!call.owner.equals(STACK) || !call.desc.equals("(I)V") ||
                        !(call.name.equals("func_190918_g") || call.name.equals("shrink"))) continue;
                boolean ground = ++shrinks == 3;
                if (ground != (spawns == 1) || call.getPrevious().getOpcode() != ICONST_1) return bytes;
                // Save a one-item snapshot before the last input disappears.
                InsnList before = new InsnList();
                before.add(new InsnNode(DUP2));
                before.add(new InsnNode(POP));
                before.add(new MethodInsnNode(INVOKESTATIC, HOOK, "capture",
                        "(L" + STACK + ";)L" + STACK + ";", false));
                before.add(new VarInsnNode(ASTORE, input));
                method.instructions.insertBefore(call, before);
                InsnList after = new InsnList();
                after.add(new VarInsnNode(ALOAD, 0));
                after.add(new VarInsnNode(ALOAD, input));
                // Depot is local 2, spawned entity is local 3 in the official release.
                after.add(new VarInsnNode(ALOAD, ground ? 3 : 2));
                after.add(ground ? new VarInsnNode(ILOAD, spawned) : new InsnNode(ICONST_1));
                after.add(new InsnNode(shrinks == 1 ? ICONST_1 : ICONST_0));
                after.add(new MethodInsnNode(INVOKESTATIC, HOOK, "finish",
                        "(Lnet/minecraft/tileentity/TileEntity;L" + STACK + ";Ljava/lang/Object;ZZ)V", false));
                method.instructions.insert(call, after);
            }
            if (shrinks != 3 || spawns != 1) return bytes;
            ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(out);
            return out.toByteArray();
        }
        return bytes;
    }
}

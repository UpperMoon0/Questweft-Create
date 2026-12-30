package dev.nstut.questweft.create.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Observe the final server-side totals after all three phases, without tracing neighbors ourselves. */
public final class NetworkTransformer implements IClassTransformer, Opcodes {
    static final String CONTEXT = "com.melonstudios.createapi.network.NetworkContext";
    private static final String HOOK = "dev/nstut/questweft/create/Networks";

    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !CONTEXT.equals(transformedName)) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        if (type.fields.stream().noneMatch(f -> f.name.equals("map") && f.desc.equals("Ljava/util/Map;"))) return bytes;
        for (MethodNode method : type.methods) {
            if (!method.name.equals("start") || !method.desc.equals("()V")) continue;
            int phase = 0;
            AbstractInsnNode end = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == RETURN) {
                    if (phase != 3 || end != null) return bytes;
                    end = insn;
                }
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!call.owner.equals(type.name) || !call.name.equals("phase" + (++phase))
                        || !call.desc.equals("()V")) return bytes;
            }
            if (end == null || phase != 3) return bytes;
            InsnList capture = new InsnList();
            capture.add(new VarInsnNode(ALOAD, 0));
            capture.add(new VarInsnNode(ALOAD, 0));
            capture.add(new FieldInsnNode(GETFIELD, type.name, "map", "Ljava/util/Map;"));
            capture.add(new MethodInsnNode(INVOKESTATIC, HOOK, "completed",
                    "(L" + type.name + ";Ljava/util/Map;)V", false));
            method.instructions.insertBefore(end, capture);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

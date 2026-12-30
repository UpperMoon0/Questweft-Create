package dev.nstut.questweft.create.coremod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** FLd6AfVl commits depot outputs before clearing the input in each supported catalyst branch. */
public final class FanTransformer implements IClassTransformer, Opcodes {
    private static final String FAN = "com/melonstudios/createlegacy/tileentity/TileEntityFan";
    static final String AIR = (FAN + "$AirCurrent").replace('/', '.');
    private static final String DEPOT = "com/melonstudios/createlegacy/tileentity/TileEntityDepot";
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";

    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !AIR.equals(transformedName)) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (MethodNode method : type.methods) {
            if (!method.name.equals("depotFunc") || !method.desc.equals("(L" + DEPOT + ";)V")) continue;
            List<MethodInsnNode> commits = new ArrayList<>();
            boolean output = false;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals(PressTransformer.HOOK)) return bytes;
                if (!call.owner.equals(DEPOT) || !call.desc.equals("(" + STACK + ")V")
                        || call.getOpcode() != INVOKEVIRTUAL) continue;
                if (call.name.equals("setOutput")) output = true;
                if (!call.name.equals("setStack")) continue;
                if (!output || call.getPrevious().getOpcode() != GETSTATIC) return bytes;
                commits.add(call);
                output = false;
            }
            if (commits.size() != 2 || output) return bytes;
            int input = method.maxLocals++;
            for (MethodInsnNode commit : commits) {
                InsnList before = new InsnList();
                before.add(new VarInsnNode(ALOAD, 1));
                before.add(new MethodInsnNode(INVOKEVIRTUAL, DEPOT, "getStack", "()" + STACK, false));
                before.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "capture",
                        "(" + STACK + ")" + STACK, false));
                before.add(new VarInsnNode(ASTORE, input));
                method.instructions.insertBefore(commit, before);
                InsnList after = new InsnList();
                after.add(new VarInsnNode(ALOAD, 0));
                after.add(new FieldInsnNode(GETFIELD, type.name, "fan", "L" + FAN + ";"));
                after.add(new VarInsnNode(ALOAD, 0));
                after.add(new FieldInsnNode(GETFIELD, type.name, "catalyst", "I"));
                after.add(new VarInsnNode(ALOAD, 1));
                after.add(new VarInsnNode(ALOAD, input));
                after.add(new MethodInsnNode(INVOKESTATIC, PressTransformer.HOOK, "fanned",
                        "(Lnet/minecraft/tileentity/TileEntity;IL" + DEPOT + ";" + STACK + ")V", false));
                method.instructions.insert(commit, after);
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

package dev.nstut.questweft.create.coremod;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** FLd6AfVl performs sawing during player interaction, not in the empty tile tick. */
public final class SawTransformer implements IClassTransformer, Opcodes {
    static final String BLOCK = "com.melonstudios.createlegacy.block.kinetic.BlockSaw";
    private static final String HOOK = "dev/nstut/questweft/create/PressCredit";
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";

    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !BLOCK.equals(transformedName)) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (MethodNode method : type.methods) {
            if (!method.name.equals("onBlockActivated") && !method.name.equals("func_180639_a")) continue;
            MethodInsnNode spawn = null, shrink = null, commit = null;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (!(i instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode)i;
                if (call.owner.equals(HOOK)) return bytes;
                if (call.owner.equals("net/minecraft/world/World") && call.desc.equals("(Lnet/minecraft/entity/Entity;)Z")
                        && (call.name.equals("func_72838_d") || call.name.equals("spawnEntity"))) {
                    if (spawn != null) return bytes;
                    spawn = call;
                }
                if (call.owner.equals("net/minecraft/item/ItemStack") && call.desc.equals("(I)V")
                        && (call.name.equals("func_190918_g") || call.name.equals("shrink"))) {
                    if (spawn == null || shrink != null || i.getPrevious().getOpcode() != ICONST_1) return bytes;
                    shrink = call;
                }
                if (call.owner.equals("com/melonstudios/createlegacy/tileentity/TileEntitySaw")
                        && call.name.equals("increaseIndex") && call.desc.equals("()V")) {
                    if (shrink == null || commit != null) return bytes;
                    commit = call;
                }
            }
            if (commit == null || spawn.getPrevious().getOpcode() != ALOAD || commit.getPrevious().getOpcode() != ALOAD)
                return bytes;
            // Do not propagate new locals through a branch or merge.
            for (AbstractInsnNode i = spawn.getNext(); i != commit; i = i.getNext())
                if (i instanceof JumpInsnNode || i instanceof FrameNode) return bytes;
            int accepted = method.maxLocals++;
            int input = method.maxLocals++;
            InsnList save = new InsnList();
            save.add(new InsnNode(DUP));
            save.add(new VarInsnNode(ISTORE, accepted));
            method.instructions.insert(spawn, save);
            InsnList capture = new InsnList();
            capture.add(new InsnNode(DUP2));
            capture.add(new InsnNode(POP));
            capture.add(new MethodInsnNode(INVOKESTATIC, HOOK, "capture", "(" + STACK + ")" + STACK, false));
            capture.add(new VarInsnNode(ASTORE, input));
            method.instructions.insertBefore(shrink, capture);
            InsnList emit = new InsnList();
            emit.add(new VarInsnNode(ALOAD, ((VarInsnNode)commit.getPrevious()).var));
            emit.add(new VarInsnNode(ALOAD, input));
            emit.add(new VarInsnNode(ALOAD, ((VarInsnNode)spawn.getPrevious()).var));
            emit.add(new VarInsnNode(ILOAD, accepted));
            emit.add(new MethodInsnNode(INVOKESTATIC, HOOK, "cut",
                    "(Lnet/minecraft/tileentity/TileEntity;" + STACK + "Lnet/minecraft/entity/item/EntityItem;Z)V", false));
            method.instructions.insert(commit, emit);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

package net.fly.acetylcholine_1_20_2.bootstrap;

import cpw.mods.modlauncher.serviceapi.ILaunchPluginService;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.EnumSet;

public class BootstrapLaunchPlugin implements ILaunchPluginService {

    private static final String MOD_SORTER = "net.minecraftforge.fml.loading.ModSorter";
    private static final String VERSION_SUPPORT_MATRIX = "net.minecraftforge.fml.loading.VersionSupportMatrix";

    @Override
    public String name() {
        return "acetylcholine.launchplugin.1.20.2";
    }

    @Override
    public EnumSet<Phase> handlesClass(Type classType, boolean isEmpty) {
        if (!CoreBootstrap.isActive()) {
            return EnumSet.noneOf(Phase.class);
        }
        String className = classType.getClassName();
        if (MOD_SORTER.equals(className) || VERSION_SUPPORT_MATRIX.equals(className)) {
            return EnumSet.of(Phase.BEFORE);
        }
        return EnumSet.noneOf(Phase.class);
    }

    @Override
    public boolean processClass(Phase phase, ClassNode classNode, Type classType, String reason) {
        boolean changed = false;
        if (MOD_SORTER.equals(classType.getClassName())) {
            changed |= patchModSorter(classNode);
        }
        if (VERSION_SUPPORT_MATRIX.equals(classType.getClassName())) {
            changed |= patchVersionSupportMatrix(classNode);
        }
        return changed;
    }

    private boolean patchModSorter(ClassNode classNode) {
        for (MethodNode method : classNode.methods) {
            if (!method.name.equals("modVersionNotContained") ||
                    !method.desc.equals("(Lnet/minecraftforge/forgespi/language/IModInfo$ModVersion;Ljava/util/Map;)Z")) {
                continue;
            }
            LabelNode continueLabel = new LabelNode();
            InsnList instructions = new InsnList();
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "net/minecraftforge/forgespi/language/IModInfo$ModVersion",
                    "getOwner", "()Lnet/minecraftforge/forgespi/language/IModInfo;", true));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "net/minecraftforge/forgespi/language/IModInfo",
                    "getModId", "()Ljava/lang/String;", true));
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "net/minecraftforge/forgespi/language/IModInfo$ModVersion",
                    "getModId", "()Ljava/lang/String;", true));
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "net/minecraftforge/forgespi/language/IModInfo$ModVersion",
                    "getVersionRange", "()Lorg/apache/maven/artifact/versioning/VersionRange;", true));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "java/lang/Object", "toString", "()Ljava/lang/String;", false));
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            instructions.add(new LdcInsnNode("minecraft"));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                    "java/util/Map", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", true));
            instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/fly/acetylcholine_1_20_2/bootstrap/VersionBypassHelper",
                    "shouldBypassDependency",
                    "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Object;)Z", false));
            instructions.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
            instructions.add(new InsnNode(Opcodes.ICONST_0));
            instructions.add(new InsnNode(Opcodes.IRETURN));
            instructions.add(continueLabel);
            method.instructions.insert(instructions);
            return true;
        }
        return false;
    }

    private boolean patchVersionSupportMatrix(ClassNode classNode) {
        for (MethodNode method : classNode.methods) {
            if (!method.name.equals("testVersionSupportMatrix") ||
                    !method.desc.equals("(Lorg/apache/maven/artifact/versioning/VersionRange;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/BiPredicate;)Z")) {
                continue;
            }
            LabelNode continueLabel = new LabelNode();
            InsnList instructions = new InsnList();
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                    "java/lang/Object", "toString", "()Ljava/lang/String;", false));
            instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "net/fly/acetylcholine_1_20_2/bootstrap/VersionBypassHelper",
                    "shouldBypassRange",
                    "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z", false));
            instructions.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
            instructions.add(new InsnNode(Opcodes.ICONST_1));
            instructions.add(new InsnNode(Opcodes.IRETURN));
            instructions.add(continueLabel);
            method.instructions.insert(instructions);
            return true;
        }
        return false;
    }
}

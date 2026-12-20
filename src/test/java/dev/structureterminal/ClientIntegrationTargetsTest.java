package dev.structureterminal;

import static org.junit.Assert.*;

import java.io.InputStream;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Dedicated servers do not load these mixin targets. Inspect their actual pinned bytecode without client startup. */
public class ClientIntegrationTargetsTest {

    private static ClassNode read(String owner) throws Exception {
        try (InputStream stream = ClientIntegrationTargetsTest.class.getResourceAsStream("/" + owner + ".class")) {
            assertNotNull(owner, stream);
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static MethodNode staticTarget(ClassNode owner, String name, String descriptor) {
        for (MethodNode method : owner.methods) {
            if (name.equals(method.name) && descriptor.equals(method.desc)) {
                assertTrue((method.access & Opcodes.ACC_STATIC) != 0);
                return method;
            }
        }
        throw new AssertionError(owner.name + "." + name + descriptor);
    }

    @Test
    public void machineAttributionHooks() throws Exception {
        String lookup = "(Lnet/minecraft/item/ItemStack;)Ljava/lang/String;";
        staticTarget(read("mcp/mobius/waila/utils/ModIdentification"), "nameFromStack", lookup);
        staticTarget(read("codechicken/nei/search/ModNameFilter"), "getModId", lookup);
    }

    @Test
    public void pastePreviewHasCacheAndHudInvocation() throws Exception {
        String base = "com/recursive_pineapple/matter_manipulator/common/items/manipulator/";
        ClassNode owner = read(base + "MMRenderer");
        assertTrue(
            owner.fields.stream()
                .anyMatch(
                    f -> "analysisCache".equals(f.name) && "Ljava/util/List;".equals(f.desc)
                        && (f.access & Opcodes.ACC_STATIC) != 0));
        MethodNode render = staticTarget(
            owner,
            "renderRegions",
            "(Lnet/minecraftforge/client/event/RenderWorldLastEvent;Lnet/minecraft/entity/player/EntityPlayer;L" + base
                + "MMState;L"
                + base
                + "ItemMatterManipulator;)V");
        for (AbstractInsnNode i : render.instructions.toArray()) {
            if (!(i instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) i;
            if (owner.name.equals(call.owner) && "showHudText".equals(call.name)
                && "(Ljava/lang/String;)V".equals(call.desc)
                && call.getOpcode() == Opcodes.INVOKESTATIC) return;
        }
        fail("Missing Matter Manipulator HUD call for BC range preview");
    }
}

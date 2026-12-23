import java.lang.instrument.*;
import java.security.ProtectionDomain;
import org.objectweb.asm.*;

/** Exercise the production clock callback at the exact published-core expression used by the mixin. */
public final class ClockTestAgent {
    public static void premain(String args, Instrumentation instrumentation) {
        instrumentation.addTransformer(new ClassFileTransformer() {
            public byte[] transform(ClassLoader loader, String name, Class<?> type, ProtectionDomain domain, byte[] bytes) {
                if (!name.equals("dev/spm/core/scene/CodedPlayback")) return null;
                int[] hooks = {0};
                ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9, writer) {
                    public MethodVisitor visitMethod(int access, String method, String descriptor, String signature, String[] exceptions) {
                        MethodVisitor parent = super.visitMethod(access, method, descriptor, signature, exceptions);
                        if (!method.equals("sample")) return parent;
                        return new MethodVisitor(Opcodes.ASM9, parent) {
                            public void visitMethodInsn(int opcode, String owner, String method, String descriptor, boolean itf) {
                                super.visitMethodInsn(opcode, owner, method, descriptor, itf);
                                if (owner.equals("java/lang/Math") && method.equals("max") && descriptor.equals("(DD)D") && hooks[0]++ == 0) {
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitVarInsn(Opcodes.ALOAD, 4);
                                    super.visitVarInsn(Opcodes.LLOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                            "cc/thonly/reverie_dreams/client/compat/ysm/NPCActionClock", "sample",
                                            "(DLjava/lang/Object;Ljava/lang/Object;J)D", false);
                                    System.setProperty("rd.clock.hook", "applied");
                                }
                            }
                        };
                    }
                }, 0);
                return writer.toByteArray();
            }
        });
    }
}

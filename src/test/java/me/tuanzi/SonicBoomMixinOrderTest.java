package me.tuanzi;

import net.fabricmc.loader.impl.launch.FabricLauncher;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SonicBoomMixinOrderTest {

    private static final String LIVING_ENTITY_CLASS = "net.minecraft.world.entity.LivingEntity";
    private static final String HURT_SERVER_NAME = "hurtServer";
    private static final String HURT_SERVER_DESC =
            "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z";

    @Test
    @DisplayName("真实 Mixin 转换字节码守卫：LivingEntity#hurtServer 注入调用顺序必须严格为 redirect -> passive -> BloodRage -> LivingEntityMixin -> isInvulnerableTo")
    void testLivingEntityHurtServerMixinOrder() throws Exception {
        FabricLauncher launcher = FabricLauncherBase.getLauncher();
        assertNotNull(launcher, "fabric-loader-junit 应已初始化 FabricLauncher");

        MixinEnvironment env = MixinEnvironment.getCurrentEnvironment();
        assertNotNull(env, "MixinEnvironment 不应为 null");

        Object activeTransformer = env.getActiveTransformer();
        assertInstanceOf(IMixinTransformer.class, activeTransformer,
                "activeTransformer 应为 IMixinTransformer 实例");
        IMixinTransformer transformer = (IMixinTransformer) activeTransformer;

        byte[] preMixinBytes = launcher.getClassByteArray(LIVING_ENTITY_CLASS, true);
        assertNotNull(preMixinBytes, "未能获取 LivingEntity 的 pre-Mixin 字节码");
        assertTrue(preMixinBytes.length > 0, "pre-Mixin 字节码不应为空");

        byte[] transformedBytes = transformer.transformClass(env, LIVING_ENTITY_CLASS, preMixinBytes);
        assertNotNull(transformedBytes, "Mixin 转换后的 LivingEntity 字节码不应为 null");
        assertTrue(transformedBytes.length > 0, "Mixin 转换后的 LivingEntity 字节码不应为空");

        ClassNode classNode = new ClassNode();
        new ClassReader(transformedBytes).accept(classNode, 0);

        MethodNode hurtServerMethod = classNode.methods.stream()
                .filter(m -> HURT_SERVER_NAME.equals(m.name) && HURT_SERVER_DESC.equals(m.desc))
                .findFirst()
                .orElse(null);
        assertNotNull(hurtServerMethod, "转换后的 LivingEntity 中应存在 hurtServer 方法");

        int idxRedirect = -1;
        int idxPassive = -1;
        int idxModifyHurt = -1;
        int idxOnHurtServer = -1;
        int idxIsInvulnerableTo = -1;

        List<String> methodCalls = new ArrayList<>();
        int insnCount = hurtServerMethod.instructions.size();
        for (int i = 0; i < insnCount; i++) {
            AbstractInsnNode insn = hurtServerMethod.instructions.get(i);
            if (insn instanceof MethodInsnNode methodInsn) {
                methodCalls.add(i + ":" + methodInsn.owner + "#" + methodInsn.name);
                if (idxRedirect < 0 && matchesInjectedMethod(methodInsn.name, "tuanzis_mod$redirectSonicBoomHurt")) {
                    idxRedirect = i;
                } else if (idxPassive < 0 && matchesInjectedMethod(methodInsn.name, "tuanzis_mod$applyPassiveSonicBoomReduction")) {
                    idxPassive = i;
                } else if (idxModifyHurt < 0 && matchesInjectedMethod(methodInsn.name, "tuanzis_mod$modifyHurtAmount")) {
                    idxModifyHurt = i;
                } else if (idxOnHurtServer < 0 && matchesInjectedMethod(methodInsn.name, "tuanzis_mod$onHurtServer")) {
                    idxOnHurtServer = i;
                } else if (idxIsInvulnerableTo < 0
                        && "isInvulnerableTo".equals(methodInsn.name)
                        && ("net/minecraft/world/entity/LivingEntity".equals(methodInsn.owner)
                        || "net/minecraft/world/entity/Entity".equals(methodInsn.owner))) {
                    idxIsInvulnerableTo = i;
                }
            }
        }

        String callSummary = "观测到的方法调用序列: " + String.join(", ", methodCalls.subList(0, Math.min(methodCalls.size(), 16)));

        assertTrue(idxRedirect >= 0, "未在 hurtServer 字节码中找到 redirectSonicBoomHurt 调用; " + callSummary);
        assertTrue(idxPassive >= 0, "未在 hurtServer 字节码中找到 applyPassiveSonicBoomReduction 调用; " + callSummary);
        assertTrue(idxModifyHurt >= 0, "未在 hurtServer 字节码中找到 modifyHurtAmount 调用; " + callSummary);
        assertTrue(idxOnHurtServer >= 0, "未在 hurtServer 字节码中找到 onHurtServer 调用; " + callSummary);
        assertTrue(idxIsInvulnerableTo >= 0, "未在 hurtServer 字节码中找到原版 isInvulnerableTo 调用; " + callSummary);

        assertTrue(idxRedirect < idxPassive,
                "redirectSonicBoomHurt (" + idxRedirect + ") 必须先于 applyPassiveSonicBoomReduction (" + idxPassive + "); " + callSummary);
        assertTrue(idxPassive < idxModifyHurt,
                "applyPassiveSonicBoomReduction (" + idxPassive + ") 必须先于 BloodRageDamageMixin#modifyHurtAmount (" + idxModifyHurt + "); " + callSummary);
        assertTrue(idxModifyHurt < idxOnHurtServer,
                "BloodRageDamageMixin#modifyHurtAmount (" + idxModifyHurt + ") 必须先于 LivingEntityMixin#onHurtServer (" + idxOnHurtServer + "); " + callSummary);
        assertTrue(idxOnHurtServer < idxIsInvulnerableTo,
                "全部 @At(\"HEAD\") 注入（最末为 onHurtServer@" + idxOnHurtServer + "）必须位于原版 isInvulnerableTo (" + idxIsInvulnerableTo + ") 之前; " + callSummary);
    }

    private static boolean matchesInjectedMethod(String actualName, String targetSuffix) {
        return actualName.equals(targetSuffix) || actualName.endsWith("$" + targetSuffix);
    }
}

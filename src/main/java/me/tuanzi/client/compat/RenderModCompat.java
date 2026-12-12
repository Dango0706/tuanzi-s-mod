package me.tuanzi.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * 可选客户端渲染模组（Iris / Sodium / Voxy）运行时兼容桥接器。
 * <p>
 * 通过静态延迟加载内部持有类（holder class）隔离所有 Iris / Sodium / Voxy 类引用，
 * 确保在未安装对应模组时不会触发 ClassNotFoundException / NoClassDefFoundError。
 */
@Environment(EnvType.CLIENT)
public final class RenderModCompat {

    private static final boolean IRIS_LOADED = FabricLoader.getInstance().isModLoaded("iris");
    private static final boolean SODIUM_LOADED = FabricLoader.getInstance().isModLoaded("sodium");
    // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
    // private static final boolean VOXY_LOADED = FabricLoader.getInstance().isModLoaded("voxy");

    private RenderModCompat() {
    }

    public static boolean isIrisLoaded() {
        return IRIS_LOADED;
    }

    public static boolean isSodiumLoaded() {
        return SODIUM_LOADED;
    }

    public static boolean isVoxyLoaded() {
        // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
        return false;
    }

    /**
     * 当前是否启用了 Voxy 远景 LOD 渲染。
     */
    public static boolean isVoxyRenderingEnabled() {
        // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
        // if (!VOXY_LOADED) {
        //     return false;
        // }
        // return VoxyAccess.isRenderingEnabled();
        return false;
    }

    /**
     * 当前是否启用了 Iris 光影包。
     */
    public static boolean isShaderPackInUse() {
        if (!IRIS_LOADED) {
            return false;
        }
        return IrisAccess.isShaderPackInUse();
    }

    /**
     * 当前是否正处于 Iris 阴影贴图（Shadow Pass）渲染阶段。
     */
    public static boolean isRenderingShadowPass() {
        if (!IRIS_LOADED) {
            return false;
        }
        return IrisAccess.isRenderingShadowPass();
    }

    /**
     * 获取当前 Iris 阴影渲染通道使用的视锥体（若未激活或不支持则返回 null）。
     */
    public static @Nullable Frustum getActiveShadowFrustum() {
        if (!IRIS_LOADED) {
            return null;
        }
        return IrisAccess.getActiveShadowFrustum();
    }

    /**
     * 获取当前光影包配置的阴影渲染距离（方块单位）；未提供时返回 {@link Integer#MAX_VALUE}。
     */
    public static int getShadowRenderDistanceBlocks() {
        if (!IRIS_LOADED) {
            return Integer.MAX_VALUE;
        }
        return IrisAccess.getShadowRenderDistanceBlocks();
    }

    /**
     * 在非 Shadow Pass 下查询 Sodium 的区块/遮挡可见性树，判断包围盒是否可能可见。
     * 未安装 Sodium、处于阴影通道或渲染器未就绪时保守返回 {@code true}。
     */
    public static boolean isBoxVisibleInSodium(AABB bounds) {
        if (!SODIUM_LOADED || bounds == null || isRenderingShadowPass()) {
            return true;
        }
        return SodiumAccess.isBoxVisible(bounds);
    }

    /**
     * 在非 Shadow Pass 下查询 Sodium 指定区块段是否已完成编译并就绪。
     * 未安装 Sodium、处于阴影通道或渲染器未就绪时保守返回 {@code true}。
     */
    public static boolean isSectionReadyInSodium(int sectionX, int sectionY, int sectionZ) {
        if (!SODIUM_LOADED || isRenderingShadowPass()) {
            return true;
        }
        return SodiumAccess.isSectionReady(sectionX, sectionY, sectionZ);
    }

    private static final class IrisAccess {
        private static boolean isShaderPackInUse() {
            try {
                return IrisApi.getInstance().isShaderPackInUse();
            } catch (Throwable ignored) {
                return false;
            }
        }

        private static boolean isRenderingShadowPass() {
            try {
                return IrisApi.getInstance().isRenderingShadowPass();
            } catch (Throwable ignored) {
                return false;
            }
        }

        private static @Nullable Frustum getActiveShadowFrustum() {
            try {
                return ShadowRenderer.FRUSTUM;
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static int getShadowRenderDistanceBlocks() {
            try {
                int chunks = ShadowRenderer.renderDistance;
                return chunks > 0 ? Math.max(16, chunks * 16) : Integer.MAX_VALUE;
            } catch (Throwable ignored) {
                return Integer.MAX_VALUE;
            }
        }
    }

    private static final class SodiumAccess {
        private static boolean isBoxVisible(AABB bounds) {
            try {
                net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer renderer =
                        net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer.instanceNullable();
                if (renderer == null) {
                    return true;
                }
                return renderer.isBoxVisible(
                        bounds.minX, bounds.minY, bounds.minZ,
                        bounds.maxX, bounds.maxY, bounds.maxZ
                );
            } catch (Throwable ignored) {
                return true;
            }
        }

        private static boolean isSectionReady(int sectionX, int sectionY, int sectionZ) {
            try {
                net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer renderer =
                        net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer.instanceNullable();
                if (renderer == null) {
                    return true;
                }
                return renderer.isSectionReady(sectionX, sectionY, sectionZ);
            } catch (Throwable ignored) {
                return true;
            }
        }
    }

    // 暂时注释：等待 Voxy 更新至 Minecraft 26.4
    // private static final class VoxyAccess {
    //     private static boolean isRenderingEnabled() {
    //         try {
    //             return me.cortex.voxy.client.config.VoxyConfig.CONFIG != null
    //                     && me.cortex.voxy.client.config.VoxyConfig.CONFIG.isRenderingEnabled();
    //         } catch (Throwable ignored) {
    //             return false;
    //         }
    //     }
    // }
}

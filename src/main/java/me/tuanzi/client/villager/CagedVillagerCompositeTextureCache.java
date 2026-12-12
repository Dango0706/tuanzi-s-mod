package me.tuanzi.client.villager;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import me.tuanzi.Tuanzis_mod;
import me.tuanzi.util.ModLog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.metadata.animation.VillagerMetadataSection;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 笼内村民单通道合成纹理缓存。
 * <p>
 * 将原版 4 层村民渲染（Base + Biome Type + Profession + Level Badge）按组合键在 CPU 侧一次性合成并上传为单张
 * {@link TextureResources}，使渲染提交阶段由 4 次模型绘制合并为 1 次，且同一职业/群系/等级组合自动合批。
 */
@Environment(EnvType.CLIENT)
public final class CagedVillagerCompositeTextureCache {

    private static final Identifier VILLAGER_BASE_LOCATION = Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
    private static final Identifier VILLAGER_BABY_LOCATION = Identifier.withDefaultNamespace("textures/entity/villager/villager_baby.png");
    private static final Int2ObjectMap<Identifier> LEVEL_LOCATIONS = new Int2ObjectOpenHashMap<>();

    static {
        LEVEL_LOCATIONS.put(1, Identifier.withDefaultNamespace("stone"));
        LEVEL_LOCATIONS.put(2, Identifier.withDefaultNamespace("iron"));
        LEVEL_LOCATIONS.put(3, Identifier.withDefaultNamespace("gold"));
        LEVEL_LOCATIONS.put(4, Identifier.withDefaultNamespace("emerald"));
        LEVEL_LOCATIONS.put(5, Identifier.withDefaultNamespace("diamond"));
    }

    private record CacheKey(
            boolean isBaby,
            Identifier typeId,
            Identifier professionId,
            int level
    ) {
    }

    private record CachedEntry(Identifier id, TextureResources resources) {
    }

    private static final Map<CacheKey, Optional<CachedEntry>> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<Identifier, VillagerMetadataSection.Hat> TYPE_HAT_CACHE = new ConcurrentHashMap<>();
    private static final Map<Identifier, VillagerMetadataSection.Hat> PROFESSION_HAT_CACHE = new ConcurrentHashMap<>();

    private CagedVillagerCompositeTextureCache() {
    }

    /**
     * 获取或烘焙指定村民外观对应的单张合成纹理标识符。
     * 若资源缺失或烘焙失败，返回 {@code null} 并自动回退至原版 4 层渲染。
     */
    public static @Nullable Identifier getOrCreate(@Nullable VillagerData data, boolean isBaby) {
        if (data == null) {
            return null;
        }
        ResourceKey<VillagerType> typeKey = data.type().unwrapKey().orElse(null);
        ResourceKey<VillagerProfession> profKey = data.profession().unwrapKey().orElse(null);
        if (typeKey == null || profKey == null) {
            return null;
        }
        int level = isBaby ? 0 : Math.clamp(data.level(), 1, LEVEL_LOCATIONS.size());
        CacheKey key = new CacheKey(isBaby, typeKey.identifier(), profKey.identifier(), level);

        Optional<CachedEntry> cached = TEXTURE_CACHE.get(key);
        if (cached != null) {
            return cached.map(CachedEntry::id).orElse(null);
        }

        Optional<CachedEntry> baked = bakeAndRegister(key, data.profession());
        TEXTURE_CACHE.put(key, baked);
        return baked.map(CachedEntry::id).orElse(null);
    }

    /**
     * 资源包重载或需要释放显存时清空缓存并释放已注册的动态纹理。
     */
    public static void clear() {
        int released = 0;
        Minecraft minecraft = Minecraft.getInstance();
        TextureManager textureManager = minecraft != null ? minecraft.getTextureManager() : null;
        for (Optional<CachedEntry> entry : TEXTURE_CACHE.values()) {
            if (entry.isPresent()) {
                if (textureManager != null) {
                    textureManager.release(entry.get().id());
                }
                entry.get().resources().close();
                released++;
            }
        }
        TEXTURE_CACHE.clear();
        TYPE_HAT_CACHE.clear();
        PROFESSION_HAT_CACHE.clear();
        if (released > 0) {
            ModLog.debug("[CagedVillager] 已清理并释放 " + released + " 张笼内村民单通道合成纹理缓存。");
        }
    }

    private static Optional<CachedEntry> bakeAndRegister(CacheKey key, Holder<VillagerProfession> profession) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return Optional.empty();
        }
        ResourceManager resourceManager = minecraft.getResourceManager();
        TextureManager textureManager = minecraft.getTextureManager();
        if (resourceManager == null || textureManager == null) {
            return Optional.empty();
        }

        Identifier baseId = key.isBaby() ? VILLAGER_BABY_LOCATION : VILLAGER_BASE_LOCATION;
        Identifier typeTextureId = buildVillagerTextureId(key.isBaby() ? "baby" : "type", key.typeId());
        boolean hasProfession = !key.isBaby() && !profession.is(VillagerProfession.NONE);
        boolean hasLevel = hasProfession && !profession.is(VillagerProfession.NITWIT);

        Identifier professionTextureId = hasProfession ? buildVillagerTextureId("profession", key.professionId()) : null;
        Identifier levelTextureId = hasLevel ? buildVillagerTextureId("profession_level", LEVEL_LOCATIONS.get(key.level())) : null;

        try (
                NativeImage baseImg = loadImage(resourceManager, baseId);
                NativeImage typeImg = loadImage(resourceManager, typeTextureId);
                NativeImage profImg = professionTextureId != null ? loadImage(resourceManager, professionTextureId) : null;
                NativeImage levelImg = levelTextureId != null ? loadImage(resourceManager, levelTextureId) : null
        ) {
            if (baseImg == null || typeImg == null) {
                return Optional.empty();
            }

            int width = Math.max(baseImg.getWidth(), typeImg.getWidth());
            int height = Math.max(baseImg.getHeight(), typeImg.getHeight());
            if (profImg != null) {
                width = Math.max(width, profImg.getWidth());
                height = Math.max(height, profImg.getHeight());
            }
            if (levelImg != null) {
                width = Math.max(width, levelImg.getWidth());
                height = Math.max(height, levelImg.getHeight());
            }

            boolean typeHatVisible = true;
            if (!key.isBaby()) {
                VillagerMetadataSection.Hat typeHat = getHatData(resourceManager, TYPE_HAT_CACHE, "type", key.typeId());
                VillagerMetadataSection.Hat profHat = getHatData(resourceManager, PROFESSION_HAT_CACHE, "profession", key.professionId());
                typeHatVisible = profHat == VillagerMetadataSection.Hat.NONE
                        || (profHat == VillagerMetadataSection.Hat.PARTIAL && typeHat != VillagerMetadataSection.Hat.FULL);
            }

            try (NativeImage composite = new NativeImage(width, height, true)) {
                copyScaled(baseImg, composite);
                overlayImage(composite, typeImg, !key.isBaby() && !typeHatVisible);
                if (profImg != null) {
                    overlayImage(composite, profImg, false);
                }
                if (levelImg != null) {
                    overlayImage(composite, levelImg, false);
                }

                String dynamicPath = "dynamic/caged_villager/"
                        + (key.isBaby() ? "baby_" : "adult_")
                        + sanitizeIdSegment(key.typeId()) + "_"
                        + sanitizeIdSegment(key.professionId()) + "_"
                        + key.level();
                Identifier outId = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, dynamicPath);
                TextureResources resources = TextureResources.from2dImage(() -> "tuanzis_mod:" + dynamicPath, composite);
                textureManager.registerProvider(outId, new ExternalTextureProvider(resources));
                ModLog.debug("[CagedVillager] 首次烘焙笼内村民合成纹理: " + outId + " (" + width + "x" + height + ", typeHatVisible=" + typeHatVisible + ")");
                return Optional.of(new CachedEntry(outId, resources));
            }
        } catch (Throwable t) {
            ModLog.debug("[CagedVillager] 合成村民纹理失败，回退原版多层渲染: key=" + key + " -> " + t.getMessage());
            return Optional.empty();
        }
    }

    private static Identifier buildVillagerTextureId(String category, Identifier key) {
        return key.withPath(path -> "textures/entity/villager/" + category + "/" + path + ".png");
    }

    private static @Nullable NativeImage loadImage(ResourceManager resourceManager, Identifier location) throws IOException {
        Optional<Resource> resource = resourceManager.getResource(location);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open()) {
            return NativeImage.read(in);
        }
    }

    private static VillagerMetadataSection.Hat getHatData(
            ResourceManager resourceManager,
            Map<Identifier, VillagerMetadataSection.Hat> cache,
            String category,
            Identifier id
    ) {
        return cache.computeIfAbsent(id, key -> resourceManager.getResource(buildVillagerTextureId(category, key))
                .flatMap(resource -> {
                    try {
                        return resource.metadata().getSection(VillagerMetadataSection.TYPE).map(VillagerMetadataSection::hat);
                    } catch (IOException ignored) {
                        return Optional.empty();
                    }
                })
                .orElse(VillagerMetadataSection.Hat.NONE));
    }

    private static void copyScaled(NativeImage src, NativeImage dst) {
        int sw = src.getWidth();
        int sh = src.getHeight();
        int dw = dst.getWidth();
        int dh = dst.getHeight();
        boolean sameSize = (sw == dw && sh == dh);
        for (int y = 0; y < dh; y++) {
            int sy = sameSize ? y : (y * sh) / dh;
            for (int x = 0; x < dw; x++) {
                int sx = sameSize ? x : (x * sw) / dw;
                dst.setPixel(x, y, src.getPixel(sx, sy));
            }
        }
    }

    private static void overlayImage(NativeImage dst, NativeImage src, boolean maskAdultHeadAndHat) {
        int sw = src.getWidth();
        int sh = src.getHeight();
        int dw = dst.getWidth();
        int dh = dst.getHeight();
        boolean sameSize = (sw == dw && sh == dh);
        for (int y = 0; y < dh; y++) {
            int sy = sameSize ? y : (y * sh) / dh;
            for (int x = 0; x < dw; x++) {
                if (maskAdultHeadAndHat && isAdultHeadOrHatUv(x, y, dw, dh)) {
                    continue;
                }
                int sx = sameSize ? x : (x * sw) / dw;
                int srcArgb = src.getPixel(sx, sy);
                if ((srcArgb >>> 24) == 0) {
                    continue;
                }
                int dstArgb = dst.getPixel(x, y);
                dst.setPixel(x, y, blendArgbOver(dstArgb, srcArgb));
            }
        }
    }

    /**
     * 判定像素坐标是否位于成人 {@code VillagerModel} 的头部、鼻部或帽子/帽檐 UV 区域。
     * 对应 {@code noHatModel} 裁剪掉 head 递归子树后被跳过绘制的区域，与身体/外套/手臂/腿部 UV 严格不相交。
     */
    public static boolean isAdultHeadOrHatUv(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return false;
        }
        return y * 64 < 18 * height || (x * 64 >= 30 * width && y * 64 >= 47 * height);
    }

    /**
     * 标准 Porter-Duff Source-Over ARGB 像素混合（供混合分辨率材质层叠加与单测复用）。
     */
    public static int blendArgbOver(int dstArgb, int srcArgb) {
        int srcA = (srcArgb >>> 24) & 0xFF;
        if (srcA == 0) {
            return dstArgb;
        }
        if (srcA == 255) {
            return srcArgb;
        }
        int dstA = (dstArgb >>> 24) & 0xFF;
        if (dstA == 0) {
            return srcArgb;
        }

        int invSrcA = 255 - srcA;
        int outA = srcA + (dstA * invSrcA + 127) / 255;
        if (outA <= 0) {
            return 0;
        }

        int srcR = (srcArgb >>> 16) & 0xFF;
        int srcG = (srcArgb >>> 8) & 0xFF;
        int srcB = srcArgb & 0xFF;

        int dstR = (dstArgb >>> 16) & 0xFF;
        int dstG = (dstArgb >>> 8) & 0xFF;
        int dstB = dstArgb & 0xFF;

        int outR = (srcR * srcA * 255 + dstR * dstA * invSrcA + (outA * 255) / 2) / (outA * 255);
        int outG = (srcG * srcA * 255 + dstG * dstA * invSrcA + (outA * 255) / 2) / (outA * 255);
        int outB = (srcB * srcA * 255 + dstB * dstA * invSrcA + (outA * 255) / 2) / (outA * 255);

        return (Math.min(255, outA) << 24)
                | (Math.min(255, outR) << 16)
                | (Math.min(255, outG) << 8)
                | Math.min(255, outB);
    }

    /**
     * 将 Identifier 规整为合法的资源路径片段（仅保留 {@code [a-z0-9._-]}）。
     */
    public static String sanitizeIdSegment(Identifier id) {
        String raw = id.getNamespace() + "_" + id.getPath();
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '.' || ch == '_' || ch == '-') {
                sb.append(ch);
            } else if (ch >= 'A' && ch <= 'Z') {
                sb.append((char) (ch + 32));
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }
}

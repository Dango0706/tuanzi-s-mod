package me.tuanzi.client.renderer;

import me.tuanzi.util.ModLog;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class GhostRenderRegistry {
    private static final Map<GhostLookupKey, RenderType> lookupCache = new ConcurrentHashMap<>();
    private static final Map<RenderType, GhostRenderInfo> registry = new ConcurrentHashMap<>();
    private static final Map<RenderType, Optional<Identifier>> textureCache = new ConcurrentHashMap<>();

    public static RenderType getOrCreateGhostType(RenderType original, float alpha) {
        if (original == null) {
            return Sheets.translucentBlockItemSheet();
        }
        int alphaBucket = Math.round(alpha * 100.0f);
        GhostLookupKey key = new GhostLookupKey(original, alphaBucket);
        RenderType cached = lookupCache.get(key);
        if (cached != null) {
            return cached;
        }

        RenderType ghostType = convertToTranslucent(original);
        lookupCache.putIfAbsent(key, ghostType);
        registry.putIfAbsent(ghostType, new GhostRenderInfo(original, alpha));
        ModLog.debug("[GhostRenderRegistry] 映射半透明渲染类型: " + original + " -> " + ghostType + " (alpha=" + alpha + ")");
        return ghostType;
    }

    public static void registerGhostType(RenderType ghostType, RenderType original, float alpha) {
        registry.put(ghostType, new GhostRenderInfo(original, alpha));
        lookupCache.put(new GhostLookupKey(original, Math.round(alpha * 100.0f)), ghostType);
    }

    private static RenderType convertToTranslucent(RenderType original) {
        if (original == Sheets.cutoutBlockItemSheet() || original == Sheets.translucentBlockItemSheet()) {
            return Sheets.translucentBlockItemSheet();
        }
        if (original == Sheets.cutoutItemSheet() || original == Sheets.translucentItemSheet()) {
            return Sheets.translucentItemSheet();
        }
        if (original.hasBlending()) {
            return original;
        }

        String name = original.toString();
        Identifier texture = getTextureLocation(original);

        if (texture != null) {
            if (texture.equals(TextureAtlas.LOCATION_BLOCKS)) {
                if (name.contains("entity") && !name.contains("item")) {
                    return RenderTypes.entityTranslucent(texture);
                }
                return Sheets.translucentBlockItemSheet();
            }
            if (name.contains("item")) {
                return RenderTypes.itemTranslucent(texture);
            }
            return RenderTypes.entityTranslucent(texture);
        }

        if (name.contains("block") || name.contains("moving_block") || name.contains("solid") || name.contains("cutout")) {
            return Sheets.translucentBlockItemSheet();
        }

        return original;
    }

    public static Identifier getTextureLocation(RenderType renderType) {
        if (renderType == null) return null;
        return textureCache.computeIfAbsent(renderType, GhostRenderRegistry::resolveTextureLocationReflective).orElse(null);
    }

    private static Optional<Identifier> resolveTextureLocationReflective(RenderType renderType) {
        try {
            Field stateField = null;
            for (Field f : RenderType.class.getDeclaredFields()) {
                if (RenderSetup.class.isAssignableFrom(f.getType())) {
                    stateField = f;
                    break;
                }
            }
            if (stateField != null) {
                stateField.setAccessible(true);
                RenderSetup state = (RenderSetup) stateField.get(renderType);
                if (state != null) {
                    Field texturesField = null;
                    for (Field f : RenderSetup.class.getDeclaredFields()) {
                        if (Map.class.isAssignableFrom(f.getType())) {
                            texturesField = f;
                            break;
                        }
                    }
                    if (texturesField != null) {
                        texturesField.setAccessible(true);
                        Map<?, ?> texturesMap = (Map<?, ?>) texturesField.get(state);
                        if (texturesMap != null) {
                            Object binding = texturesMap.get("Sampler0");
                            if (binding != null) {
                                for (Field bf : binding.getClass().getDeclaredFields()) {
                                    if (Identifier.class.isAssignableFrom(bf.getType())) {
                                        bf.setAccessible(true);
                                        return Optional.ofNullable((Identifier) bf.get(binding));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return Optional.empty();
    }

    public static GhostRenderInfo getInfo(RenderType renderType) {
        return registry.get(renderType);
    }

    private record GhostLookupKey(RenderType original, int alphaBucket) {
    }

    public static class GhostRenderInfo {
        public final RenderType original;
        public final float alpha;

        public GhostRenderInfo(RenderType original, float alpha) {
            this.original = original;
            this.alpha = alpha;
        }
    }
}

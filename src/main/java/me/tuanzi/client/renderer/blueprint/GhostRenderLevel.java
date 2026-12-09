package me.tuanzi.client.renderer.blueprint;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import me.tuanzi.block.ColorBlock;
import me.tuanzi.block.ColorSlab;
import me.tuanzi.block.ColorStairs;
import me.tuanzi.block.entity.ColorBlockBlockEntity;
import me.tuanzi.block.entity.ColorSlabBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * 供世界蓝图虚影 16³ 子块烘焙使用的只读 BlockAndTintGetter：
 * 1) 仅暴露“当前切层可见且世界尚为空白/未抑制”的待建造虚影方块，确保跨子块邻接面可正确剔除；
 * 2) 从旋转/镜像变换后的方块实体 NBT 映射提供 ColorBlock/ColorSlab/ColorStairs 真实染料颜色；
 * 3) 提供满亮度 (15) 与默认群系染色。
 */
@Environment(EnvType.CLIENT)
public class GhostRenderLevel implements BlockAndTintGetter {

    private static final int DEFAULT_WATER_COLOR = 0xFF3F76E4;
    private static final int DEFAULT_GRASS_COLOR = 0xFF79C05A;
    private static final int DEFAULT_DRY_FOLIAGE_COLOR = 0xFFA37B46;

    private final int width;
    private final int height;
    private final int length;
    private final Long2ObjectMap<BlockState> targetStates;
    private final Long2ObjectMap<CompoundTag> teNbtMap;
    private final ClientLevel worldLevel;
    private final BlockPos.MutableBlockPos scratchWorldPos = new BlockPos.MutableBlockPos();

    private int rootX;
    private int rootY;
    private int rootZ;
    private int maxLayer;
    private boolean singleLayerMode;
    private boolean smartAssistance;

    public GhostRenderLevel(
            int width,
            int height,
            int length,
            Long2ObjectMap<BlockState> targetStates,
            Long2ObjectMap<CompoundTag> teNbtMap,
            ClientLevel worldLevel
    ) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.length = Math.max(1, length);
        this.targetStates = targetStates;
        this.teNbtMap = teNbtMap;
        this.worldLevel = worldLevel;
    }

    public void configureFrameContext(
            int rootX, int rootY, int rootZ,
            int maxLayer, boolean singleLayerMode, boolean smartAssistance
    ) {
        this.rootX = rootX;
        this.rootY = rootY;
        this.rootZ = rootZ;
        this.maxLayer = maxLayer;
        this.singleLayerMode = singleLayerMode;
        this.smartAssistance = smartAssistance;
    }

    public boolean isPendingGhostAt(int rx, int ry, int rz) {
        return getPendingGhostState(rx, ry, rz) != null;
    }

    public @Nullable BlockState getPendingGhostState(int rx, int ry, int rz) {
        if (rx < 0 || rx >= width || ry < 0 || ry >= height || rz < 0 || rz >= length) {
            return null;
        }
        if (!GhostChunkedMesh.shouldRenderLayer(ry, maxLayer, singleLayerMode)) {
            return null;
        }
        BlockState target = targetStates.get(GhostChunkedMesh.packLocalPos(rx, ry, rz));
        if (target == null) {
            return null;
        }
        if (smartAssistance) {
            scratchWorldPos.set(rootX + rx, rootY + ry, rootZ + rz);
            BlockState worldState = worldLevel.getBlockState(scratchWorldPos);
            if (!worldState.isAir()) {
                return null;
            }
        }
        return target;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState pending = getPendingGhostState(pos.getX(), pos.getY(), pos.getZ());
        return pending != null ? pending : Blocks.AIR.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return CardinalLighting.DEFAULT;
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return LevelLightEngine.EMPTY;
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return 15;
    }

    @Override
    public int getRawBrightness(BlockPos pos, int darkening) {
        return 15;
    }

    @Override
    public boolean canSeeSky(BlockPos pos) {
        return true;
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        if (color == BiomeColors.WATER_COLOR_RESOLVER) {
            return DEFAULT_WATER_COLOR;
        }
        if (color == BiomeColors.GRASS_COLOR_RESOLVER) {
            int grass = GrassColor.getDefaultColor();
            return (grass & 0x00FFFFFF) == 0 ? DEFAULT_GRASS_COLOR : ARGB.opaque(grass);
        }
        if (color == BiomeColors.FOLIAGE_COLOR_RESOLVER) {
            return ARGB.opaque(FoliageColor.FOLIAGE_DEFAULT);
        }
        if (color == BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER) {
            return DEFAULT_DRY_FOLIAGE_COLOR;
        }
        return -1;
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        if (pos == null) {
            return null;
        }
        BlockState state = getPendingGhostState(pos.getX(), pos.getY(), pos.getZ());
        if (state == null) {
            return null;
        }
        Block block = state.getBlock();
        long key = GhostChunkedMesh.packLocalPos(pos.getX(), pos.getY(), pos.getZ());
        CompoundTag nbt = teNbtMap.get(key);
        if (block instanceof ColorBlock || block instanceof ColorStairs) {
            ColorBlockBlockEntity be = new ColorBlockBlockEntity(pos.immutable(), state);
            be.setPreviewColor(nbt != null ? (nbt.getIntOr("Color", 0xFFFFFF) & 0xFFFFFF) : 0xFFFFFF);
            return be;
        }
        if (block instanceof ColorSlab) {
            ColorSlabBlockEntity be = new ColorSlabBlockEntity(pos.immutable(), state);
            if (nbt != null) {
                be.setPreviewColors(
                        nbt.getIntOr("BottomColor", 0xFFFFFF) & 0xFFFFFF,
                        nbt.getIntOr("TopColor", 0xFFFFFF) & 0xFFFFFF,
                        nbt.getBooleanOr("BottomSet", false),
                        nbt.getBooleanOr("TopSet", false)
                );
            }
            return be;
        }
        return null;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public int getMinY() {
        return 0;
    }
}

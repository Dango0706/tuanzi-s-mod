package me.tuanzi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.tuanzi.client.compat.RenderModCompat;
import me.tuanzi.client.renderer.PrintedModelBlockEntityRenderer;
import me.tuanzi.client.renderer.blueprint.GhostChunkedMesh;
import me.tuanzi.util.LitematicaParser;
import me.tuanzi.util.ModLog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public class ClientGhostManager {

    private static final double STRUCTURE_OUTLINE_MAX_DISTANCE = 160.0;

    private static @Nullable GhostChunkedMesh chunkedMesh = null;
    private static CompoundTag activeBlueprintTag = null;
    private static BlockPos basePos = null;
    private static BlockPos offset = BlockPos.ZERO;
    private static int rotationIdx = 0;
    private static boolean mirrored = false;
    private static boolean isHidden = false;
    private static int maxLayer = 0;
    private static boolean singleLayerMode = false;
    private static boolean smartAssistance = true;
    private static boolean boundToHeldItem = false;
    private static int structureWidth = 0;
    private static int structureHeight = 0;
    private static int structureLength = 0;
    private static ItemStack lastCheckedStack = ItemStack.EMPTY;
    private static boolean loggedOnce = false;

    public static void toggleVisibility() {
        isHidden = !isHidden;
        ModLog.debug("[ClientGhostManager] 切换虚影可见性: isHidden=" + isHidden);
    }

    public static boolean isHidden() {
        return isHidden;
    }

    public static void setHidden(boolean hidden) {
        isHidden = hidden;
    }

    public static boolean isSmartAssistance() {
        return smartAssistance;
    }

    public static void setSmartAssistance(boolean enabled) {
        if (smartAssistance != enabled) {
            smartAssistance = enabled;
            if (chunkedMesh != null) {
                chunkedMesh.markAllDirty();
            }
        }
        ModLog.debug("[ClientGhostManager] 智能建造纠错辅助: " + smartAssistance);
    }

    public static void setLayerSlicing(int layer, boolean singleLayer) {
        int maxAllowed = Math.max(0, structureHeight - 1);
        int clamped = Math.clamp(layer, 0, maxAllowed);
        boolean changed = maxLayer != clamped || singleLayerMode != singleLayer;
        maxLayer = clamped;
        singleLayerMode = singleLayer;
        if (changed && chunkedMesh != null) {
            chunkedMesh.markAllDirty();
        }
        ModLog.debug("[ClientGhostManager] 切层更新: maxLayer=" + maxLayer + "/" + maxAllowed + ", singleLayerMode=" + singleLayerMode);
    }

    public static int getMaxLayer() {
        return maxLayer;
    }

    public static boolean isSingleLayerMode() {
        return singleLayerMode;
    }

    public static BlockPos getBasePos() {
        return basePos;
    }

    public static BlockPos getOffset() {
        return offset;
    }

    public static int getRotationIdx() {
        return rotationIdx;
    }

    public static boolean isMirrored() {
        return mirrored;
    }

    public static int getStructureWidth() {
        return structureWidth;
    }

    public static int getStructureHeight() {
        return structureHeight;
    }

    public static int getStructureLength() {
        return structureLength;
    }

    public static CompoundTag getActiveBlueprintTag() {
        return activeBlueprintTag;
    }

    public static boolean hasActiveGhost() {
        return basePos != null && chunkedMesh != null && !chunkedMesh.isEmpty();
    }

    public static boolean isBoundToHeldItem() {
        return boundToHeldItem;
    }

    public static void onWorldBlockChanged(BlockPos worldPos) {
        if (basePos == null || chunkedMesh == null || worldPos == null) {
            return;
        }
        int rootX = basePos.getX() + offset.getX();
        int rootY = basePos.getY() + offset.getY();
        int rootZ = basePos.getZ() + offset.getZ();
        chunkedMesh.markWorldBlockDirty(worldPos.getX(), worldPos.getY(), worldPos.getZ(), rootX, rootY, rootZ);
    }

    public static void onWorldChunkLoaded(int chunkMinX, int chunkMinZ) {
        if (basePos == null || chunkedMesh == null) {
            return;
        }
        int rootX = basePos.getX() + offset.getX();
        int rootY = basePos.getY() + offset.getY();
        int rootZ = basePos.getZ() + offset.getZ();
        chunkedMesh.markWorldChunkDirty(chunkMinX, chunkMinZ, rootX, rootY, rootZ);
    }

    public static void clearGhosts() {
        if (basePos != null || chunkedMesh != null) {
            ModLog.debug("[ClientGhostManager] 已清除世界蓝图虚影");
        }
        loggedOnce = false;
        chunkedMesh = null;
        activeBlueprintTag = null;
        basePos = null;
        offset = BlockPos.ZERO;
        rotationIdx = 0;
        mirrored = false;
        boundToHeldItem = false;
        structureWidth = 0;
        structureHeight = 0;
        structureLength = 0;
        maxLayer = 0;
        singleLayerMode = false;
        lastCheckedStack = ItemStack.EMPTY;
    }

    public static void setGhost(CompoundTag blueprintTag, BlockPos base, BlockPos off, int rot, boolean mir) {
        setGhostInternal(blueprintTag, base, off, rot, mir, false);
    }

    private static void setGhostInternal(CompoundTag blueprintTag, BlockPos base, BlockPos off, int rot, boolean mir, boolean fromHeldItem) {
        loggedOnce = false;
        if (blueprintTag == null || !blueprintTag.contains("Width")) {
            clearGhosts();
            return;
        }

        activeBlueprintTag = LitematicaParser.expandBlueprintTag(blueprintTag.copy());
        basePos = base;
        offset = off != null ? off : BlockPos.ZERO;
        rotationIdx = (rot % 4 + 4) % 4;
        mirrored = mir;
        isHidden = false;
        boundToHeldItem = fromHeldItem;

        rebuildGhostBlocks();
        maxLayer = Math.max(0, structureHeight - 1);
        singleLayerMode = false;
        int blockCount = chunkedMesh != null ? chunkedMesh.getTotalBlockCount() : 0;
        ModLog.debug("[ClientGhostManager] 激活蓝图虚影: basePos=" + basePos + ", offset=" + offset
                + ", rot=" + rotationIdx + ", mir=" + mirrored + ", blocks=" + blockCount
                + ", size=" + structureWidth + "x" + structureHeight + "x" + structureLength
                + ", boundToHeldItem=" + boundToHeldItem);
    }

    public static void updateTransform(BlockPos newOffset, int newRot, boolean newMir) {
        BlockPos normalizedOff = newOffset != null ? newOffset : BlockPos.ZERO;
        boolean offsetChanged = !normalizedOff.equals(offset);
        offset = normalizedOff;
        int normalizedRot = (newRot % 4 + 4) % 4;
        if (rotationIdx != normalizedRot || mirrored != newMir) {
            rotationIdx = normalizedRot;
            mirrored = newMir;
            rebuildGhostBlocks();
        } else if (offsetChanged && chunkedMesh != null) {
            chunkedMesh.markAllDirty();
        }
        if (structureHeight > 0) {
            maxLayer = Math.clamp(maxLayer, 0, structureHeight - 1);
        }
        ModLog.debug("[ClientGhostManager] 更新虚影变换: offset=" + offset + ", rot=" + rotationIdx
                + ", mir=" + mirrored + ", size=" + structureWidth + "x" + structureHeight + "x" + structureLength);
    }

    private static int transformX(int x, int z, int width, int length, Rotation rot, boolean mir) {
        int rx = switch (rot) {
            case CLOCKWISE_90 -> length - 1 - z;
            case CLOCKWISE_180 -> width - 1 - x;
            case COUNTERCLOCKWISE_90 -> z;
            default -> x;
        };
        if (mir) {
            int wRot = (rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90) ? length : width;
            rx = wRot - 1 - rx;
        }
        return rx;
    }

    private static int transformZ(int x, int z, int width, int length, Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> length - 1 - z;
            case COUNTERCLOCKWISE_90 -> width - 1 - x;
            default -> z;
        };
    }

    private static void rebuildGhostBlocks() {
        chunkedMesh = null;
        if (activeBlueprintTag == null) return;

        int width = activeBlueprintTag.getIntOr("Width", 0);
        int height = activeBlueprintTag.getIntOr("Height", 0);
        int length = activeBlueprintTag.getIntOr("Length", 0);
        ListTag palette = activeBlueprintTag.getListOrEmpty("Palette");
        int[] blocks = activeBlueprintTag.getIntArray("Blocks").orElse(new int[0]);

        if (blocks.length == 0 || palette.isEmpty() || width <= 0 || height <= 0 || length <= 0) return;

        Rotation rot = Rotation.values()[rotationIdx % 4];
        Mirror mir = mirrored ? Mirror.LEFT_RIGHT : Mirror.NONE;

        if (rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90) {
            structureWidth = length;
            structureLength = width;
        } else {
            structureWidth = width;
            structureLength = length;
        }
        structureHeight = height;

        BlockState[] blockStates = new BlockState[palette.size()];
        for (int i = 0; i < palette.size(); i++) {
            blockStates[i] = LitematicaParser.parseBlockStateFromTag(palette.get(i));
        }

        List<GhostChunkedMesh.GhostCell> cells = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    int originalIdx = y * width * length + z * width + x;
                    if (originalIdx >= blocks.length) continue;

                    int paletteIdx = blocks[originalIdx];
                    if (paletteIdx < 0 || paletteIdx >= blockStates.length) continue;

                    BlockState state = blockStates[paletteIdx];
                    if (state.isAir() || state.is(Blocks.BARRIER)) continue;

                    int rx = transformX(x, z, width, length, rot, mirrored);
                    int rz = transformZ(x, z, width, length, rot);
                    BlockState transformedState = state.rotate(rot).mirror(mir);
                    cells.add(new GhostChunkedMesh.GhostCell(rx, y, rz, transformedState));
                }
            }
        }

        // 同步转换 BlockEntities（提供 ColorBlock/ColorSlab/ColorStairs 染色信息）
        ListTag blockEntitiesNbt = activeBlueprintTag.getListOrEmpty("BlockEntities");
        Long2ObjectMap<CompoundTag> teNbtMap = new Long2ObjectOpenHashMap<>(blockEntitiesNbt.size());
        for (int i = 0; i < blockEntitiesNbt.size(); i++) {
            CompoundTag entry = blockEntitiesNbt.getCompound(i).orElse(null);
            if (entry == null) continue;
            int[] posArr = entry.getIntArray("pos").orElse(new int[0]);
            if (posArr.length < 3) continue;
            int x = posArr[0];
            int y = posArr[1];
            int z = posArr[2];
            if (x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= length) continue;
            int rx = transformX(x, z, width, length, rot, mirrored);
            int rz = transformZ(x, z, width, length, rot);
            CompoundTag nbt = entry.getCompound("nbt").orElse(new CompoundTag());
            teNbtMap.put(GhostChunkedMesh.packLocalPos(rx, y, rz), nbt.copy());
        }

        chunkedMesh = new GhostChunkedMesh(structureWidth, structureHeight, structureLength, cells, teNbtMap);
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }

        ItemStack mainHand = mc.player.getMainHandItem();
        ItemStack offHand = mc.player.getOffhandItem();
        ItemStack targetStack = ItemStack.EMPTY;

        if (mainHand.getItem() instanceof me.tuanzi.item.StructureBlueprintItem) {
            targetStack = mainHand;
        } else if (offHand.getItem() instanceof me.tuanzi.item.StructureBlueprintItem) {
            targetStack = offHand;
        }

        // 如果玩家当前手持结构蓝图，自动同步其放置/清除与姿态变化
        if (!targetStack.isEmpty()) {
            // 物品组件完全未变化且当前已成功绑定，直接短路，避免每 tick 复制 NBT
            if (boundToHeldItem && basePos != null && activeBlueprintTag != null
                    && ItemStack.isSameItemSameComponents(targetStack, lastCheckedStack)) {
                return;
            }
            CustomData customData = targetStack.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.getBooleanOr("GhostPlaced", false)) {
                    BlockPos ghostPos = new BlockPos(tag.getIntOr("GhostX", 0), tag.getIntOr("GhostY", 0), tag.getIntOr("GhostZ", 0));
                    BlockPos off = new BlockPos(tag.getIntOr("OffsetX", 0), tag.getIntOr("OffsetY", 0), tag.getIntOr("OffsetZ", 0));
                    int rot = tag.getIntOr("Rotation", 0);
                    boolean mir = tag.getBooleanOr("Mirrored", false);

                    if (!boundToHeldItem || basePos == null || !ghostPos.equals(basePos) || activeBlueprintTag == null) {
                        setGhostInternal(tag, ghostPos, off, rot, mir, true);
                        lastCheckedStack = targetStack.copy();
                    } else if (!ItemStack.isSameItemSameComponents(targetStack, lastCheckedStack)
                            || !off.equals(offset) || rot != rotationIdx || mir != mirrored) {
                        updateTransform(off, rot, mir);
                        lastCheckedStack = targetStack.copy();
                    }
                } else if (boundToHeldItem && hasActiveGhost()) {
                    // 手持蓝图执行了右键二次点击或 Shift+右键清除虚影
                    clearGhosts();
                } else {
                    lastCheckedStack = targetStack.copy();
                }
            } else if (boundToHeldItem && hasActiveGhost()) {
                clearGhosts();
            }
        }
    }

    public static void renderWorldGhosts(LevelRenderContext context) {
        if (isHidden || basePos == null || chunkedMesh == null || chunkedMesh.isEmpty()) {
            return;
        }
        if (RenderModCompat.isRenderingShadowPass()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        var cameraState = (context.levelState() != null) ? context.levelState().cameraRenderState : null;
        Vec3 camPos = (cameraState != null && cameraState.pos != null)
                ? cameraState.pos
                : mc.gameRenderer.mainCamera().position();
        Frustum frustum = cameraState != null ? cameraState.cullFrustum : null;
        SubmitNodeCollector collector = context.submitNodeCollector();
        PoseStack poseStack = context.poseStack() != null ? context.poseStack() : new PoseStack();

        if (!loggedOnce) {
            ModLog.debug("[ClientGhostManager] renderWorldGhosts 运行中: basePos=" + basePos
                    + ", blocks=" + chunkedMesh.getTotalBlockCount());
            loggedOnce = true;
        }

        int rootX = basePos.getX() + offset.getX();
        int rootY = basePos.getY() + offset.getY();
        int rootZ = basePos.getZ() + offset.getZ();

        AABB structBounds = new AABB(
                rootX, rootY, rootZ,
                rootX + Math.max(1, structureWidth),
                rootY + Math.max(1, structureHeight),
                rootZ + Math.max(1, structureLength)
        );
        if (PrintedModelBlockEntityRenderer.computeDistanceToBoundsSqr(camPos, structBounds)
                > STRUCTURE_OUTLINE_MAX_DISTANCE * STRUCTURE_OUTLINE_MAX_DISTANCE) {
            return;
        }
        if (frustum != null && !frustum.isVisible(structBounds)) {
            return;
        }

        // 1. 结构三维边界框线 (青色线框)
        poseStack.pushPose();
        poseStack.translate(rootX - camPos.x, rootY - camPos.y, rootZ - camPos.z);
        collector.submitShapeOutline(
                poseStack,
                Shapes.box(0, 0, 0, structureWidth, structureHeight, structureLength),
                RenderTypes.lines(),
                0xFF00E5FF,
                2.0F,
                true
        );
        poseStack.popPose();

        // 2. 分块虚影与错位红框批量提交
        chunkedMesh.render(
                mc,
                level,
                camPos,
                frustum,
                poseStack,
                collector,
                rootX, rootY, rootZ,
                maxLayer, singleLayerMode, smartAssistance
        );
    }

    public static BlockState parseBlockStateFromTag(net.minecraft.nbt.Tag tag) {
        return LitematicaParser.parseBlockStateFromTag(tag);
    }

    public static BlockState parseBlockStateFromNbt(CompoundTag tag) {
        return LitematicaParser.parseBlockStateFromNbt(tag);
    }

    public record GhostBlock(int relX, int relY, int relZ, BlockState state) {
    }
}

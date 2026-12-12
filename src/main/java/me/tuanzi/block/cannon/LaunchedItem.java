package me.tuanzi.block.cannon;

import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModDimensions;
import me.tuanzi.util.ItemStackNbtHelper;
import me.tuanzi.util.ModLog;
import me.tuanzi.world.canvas.CanvasBlockRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 蓝图大炮飞行方块对象（参考 Create Schematicannon 架构）
 * 非实体轻量化 POJO，由大炮方块实体维护并在每 tick 扣减倒计时，到达目标后落地放置。
 */
public abstract class LaunchedItem {

    public int totalTicks;
    public int ticksRemaining;
    public BlockPos target;
    public ItemStack stack;

    public LaunchedItem() {
        this.target = BlockPos.ZERO;
        this.stack = ItemStack.EMPTY;
    }

    public LaunchedItem(BlockPos start, BlockPos target, ItemStack stack) {
        this(target, stack, ticksForDistance(start, target), ticksForDistance(start, target));
    }

    public LaunchedItem(BlockPos target, ItemStack stack, int ticksLeft, int total) {
        this.target = target;
        this.stack = stack;
        this.totalTicks = total;
        this.ticksRemaining = ticksLeft;
    }

    /**
     * 参考 Create 官方双重平方根距离公式计算飞行时长
     */
    public static int ticksForDistance(BlockPos start, BlockPos target) {
        return (int) Math.max(10, Math.sqrt(Math.sqrt(target.distSqr(start))) * 4.0);
    }

    public static LaunchedItem fromNBT(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> holderGetter) {
        LaunchedItem launched;
        if (tag.contains("EntityId")) {
            launched = new ForEntity();
        } else if (tag.contains("Parts")) {
            launched = new ForMultiBlock();
        } else {
            launched = new ForBlockState();
        }
        launched.readNBT(tag, registries, holderGetter);
        return launched;
    }

    /**
     * 每 tick 更新飞行状态
     *
     * @return true 若已到达目标并完成落地操作，可从飞行列表中移除
     */
    public boolean update(Level world) {
        if (ticksRemaining > 0) {
            ticksRemaining--;
            return false;
        }
        if (world.isClientSide()) {
            return true;
        }

        place(world);
        return true;
    }

    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("TotalTicks", totalTicks);
        tag.putInt("TicksLeft", ticksRemaining);
        tag.putInt("TargetX", target.getX());
        tag.putInt("TargetY", target.getY());
        tag.putInt("TargetZ", target.getZ());
        if (!stack.isEmpty()) {
            tag.put("Stack", ItemStackNbtHelper.write(registries, stack));
        }
        return tag;
    }

    public void readNBT(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> holderGetter) {
        this.totalTicks = tag.getIntOr("TotalTicks", 10);
        this.ticksRemaining = tag.getIntOr("TicksLeft", 10);
        int tx = tag.getIntOr("TargetX", 0);
        int ty = tag.getIntOr("TargetY", 0);
        int tz = tag.getIntOr("TargetZ", 0);
        this.target = new BlockPos(tx, ty, tz);
        if (tag.contains("Stack")) {
            this.stack = ItemStackNbtHelper.read(registries, tag.getCompoundOrEmpty("Stack"));
        } else {
            this.stack = ItemStack.EMPTY;
        }
    }

    public abstract void place(Level world);

    /**
     * 方块放置子类
     */
    public static class ForBlockState extends LaunchedItem {
        public BlockState state = Blocks.AIR.defaultBlockState();
        public @Nullable CompoundTag data;
        public boolean isDestroy = false;
        public boolean forceKeepShape = false;

        public ForBlockState() {
            super();
        }

        public ForBlockState(BlockPos start, BlockPos target, ItemStack stack, BlockState state, @Nullable CompoundTag data, boolean isDestroy) {
            this(start, target, stack, state, data, isDestroy, false);
        }

        public ForBlockState(BlockPos start, BlockPos target, ItemStack stack, BlockState state, @Nullable CompoundTag data, boolean isDestroy, boolean forceKeepShape) {
            super(start, target, stack);
            this.state = state;
            this.data = data;
            this.isDestroy = isDestroy;
            this.forceKeepShape = forceKeepShape;
        }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider registries) {
            CompoundTag tag = super.serializeNBT(registries);
            tag.put("BlockState", NbtUtils.writeBlockState(state));
            tag.putBoolean("IsDestroy", isDestroy);
            if (forceKeepShape) {
                tag.putBoolean("ForceKeepShape", true);
            }
            if (data != null) {
                CompoundTag copy = data.copy();
                copy.remove("x");
                copy.remove("y");
                copy.remove("z");
                copy.remove("id");
                tag.put("Data", copy);
            }
            return tag;
        }

        @Override
        public void readNBT(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> holderGetter) {
            super.readNBT(tag, registries, holderGetter);
            if (tag.contains("BlockState")) {
                this.state = NbtUtils.readBlockState(holderGetter, tag.getCompoundOrEmpty("BlockState"));
            }
            this.isDestroy = tag.getBooleanOr("IsDestroy", false);
            this.forceKeepShape = tag.getBooleanOr("ForceKeepShape", false);
            if (tag.contains("Data")) {
                this.data = tag.getCompoundOrEmpty("Data").copy();
            } else {
                this.data = null;
            }
        }

        @Override
        public void place(Level world) {
            if (!world.isInValidBounds(target) || !world.isLoaded(target)) {
                ModLog.debug("LaunchedItem.ForBlockState 跳过越界或未加载目标: " + target);
                return;
            }
            if (ModDimensions.isCanvasSpaceLevel(world)) {
                if (!BlueprintBuildPlanner.isWithinCanvasEditBoundsIfCanvas(world, target)) {
                    ModLog.debug("LaunchedItem.ForBlockState 拦截画布编辑边界外操作: target=" + target);
                    return;
                }
                if (isDestroy) {
                    BlockState current = world.getBlockState(target);
                    if (current.is(ModBlocks.CANVAS_BASE_BLOCK) || CanvasBlockRules.isCanvasUtilityBlock(current)) {
                        ModLog.debug("LaunchedItem.ForBlockState 保护画布底面或施工工具不被破坏: target=" + target);
                        return;
                    }
                } else if (!BlueprintBuildPlanner.isAllowedBlueprintBlockInLevel(world, state)) {
                    ModLog.debug("LaunchedItem.ForBlockState 拦截画布禁用方块放置: target=" + target + ", state=" + state);
                    return;
                }
            }
            ModLog.debug("LaunchedItem.ForBlockState 落地触发: " + target + ", isDestroy=" + isDestroy + ", state=" + state);
            if (isDestroy) {
                BlockState current = world.getBlockState(target);
                if (!current.isAir()) {
                    world.destroyBlock(target, true);
                }
                return;
            }

            // 放置方块（若无支撑的悬浮方块则保留形状避免立即自毁）
            int flags = forceKeepShape ? (Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE) : Block.UPDATE_ALL;
            world.setBlock(target, state, flags);

            // 恢复方块实体数据
            if (data != null) {
                BlockEntity be = world.getBlockEntity(target);
                if (be != null) {
                    CompoundTag nbt = data.copy();
                    nbt.putInt("x", target.getX());
                    nbt.putInt("y", target.getY());
                    nbt.putInt("z", target.getZ());
                    be.loadWithComponents(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess(), nbt));
                    be.setChanged();
                    world.sendBlockUpdated(target, state, state, Block.UPDATE_ALL);
                }
            }

            state.getSounds(world).placeSound().ifPresent(sound ->
                    world.playSound(null, target, sound.value(), SoundSource.BLOCKS, 1.0f, 1.0f));
        }
    }

    /**
     * 耦合多方块整体放置子类（如床、门、双格高植物及通用耦合多方块结构）
     */
    public static class ForMultiBlock extends LaunchedItem {
        public record Part(BlockPos pos, BlockState state, @Nullable CompoundTag data) {
        }

        public List<Part> parts = new ArrayList<>();
        public boolean forceKeepShape = false;

        public ForMultiBlock() {
            super();
        }

        public ForMultiBlock(BlockPos start, BlockPos primaryTarget, ItemStack stack, List<Part> parts, boolean forceKeepShape) {
            super(start, primaryTarget, stack);
            this.parts = new ArrayList<>(parts);
            this.forceKeepShape = forceKeepShape;
        }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider registries) {
            CompoundTag tag = super.serializeNBT(registries);
            if (forceKeepShape) {
                tag.putBoolean("ForceKeepShape", true);
            }
            ListTag partsTag = new ListTag();
            for (Part part : parts) {
                CompoundTag pTag = new CompoundTag();
                pTag.putInt("X", part.pos().getX());
                pTag.putInt("Y", part.pos().getY());
                pTag.putInt("Z", part.pos().getZ());
                pTag.put("BlockState", NbtUtils.writeBlockState(part.state()));
                if (part.data() != null) {
                    CompoundTag copy = part.data().copy();
                    copy.remove("x");
                    copy.remove("y");
                    copy.remove("z");
                    copy.remove("id");
                    pTag.put("Data", copy);
                }
                partsTag.add(pTag);
            }
            tag.put("Parts", partsTag);
            return tag;
        }

        @Override
        public void readNBT(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> holderGetter) {
            super.readNBT(tag, registries, holderGetter);
            this.forceKeepShape = tag.getBooleanOr("ForceKeepShape", false);
            this.parts = new ArrayList<>();
            ListTag partsTag = tag.getListOrEmpty("Parts");
            for (int i = 0; i < partsTag.size(); i++) {
                CompoundTag pTag = partsTag.getCompoundOrEmpty(i);
                BlockPos pos = new BlockPos(pTag.getIntOr("X", 0), pTag.getIntOr("Y", 0), pTag.getIntOr("Z", 0));
                BlockState state = pTag.contains("BlockState")
                        ? NbtUtils.readBlockState(holderGetter, pTag.getCompoundOrEmpty("BlockState"))
                        : Blocks.AIR.defaultBlockState();
                CompoundTag data = pTag.contains("Data") ? pTag.getCompoundOrEmpty("Data").copy() : null;
                this.parts.add(new Part(pos, state, data));
            }
        }

        @Override
        public void place(Level world) {
            if (parts.isEmpty()) return;
            for (Part part : parts) {
                if (!world.isInValidBounds(part.pos()) || !world.isLoaded(part.pos())) {
                    ModLog.debug("LaunchedItem.ForMultiBlock 跳过含越界或未加载组件的多方块: target=" + target + ", part=" + part.pos());
                    return;
                }
                if (ModDimensions.isCanvasSpaceLevel(world)) {
                    if (!BlueprintBuildPlanner.isWithinCanvasEditBoundsIfCanvas(world, part.pos())
                            || !BlueprintBuildPlanner.isAllowedBlueprintBlockInLevel(world, part.state())) {
                        ModLog.debug("LaunchedItem.ForMultiBlock 拦截画布越界或禁用多方块组件: part=" + part.pos() + ", state=" + part.state());
                        return;
                    }
                }
            }
            ModLog.debug("LaunchedItem.ForMultiBlock 整体落地触发: target=" + target + ", parts=" + parts.size());

            // 1. 原子化写入所有组成方块并跳过中途形变更新，避免仅放置一半时被邻居更新拆毁
            for (Part part : parts) {
                world.setBlock(part.pos(), part.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (part.data() != null) {
                    BlockEntity be = world.getBlockEntity(part.pos());
                    if (be != null) {
                        CompoundTag nbt = part.data().copy();
                        nbt.putInt("x", part.pos().getX());
                        nbt.putInt("y", part.pos().getY());
                        nbt.putInt("z", part.pos().getZ());
                        be.loadWithComponents(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess(), nbt));
                        be.setChanged();
                    }
                }
            }

            // 2. 全部组件到位后，统一触发邻居与形变通知并同步至客户端
            for (Part part : parts) {
                if (!forceKeepShape) {
                    world.updateNeighborsAt(part.pos(), part.state().getBlock());
                    part.state().updateNeighbourShapes(world, part.pos(), Block.UPDATE_ALL);
                    part.state().updateIndirectNeighbourShapes(world, part.pos(), Block.UPDATE_ALL);
                }
                world.sendBlockUpdated(part.pos(), part.state(), part.state(), Block.UPDATE_ALL);
            }

            parts.getFirst().state().getSounds(world).placeSound().ifPresent(sound ->
                    world.playSound(null, target, sound.value(), SoundSource.BLOCKS, 1.0f, 1.0f));
        }
    }

    /**
     * 实体生成子类
     */
    public static class ForEntity extends LaunchedItem {
        public String entityId = "";
        public @Nullable CompoundTag entityNbt;
        public Vec3 exactTarget = Vec3.ZERO;

        public ForEntity() {
            super();
        }

        public ForEntity(BlockPos start, BlockPos target, ItemStack stack, String entityId, @Nullable CompoundTag entityNbt) {
            this(start, target, Vec3.atBottomCenterOf(target), stack, entityId, entityNbt);
        }

        public ForEntity(BlockPos start, BlockPos target, Vec3 exactTarget, ItemStack stack, String entityId, @Nullable CompoundTag entityNbt) {
            super(start, target, stack);
            this.exactTarget = exactTarget != null ? exactTarget : Vec3.atBottomCenterOf(target);
            this.entityId = entityId;
            this.entityNbt = entityNbt;
        }

        @Override
        public CompoundTag serializeNBT(HolderLookup.Provider registries) {
            CompoundTag tag = super.serializeNBT(registries);
            tag.putString("EntityId", entityId);
            if (exactTarget != null) {
                tag.putDouble("ExactX", exactTarget.x);
                tag.putDouble("ExactY", exactTarget.y);
                tag.putDouble("ExactZ", exactTarget.z);
            }
            if (entityNbt != null) {
                tag.put("EntityNbt", entityNbt);
            }
            return tag;
        }

        @Override
        public void readNBT(CompoundTag tag, HolderLookup.Provider registries, HolderGetter<Block> holderGetter) {
            super.readNBT(tag, registries, holderGetter);
            this.entityId = tag.getStringOr("EntityId", "");
            if (tag.contains("ExactX")) {
                this.exactTarget = new Vec3(tag.getDoubleOr("ExactX", 0.0), tag.getDoubleOr("ExactY", 0.0), tag.getDoubleOr("ExactZ", 0.0));
            } else {
                this.exactTarget = Vec3.atBottomCenterOf(this.target);
            }
            if (tag.contains("EntityNbt")) {
                this.entityNbt = tag.getCompoundOrEmpty("EntityNbt").copy();
            } else {
                this.entityNbt = null;
            }
        }

        @Override
        public void place(Level world) {
            if (!world.isInValidBounds(target) || !world.isLoaded(target)) {
                ModLog.debug("LaunchedItem.ForEntity 跳过越界或未加载目标: " + target);
                return;
            }
            if (ModDimensions.isCanvasSpaceLevel(world)) {
                ModLog.debug("LaunchedItem.ForEntity 拦截画布空间内蓝图实体生成: entityId=" + entityId + ", target=" + target);
                return;
            }
            ModLog.debug("LaunchedItem.ForEntity 落地触发: target=" + target + ", exactTarget=" + exactTarget + ", entityId=" + entityId);
            spawnEntity(world, target, exactTarget, entityId, entityNbt);
        }

        /**
         * 将蓝图实体数据实例化并生成到世界中（供蓝图大炮落地与创造模式直接放置共用）。
         */
        public static boolean spawnEntity(
                Level world,
                BlockPos target,
                @Nullable Vec3 exactTarget,
                String entityId,
                @Nullable CompoundTag entityNbt
        ) {
            if (!world.isInValidBounds(target) || ModDimensions.isCanvasSpaceLevel(world)) {
                return false;
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(entityId)).orElse(null);
            if (type == null) return false;

            Entity entity = type.create(world, EntitySpawnReason.STRUCTURE);
            if (entity == null) return false;

            Vec3 spawnPos = (exactTarget != null && !exactTarget.equals(Vec3.ZERO)) ? exactTarget : Vec3.atBottomCenterOf(target);

            // 1. 对于 BlockAttachedEntity（展示框、画、坐垫等），先将其预置到目标附近以通过 16 格距离校验
            if (entity instanceof net.minecraft.world.entity.decoration.BlockAttachedEntity attached) {
                attached.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            } else {
                entity.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            }

            // 2. 加载 NBT 数据
            if (entityNbt != null) {
                CompoundTag loadNbt = entityNbt.copy();
                loadNbt.remove("UUID");
                loadNbt.remove("Motion");

                // 确保 Pos 存入的是精确坐标
                net.minecraft.nbt.ListTag exactPosList = new net.minecraft.nbt.ListTag();
                exactPosList.add(net.minecraft.nbt.DoubleTag.valueOf(spawnPos.x));
                exactPosList.add(net.minecraft.nbt.DoubleTag.valueOf(spawnPos.y));
                exactPosList.add(net.minecraft.nbt.DoubleTag.valueOf(spawnPos.z));
                loadNbt.put("Pos", exactPosList);

                entity.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, world.registryAccess(), loadNbt));
            }

            // 3. 针对不同类型实体进行最终定位校准
            if (entity instanceof net.minecraft.world.entity.decoration.Cushion cushion) {
                cushion.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            } else if (entity instanceof net.minecraft.world.entity.decoration.HangingEntity hanging) {
                if (entityNbt == null || !entityNbt.contains("block_pos")) {
                    hanging.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                }
            } else {
                entity.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, entity.getYRot(), entity.getXRot());
                entity.setYBodyRot(entity.getYRot());
                entity.setYHeadRot(entity.getYRot());
            }

            world.addFreshEntity(entity);
            world.playSound(null, BlockPos.containing(spawnPos), net.minecraft.sounds.SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.75f, 1.0f);
            return true;
        }
    }
}

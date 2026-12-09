package me.tuanzi.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import me.tuanzi.block.board.AbstractBoardGameBlockEntity;
import me.tuanzi.block.board.GomokuBlock;
import me.tuanzi.block.entity.EaselBlockEntity;
import me.tuanzi.block.entity.Printer3DBlockEntity;
import me.tuanzi.config.ModConfig;
import me.tuanzi.entity.BoardSeatEntity;
import me.tuanzi.entity.CinderSovereignEntity;
import me.tuanzi.entity.ShurikenEntity;
import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.block.board.BoardPart;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.init.ModEnchantments;
import me.tuanzi.init.ModEntities;
import me.tuanzi.init.ModItems;
import me.tuanzi.init.ModStatusEffects;
import me.tuanzi.network.canvas.EaselActionC2SPacket;
import me.tuanzi.network.canvas.Printer3DActionC2SPacket;
import me.tuanzi.util.DoubleJumpHandler;
import me.tuanzi.world.canvas.CanvasFileStorage;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasPermission;
import me.tuanzi.world.canvas.CanvasSlotSavedData;
import me.tuanzi.world.canvas.CanvasSpaceManager;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * 批量修复回归验证 GameTest（覆盖 3D 打印机权限、画布配额、棋盘占座、伤害重入/去重算、炽核坠碾延迟与二段跳状态）。
 */
public class BugfixBatchGameTest {

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(Component.literal(message));
        }
    }

    private static ServerPlayer createNamedMockPlayer(GameTestHelper helper, BlockPos pos, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public GameType gameMode() {
                return GameType.SURVIVAL;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        return player;
    }

    private static final class TestShuriken extends ShurikenEntity {
        TestShuriken(Level level, net.minecraft.world.entity.LivingEntity owner, ItemStack stack) {
            super(level, owner, stack);
        }

        void hitEntityNow(EntityHitResult hitResult) {
            this.onHitEntity(hitResult);
        }
    }

    private static void cleanupPlayers(ServerLevel level, ServerPlayer... players) {
        var playerList = level.getServer().getPlayerList();
        for (ServerPlayer player : players) {
            if (player != null) {
                DoubleJumpHandler.onPlayerDisconnect(player.getUUID());
                playerList.remove(player);
            }
        }
    }

    @GameTest
    public void testPrinter3DPrivateCanvasPermissionAndCopyDisabled(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, Blocks.AIR);
            }
        }

        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        ServerPlayer owner = createNamedMockPlayer(helper, origin, "printer-owner");
        ServerPlayer stranger = createNamedMockPlayer(helper, origin, "printer-stranger");

        boolean prevAllowCopying = ModConfig.isAllowCanvasCopying();
        boolean prevAllowPublic = ModConfig.isAllowPublicCanvas();
        try {
            ModConfig.setAllowPublicCanvas(true);

            UUID canvasUuid = UUID.randomUUID();
            CanvasVoxelData voxelData = CanvasVoxelData.createEmpty(16, CanvasType.FLAT_2D);
            voxelData.setVoxel(0, 0, 0, new CanvasPaletteEntry("tuanzis_mod:color_block", 0x33AAFF, -1));
            CanvasFileStorage.writeSaved(canvasUuid, voxelData);

            ItemStack privateCanvas = new ItemStack(ModItems.CANVAS);
            CanvasMetadata privateMeta = new CanvasMetadata(
                    canvasUuid, 1, 16, CanvasType.FLAT_2D, owner.getUUID(), "Owner",
                    CanvasPermission.PRIVATE, 1, System.currentTimeMillis(), voxelData.computeSha256Hex(),
                    false, 1, null, 0
            );
            CanvasMetadata.write(privateCanvas, privateMeta);

            BlockPos printerRel = new BlockPos(1, 1, 1);
            BlockPos printerAbs = helper.absolutePos(printerRel);
            helper.setBlock(printerRel, ModBlocks.PRINTER_3D.defaultBlockState());
            Printer3DBlockEntity printer = (Printer3DBlockEntity) level.getBlockEntity(printerAbs);
            printer.setItem(Printer3DBlockEntity.SLOT_CANVAS, privateCanvas);
            printer.setItem(Printer3DBlockEntity.SLOT_MATERIAL, new ItemStack(ModItems.PRINT_MATERIAL, 10));

            // 1. 陌生人尝试打印私有画布必须被拒绝
            printer.handleAction(stranger, Printer3DActionC2SPacket.ACTION_PRINT, 1);
            assertTrue(helper, !printer.isPrinting() && printer.getItem(Printer3DBlockEntity.SLOT_OUTPUT).isEmpty(),
                    "非所有者不得通过 3D 打印机打印私有画布");

            // 2. 即使服务器禁用模型复印，所有者本人仍可用 3D 打印机打印自己的私有画布
            ModConfig.setAllowCanvasCopying(false);
            printer.handleAction(owner, Printer3DActionC2SPacket.ACTION_PRINT, 1);
            assertTrue(helper, printer.isPrinting() || !printer.getItem(Printer3DBlockEntity.SLOT_OUTPUT).isEmpty(),
                    "关闭 allowCanvasCopying 时所有者仍应可打印自己的画布");

            if (printer.isPrinting()) {
                printer.handleAction(owner, Printer3DActionC2SPacket.ACTION_CANCEL, 1);
            }
            printer.setItem(Printer3DBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);

            // 3. 公开只读画布允许他人正常打印
            ItemStack publicCanvas = privateCanvas.copy();
            CanvasMetadata.write(publicCanvas, privateMeta.withPermission(CanvasPermission.PUBLIC_READ));
            printer.setItem(Printer3DBlockEntity.SLOT_CANVAS, publicCanvas);
            printer.setItem(Printer3DBlockEntity.SLOT_MATERIAL, new ItemStack(ModItems.PRINT_MATERIAL, 10));
            printer.handleAction(stranger, Printer3DActionC2SPacket.ACTION_PRINT, 1);
            assertTrue(helper, printer.isPrinting() || !printer.getItem(Printer3DBlockEntity.SLOT_OUTPUT).isEmpty(),
                    "公开画布在允许公开画布配置下应允许其他玩家打印");

            if (printer.isPrinting()) {
                printer.handleAction(stranger, Printer3DActionC2SPacket.ACTION_CANCEL, 1);
            }
            helper.succeed();
        } finally {
            ModConfig.setAllowCanvasCopying(prevAllowCopying);
            ModConfig.setAllowPublicCanvas(prevAllowPublic);
            cleanupPlayers(level, owner, stranger);
        }
    }

    @GameTest
    public void testCanvasQuotaEnforcedOnSetTypeAndCommitSave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, Blocks.AIR);
            }
        }

        BlockPos easelRel = new BlockPos(1, 1, 1);
        BlockPos easelAbs = helper.absolutePos(easelRel);
        helper.setBlock(easelRel, ModBlocks.EASEL.defaultBlockState());
        EaselBlockEntity easel = (EaselBlockEntity) level.getBlockEntity(easelAbs);

        ServerPlayer player = createNamedMockPlayer(helper, easelAbs, "quota-tester");
        CanvasSlotSavedData slotData = CanvasSlotSavedData.get(level);
        try {
            int maxAllowed = Math.max(1, ModConfig.getMaxCanvasesPerPlayer());
            while (slotData.getOwnerCount(player.getUUID()) < maxAllowed - 1) {
                slotData.incrementOwnerCount(player.getUUID());
            }

            // 1. 占用最后一个配额名额：通过画板定型分配 UUID 并 +1 计数
            ItemStack firstCanvas = new ItemStack(ModItems.CANVAS);
            easel.setItem(0, firstCanvas);
            easel.handleAction(player, EaselActionC2SPacket.ACTION_SET_2D);
            CanvasMetadata firstMeta = CanvasMetadata.read(easel.getCanvasStack());
            assertTrue(helper, firstMeta.type() == CanvasType.FLAT_2D && firstMeta.hasAssignedUuid(),
                    "未超配额时画板定型应成功并分配 UUID");
            assertTrue(helper, slotData.getOwnerCount(player.getUUID()) == maxAllowed,
                    "画板定型分配 UUID 后应计入所有者配额，期望 " + maxAllowed + "，实际 " + slotData.getOwnerCount(player.getUUID()));

            // 2. 超额后再通过画板定型第 2 张未分配 UUID 的画布必须被拒绝
            ItemStack secondCanvas = new ItemStack(ModItems.CANVAS);
            easel.setItem(0, secondCanvas);
            easel.handleAction(player, EaselActionC2SPacket.ACTION_SET_2D);
            CanvasMetadata secondMeta = CanvasMetadata.read(easel.getCanvasStack());
            assertTrue(helper, secondMeta.type() == CanvasType.UNSET && !secondMeta.hasAssignedUuid(),
                    "超出单玩家画布上限时画板定型不得绕过配额分配 UUID");
            assertTrue(helper, slotData.getOwnerCount(player.getUUID()) == maxAllowed,
                    "被拒绝后配额计数不得增加");

            // 3. 构造已定型但未分配 UUID 的画布调用 commitSaveFromEasel 同样必须被配额拦截
            ItemStack unallocatedTyped = new ItemStack(ModItems.CANVAS);
            CanvasMetadata.write(unallocatedTyped, CanvasMetadata.createDefaultBlank()
                    .withTypeAndOwner(CanvasType.FLAT_2D, player.getUUID(), "quota-tester"));
            easel.setItem(0, unallocatedTyped);
            boolean saved = CanvasSpaceManager.commitSaveFromEasel(player, easel);
            assertTrue(helper, !saved && !CanvasMetadata.read(easel.getCanvasStack()).hasAssignedUuid(),
                    "commitSaveFromEasel 为未分配 UUID 的画布首次分配时也必须受配额限制");
            assertTrue(helper, slotData.getOwnerCount(player.getUUID()) == maxAllowed,
                    "commitSaveFromEasel 拒绝后配额计数必须保持不变");

            helper.succeed();
        } finally {
            while (slotData.getOwnerCount(player.getUUID()) > 0) {
                slotData.decrementOwnerCount(player.getUUID());
            }
            cleanupPlayers(level, player);
        }
    }

    @GameTest
    public void testBoardGameWaitingSeatRejectsThirdPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relCenter = new BlockPos(3, 2, 3);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.setBlock(relCenter.offset(x, -1, z), Blocks.STONE);
                helper.setBlock(relCenter.offset(x, 0, z), Blocks.AIR);
                helper.setBlock(relCenter.offset(x, 1, z), Blocks.AIR);
            }
        }
        BlockState centerState = ModBlocks.GOMOKU.defaultBlockState()
                .setValue(GomokuBlock.PART, BoardPart.CENTER)
                .setValue(GomokuBlock.FACING, Direction.NORTH);
        helper.setBlock(relCenter, centerState);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BoardPart part = BoardPart.getPartByPos(i, j);
                if (part != null && !part.isCenter()) {
                    helper.setBlock(relCenter.offset(i, 0, j), centerState.setValue(GomokuBlock.PART, part));
                }
            }
        }

        AbstractBoardGameBlockEntity be = helper.getBlockEntity(relCenter, AbstractBoardGameBlockEntity.class);
        BlockPos absCenter = helper.absolutePos(relCenter);
        ServerPlayer host = createNamedMockPlayer(helper, absCenter, "board-host");
        ServerPlayer challengerB = createNamedMockPlayer(helper, absCenter, "board-chal-b");
        ServerPlayer intruderC = createNamedMockPlayer(helper, absCenter, "board-intruder-c");

        try {
            // 1. 房主建房，挑战者 B 入座锁定挑战者席位
            assertTrue(helper, be.handlePlayerInteract(host, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH),
                    "房主入座应成功");
            assertTrue(helper, be.handlePlayerInteract(challengerB, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH),
                    "第一位挑战者 B 入座应成功");
            assertTrue(helper, challengerB.getUUID().equals(be.getWaitingChallengerUuid()),
                    "WAITING 期应锁定 challengerB 为当前挑战者");

            // 2. 第三人 C 试图右键或直接发应战包均应被拒绝且不得挤下 B
            boolean cInteract = be.handlePlayerInteract(intruderC, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
            assertTrue(helper, !cInteract, "已有挑战者在座时第三人 C 右键应被拒绝");
            assertTrue(helper, challengerB.getUUID().equals(be.getWaitingChallengerUuid()),
                    "第三人 C 被拒后等待挑战者仍应保持为 B");
            assertTrue(helper, challengerB.getVehicle() instanceof BoardSeatEntity,
                    "challengerB 不应被第三人挤下座位");

            be.acceptChallenge(intruderC, ItemStack.EMPTY);
            assertTrue(helper, be.getPhase() == BoardGamePhase.WAITING,
                    "第三人 C 直接提交应战不得绕过座位锁开局");

            // 3. challengerB 离座后席位解锁，intruderC 可顺利入座并开局
            if (challengerB.getVehicle() instanceof BoardSeatEntity seat) {
                challengerB.stopRiding();
                be.onSeatVacated(seat.getSeatSide(), challengerB.getUUID(), seat.getUUID());
            }
            assertTrue(helper, be.getWaitingChallengerUuid() == null,
                    "挑战者离座后应清除 waitingChallengerUuid");

            assertTrue(helper, be.handlePlayerInteract(intruderC, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH),
                    "原挑战者离座后新玩家应可入座");
            be.acceptChallenge(intruderC, ItemStack.EMPTY);
            assertTrue(helper, be.getPhase() == BoardGamePhase.PLAYING,
                    "解锁后新挑战者应能正常开局");

            be.refundAllWagersAndClearSeats();
            helper.succeed();
        } finally {
            cleanupPlayers(level, host, challengerB, intruderC);
        }
    }

    @GameTest
    public void testDamageCalculatorReentryGuardAndSingleCalculation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, Blocks.AIR);
            }
        }

        BlockPos origin = helper.absolutePos(new BlockPos(2, 1, 2));
        ServerPlayer attacker = createNamedMockPlayer(helper, origin, "damage-attacker");
        try {
            // 1. 幽匿裂片 + 共振脉冲：两只均带共鸣的相邻目标互溅射不得发生 StackOverflowError
            Pig pigA = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.0, 1.0, 2.0));
            Pig pigB = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.6, 1.0, 2.0));
            pigA.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
            pigA.setHealth(40.0f);
            pigB.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
            pigB.setHealth(40.0f);
            pigA.addEffect(new MobEffectInstance(ModStatusEffects.RESONANCE, 200, 0));
            pigB.addEffect(new MobEffectInstance(ModStatusEffects.RESONANCE, 200, 0));

            ItemStack scully = new ItemStack(ModItems.SCULLY_SHARD);
            Holder<Enchantment> pulseEnch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(ModEnchantments.RESONANCE_PULSE);
            scully.enchant(pulseEnch, 3);
            attacker.setItemSlot(EquipmentSlot.MAINHAND, scully);

            pigA.hurtServer(level, level.damageSources().playerAttack(attacker), 4.0f);
            assertTrue(helper, !pigA.hasEffect(ModStatusEffects.RESONANCE),
                    "共鸣消耗触发共振脉冲后主目标不应被重入再次挂回共鸣");
            assertTrue(helper, pigB.getHealth() < 40.0f,
                    "相邻共鸣目标应正常受到单次音波脉冲溅射伤害");

            // 2. 单次结算校验：ShurikenEntity 命中携带 30% 血怒易伤的满血无甲猪应只算 1 次 (4.0 * 1.3 = 5.2)
            Pig pigC = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.2, 1.0, 3.2));
            pigC.setHealth(pigC.getMaxHealth()); // 10.0
            pigC.addEffect(new MobEffectInstance(ModStatusEffects.BLOOD_RAGE, 200, 0));

            TestShuriken shuriken = new TestShuriken(level, attacker, new ItemStack(ModItems.SHURIKEN));
            shuriken.setPos(pigC.getX(), pigC.getY() + 0.4, pigC.getZ());
            shuriken.hitEntityNow(new EntityHitResult(pigC));

            float dealt = pigC.getMaxHealth() - pigC.getHealth();
            assertTrue(helper, Math.abs(dealt - 5.2f) < 0.05f,
                    "手里剑命中血怒目标应只经一次 DamageCalculator 计算 (4.0 * 1.3 = 5.20)，实际扣血: " + dealt);

            helper.succeed();
        } finally {
            cleanupPlayers(level, attacker);
        }
    }

    @GameTest
    public void testCinderSovereignSlamDelayedSecondHit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, Blocks.AIR);
            }
        }

        CinderSovereignEntity boss = helper.spawnWithNoFreeWill(ModEntities.CINDER_SOVEREIGN, new Vec3(2.5, 1.0, 2.5));
        Pig victim = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.5, 1.0, 2.5));
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
        victim.setHealth(60.0f);

        // 第一段 18.0 物理伤害立即生效，第 2 段 6.0 火焰魔法伤害排期 10 ticks 后结算
        victim.hurtServer(level, boss.damageSources().mobAttack(boss), 18.0f);
        boss.queueDelayedSlamMagicHit(victim.getUUID(), 6.0f);
        assertTrue(helper, Math.abs(victim.getHealth() - 42.0f) < 0.05f,
                "第 0 tick 应立即结算 18.0 物理伤害，剩余血量应为 42.0，实际: " + victim.getHealth());

        // 前 9 ticks 期间第二段尚未结算
        for (int t = 0; t < CinderSovereignEntity.SLAM_MAGIC_DELAY_TICKS - 1; t++) {
            victim.tick();
            boss.tickPendingSlamMagicHits(level);
            assertTrue(helper, Math.abs(victim.getHealth() - 42.0f) < 0.05f,
                    "延迟窗口到期前第 2 段不应提前触发 (tick=" + (t + 1) + ")");
        }

        // 第 10 tick 第二段 6.0 火焰魔法伤害独立结算，总计扣血 24.0
        victim.tick();
        boss.tickPendingSlamMagicHits(level);
        assertTrue(helper, Math.abs(victim.getHealth() - 36.0f) < 0.05f,
                "第 10 tick 应独立结算第 2 段 6.0 火焰魔法伤害 (总计 24.0 扣血 -> 剩余 36.0)，实际: " + victim.getHealth());

        boss.discard();
        helper.succeed();
    }

    @GameTest
    public void testDoubleJumpServerConsumptionAndCooldown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, Blocks.AIR);
            }
        }

        DoubleJumpHandler.clearAll();
        BlockPos groundAbs = helper.absolutePos(new BlockPos(1, 1, 1));
        ServerPlayer player = createNamedMockPlayer(helper, groundAbs, "double-jump-tester");

        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        Holder<Enchantment> doubleJump = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(ModEnchantments.DOUBLE_JUMP);
        boots.enchant(doubleJump, 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);

        // 1. 空中首次二段跳成功，同一次腾空再次发包被拒绝
        player.setOnGround(false);
        player.fallDistance = 12.0f;
        assertTrue(helper, DoubleJumpHandler.handleServerDoubleJump(player),
                "首次腾空二段跳应被服务端接受");
        assertTrue(helper, player.fallDistance == 0.0f,
                "成功二段跳后应重置摔落距离");
        assertTrue(helper, !DoubleJumpHandler.handleServerDoubleJump(player),
                "同一次腾空未落地前重复二段跳包必须被拒绝");

        // 2. 落地重置消耗标记，但 5 ticks 冷却内仍应被拒绝
        player.setOnGround(true);
        DoubleJumpHandler.tickServer(level.getServer());
        player.setOnGround(false);
        assertTrue(helper, !DoubleJumpHandler.handleServerDoubleJump(player),
                "处于 5 ticks 冷却期内即使重置落地态也不应立即触发下一次二段跳");

        // 3. 经过 >= 5 ticks 冷却并确认曾落地重置后再次成功
        helper.runAfterDelay(DoubleJumpHandler.DOUBLE_JUMP_COOLDOWN_TICKS + 1, () -> {
            try {
                player.setOnGround(true);
                DoubleJumpHandler.tickServer(level.getServer());
                player.setOnGround(false);
                if (!DoubleJumpHandler.handleServerDoubleJump(player)) {
                    helper.fail(Component.literal("冷却结束且重新落地后再起跳应允许二段跳"));
                    return;
                }
                helper.succeed();
            } finally {
                cleanupPlayers(level, player);
                DoubleJumpHandler.clearAll();
            }
        });
    }
}

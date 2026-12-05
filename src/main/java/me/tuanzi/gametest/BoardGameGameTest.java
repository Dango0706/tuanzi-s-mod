package me.tuanzi.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import me.tuanzi.block.board.AbstractBoardGameBlockEntity;
import me.tuanzi.block.board.BoardPart;
import me.tuanzi.block.board.CChessBlockEntity;
import me.tuanzi.block.board.GomokuBlock;
import me.tuanzi.block.board.GomokuBlockEntity;
import me.tuanzi.block.board.WChessBlockEntity;
import me.tuanzi.entity.BoardSeatEntity;
import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.game.board.BoardGameResult;
import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.record.BoardGameRecordManager;
import me.tuanzi.init.ModBlocks;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 五子棋 / 中国象棋 / 国际象棋机制、合成配方、多方块与赌注结算 GameTest。
 */
public class BoardGameGameTest {

    private static ServerPlayer createMockPlayer(GameTestHelper helper, BlockPos pos) {
        return createNamedMockPlayer(helper, pos, "test-mock-player");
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

    private static void placeBoard(GameTestHelper helper, BlockPos relCenter, net.minecraft.world.level.block.Block block) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.setBlock(relCenter.offset(x, -1, z), Blocks.STONE);
                helper.setBlock(relCenter.offset(x, 0, z), Blocks.AIR);
                helper.setBlock(relCenter.offset(x, 1, z), Blocks.AIR);
            }
        }
        BlockState centerState = block.defaultBlockState()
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
    }

    /**
     * 将棋盘格子 (gx, gy) 转换为对应子方块及局部命中坐标，精确模拟玩家空手右键棋盘落子。
     */
    private static void clickGomokuCell(GomokuBlockEntity be, ServerPlayer player, int gx, int gy) {
        int partX = gx <= 3 ? -1 : (gx <= 10 ? 0 : 1);
        int partZ = gy <= 3 ? -1 : (gy <= 10 ? 0 : 1);
        BoardPart part = BoardPart.getPartByPos(partX, partZ);
        double xOffset = partX == -1 ? 0.505 : (partX == 0 ? 0.037 : -0.037);
        double yOffset = partZ == -1 ? 0.505 : (partZ == 0 ? 0.037 : 0.0);
        double xStartOffset = partX == -1 ? 0.54 : (partX == 0 ? 0.08 : -0.01);
        double yStartOffset = partZ == -1 ? 0.54 : (partZ == 0 ? 0.07 : 0.0);
        int xIdxOff = partX == -1 ? 0 : (partX == 0 ? 4 : 11);
        int yIdxOff = partZ == -1 ? 0 : (partZ == 0 ? 4 : 11);

        int localIdxX = gx - xIdxOff;
        int localIdxY = gy - yIdxOff;
        double lx = xStartOffset + localIdxX * 0.1316 + 0.035;
        double lz = yStartOffset + localIdxY * 0.1316 + 0.035;
        if ((int) ((lx - xOffset) / 0.1316) != localIdxX || (int) ((lz - yOffset) / 0.1316) != localIdxY) {
            throw new IllegalStateException("Coord reverse mismatch for " + gx + "," + gy);
        }
        be.handlePlayerInteract(player, new Vec3(lx, 0.125, lz), part, Direction.NORTH);
    }

    @GameTest
    public void testBoardCraftingRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 五子棋：黑染料 + 钻石 + 白染料 / 3橡木木板
        checkRecipe(helper, level,
                List.of(new ItemStack(Items.DYE.black()), new ItemStack(Items.DIAMOND), new ItemStack(Items.DYE.white()),
                        new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)),
                ModBlocks.GOMOKU.asItem(), "gomoku");

        // 中国象棋：黑染料 + 钻石 + 红染料 / 3橡木木板
        checkRecipe(helper, level,
                List.of(new ItemStack(Items.DYE.black()), new ItemStack(Items.DIAMOND), new ItemStack(Items.DYE.red()),
                        new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)),
                ModBlocks.CCHESS.asItem(), "cchess");

        // 国际象棋：黑染料 + 绿宝石 + 白染料 / 3橡木木板
        checkRecipe(helper, level,
                List.of(new ItemStack(Items.DYE.black()), new ItemStack(Items.EMERALD), new ItemStack(Items.DYE.white()),
                        new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)),
                ModBlocks.WCHESS.asItem(), "wchess");

        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, ServerLevel level, List<ItemStack> items,
                                    net.minecraft.world.item.Item expectedItem, String name) {
        CraftingInput input = CraftingInput.of(3, 2, items);
        Optional<RecipeHolder<CraftingRecipe>> match = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (match.isEmpty()) {
            helper.fail(Component.literal("Expected crafting recipe match for " + name));
            return;
        }
        ItemStack out = match.get().value().assemble(input);
        if (!out.is(expectedItem) || out.getCount() != 1) {
            helper.fail(Component.literal("Unexpected crafted output for " + name + ": " + out));
        }
    }

    @GameTest
    public void testWagerMatchWinAndSettlement(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relCenter = new BlockPos(3, 2, 3);
        placeBoard(helper, relCenter, ModBlocks.GOMOKU);

        GomokuBlockEntity be = helper.getBlockEntity(relCenter, GomokuBlockEntity.class);
        BlockPos absCenter = helper.absolutePos(relCenter);
        ServerPlayer host = createMockPlayer(helper, absCenter);
        ServerPlayer challenger = createMockPlayer(helper, absCenter);

        // 1. 房主空手右键入座进入 WAITING
        be.handlePlayerInteract(host, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
        if (be.getPhase() != BoardGamePhase.WAITING) {
            helper.fail(Component.literal("Expected WAITING phase after host sit"));
            return;
        }
        // 房主放入 3 颗钻石并确认等待
        be.getHostWagerContainer().setItem(0, new ItemStack(Items.DIAMOND, 3));
        be.confirmWaiting(host);
        if (!be.isWagerEnabled() || be.getHostWager().getCount() != 3) {
            helper.fail(Component.literal("Expected 3 diamonds wager enabled"));
            return;
        }

        // 2. 挑战者用不匹配赌注尝试开局应被拒绝
        be.acceptChallenge(challenger, new ItemStack(Items.DIAMOND, 2));
        if (be.getPhase() != BoardGamePhase.WAITING) {
            helper.fail(Component.literal("Mismatched wager must not start match"));
            return;
        }

        // 3. 挑战者投入等额 3 颗钻石正式开局
        be.handlePlayerInteract(challenger, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
        be.acceptChallenge(challenger, new ItemStack(Items.DIAMOND, 3));
        if (be.getPhase() != BoardGamePhase.PLAYING) {
            helper.fail(Component.literal("Expected PLAYING phase after equal wager accepted"));
            return;
        }

        // 4. 黑(房主) 与 白(挑战者) 交替落子至黑方横向五连获胜
        for (int i = 0; i < 4; i++) {
            clickGomokuCell(be, host, 4 + i, 7);
            clickGomokuCell(be, challenger, 4 + i, 8);
        }
        clickGomokuCell(be, host, 8, 7);

        if (be.getPhase() != BoardGamePhase.FINISHED || be.getResult() != BoardGameResult.FIRST_WIN) {
            helper.fail(Component.literal("Expected FINISHED/FIRST_WIN, got " + be.getPhase() + "/" + be.getResult()));
            return;
        }
        int hostDiamonds = host.getInventory().countItem(Items.DIAMOND);
        if (hostDiamonds != 6) {
            helper.fail(Component.literal("Expected winner host to receive 6 diamonds, got " + hostDiamonds));
            return;
        }

        // 5. 点击五子棋棋盒重置棋盘
        be.handlePlayerInteract(host, new Vec3(0.7, 0.1, 0.8), BoardPart.RIGHT_UP, Direction.NORTH);
        if (be.getPhase() != BoardGamePhase.IDLE || be.getChessData()[4][7] != GomokuPoint.EMPTY) {
            helper.fail(Component.literal("Expected board reset to IDLE and empty"));
            return;
        }
        helper.succeed();
    }

    @GameTest
    public void testFriendlyDrawAndSeatLeaveTimeout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relCenter = new BlockPos(3, 2, 3);
        placeBoard(helper, relCenter, ModBlocks.CCHESS);

        AbstractBoardGameBlockEntity be = helper.getBlockEntity(relCenter, AbstractBoardGameBlockEntity.class);
        BlockPos absCenter = helper.absolutePos(relCenter);
        ServerPlayer host = createMockPlayer(helper, absCenter);
        ServerPlayer chal = createMockPlayer(helper, absCenter);

        // 等待期房主切换为执黑并设友谊切磋 -> 离座模拟自动取消
        be.handlePlayerInteract(host, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
        be.toggleHostSide(host);
        if (be.isHostIsFirst()) {
            helper.fail(Component.literal("Expected hostIsFirst toggled to false"));
            return;
        }
        be.confirmWaiting(host);
        if (be.isWagerEnabled()) {
            helper.fail(Component.literal("Expected friendly match with wagerEnabled=false"));
            return;
        }
        if (host.getVehicle() instanceof BoardSeatEntity seat) {
            double dist = Math.hypot(seat.getX() - (absCenter.getX() + 0.5), seat.getZ() - (absCenter.getZ() + 0.5));
            double dy = seat.getY() - absCenter.getY();
            if (Math.abs(dist - AbstractBoardGameBlockEntity.SEAT_OFFSET_DISTANCE) > 1e-3
                    || Math.abs(dy - AbstractBoardGameBlockEntity.SEAT_Y_OFFSET) > 1e-3) {
                helper.fail(Component.literal("Expected seat offset (dist=2.35, dy=0.30), got dist=" + dist + ", dy=" + dy));
                return;
            }
            host.stopRiding();
            be.onSeatVacated(seat.getSeatSide(), host.getUUID(), seat.getUUID());
        }
        if (be.getPhase() != BoardGamePhase.IDLE) {
            helper.fail(Component.literal("Expected WAITING cancelled to IDLE when host left seat"));
            return;
        }

        // 重新开局（带 2 个绿宝石赌注），验证对局中破坏拦截与 60 秒超时判负
        be.handlePlayerInteract(host, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
        be.getHostWagerContainer().setItem(0, new ItemStack(Items.EMERALD, 2));
        be.confirmWaiting(host);
        be.handlePlayerInteract(chal, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
        be.acceptChallenge(chal, new ItemStack(Items.EMERALD, 2));

        // 生存模式破坏事件拦截与挖掘进度为 0 校验
        host.setGameMode(GameType.SURVIVAL);
        boolean allowBreak = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, host, absCenter, be.getBlockState(), be);
        if (allowBreak) {
            helper.fail(Component.literal("Non-creative break must be denied during PLAYING"));
            return;
        }
        if (be.getBlockState().getDestroyProgress(host, level, absCenter) != 0.0F) {
            helper.fail(Component.literal("Destroy progress must be 0.0F during PLAYING"));
            return;
        }

        // 模拟先手（房主）脱离座位经过 1200 ticks
        host.stopRiding();
        for (int t = 0; t < AbstractBoardGameBlockEntity.AWAY_TIMEOUT_TICKS; t++) {
            AbstractBoardGameBlockEntity.serverTick(level, absCenter, be.getBlockState(), be);
        }
        if (be.getPhase() != BoardGamePhase.FINISHED || be.getResult() != BoardGameResult.FIRST_TIMEOUT) {
            helper.fail(Component.literal("Expected FIRST_TIMEOUT after 1200 ticks away, got " + be.getPhase() + "/" + be.getResult()));
            return;
        }
        int chalEmeralds = chal.getInventory().countItem(Items.EMERALD);
        if (chalEmeralds != 4) {
            helper.fail(Component.literal("Expected opponent to win 4 emeralds on timeout, got " + chalEmeralds));
            return;
        }

        helper.succeed();
    }

    @GameTest
    public void testMultiblockBreakClearsAllNineAndDropsSingleItem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relCenter = new BlockPos(3, 2, 3);
        placeBoard(helper, relCenter, ModBlocks.WCHESS);

        BlockPos absCenter = helper.absolutePos(relCenter);
        BlockPos absCorner = absCenter.offset(-1, 0, -1);
        ServerPlayer breaker = createMockPlayer(helper, absCenter);
        breaker.setGameMode(GameType.SURVIVAL);

        // 从边角破坏，应清空 3×3 全部 9 格且仅掉落 1 个棋盘物品
        ModBlocks.WCHESS.playerWillDestroy(level, absCorner, level.getBlockState(absCorner), breaker);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (!level.getBlockState(absCenter.offset(i, 0, j)).isAir()) {
                    helper.fail(Component.literal("Expected all 9 blocks cleared after breaking corner"));
                    return;
                }
            }
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(absCenter).inflate(3.0),
                e -> e.getItem().is(ModBlocks.WCHESS.asItem()));
        int totalCount = drops.stream().mapToInt(e -> e.getItem().getCount()).sum();
        if (totalCount != 1) {
            helper.fail(Component.literal("Expected exactly 1 wchess item dropped, got " + totalCount));
            return;
        }
        helper.succeed();
    }

    private static void placeBoardWithFacing(GameTestHelper helper, BlockPos relCenter,
                                             net.minecraft.world.level.block.Block block, Direction facing) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.setBlock(relCenter.offset(x, -1, z), Blocks.STONE);
                helper.setBlock(relCenter.offset(x, 0, z), Blocks.AIR);
                helper.setBlock(relCenter.offset(x, 1, z), Blocks.AIR);
            }
        }
        BlockState centerState = block.defaultBlockState()
                .setValue(GomokuBlock.PART, BoardPart.CENTER)
                .setValue(GomokuBlock.FACING, facing);
        helper.setBlock(relCenter, centerState);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BoardPart part = BoardPart.getPartByPos(i, j);
                if (part != null && !part.isCenter()) {
                    helper.setBlock(relCenter.offset(i, 0, j), centerState.setValue(GomokuBlock.PART, part));
                }
            }
        }
    }

    private static void clickCChessCell(CChessBlockEntity be, ServerPlayer player, int gx, int gz) {
        double clickX = gx * 0.304 - 1.365;
        double clickZ = gz * 0.304 - 1.370;
        int partX = Math.max(-1, Math.min(1, (int) Math.floor(clickX + 0.5)));
        int partZ = Math.max(-1, Math.min(1, (int) Math.floor(clickZ + 0.5)));
        BoardPart part = BoardPart.getPartByPos(partX, partZ);
        Vec3 localHit = new Vec3(clickX - partX + 0.5, 0.125, clickZ - partZ + 0.5);
        be.handlePlayerInteract(player, localHit, part, Direction.SOUTH);
    }

    private static void clickWChessCell(WChessBlockEntity be, ServerPlayer player, int fx, int fz) {
        double clickX = fx * 0.25 - 1.0 + 0.125;
        double clickZ = fz * 0.25 - 1.0 + 0.125;
        int partX = Math.max(-1, Math.min(1, (int) Math.floor(clickX + 0.5)));
        int partZ = Math.max(-1, Math.min(1, (int) Math.floor(clickZ + 0.5)));
        BoardPart part = BoardPart.getPartByPos(partX, partZ);
        Vec3 localHit = new Vec3(clickX - partX + 0.5, 0.125, clickZ - partZ + 0.5);
        be.handlePlayerInteract(player, localHit, part, Direction.SOUTH);
    }

    private static List<Path> findFilesWithPrefix(Path dir, String prefix, String ext) throws Exception {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (var stream = Files.list(dir)) {
            return stream.filter(p -> {
                String name = p.getFileName().toString();
                return name.startsWith(prefix) && name.endsWith("." + ext);
            }).toList();
        }
    }

    @GameTest
    public void testAutoRecordExportForAllBoards(GameTestHelper helper) {
        try {
            ServerLevel level = helper.getLevel();
            Path serverDir = level.getServer().getServerDirectory();
            String tag = UUID.randomUUID().toString().substring(0, 4);

            // 1. 五子棋实局五连胜（带钻石赌注）：验证同时生成 .sgf 与 .lib
            BlockPos gomokuPos = new BlockPos(3, 2, 3);
            placeBoardWithFacing(helper, gomokuPos, ModBlocks.GOMOKU, Direction.NORTH);
            GomokuBlockEntity gomokuBe = helper.getBlockEntity(gomokuPos, GomokuBlockEntity.class);
            ServerPlayer gBlack = createNamedMockPlayer(helper, helper.absolutePos(gomokuPos), "GBlack_" + tag);
            ServerPlayer gWhite = createNamedMockPlayer(helper, helper.absolutePos(gomokuPos), "GWhite_" + tag);
            gomokuBe.handlePlayerInteract(gBlack, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
            gomokuBe.getHostWagerContainer().setItem(0, new ItemStack(Items.DIAMOND, 2));
            gomokuBe.confirmWaiting(gBlack);
            gomokuBe.handlePlayerInteract(gWhite, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.NORTH);
            gomokuBe.acceptChallenge(gWhite, new ItemStack(Items.DIAMOND, 2));
            for (int i = 0; i < 4; i++) {
                clickGomokuCell(gomokuBe, gBlack, 4 + i, 7);
                clickGomokuCell(gomokuBe, gWhite, 4 + i, 8);
            }
            clickGomokuCell(gomokuBe, gBlack, 8, 7);

            Path gomokuDir = BoardGameRecordManager.resolveSubDir(serverDir, BoardGameRecordManager.SUBDIR_GOMOKU);
            String gomokuPrefix = "GBlack_" + tag + "vsGWhite_" + tag + "-";
            List<Path> sgfFiles = findFilesWithPrefix(gomokuDir, gomokuPrefix, "sgf");
            List<Path> libFiles = findFilesWithPrefix(gomokuDir, gomokuPrefix, "lib");
            if (sgfFiles.size() != 1 || libFiles.size() != 1) {
                helper.fail(Component.literal("Expected 1 .sgf and 1 .lib for gomoku, got sgf="
                        + sgfFiles.size() + ", lib=" + libFiles.size()));
                return;
            }
            String sgfText = Files.readString(sgfFiles.get(0), StandardCharsets.UTF_8);
            if (!sgfText.contains(";B[eh]") || !sgfText.contains(";B[ih]") || !sgfText.contains("RE[B+]")) {
                helper.fail(Component.literal("Unexpected gomoku SGF content: " + sgfText));
                return;
            }
            byte[] libBytes = Files.readAllBytes(libFiles.get(0));
            if (libBytes.length < 26 || libBytes[0] != (byte) 0xFF || !"RenLib".equals(new String(libBytes, 1, 6, StandardCharsets.US_ASCII))) {
                helper.fail(Component.literal("Invalid RenLib .lib file header or size"));
                return;
            }

            // 2. 中国象棋实局：红炮二平五 -> 黑马８进７ -> 红方认输
            BlockPos cchessPos = new BlockPos(3, 2, 3);
            placeBoardWithFacing(helper, cchessPos, ModBlocks.CCHESS, Direction.SOUTH);
            CChessBlockEntity cchessBe = helper.getBlockEntity(cchessPos, CChessBlockEntity.class);
            ServerPlayer cRed = createNamedMockPlayer(helper, helper.absolutePos(cchessPos), "CRed_" + tag);
            ServerPlayer cBlack = createNamedMockPlayer(helper, helper.absolutePos(cchessPos), "CBlack_" + tag);
            cchessBe.handlePlayerInteract(cRed, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            cchessBe.confirmWaiting(cRed);
            cchessBe.handlePlayerInteract(cBlack, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            cchessBe.acceptChallenge(cBlack, ItemStack.EMPTY);

            clickCChessCell(cchessBe, cRed, 7, 7);   // 选红二路炮
            clickCChessCell(cchessBe, cRed, 4, 7);   // 炮二平五
            clickCChessCell(cchessBe, cBlack, 7, 0); // 选黑 8 路马
            clickCChessCell(cchessBe, cBlack, 6, 2); // 马８进７
            cchessBe.resign(cRed);

            Path cchessDir = BoardGameRecordManager.resolveSubDir(serverDir, BoardGameRecordManager.SUBDIR_CCHESS);
            String cchessPrefix = "CRed_" + tag + "vsCBlack_" + tag + "-";
            List<Path> cchessPgns = findFilesWithPrefix(cchessDir, cchessPrefix, "pgn");
            if (cchessPgns.size() != 1) {
                helper.fail(Component.literal("Expected 1 PGN for cchess, got " + cchessPgns.size()));
                return;
            }
            byte[] cchessBytes = Files.readAllBytes(cchessPgns.get(0));
            String cchessText = new String(cchessBytes, BoardGameRecordManager.CCHESS_PGN_CHARSET);
            if (!cchessText.contains("[Game \"Chinese Chess\"]\r\n")
                    || !cchessText.contains("[Format \"Chinese\"]\r\n")
                    || !cchessText.contains("[FEN \"rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w - - 0 1\"]\r\n")
                    || !cchessText.contains("1. 炮二平五 马８进７\r\n0-1\r\n")
                    || !cchessText.contains("[Result \"0-1\"]\r\n")) {
                helper.fail(Component.literal("Unexpected cchess PGN content (GBK): " + cchessText));
                return;
            }

            // 3. 国际象棋实局：愚者将死 (1. f3 e5 2. g4 Qh4#)
            BlockPos wchessPos = new BlockPos(3, 2, 3);
            placeBoardWithFacing(helper, wchessPos, ModBlocks.WCHESS, Direction.SOUTH);
            WChessBlockEntity wchessBe = helper.getBlockEntity(wchessPos, WChessBlockEntity.class);
            ServerPlayer wWhite = createNamedMockPlayer(helper, helper.absolutePos(wchessPos), "WWhite_" + tag);
            ServerPlayer wBlack = createNamedMockPlayer(helper, helper.absolutePos(wchessPos), "WBlack_" + tag);
            wchessBe.handlePlayerInteract(wWhite, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            wchessBe.confirmWaiting(wWhite);
            wchessBe.handlePlayerInteract(wBlack, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            wchessBe.acceptChallenge(wBlack, ItemStack.EMPTY);

            clickWChessCell(wchessBe, wWhite, 5, 6); // f2
            clickWChessCell(wchessBe, wWhite, 5, 5); // -> f3
            clickWChessCell(wchessBe, wBlack, 4, 1); // e7
            clickWChessCell(wchessBe, wBlack, 4, 3); // -> e5
            clickWChessCell(wchessBe, wWhite, 6, 6); // g2
            clickWChessCell(wchessBe, wWhite, 6, 4); // -> g4
            clickWChessCell(wchessBe, wBlack, 3, 0); // d8
            clickWChessCell(wchessBe, wBlack, 7, 4); // -> h4#

            if (wchessBe.getPhase() != BoardGamePhase.FINISHED || wchessBe.getResult() != BoardGameResult.SECOND_WIN) {
                helper.fail(Component.literal("Expected WChess checkmate SECOND_WIN, got "
                        + wchessBe.getPhase() + "/" + wchessBe.getResult()));
                return;
            }
            Path wchessDir = BoardGameRecordManager.resolveSubDir(serverDir, BoardGameRecordManager.SUBDIR_WCHESS);
            String wchessPrefix = "WWhite_" + tag + "vsWBlack_" + tag + "-";
            List<Path> wchessPgns = findFilesWithPrefix(wchessDir, wchessPrefix, "pgn");
            if (wchessPgns.size() != 1) {
                helper.fail(Component.literal("Expected 1 PGN for wchess, got " + wchessPgns.size()));
                return;
            }
            String wchessText = Files.readString(wchessPgns.get(0), StandardCharsets.UTF_8);
            if (!wchessText.contains("1. f3 e5 2. g4 Qh4#") || !wchessText.contains("[Result \"0-1\"]")) {
                helper.fail(Component.literal("Unexpected wchess PGN content: " + wchessText));
                return;
            }

            // 4. 0 步空对局直接认输：不应产生棋谱文件
            BlockPos emptyPos = new BlockPos(3, 2, 3);
            placeBoardWithFacing(helper, emptyPos, ModBlocks.CCHESS, Direction.SOUTH);
            CChessBlockEntity emptyBe = helper.getBlockEntity(emptyPos, CChessBlockEntity.class);
            ServerPlayer eRed = createNamedMockPlayer(helper, helper.absolutePos(emptyPos), "EmptyA_" + tag);
            ServerPlayer eBlack = createNamedMockPlayer(helper, helper.absolutePos(emptyPos), "EmptyB_" + tag);
            emptyBe.handlePlayerInteract(eRed, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            emptyBe.confirmWaiting(eRed);
            emptyBe.handlePlayerInteract(eBlack, new Vec3(0.5, 0.1, 0.5), BoardPart.CENTER, Direction.SOUTH);
            emptyBe.acceptChallenge(eBlack, ItemStack.EMPTY);
            emptyBe.resign(eRed);

            List<Path> emptyPgns = findFilesWithPrefix(cchessDir, "EmptyA_" + tag + "vsEmptyB_" + tag + "-", "pgn");
            if (!emptyPgns.isEmpty()) {
                helper.fail(Component.literal("Expected 0 PGN files for empty match, got " + emptyPgns.size()));
                return;
            }

            helper.succeed();
        } catch (Exception e) {
            helper.fail(Component.literal("Exception in testAutoRecordExportForAllBoards: " + e));
        }
    }
}

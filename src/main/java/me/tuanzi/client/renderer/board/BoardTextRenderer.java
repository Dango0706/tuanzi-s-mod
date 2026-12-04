package me.tuanzi.client.renderer.board;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.tuanzi.block.board.AbstractBoardGameBlock;
import me.tuanzi.block.board.AbstractBoardGameBlockEntity;
import me.tuanzi.game.board.BoardGamePhase;
import me.tuanzi.game.board.BoardGameResult;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 棋盘悬浮文字状态提取与统一渲染器：
 * 等待期显示赌注物品/数量或友谊切磋；对局中显示当前回合及离座倒计时；结算期显示胜负与重置提示。
 */
@Environment(EnvType.CLIENT)
public final class BoardTextRenderer {
    public static final int TIPS_RENDER_DISTANCE = 16;
    public static final int PIECE_RENDER_DISTANCE = 24;
    private static final int BG_COLOR = 0x66000000;

    private BoardTextRenderer() {
    }

    public static void extractCommonState(AbstractBoardGameBlockEntity be, BoardGameRenderState state, Vec3 cameraPosition) {
        state.facing = be.getBlockState().hasProperty(AbstractBoardGameBlock.FACING)
                ? be.getBlockState().getValue(AbstractBoardGameBlock.FACING)
                : Direction.NORTH;
        state.gameType = be.getGameType();
        state.phase = be.getPhase();
        state.result = be.getResult();
        state.hostIsFirst = be.isHostIsFirst();
        state.hostName = be.getHostName();
        state.firstPlayerName = be.getFirstPlayerName();
        state.secondPlayerName = be.getSecondPlayerName();
        state.wagerEnabled = be.isWagerEnabled();
        ItemStack hostWager = be.getHostWager();
        if (!hostWager.isEmpty()) {
            state.wagerItemName = hostWager.getHoverName();
            state.wagerCount = hostWager.getCount();
        } else {
            state.wagerItemName = Component.empty();
            state.wagerCount = 0;
        }
        state.firstAway = be.isFirstAway();
        state.firstAwaySeconds = be.getFirstAwaySeconds();
        state.secondAway = be.isSecondAway();
        state.secondAwaySeconds = be.getSecondAwaySeconds();
        state.hasDrawOffer = be.getDrawOfferFromUuid() != null;
        state.turnCount = be.getTurnCount();
        state.firstSideTurn = be.isFirstSideTurn();
        state.cameraDistSqr = cameraPosition.distanceToSqr(
                be.getBlockPos().getX() + 0.5,
                be.getBlockPos().getY() + 0.5,
                be.getBlockPos().getZ() + 0.5
        );
    }

    public static void applyBoardTransform(PoseStack poseStack, Direction facing) {
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.rotate(Axis.ZN.rotationDegrees(180));
        poseStack.rotate(Axis.YN.rotationDegrees(facing.get2DDataValue() * 90));
        if (facing == Direction.SOUTH || facing == Direction.NORTH) {
            poseStack.rotate(Axis.YN.rotationDegrees(180));
        }
    }

    /**
     * 生成当前棋格棋子的模型变换矩阵：先手回合保持默认朝向，后手回合原地水平旋转 180° 朝向后手玩家。
     */
    public static Matrix4f createPiecePose(Matrix4f cellPose, boolean firstSideTurn) {
        Matrix4f mat = new Matrix4f(cellPose);
        if (!firstSideTurn) {
            mat.rotateY((float) Math.PI);
        }
        return mat;
    }

    /**
     * 生成与 {@link #createPiecePose(Matrix4f, boolean)} 对应的法线变换矩阵。
     */
    public static Matrix3f createPieceNormal(Matrix3f baseNormal, boolean firstSideTurn) {
        Matrix3f norm = new Matrix3f(baseNormal);
        if (!firstSideTurn) {
            norm.rotateY((float) Math.PI);
        }
        return norm;
    }

    public static void submitFloatingText(
            BoardGameRenderState state,
            Font font,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        if (state.phase == BoardGamePhase.IDLE || state.cameraDistSqr > TIPS_RENDER_DISTANCE * TIPS_RENDER_DISTANCE) {
            return;
        }

        List<LineEntry> lines = buildLines(state);
        if (lines.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.95, 0.5);
        poseStack.rotate(Axis.YN.rotationDegrees(180.0F + camera.yRot));
        poseStack.rotate(Axis.XN.rotationDegrees(camera.xRot));
        poseStack.scale(0.02F, -0.02F, 0.02F);

        int lineHeight = 11;
        int startY = -(lines.size() - 1) * lineHeight;
        for (int i = 0; i < lines.size(); i++) {
            LineEntry entry = lines.get(i);
            FormattedCharSequence seq = entry.text.getVisualOrderText();
            float x = -font.width(seq) / 2.0F;
            float y = startY + i * lineHeight;
            submitNodeCollector.submitText(
                    poseStack,
                    x,
                    y,
                    seq,
                    true,
                    Font.DisplayMode.POLYGON_OFFSET,
                    15728880,
                    entry.color,
                    BG_COLOR,
                    0
            );
        }

        poseStack.popPose();
    }

    private static List<LineEntry> buildLines(BoardGameRenderState state) {
        List<LineEntry> lines = new ArrayList<>();
        if (state.phase == BoardGamePhase.WAITING) {
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.waiting_title").withStyle(ChatFormatting.BOLD),
                    0xFF55FFFF
            ));
            Component hostSide = Component.translatable(state.gameType.getSideKey(state.hostIsFirst));
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.waiting_host", state.hostName, hostSide),
                    0xFFFFFFFF
            ));
            if (state.wagerEnabled && state.wagerCount > 0) {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.waiting_wager",
                                state.wagerItemName, state.wagerCount).withStyle(ChatFormatting.GOLD),
                        0xFFFFAA00
                ));
            } else {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.waiting_friendly").withStyle(ChatFormatting.GREEN),
                        0xFF55FF55
                ));
            }
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.waiting_join_hint"),
                    0xFFCCCCCC
            ));
        } else if (state.phase == BoardGamePhase.PLAYING) {
            Component sideName = Component.translatable(state.gameType.getSideKey(state.firstSideTurn));
            String turnPlayer = state.firstSideTurn ? state.firstPlayerName : state.secondPlayerName;
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.playing_turn", sideName, turnPlayer),
                    0xFFFFFFAA
            ));
            if (state.firstAway) {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.away_countdown",
                                state.firstPlayerName, state.firstAwaySeconds),
                        0xFFFF5555
                ));
            }
            if (state.secondAway) {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.away_countdown",
                                state.secondPlayerName, state.secondAwaySeconds),
                        0xFFFF5555
                ));
            }
            if (state.hasDrawOffer) {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.draw_pending"),
                        0xFF55FFFF
                ));
            }
        } else if (state.phase == BoardGamePhase.FINISHED) {
            BoardGameResult result = state.result;
            if (result.isDraw()) {
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.result_draw." + result.name().toLowerCase())
                                .withStyle(ChatFormatting.BOLD),
                        0xFFFFFF55
                ));
            } else {
                String winner = result.isFirstWinner() ? state.firstPlayerName : state.secondPlayerName;
                Component winSide = Component.translatable(state.gameType.getSideKey(result.isFirstWinner()));
                lines.add(new LineEntry(
                        Component.translatable("overlay.tuanzis_mod.board_game.result_win", winner, winSide)
                                .withStyle(ChatFormatting.BOLD),
                        0xFFFFD700
                ));
            }
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.round_count", state.turnCount),
                    0xFFFFFFFF
            ));
            if (state.wagerEnabled && state.wagerCount > 0) {
                lines.add(new LineEntry(
                        result.isDraw()
                                ? Component.translatable("overlay.tuanzis_mod.board_game.wager_returned", state.wagerItemName, state.wagerCount)
                                : Component.translatable("overlay.tuanzis_mod.board_game.wager_won", state.wagerItemName, state.wagerCount * 2),
                        0xFFFFAA00
                ));
            }
            lines.add(new LineEntry(
                    Component.translatable("overlay.tuanzis_mod.board_game.click_box_reset").withStyle(ChatFormatting.UNDERLINE),
                    0xFF55FFFF
            ));
        }
        return lines;
    }

    private record LineEntry(Component text, int color) {
    }
}

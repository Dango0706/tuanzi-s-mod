package me.tuanzi.client.renderer.board;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.tuanzi.Tuanzis_mod;
import me.tuanzi.block.board.GomokuBlockEntity;
import me.tuanzi.game.board.gomoku.GomokuPoint;
import me.tuanzi.game.board.gomoku.GomokuRules;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * 五子棋棋盘方块实体渲染器。
 */
@Environment(EnvType.CLIENT)
public class GomokuBlockEntityRenderer implements BlockEntityRenderer<GomokuBlockEntity, GomokuBlockEntityRenderer.GomokuRenderState> {
    private static final Identifier BOARD_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/gomoku.json");
    private static final Identifier PIECE_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/gomoku_piece.json");
    private static final Identifier BOARD_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/gomoku.png");
    private static final Identifier BLACK_PIECE_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/gomoku_black_piece.png");
    private static final Identifier WHITE_PIECE_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/gomoku_white_piece.png");

    private final Font font;

    public GomokuBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @Override
    public GomokuRenderState createRenderState() {
        return new GomokuRenderState();
    }

    @Override
    public void extractRenderState(
            GomokuBlockEntity blockEntity,
            GomokuRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        BoardTextRenderer.extractCommonState(blockEntity, state, cameraPosition);
        int[][] src = blockEntity.getChessData();
        state.board = new int[GomokuRules.BOARD_SIZE][GomokuRules.BOARD_SIZE];
        for (int i = 0; i < GomokuRules.BOARD_SIZE; i++) {
            System.arraycopy(src[i], 0, state.board[i], 0, GomokuRules.BOARD_SIZE);
        }
        state.latestPoint = blockEntity.getLatestChessPoint();
    }

    @Override
    public void submit(
            GomokuRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        SimpleBedrockBlockModel boardModel = SimpleBedrockBlockModel.getOrLoad(BOARD_MODEL);
        if (boardModel != null) {
            poseStack.pushPose();
            BoardTextRenderer.applyBoardTransform(poseStack, state.facing);
            int light = state.lightCoords;
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BOARD_TEX),
                    (pose, vc) -> boardModel.renderAll(pose.pose(), pose.normal(), vc, light, OverlayTexture.NO_OVERLAY));
            poseStack.popPose();
        }

        if (state.cameraDistSqr <= BoardTextRenderer.PIECE_RENDER_DISTANCE * BoardTextRenderer.PIECE_RENDER_DISTANCE) {
            SimpleBedrockBlockModel pieceModel = SimpleBedrockBlockModel.getOrLoad(PIECE_MODEL);
            if (pieceModel != null) {
                renderPieces(state, pieceModel, poseStack, submitNodeCollector, GomokuPoint.BLACK, BLACK_PIECE_TEX);
                renderPieces(state, pieceModel, poseStack, submitNodeCollector, GomokuPoint.WHITE, WHITE_PIECE_TEX);
            }

            if (state.latestPoint != null && !state.latestPoint.equals(GomokuPoint.NULL)) {
                poseStack.pushPose();
                poseStack.translate(-0.42 + state.latestPoint.x * 0.1316, 0.25, -0.42 + state.latestPoint.y * 0.1316);
                poseStack.rotate(Axis.YN.rotationDegrees(180.0F + camera.yRot));
                poseStack.scale(0.015625F, -0.015625F, 0.015625F);
                var marker = Component.literal("▼").getVisualOrderText();
                float width = (-this.font.width(marker) / 2.0F) + 0.5F;
                submitNodeCollector.submitText(poseStack, width, -1.5F, marker, false,
                        Font.DisplayMode.POLYGON_OFFSET, 15728880, 0xFFFF0000, 0, 0);
                poseStack.popPose();
            }
        }

        BoardTextRenderer.submitFloatingText(state, this.font, poseStack, submitNodeCollector, camera);
    }

    private void renderPieces(
            GomokuRenderState state,
            SimpleBedrockBlockModel pieceModel,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int targetType,
            Identifier texture
    ) {
        int[][] board = state.board;
        boolean any = false;
        for (int[] row : board) {
            for (int cell : row) {
                if (cell == targetType) {
                    any = true;
                    break;
                }
            }
            if (any) {
                break;
            }
        }
        if (!any) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.rotate(Axis.ZN.rotationDegrees(180));
        poseStack.translate(0.92, -0.1, -1.055);
        int light = state.lightCoords;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, vc) -> {
            Matrix4f mat = new Matrix4f(pose.pose());
            Matrix3f norm = pose.normal();
            for (int x = 0; x < GomokuRules.BOARD_SIZE; x++) {
                for (int y = 0; y < GomokuRules.BOARD_SIZE; y++) {
                    mat.translate(0.0F, 0.0F, 0.1316F);
                    if (board[x][y] == targetType) {
                        pieceModel.renderAll(mat, norm, vc, light, OverlayTexture.NO_OVERLAY);
                    }
                }
                mat.translate(-0.1316F, 0.0F, -1.974F);
            }
        });
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    public static class GomokuRenderState extends BoardGameRenderState {
        public int[][] board = new int[GomokuRules.BOARD_SIZE][GomokuRules.BOARD_SIZE];
        public GomokuPoint latestPoint = GomokuPoint.NULL;
    }
}

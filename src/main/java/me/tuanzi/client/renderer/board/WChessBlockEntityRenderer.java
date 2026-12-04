package me.tuanzi.client.renderer.board;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.tuanzi.Tuanzis_mod;
import me.tuanzi.block.board.WChessBlockEntity;
import me.tuanzi.game.board.wchess.WChessBoardHelper;
import me.tuanzi.game.board.wchess.WChessPosition;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * 国际象棋棋盘方块实体渲染器。
 */
@Environment(EnvType.CLIENT)
public class WChessBlockEntityRenderer implements BlockEntityRenderer<WChessBlockEntity, WChessBlockEntityRenderer.WChessRenderState> {
    private static final Identifier BOARD_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/wchess.json");
    private static final Identifier PIECES_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/wchess_pieces.json");
    private static final Identifier BOARD_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/wchess.png");
    private static final Identifier PIECES_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/wchess_pieces.png");

    private static final String[] PIECE_BONE_NAMES = new String[23];

    static {
        PIECE_BONE_NAMES[8] = "KING_W";
        PIECE_BONE_NAMES[9] = "QUEEN_W";
        PIECE_BONE_NAMES[10] = "ROOK_W";
        PIECE_BONE_NAMES[11] = "BISHOP_W";
        PIECE_BONE_NAMES[12] = "KNIGHT_W";
        PIECE_BONE_NAMES[13] = "PAWN_W";

        PIECE_BONE_NAMES[16] = "KING_B";
        PIECE_BONE_NAMES[17] = "QUEEN_B";
        PIECE_BONE_NAMES[18] = "ROOK_B";
        PIECE_BONE_NAMES[19] = "BISHOP_B";
        PIECE_BONE_NAMES[20] = "KNIGHT_B";
        PIECE_BONE_NAMES[21] = "PAWN_B";
    }

    private final Font font;

    public WChessBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @Override
    public WChessRenderState createRenderState() {
        return new WChessRenderState();
    }

    @Override
    public void extractRenderState(
            WChessBlockEntity blockEntity,
            WChessRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        BoardTextRenderer.extractCommonState(blockEntity, state, cameraPosition);
        byte[] src = blockEntity.getChessData().squares;
        state.squares = new byte[src.length];
        System.arraycopy(src, 0, state.squares, 0, src.length);
        state.selectChessPoint = blockEntity.getSelectChessPoint();
    }

    @Override
    public void submit(
            WChessRenderState state,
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
            SimpleBedrockBlockModel piecesModel = SimpleBedrockBlockModel.getOrLoad(PIECES_MODEL);
            if (piecesModel != null) {
                renderPieces(state, piecesModel, poseStack, submitNodeCollector);
            }
        }

        BoardTextRenderer.submitFloatingText(state, this.font, poseStack, submitNodeCollector, camera);
    }

    private void renderPieces(
            WChessRenderState state,
            SimpleBedrockBlockModel piecesModel,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        poseStack.pushPose();
        switch (state.facing) {
            case NORTH -> poseStack.translate(0.875 + 0.5, 1.625, 0.875 + 0.5);
            case EAST -> poseStack.translate(-0.875 + 0.5, 1.625, 0.875 + 0.5);
            case WEST -> poseStack.translate(0.875 + 0.5, 1.625, -0.875 + 0.5);
            default -> poseStack.translate(-0.875 + 0.5, 1.625, -0.875 + 0.5);
        }
        poseStack.rotate(Axis.ZN.rotationDegrees(180));
        poseStack.rotate(Axis.YN.rotationDegrees(state.facing.get2DDataValue() * 90));
        if (state.facing == Direction.SOUTH || state.facing == Direction.NORTH) {
            poseStack.rotate(Axis.YN.rotationDegrees(180));
        }

        int light = state.lightCoords;
        int selectX = WChessPosition.FILE_X(state.selectChessPoint);
        int selectY = WChessPosition.RANK_Y(state.selectChessPoint);
        byte[] data = state.squares;

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PIECES_TEX), (pose, vc) -> {
            Matrix4f mat = new Matrix4f(pose.pose());
            Matrix3f norm = BoardTextRenderer.createPieceNormal(pose.normal(), state.firstSideTurn);
            SimpleBedrockBlockModel.BedrockPart selectedPart = piecesModel.getPart("SELECT");
            for (int y = WChessPosition.RANK_TOP; y <= WChessPosition.RANK_BOTTOM; y++) {
                for (int x = WChessPosition.FILE_LEFT; x <= WChessPosition.FILE_RIGHT; x++) {
                    byte pieceIndex = data[WChessPosition.COORD_XY(x, y)];
                    if ((WChessBoardHelper.isWhite(pieceIndex) || WChessBoardHelper.isBlack(pieceIndex))
                            && pieceIndex >= 0 && pieceIndex < PIECE_BONE_NAMES.length) {
                        String boneName = PIECE_BONE_NAMES[pieceIndex];
                        SimpleBedrockBlockModel.BedrockPart part = boneName != null ? piecesModel.getPart(boneName) : null;
                        if (part != null) {
                            Matrix4f pieceMat = BoardTextRenderer.createPiecePose(mat, state.firstSideTurn)
                                    .scale(0.9F, 0.9F, 0.9F)
                                    .translate(0.0F, 0.175F, 0.0F);
                            part.render(pieceMat, norm, vc, light, OverlayTexture.NO_OVERLAY);
                            if (selectX == x && selectY == y && selectedPart != null) {
                                selectedPart.render(pieceMat, norm, vc, light, OverlayTexture.NO_OVERLAY);
                            }
                        }
                    }
                    mat.translate(0.25F, 0.0F, 0.0F);
                }
                mat.translate(-0.25F * 8.0F, 0.0F, -0.25F);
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

    public static class WChessRenderState extends BoardGameRenderState {
        public byte[] squares = new byte[128];
        public int selectChessPoint = 0;
    }
}

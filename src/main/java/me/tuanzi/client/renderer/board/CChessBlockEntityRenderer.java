package me.tuanzi.client.renderer.board;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.tuanzi.Tuanzis_mod;
import me.tuanzi.block.board.CChessBlockEntity;
import me.tuanzi.game.board.cchess.CChessBoardHelper;
import me.tuanzi.game.board.cchess.CChessPosition;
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
 * 中国象棋棋盘方块实体渲染器。
 */
@Environment(EnvType.CLIENT)
public class CChessBlockEntityRenderer implements BlockEntityRenderer<CChessBlockEntity, CChessBlockEntityRenderer.CChessRenderState> {
    private static final Identifier BOARD_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/cchess.json");
    private static final Identifier PIECES_MODEL = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "models/bedrock/block/cchess_pieces.json");
    private static final Identifier BOARD_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/cchess.png");
    private static final Identifier PIECES_TEX = Identifier.fromNamespaceAndPath(Tuanzis_mod.MOD_ID, "textures/bedrock/block/cchess_pieces.png");

    private static final String[] PIECE_BONE_NAMES = new String[23];

    static {
        PIECE_BONE_NAMES[8] = "ShuaiRed";
        PIECE_BONE_NAMES[9] = "ShiRed";
        PIECE_BONE_NAMES[10] = "XiangRed";
        PIECE_BONE_NAMES[11] = "MaRed";
        PIECE_BONE_NAMES[12] = "JuRed";
        PIECE_BONE_NAMES[13] = "PaoRed";
        PIECE_BONE_NAMES[14] = "BingRed";

        PIECE_BONE_NAMES[16] = "JiangBlack";
        PIECE_BONE_NAMES[17] = "ShiBlack";
        PIECE_BONE_NAMES[18] = "XiangBlack";
        PIECE_BONE_NAMES[19] = "MaBlack";
        PIECE_BONE_NAMES[20] = "JuBlack";
        PIECE_BONE_NAMES[21] = "PaoBlack";
        PIECE_BONE_NAMES[22] = "ZuBlack";
    }

    private final Font font;

    public CChessBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @Override
    public CChessRenderState createRenderState() {
        return new CChessRenderState();
    }

    @Override
    public void extractRenderState(
            CChessBlockEntity blockEntity,
            CChessRenderState state,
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
            CChessRenderState state,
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
            CChessRenderState state,
            SimpleBedrockBlockModel piecesModel,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        poseStack.pushPose();
        switch (state.facing) {
            case NORTH -> poseStack.translate(1.365 + 0.5, 1.625, 1.370 + 0.5);
            case EAST -> poseStack.translate(-1.365 + 0.5, 1.625, 1.370 + 0.5);
            case WEST -> poseStack.translate(1.365 + 0.5, 1.625, -1.370 + 0.5);
            default -> poseStack.translate(-1.365 + 0.5, 1.625, -1.370 + 0.5);
        }
        poseStack.rotate(Axis.ZN.rotationDegrees(180));
        poseStack.rotate(Axis.YN.rotationDegrees(state.facing.get2DDataValue() * 90));
        if (state.facing == Direction.SOUTH || state.facing == Direction.NORTH) {
            poseStack.rotate(Axis.YN.rotationDegrees(180));
        }

        int light = state.lightCoords;
        int selectX = CChessPosition.FILE_X(state.selectChessPoint);
        int selectY = CChessPosition.RANK_Y(state.selectChessPoint);
        byte[] data = state.squares;

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PIECES_TEX), (pose, vc) -> {
            Matrix4f mat = new Matrix4f(pose.pose());
            Matrix3f norm = BoardTextRenderer.createPieceNormal(pose.normal(), state.firstSideTurn);
            SimpleBedrockBlockModel.BedrockPart selectedPart = piecesModel.getPart("Selected");
            for (int y = CChessPosition.RANK_TOP; y <= CChessPosition.RANK_BOTTOM; y++) {
                for (int x = CChessPosition.FILE_LEFT; x <= CChessPosition.FILE_RIGHT; x++) {
                    byte pieceIndex = data[CChessPosition.COORD_XY(x, y)];
                    if ((CChessBoardHelper.isRed(pieceIndex) || CChessBoardHelper.isBlack(pieceIndex))
                            && pieceIndex >= 0 && pieceIndex < PIECE_BONE_NAMES.length) {
                        String boneName = PIECE_BONE_NAMES[pieceIndex];
                        SimpleBedrockBlockModel.BedrockPart part = boneName != null ? piecesModel.getPart(boneName) : null;
                        if (part != null) {
                            Matrix4f pieceMat = BoardTextRenderer.createPiecePose(mat, state.firstSideTurn);
                            part.render(pieceMat, norm, vc, light, OverlayTexture.NO_OVERLAY);
                            if (selectX == x && selectY == y && selectedPart != null) {
                                selectedPart.render(pieceMat, norm, vc, light, OverlayTexture.NO_OVERLAY);
                            }
                        }
                    }
                    mat.translate(0.304F, 0.0F, 0.0F);
                }
                mat.translate(-0.304F * 9.0F, 0.0F, -0.304F);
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

    public static class CChessRenderState extends BoardGameRenderState {
        public byte[] squares = new byte[256];
        public int selectChessPoint = 0;
    }
}

package me.tuanzi.entity;

import me.tuanzi.block.board.AbstractBoardGameBlockEntity;
import me.tuanzi.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 棋盘对局专用座位实体：绑定到棋盘中心坐标与阵营侧（0=先手，1=后手）。
 * 玩家离座或棋盘移除时自动通知棋盘方块实体并销毁自身。
 */
public class BoardSeatEntity extends Entity {
    private static final String KEY_BOARD_POS_X = "BoardPosX";
    private static final String KEY_BOARD_POS_Y = "BoardPosY";
    private static final String KEY_BOARD_POS_Z = "BoardPosZ";
    private static final String KEY_HAS_BOARD_POS = "HasBoardPos";
    private static final String KEY_SEAT_SIDE = "SeatSide";
    private static final String KEY_OCCUPANT_UUID = "OccupantUuid";

    private @Nullable BlockPos boardCenterPos;
    private int seatSide = 0;
    private @Nullable UUID occupantUuid;
    private boolean notifiedVacate = false;

    public BoardSeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public BoardSeatEntity(Level level, BlockPos boardCenterPos, int seatSide, @Nullable UUID occupantUuid) {
        this(ModEntities.BOARD_SEAT, level);
        this.boardCenterPos = boardCenterPos;
        this.seatSide = seatSide;
        this.occupantUuid = occupantUuid;
    }

    public @Nullable BlockPos getBoardCenterPos() {
        return boardCenterPos;
    }

    public int getSeatSide() {
        return seatSide;
    }

    public @Nullable UUID getOccupantUuid() {
        return occupantUuid;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.boardCenterPos == null
                    || !(this.level().getBlockEntity(this.boardCenterPos) instanceof AbstractBoardGameBlockEntity boardBe)) {
                this.discard();
                return;
            }
            if (this.getPassengers().isEmpty()) {
                if (!this.notifiedVacate) {
                    this.notifiedVacate = true;
                    boardBe.onSeatVacated(this.seatSide, this.occupantUuid, this.getUUID());
                }
                this.discard();
            }
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // 下车时在当前座位稍上方平稳站立，避免卡入地面或棋盘碰撞箱
        return new Vec3(this.getX(), this.getY() + 0.55, this.getZ());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        if (input.getBooleanOr(KEY_HAS_BOARD_POS, false)) {
            int bx = input.getIntOr(KEY_BOARD_POS_X, 0);
            int by = input.getIntOr(KEY_BOARD_POS_Y, 0);
            int bz = input.getIntOr(KEY_BOARD_POS_Z, 0);
            this.boardCenterPos = new BlockPos(bx, by, bz);
        } else {
            this.boardCenterPos = null;
        }
        this.seatSide = input.getIntOr(KEY_SEAT_SIDE, 0);
        String uuidStr = input.getStringOr(KEY_OCCUPANT_UUID, "");
        if (!uuidStr.isEmpty()) {
            try {
                this.occupantUuid = UUID.fromString(uuidStr);
            } catch (IllegalArgumentException ignored) {
                this.occupantUuid = null;
            }
        } else {
            this.occupantUuid = null;
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (this.boardCenterPos != null) {
            output.putBoolean(KEY_HAS_BOARD_POS, true);
            output.putInt(KEY_BOARD_POS_X, this.boardCenterPos.getX());
            output.putInt(KEY_BOARD_POS_Y, this.boardCenterPos.getY());
            output.putInt(KEY_BOARD_POS_Z, this.boardCenterPos.getZ());
        } else {
            output.putBoolean(KEY_HAS_BOARD_POS, false);
        }
        output.putInt(KEY_SEAT_SIDE, this.seatSide);
        output.putString(KEY_OCCUPANT_UUID, this.occupantUuid != null ? this.occupantUuid.toString() : "");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity);
    }
}

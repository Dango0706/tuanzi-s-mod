package me.tuanzi;

import me.tuanzi.block.entity.SoulMerchantStationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SoulMerchantStationRestockTest {

    @Test
    @DisplayName("测试补货计时周期与工作站同步周期常量")
    public void testIntervalConstants() {
        assertEquals(8000, SoulMerchantStationBlockEntity.RESTOCK_INTERVAL);
        assertEquals(20, SoulMerchantStationBlockEntity.JOB_SITE_SYNC_INTERVAL);
    }

    @Test
    @DisplayName("测试相邻 6 面工作站坐标与维度判定")
    public void testIsAdjacentJobSite() {
        BlockPos stationPos = new BlockPos(-1015, 65, 2233);

        // 相邻 6 面同维度应全部判定为合法
        for (Direction dir : Direction.values()) {
            GlobalPos adjacent = GlobalPos.of(Level.OVERWORLD, stationPos.relative(dir));
            assertTrue(
                    SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, adjacent),
                    "方向 " + dir + " 的相邻方块应为有效相邻工作站"
            );
        }

        // 自身坐标、对角线、距离 >= 2、跨维度、null 均应判定为非法
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, GlobalPos.of(Level.OVERWORLD, stationPos)));
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, GlobalPos.of(Level.OVERWORLD, stationPos.offset(1, -1, 0))));
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, GlobalPos.of(Level.OVERWORLD, stationPos.below(2))));
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, GlobalPos.of(Level.NETHER, stationPos.below())));
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, null));
        assertFalse(SoulMerchantStationBlockEntity.isAdjacentJobSite(null, Level.OVERWORLD, GlobalPos.of(Level.OVERWORLD, stationPos.below())));
    }

    @Test
    @DisplayName("测试复现用户 NBT 中贸易站与正下方潜在工作站的相邻关系")
    public void testReportedNbtCoordinatesAdjacency() {
        // 用户报告 NBT 中村民 Pos = [-1014.5, 65.33, 2233.5] -> 贸易站 BlockPos = (-1015, 65, 2233)
        BlockPos stationPos = BlockPos.containing(-1014.5, 65.33, 2233.5);
        assertEquals(new BlockPos(-1015, 65, 2233), stationPos);

        // 报告中 minecraft:potential_job_site 坐标为 (-1015, 64, 2233)，正处于正下方相邻面
        GlobalPos reportedPotentialJobSite = GlobalPos.of(Level.OVERWORLD, new BlockPos(-1015, 64, 2233));
        assertTrue(SoulMerchantStationBlockEntity.isAdjacentJobSite(stationPos, Level.OVERWORLD, reportedPotentialJobSite));
    }
}

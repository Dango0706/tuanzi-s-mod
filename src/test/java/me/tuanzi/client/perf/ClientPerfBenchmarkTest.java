package me.tuanzi.client.perf;

import me.tuanzi.block.ColorBlock;
import me.tuanzi.init.ModBlocks;
import me.tuanzi.util.LitematicaParser;
import me.tuanzi.world.canvas.CanvasDataCodec;
import me.tuanzi.world.canvas.CanvasFileStorage;
import me.tuanzi.world.canvas.CanvasMetadata;
import me.tuanzi.world.canvas.CanvasPaletteEntry;
import me.tuanzi.world.canvas.CanvasPermission;
import me.tuanzi.world.canvas.CanvasType;
import me.tuanzi.world.canvas.CanvasVoxelData;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClientPerfBenchmarkTest {

    @BeforeAll
    static void init() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    @DisplayName("ClientPerfBenchmark.computeStats 应精确计算 Avg FPS、1% Low、0.1% Low 与 P95/P99")
    void testComputeStatsMath() {
        long[] samples = new long[100];
        for (int i = 0; i < 99; i++) {
            samples[i] = 10_000_000L; // 10ms = 100 FPS
        }
        samples[99] = 100_000_000L; // 最慢 1 帧 100ms = 10 FPS

        ClientPerfBenchmark.Stats stats = ClientPerfBenchmark.computeStats("test", samples, 100);
        assertEquals(100, stats.frames());
        assertEquals(1.09, stats.totalSec(), 0.001);
        assertEquals(100.0 / 1.09, stats.avgFps(), 0.05);
        assertEquals(10.0, stats.onePercentLowFps(), 0.01);
        assertEquals(10.0, stats.pointOnePercentLowFps(), 0.01);
        assertEquals(10.0, stats.p50Ms(), 0.01);
        assertEquals(100.0, stats.p99Ms(), 0.01);
        assertEquals(100.0, stats.maxMs(), 0.01);
    }

    @Test
    @DisplayName("按需从 kelee 平铺.litematic 生成 2D 256x256 与 3D 混合模型基准测试资产")
    void generatePerfBenchAssetsIfRequested() throws Exception {
        if (!Boolean.getBoolean("tuanzi.generatePerfAssets") && !"1".equals(System.getenv("TUANZI_GEN_PERF_ASSETS"))) {
            return;
        }
        Path schematicPath = Path.of("run/schematics/kelee 平铺.litematic");
        assertTrue(Files.isRegularFile(schematicPath), "Missing schematic: " + schematicPath.toAbsolutePath());

        CompoundTag root;
        try (FileInputStream fis = new FileInputStream(schematicPath.toFile())) {
            root = NbtIo.readCompressed(fis, NbtAccounter.unlimitedHeap());
        }
        CompoundTag parsed = LitematicaParser.parseLitematic(root);
        assertNotNull(parsed);

        int width = parsed.getIntOr("Width", 0);
        int height = parsed.getIntOr("Height", 0);
        int length = parsed.getIntOr("Length", 0);
        ListTag paletteTag = parsed.getListOrEmpty("Palette");
        int[] blocks = parsed.getIntArray("Blocks").orElse(new int[0]);
        ListTag beList = parsed.getListOrEmpty("BlockEntities");

        String[] paletteNames = new String[paletteTag.size()];
        for (int i = 0; i < paletteTag.size(); i++) {
            CompoundTag pTag = paletteTag.getCompoundOrEmpty(i);
            paletteNames[i] = pTag.getStringOr("id", "minecraft:air");
        }

        Map<BlockPos, Integer> colorMap = new HashMap<>();
        for (int i = 0; i < beList.size(); i++) {
            CompoundTag rec = beList.getCompoundOrEmpty(i);
            int[] p = rec.getIntArray("pos").orElse(new int[0]);
            if (p.length == 3) {
                CompoundTag nbt = rec.getCompoundOrEmpty("nbt");
                if (nbt.contains("Color")) {
                    colorMap.put(new BlockPos(p[0], p[1], p[2]), nbt.getIntOr("Color", 0xFFFFFF));
                }
            }
        }

        // 构建 2D 256x256 画布，居中/平铺放入 kelee 平铺（132x1x160）
        CanvasVoxelData kelee2d = CanvasVoxelData.createEmpty(256, CanvasType.FLAT_2D);
        int offX = Math.max(0, (256 - width) / 2);
        int offZ = Math.max(0, (256 - length) / 2);
        for (int z = 0; z < length; z++) {
            for (int x = 0; x < width; x++) {
                int idx = z * width + x; // y = 0 since height = 1
                if (idx >= blocks.length) continue;
                int pIdx = blocks[idx];
                if (pIdx < 0 || pIdx >= paletteNames.length) continue;
                String name = paletteNames[pIdx];
                if (name == null || name.isEmpty() || "minecraft:air".equals(name)) continue;
                int col = colorMap.getOrDefault(new BlockPos(x, 0, z), CanvasPaletteEntry.NO_COLOR);
                if ("tuanzis_mod:color_block".equals(name) && col == CanvasPaletteEntry.NO_COLOR) {
                    col = 0xFFFFFF;
                }
                kelee2d.setVoxel(x + offX, 0, z + offZ, new CanvasPaletteEntry(name, col, CanvasPaletteEntry.NO_COLOR));
            }
        }
        assertTrue(kelee2d.getNonEmptyCount() > 0, "kelee2d must not be empty");
        String hash2d = kelee2d.computeSha256Hex();
        UUID uuid2d = UUID.fromString("22222222-2222-4222-8222-222222222222");

        // 构建 3D 32x32x32 混合模型（ColorBlock + 蓝玻璃半透明 + 海晶灯发光 + 石英）
        CanvasVoxelData mixed3d = CanvasVoxelData.createEmpty(32, CanvasType.VOXEL_3D);
        CanvasPaletteEntry blueGlass = CanvasPaletteEntry.of(Blocks.STAINED_GLASS.blue().defaultBlockState());
        CanvasPaletteEntry seaLantern = CanvasPaletteEntry.of(Blocks.SEA_LANTERN.defaultBlockState());
        CanvasPaletteEntry quartz = CanvasPaletteEntry.of(Blocks.QUARTZ_BLOCK.defaultBlockState());
        for (int y = 0; y < 32; y++) {
            for (int z = 0; z < 32; z++) {
                for (int x = 0; x < 32; x++) {
                    boolean shell = (x == 0 || x == 31 || z == 0 || z == 31 || y == 0);
                    if (y >= 4 && y <= 27 && (x == 0 || x == 31) && z >= 6 && z <= 25) {
                        mixed3d.setVoxel(x, y, z, blueGlass);
                    } else if (x >= 13 && x <= 18 && y >= 13 && y <= 18 && z >= 13 && z <= 18) {
                        mixed3d.setVoxel(x, y, z, seaLantern);
                    } else if (shell) {
                        int rgb = ((x * 8) << 16) | ((y * 8) << 8) | (z * 8);
                        mixed3d.setVoxel(x, y, z, new CanvasPaletteEntry("tuanzis_mod:color_block", rgb, CanvasPaletteEntry.NO_COLOR));
                    } else if (y == 1 && (x + z) % 4 == 0) {
                        mixed3d.setVoxel(x, y, z, quartz);
                    }
                }
            }
        }
        String hash3d = mixed3d.computeSha256Hex();
        UUID uuid3d = UUID.fromString("33333333-3333-4333-8333-333333333333");

        Path paintedDir = Path.of("run/painted");
        CanvasFileStorage.setOverrideBaseDirForTest(paintedDir);
        try {
            CanvasFileStorage.writeSaved(uuid2d, kelee2d);
            CanvasFileStorage.writeSaved(uuid3d, mixed3d);
        } finally {
            CanvasFileStorage.setOverrideBaseDirForTest(null);
        }

        String info = "{\n"
                + "  \"kelee_schematic\": {\"width\": " + width + ", \"height\": " + height + ", \"length\": " + length + "},\n"
                + "  \"kelee_2d_256\": {\n"
                + "    \"uuid\": \"" + uuid2d + "\",\n"
                + "    \"size\": 256,\n"
                + "    \"type\": \"flat_2d\",\n"
                + "    \"nonEmptyVoxels\": " + kelee2d.getNonEmptyCount() + ",\n"
                + "    \"dataHash\": \"" + hash2d + "\"\n"
                + "  },\n"
                + "  \"mixed_3d_32\": {\n"
                + "    \"uuid\": \"" + uuid3d + "\",\n"
                + "    \"size\": 32,\n"
                + "    \"type\": \"voxel_3d\",\n"
                + "    \"nonEmptyVoxels\": " + mixed3d.getNonEmptyCount() + ",\n"
                + "    \"dataHash\": \"" + hash3d + "\"\n"
                + "  }\n"
                + "}\n";
        Path outInfo = Path.of("scratch/perf_bench/assets_info.json");
        Files.createDirectories(outInfo.getParent());
        Files.writeString(outInfo, info, StandardCharsets.UTF_8);
    }
}

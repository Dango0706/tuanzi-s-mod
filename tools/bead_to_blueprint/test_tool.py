"""
拼豆转蓝图工具自动化测试套件：
1. Litematica (.litematic) 二进制 NBT 导出与回读一致性测试（X,Y 与 X,Z 方向 + ColorBlock 原色 NBT）。
2. 真实拼豆图纸识别测试（含非均匀防盗拉伸红线识别 + 精确原色还原）。
3. 模糊/低清 JPEG 退化图纸鲁棒性测试。
4. 蓝图桌风格 3D 预览渲染器（等轴/平铺/单层/高亮）离屏渲染与视觉核验。
"""

from __future__ import annotations

import math
import tempfile
import unittest
from pathlib import Path

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

from bead_parser import ParseOptions, parse_bead_image, render_grid_overlay, render_pixel_preview
from litematic_io import COLOR_BLOCK_BE_ID, COLOR_BLOCK_ID, export_litematic, read_nbt_gzip
from preview_window import render_blueprint_3d_image

SAMPLE_IMAGE = Path(
    r"C:\Users\Tuanzi\.gemini\antigravity\brain\f022a9a1-95ac-43aa-8f3e-9fefdad54bfc\.user_uploaded\media_1795617980640_fbd2f19e.jpg"
)
PIKACHU_IMAGE = Path(__file__).resolve().parent / "253da0f930fd2e14e2c1b17d31253ca2.jpg"
LUNA_IMAGE = Path(
    r"C:\Users\Tuanzi\.gemini\antigravity\brain\b0265829-e375-4752-93d7-0a4a9dbb4d6f\.user_uploaded\media_1796037938201_fcc0d7c3.jpg"
)
GOGGLE_43X52_IMAGE = Path(
    r"C:\Users\Tuanzi\.gemini\antigravity\brain\b0265829-e375-4752-93d7-0a4a9dbb4d6f\.user_uploaded\media_1796041618138_4a650f90.jpg"
)
SCRATCH_DIR = Path(
    r"C:\Users\Tuanzi\.gemini\antigravity\brain\b0265829-e375-4752-93d7-0a4a9dbb4d6f\scratch"
)


def _unpack_litematica_states(long_arr: np.ndarray, total_blocks: int, palette_size: int) -> np.ndarray:
    bits = max(2, int(math.ceil(math.log2(palette_size))))
    mask = (1 << bits) - 1
    u64 = long_arr.view(np.uint64)
    out = np.zeros(total_blocks, dtype=np.int32)
    for i in range(total_blocks):
        bit_off = i * bits
        li = bit_off // 64
        sh = bit_off % 64
        val = int(u64[li]) >> sh
        if sh + bits > 64 and li + 1 < len(u64):
            val |= int(u64[li + 1]) << (64 - sh)
        out[i] = val & mask
    return out


class BeadBlueprintToolTests(unittest.TestCase):
    def test_litematic_xy_and_xz_roundtrip(self) -> None:
        # 构造 4x3 拼豆网格，含自定义原色与空气格
        grid_rgb = np.zeros((3, 4, 3), dtype=np.uint8)
        mask = np.zeros((3, 4), dtype=bool)
        pixels = {
            (0, 0): (0xFF, 0x11, 0x22),  # 顶左
            (0, 3): (0x12, 0x34, 0x56),  # 顶右
            (2, 1): (0xAA, 0x71, 0xC5),  # 底中
            (1, 2): (0xF8, 0xD0, 0x82),  # 中右
        }
        for (r, c), rgb in pixels.items():
            grid_rgb[r, c] = rgb
            mask[r, c] = True

        with tempfile.TemporaryDirectory() as tmp:
            # 1) 测试 X,Y 竖放
            xy_path = Path(tmp) / "test_xy.litematic"
            info_xy = export_litematic(xy_path, grid_rgb, mask, orientation="xy", blueprint_name="test_xy")
            self.assertEqual((info_xy["width"], info_xy["height"], info_xy["length"]), (4, 3, 1))
            self.assertEqual(info_xy["total_blocks"], 4)

            nbt_xy = read_nbt_gzip(xy_path)
            self.assertEqual(nbt_xy["Version"], 5)
            region = nbt_xy["Regions"]["Region"]
            self.assertEqual(region["Size"], {"x": 4, "y": 3, "z": 1})
            self.assertEqual(region["BlockStatePalette"][0]["Name"], "minecraft:air")
            self.assertEqual(region["BlockStatePalette"][1]["Name"], COLOR_BLOCK_ID)

            unpacked = _unpack_litematica_states(region["BlockStates"], 12, 2)
            # (row=0, col=0) -> x=0, y=2, z=0 -> idx = 2 * 4 * 1 + 0 * 4 + 0 = 8
            self.assertEqual(unpacked[8], 1)
            # (row=2, col=1) -> x=1, y=0, z=0 -> idx = 1
            self.assertEqual(unpacked[1], 1)
            self.assertEqual(int(unpacked.sum()), 4)

            te_map = {(te["x"], te["y"], te["z"]): te for te in region["TileEntities"]}
            self.assertEqual(len(te_map), 4)
            self.assertEqual(te_map[(0, 2, 0)]["id"], COLOR_BLOCK_BE_ID)
            self.assertEqual(te_map[(0, 2, 0)]["Color"], 0xFF1122)
            self.assertEqual(te_map[(1, 0, 0)]["Color"], 0xAA71C5)

            # 2) 测试 X,Z 平铺
            xz_path = Path(tmp) / "test_xz.litematic"
            info_xz = export_litematic(xz_path, grid_rgb, mask, orientation="xz", blueprint_name="test_xz")
            self.assertEqual((info_xz["width"], info_xz["height"], info_xz["length"]), (4, 1, 3))
            nbt_xz = read_nbt_gzip(xz_path)
            region_xz = nbt_xz["Regions"]["Region"]
            te_xz = {(te["x"], te["y"], te["z"]): te for te in region_xz["TileEntities"]}
            # (row=0, col=0) -> (0, 0, 0); (row=2, col=1) -> (1, 0, 2)
            self.assertEqual(te_xz[(0, 0, 0)]["Color"], 0xFF1122)
            self.assertEqual(te_xz[(1, 0, 2)]["Color"], 0xAA71C5)

    def test_real_sample_image_and_blur_resilience(self) -> None:
        if not SAMPLE_IMAGE.is_file():
            self.skipTest(f"未找到示例图纸: {SAMPLE_IMAGE}")

        # 1) 真实原图解析
        res = parse_bead_image(SAMPLE_IMAGE, ParseOptions(cells_per_major=10, merge_delta_e=14.5))
        self.assertEqual(res.method, "red_grid")
        self.assertEqual((res.cols, res.rows), (137, 160))
        self.assertGreater(res.total_blocks, 13000)
        self.assertLess(res.total_blocks, 15000)
        self.assertTrue(7 <= len(res.color_stats) <= 12)

        # 保存核验图与导出 .litematic 文件供 Java 解析验证
        SCRATCH_DIR.mkdir(parents=True, exist_ok=True)
        overlay = render_grid_overlay(res)
        cv2.imwrite(str(SCRATCH_DIR / "verify_overlay.png"), cv2.cvtColor(overlay, cv2.COLOR_RGB2BGR))

        pix = render_pixel_preview(res)
        pix_big = cv2.resize(pix, (res.cols * 4, res.rows * 4), interpolation=cv2.INTER_NEAREST)
        cv2.imwrite(str(SCRATCH_DIR / "verify_pixels.png"), cv2.cvtColor(pix_big, cv2.COLOR_RGB2BGR))

        # 渲染 3D 预览核验图（X,Y 竖放等轴 & X,Z 平铺等轴）
        vp_xy, _, _, _ = render_blueprint_3d_image(
            res.grid_rgb, res.mask, "xy", 900, 680, yaw=35.0, pitch=20.0, zoom=1.0, pan_x=0.0, pan_y=0.0,
            current_layer=res.rows - 1, single_layer_mode=False
        )
        cv2.imwrite(str(SCRATCH_DIR / "verify_3d_xy.png"), cv2.cvtColor(vp_xy, cv2.COLOR_RGB2BGR))

        vp_xz, _, _, _ = render_blueprint_3d_image(
            res.grid_rgb, res.mask, "xz", 900, 680, yaw=45.0, pitch=38.0, zoom=1.0, pan_x=0.0, pan_y=0.0,
            current_layer=0, single_layer_mode=False
        )
        cv2.imwrite(str(SCRATCH_DIR / "verify_3d_xz.png"), cv2.cvtColor(vp_xz, cv2.COLOR_RGB2BGR))

        # 导出真实 .litematic 样本
        export_litematic(SCRATCH_DIR / "raiden_xy.litematic", res.grid_rgb, res.mask, orientation="xy", blueprint_name="raiden_xy")
        export_litematic(SCRATCH_DIR / "raiden_xz.litematic", res.grid_rgb, res.mask, orientation="xz", blueprint_name="raiden_xz")

        # 2) 模糊 + 低质量 JPEG 退化测试（模拟模糊玩家截图）
        blurred = cv2.GaussianBlur(res.source_rgb, (3, 3), 0.9)
        ok, enc = cv2.imencode(".jpg", cv2.cvtColor(blurred, cv2.COLOR_RGB2BGR), [int(cv2.IMWRITE_JPEG_QUALITY), 45])
        self.assertTrue(ok)
        degraded = cv2.cvtColor(cv2.imdecode(enc, cv2.IMREAD_COLOR), cv2.COLOR_BGR2RGB)
        res_blur = parse_bead_image(degraded, ParseOptions(cells_per_major=10, merge_delta_e=16.0))
        self.assertGreater(res_blur.cols, 60)
        self.assertGreater(res_blur.rows, 60)
        self.assertGreater(res_blur.total_blocks, 5000)

        pix_blur = render_pixel_preview(res_blur)
        pix_blur_big = cv2.resize(pix_blur, (res_blur.cols * 4, res_blur.rows * 4), interpolation=cv2.INTER_NEAREST)
        cv2.imwrite(str(SCRATCH_DIR / "verify_blurred_pixels.png"), cv2.cvtColor(pix_blur_big, cv2.COLOR_RGB2BGR))

    def test_no_red_line_fallback(self) -> None:
        # 纯像素画（无红线），验证降级算法不崩溃且能还原大致网格与颜色
        img = np.full((120, 120, 3), 255, dtype=np.uint8)
        img[20:100, 20:100] = (40, 120, 220)
        img[40:80, 40:80] = (230, 180, 50)
        res = parse_bead_image(img, ParseOptions(manual_cols=10, manual_rows=10))
        self.assertEqual((res.cols, res.rows), (10, 10))
        self.assertGreater(res.total_blocks, 50)
        self.assertEqual(len(res.color_stats), 2)

    def test_white_beads_with_black_text_preserved_and_empty_air_kept(self) -> None:
        """
        验证带黑色色号文字的白色/浅米白拼豆格（含外轮廓暴露白格与少量内部高光白格）
        不会被误判为空气，也不会在默认 merge_delta_e=14.5 下被浅肤色吞并；
        同时无字的外部空白背景与内部镂空洞仍正确保持为空气。
        """
        nrows, ncols = 30, 30
        pad = 20

        def build_chart(cell_px: int, jpg_quality: int = 100) -> tuple[np.ndarray, dict[str, list[tuple[int, int]]]]:
            gw, gh = ncols * cell_px, nrows * cell_px
            W, H = gw + pad * 2, gh + pad * 2
            img = Image.new("RGB", (W, H), (255, 255, 255))
            draw = ImageDraw.Draw(img)

            font_size = max(5, int(round(cell_px * 0.44)))
            font = None
            for fname in ("C:/Windows/Fonts/arial.ttf", "C:/Windows/Fonts/consola.ttf"):
                try:
                    font = ImageFont.truetype(fname, font_size)
                    break
                except Exception:
                    pass
            if font is None:
                font = ImageFont.load_default()

            def paint_cell(r: int, c: int, bg: tuple[int, int, int], text: str, fg: tuple[int, int, int]) -> None:
                x0, y0 = pad + c * cell_px, pad + r * cell_px
                draw.rectangle([x0, y0, x0 + cell_px - 1, y0 + cell_px - 1], fill=bg)
                if text:
                    bbox = draw.textbbox((0, 0), text, font=font)
                    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
                    tx = x0 + (cell_px - tw) / 2.0 - bbox[0]
                    ty = y0 + (cell_px - th) / 2.0 - bbox[1]
                    draw.text((tx, ty), text, fill=fg, font=font)

            groups: dict[str, list[tuple[int, int]]] = {
                "outer_white": [],
                "eye_white": [],
                "off_white": [],
                "skin": [],
                "black": [],
                "inner_hole": [],
                "outer_air": [],
            }

            # 1) 角色外框（黑色 H7，白字）：r in [6..23], c in [6..23] 的边框
            for r in range(6, 24):
                for c in range(6, 24):
                    if r in (6, 23) or c in (6, 23):
                        paint_cell(r, c, (16, 16, 16), "H7", (235, 235, 235))
                        groups["black"].append((r, c))

            # 2) 内部大面积浅肤色 (#FAEBE3，黑字 E11，与纯白 Lab ΔE 仅 ~8.8 < 14.5)
            for r in range(7, 23):
                for c in range(7, 23):
                    # 留出内部无字镂空洞 r in [16..20], c in [15..20]（带黑色内框 r=15/21, c=14/21）
                    if 15 <= r <= 21 and 14 <= c <= 21:
                        if r in (15, 21) or c in (14, 21):
                            paint_cell(r, c, (16, 16, 16), "H7", (235, 235, 235))
                            groups["black"].append((r, c))
                        else:
                            groups["inner_hole"].append((r, c))
                        continue
                    # 留出 4 格内部纯白高光（眼睛高光，数量极少）
                    if (r, c) in ((9, 9), (9, 10), (10, 9), (10, 10)):
                        paint_cell(r, c, (255, 255, 255), "H2", (15, 15, 15))
                        groups["eye_white"].append((r, c))
                        continue
                    # 留出一片浅灰白/珍珠白色块 (#E6E8EC, H01，同样落入 is_white_like 区间)
                    if 12 <= r <= 14 and 8 <= c <= 12:
                        paint_cell(r, c, (230, 232, 236), "H01", (15, 15, 15))
                        groups["off_white"].append((r, c))
                        continue
                    paint_cell(r, c, (250, 235, 227), "E11", (20, 20, 20))
                    groups["skin"].append((r, c))

            # 3) 暴露在角色外侧边缘的纯白拼豆（如白耳朵/白袖边），直接紧邻无字空白背景
            for r in range(3, 6):
                for c in range(8, 13):
                    paint_cell(r, c, (255, 255, 255), "H2", (15, 15, 15))
                    groups["outer_white"].append((r, c))

            # 记录部分外围纯白空白格（包含贴近黑框与贴近外侧白拼豆的空格）
            for r in range(nrows):
                for c in range(ncols):
                    if (
                        (r, c) not in groups["black"]
                        and (r, c) not in groups["skin"]
                        and (r, c) not in groups["eye_white"]
                        and (r, c) not in groups["off_white"]
                        and (r, c) not in groups["outer_white"]
                        and (r, c) not in groups["inner_hole"]
                    ):
                        groups["outer_air"].append((r, c))

            # 绘制 1px 细网格线、5 格中灰线与 10 格红线
            for c in range(ncols + 1):
                x = pad + c * cell_px
                col = (225, 60, 60) if c % 10 == 0 else ((175, 175, 175) if c % 5 == 0 else (225, 225, 225))
                draw.line([(x, pad), (x, pad + gh)], fill=col, width=1)
            for r in range(nrows + 1):
                y = pad + r * cell_px
                col = (225, 60, 60) if r % 10 == 0 else ((175, 175, 175) if r % 5 == 0 else (225, 225, 225))
                draw.line([(pad, y), (pad + gw, y)], fill=col, width=1)

            arr = np.array(img, dtype=np.uint8)
            if jpg_quality < 100:
                ok, enc = cv2.imencode(
                    ".jpg", cv2.cvtColor(arr, cv2.COLOR_RGB2BGR), [int(cv2.IMWRITE_JPEG_QUALITY), jpg_quality]
                )
                self.assertTrue(ok)
                arr = cv2.cvtColor(cv2.imdecode(enc, cv2.IMREAD_COLOR), cv2.COLOR_BGR2RGB)
            return arr, groups

        for cell_px, jq in ((9, 100), (24, 100), (24, 70)):
            arr, groups = build_chart(cell_px, jpg_quality=jq)
            res = parse_bead_image(
                arr,
                ParseOptions(cells_per_major=10, merge_delta_e=14.5, white_bg_mode="all_white"),
            )
            self.assertEqual(res.method, "red_grid", f"cell_px={cell_px}, jq={jq}")
            self.assertEqual((res.cols, res.rows), (ncols, nrows), f"cell_px={cell_px}, jq={jq}")

            # 1) 外轮廓暴露的带字白格必须全部保留为白色方块，而非空气或肤色
            for r, c in groups["outer_white"]:
                self.assertTrue(res.mask[r, c], f"外侧带字白格 ({r},{c}) 不应变为空气 (px={cell_px}, jq={jq})")
                rgb = res.grid_rgb[r, c]
                self.assertGreaterEqual(int(rgb.min()), 245, f"外侧白格颜色偏离纯白: {rgb}")

            # 2) 仅 4 格的内部纯白高光必须全部保留为纯白，不得被大面积浅肤色吞并
            for r, c in groups["eye_white"]:
                self.assertTrue(res.mask[r, c], f"内部高光白格 ({r},{c}) 不应变为空气 (px={cell_px}, jq={jq})")
                rgb = res.grid_rgb[r, c]
                self.assertGreaterEqual(int(rgb.min()), 245, f"内部高光白格被误合并成其他颜色: {rgb}")

            # 3) 浅灰白格 H01 (#E6E8EC) 必须保留且与浅肤色 E11、纯白 H2 各自独立还原原色
            skin_sample = tuple(int(v) for v in res.grid_rgb[groups["skin"][0]])
            white_sample = tuple(int(v) for v in res.grid_rgb[groups["outer_white"][0]])
            for r, c in groups["off_white"]:
                self.assertTrue(res.mask[r, c], f"浅灰白格 ({r},{c}) 不应变为空气 (px={cell_px}, jq={jq})")
                rgb = res.grid_rgb[r, c]
                rgb_t = tuple(int(v) for v in rgb)
                self.assertNotEqual(rgb_t, skin_sample, f"浅灰白格不应被浅肤色吞并: {rgb}")
                self.assertNotEqual(rgb_t, white_sample, f"浅灰白格不应被纯白吞并: {rgb}")
                self.assertTrue(218 <= int(rgb.mean()) <= 242, f"浅灰白格亮度异常: {rgb}")

            # 4) 浅肤色 E11 保持原本浅肤色（不被漂白成纯白）
            for r, c in groups["skin"]:
                self.assertTrue(res.mask[r, c])
                rgb = res.grid_rgb[r, c]
                self.assertGreater(int(rgb[0]) - int(rgb[2]), 12, f"浅肤色被误漂白: {rgb}")

            # 5) 内部无字镂空洞与外部无字白底必须全部保持为空气
            for r, c in groups["inner_hole"]:
                self.assertFalse(res.mask[r, c], f"内部无字镂空洞 ({r},{c}) 应为空气 (px={cell_px}, jq={jq})")
            for r, c in groups["outer_air"]:
                self.assertFalse(res.mask[r, c], f"外部无字空白 ({r},{c}) 应为空气 (px={cell_px}, jq={jq})")

            # 6) 验证导出 .litematic 时白色方块携带正确 Color NBT
            if cell_px == 24 and jq == 100:
                with tempfile.TemporaryDirectory() as tmp:
                    out_litematic = Path(tmp) / "white_beads_xy.litematic"
                    export_litematic(out_litematic, res.grid_rgb, res.mask, orientation="xy", blueprint_name="white_beads")
                    nbt = read_nbt_gzip(out_litematic)
                    te_map = {(te["x"], te["y"], te["z"]): te["Color"] for te in nbt["Regions"]["Region"]["TileEntities"]}
                    # 外侧白格 (r=4, c=10) -> xy: x=10, y=nrows-1-4=25, z=0
                    self.assertIn((10, nrows - 1 - 4, 0), te_map)
                    self.assertEqual(te_map[(10, nrows - 1 - 4, 0)], 0xFFFFFF)
                    # 内部无字洞 (r=17, c=17) -> 不在 TileEntities 中（空气）
                    self.assertNotIn((17, nrows - 1 - 17, 0), te_map)

    def test_real_pikachu_chart_exact_accuracy(self) -> None:
        """
        验证皮卡丘完整拼豆图纸（暖米白底 + 灰线 64x64 + 标题/坐标轴 + 底部配色用量图例）：
        必须精确识别 64x64 网格、41x49 图案边界、1,082 颗总豆数、11 种色号及每色精确颗数，
        并验证低 ΔE 稳定性和模糊/JPEG 压缩下的鲁棒性。
        """
        if not PIKACHU_IMAGE.is_file():
            self.skipTest(f"未找到皮卡丘示例图纸: {PIKACHU_IMAGE}")

        expected_counts = [387, 310, 143, 83, 56, 40, 27, 18, 11, 5, 2]
        res = parse_bead_image(PIKACHU_IMAGE, ParseOptions())
        self.assertEqual(res.method, "uniform_grid")
        self.assertEqual((res.cols, res.rows), (64, 64))
        self.assertEqual(res.total_blocks, 1082)

        rs, cs = np.nonzero(res.mask)
        self.assertEqual((int(cs.max() - cs.min() + 1), int(rs.max() - rs.min() + 1)), (41, 49))
        self.assertEqual([cnt for _, cnt in res.color_stats], expected_counts)

        # 低 ΔE=8.0 时依然完整保持 11 色（不丢失 5 颗 F2 或 2 颗 H2）
        res_de8 = parse_bead_image(PIKACHU_IMAGE, ParseOptions(merge_delta_e=8.0))
        self.assertEqual([cnt for _, cnt in res_de8.color_stats], expected_counts)

        # 导出视觉核验图
        SCRATCH_DIR.mkdir(parents=True, exist_ok=True)
        overlay = render_grid_overlay(res)
        cv2.imwrite(str(SCRATCH_DIR / "pikachu_overlay.png"), cv2.cvtColor(overlay, cv2.COLOR_RGB2BGR))
        pix = render_pixel_preview(res)
        pix_big = cv2.resize(pix, (res.cols * 8, res.rows * 8), interpolation=cv2.INTER_NEAREST)
        cv2.imwrite(str(SCRATCH_DIR / "pikachu_pixels.png"), cv2.cvtColor(pix_big, cv2.COLOR_RGB2BGR))

        # 模糊 + JPEG Q=50 压缩退化测试
        blurred = cv2.GaussianBlur(res.source_rgb, (3, 3), 0.9)
        ok, enc = cv2.imencode(".jpg", cv2.cvtColor(blurred, cv2.COLOR_RGB2BGR), [int(cv2.IMWRITE_JPEG_QUALITY), 50])
        self.assertTrue(ok)
        degraded = cv2.cvtColor(cv2.imdecode(enc, cv2.IMREAD_COLOR), cv2.COLOR_BGR2RGB)
        res_deg = parse_bead_image(degraded, ParseOptions())
        self.assertEqual((res_deg.cols, res_deg.rows), (64, 64))
        self.assertLess(abs(res_deg.total_blocks - 1082), int(1082 * 0.03))

    def test_diverse_bead_chart_formats(self) -> None:
        """
        全面测试全网主流拼豆图纸形态（8 种典型样式）：
        (a) 5x5 红线大格图（自动推断大格细分数）
        (b) 蓝线 1x1 + 深蓝 5x5 + 顶部标题 + 底部色卡图例（Perler/欧美风格）
        (c) 仅 10x10 粗灰大格线（无 1x1 细线）图纸自动细分
        (d) 暗黑主题黑底 + 白网格线 + 深色黑豆白字 H7
        (e) 透明背景 PNG（RGBA Alpha 通道，含无字实体白豆）
        (f) 灰白棋盘格透明底图纸
        (g) 圆形带孔珠子图纸（Perler 圆珠模式）
        (h) 无网格纯像素画（8x 放大像素块 + 原生 1:1 像素图）
        """
        font = ImageFont.load_default()
        for fname in ("C:/Windows/Fonts/arial.ttf", "C:/Windows/Fonts/consola.ttf"):
            try:
                font = ImageFont.truetype(fname, 9)
                break
            except Exception:
                pass

        # (a) 5x5 红线大格图：25x25，内部 15x15 心形/方框图案
        cell = 18
        n = 25
        pad = 24
        W, H = n * cell + pad * 2, n * cell + pad * 2
        img_a = Image.new("RGB", (W, H), (255, 255, 255))
        da = ImageDraw.Draw(img_a)
        cnt_a = 0
        for r in range(5, 20):
            for c in range(5, 20):
                x0, y0 = pad + c * cell, pad + r * cell
                col = (240, 80, 90) if (r in (5, 19) or c in (5, 19)) else (255, 220, 90)
                da.rectangle([x0, y0, x0 + cell - 1, y0 + cell - 1], fill=col)
                cnt_a += 1
        for i in range(n + 1):
            col = (220, 40, 40) if i % 5 == 0 else (210, 210, 210)
            da.line([(pad + i * cell, pad), (pad + i * cell, pad + n * cell)], fill=col, width=1)
            da.line([(pad, pad + i * cell), (pad + n * cell, pad + i * cell)], fill=col, width=1)
        res_a = parse_bead_image(np.array(img_a, dtype=np.uint8), ParseOptions(cells_per_major=None))
        self.assertEqual(res_a.method, "red_grid")
        self.assertEqual((res_a.cols, res_a.rows), (25, 25))
        self.assertEqual(res_a.total_blocks, cnt_a)

        # (b) 蓝线 1x1 + 深蓝 5x5 + 顶部大标题 + 底部多行色卡图例
        cols_b, rows_b, cell_b = 30, 25, 16
        top_h, bot_h, side_p = 90, 140, 40
        Wb, Hb = cols_b * cell_b + side_p * 2, top_h + rows_b * cell_b + bot_h
        img_b = Image.new("RGB", (Wb, Hb), (250, 252, 255))
        db = ImageDraw.Draw(img_b)
        db.text((side_p, 24), "BEAD PATTERN CHART - BLUE GRID", fill=(30, 45, 80), font=font)
        cnt_b = 0
        for r in range(4, 21):
            for c in range(5, 25):
                x0, y0 = side_p + c * cell_b, top_h + r * cell_b
                col = (40, 160, 110) if (r + c) % 2 == 0 else (60, 110, 210)
                db.rectangle([x0, y0, x0 + cell_b - 1, y0 + cell_b - 1], fill=col)
                cnt_b += 1
        for c in range(cols_b + 1):
            col = (35, 85, 185) if c % 5 == 0 else (165, 195, 235)
            w_ln = 2 if c % 5 == 0 else 1
            db.line([(side_p + c * cell_b, top_h), (side_p + c * cell_b, top_h + rows_b * cell_b)], fill=col, width=w_ln)
        for r in range(rows_b + 1):
            col = (35, 85, 185) if r % 5 == 0 else (165, 195, 235)
            w_ln = 2 if r % 5 == 0 else 1
            db.line([(side_p, top_h + r * cell_b), (side_p + cols_b * cell_b, top_h + r * cell_b)], fill=col, width=w_ln)
        # 底部色卡图例条（测试能否完整剔除不污染主网格）
        ly0 = top_h + rows_b * cell_b + 28
        for k, lcol in enumerate(((40, 160, 110), (60, 110, 210), (220, 60, 60), (240, 200, 40))):
            lx = side_p + k * 110
            db.rectangle([lx, ly0, lx + 30, ly0 + 18], fill=lcol, outline=(80, 80, 80))
            db.text((lx + 36, ly0 + 4), f"C{k+1} x99", fill=(40, 40, 40), font=font)
        res_b = parse_bead_image(np.array(img_b, dtype=np.uint8), ParseOptions())
        self.assertEqual(res_b.method, "uniform_grid")
        self.assertEqual((res_b.cols, res_b.rows), (30, 25))
        self.assertEqual(res_b.total_blocks, cnt_b)
        self.assertEqual(len(res_b.color_stats), 2)

        # (c) 仅 10x10 粗灰大格线（无 1x1 细格线）：30x30
        major_c, cells_c, step_c = 3, 10, 10
        size_c = major_c * cells_c * step_c
        pad_c = 20
        img_c = Image.new("RGB", (size_c + pad_c * 2, size_c + pad_c * 2), (255, 255, 255))
        dc = ImageDraw.Draw(img_c)
        cnt_c = 0
        for r in range(5, 25):
            for c in range(5, 25):
                x0, y0 = pad_c + c * step_c, pad_c + r * step_c
                col = (240, 160, 50) if (r + c) % 2 == 0 else (75, 130, 215)
                dc.rectangle([x0, y0, x0 + step_c - 1, y0 + step_c - 1], fill=col)
                cnt_c += 1
        for i in range(major_c + 1):
            p_pos = pad_c + i * (cells_c * step_c)
            dc.line([(p_pos, pad_c), (p_pos, pad_c + size_c)], fill=(120, 120, 120), width=2)
            dc.line([(pad_c, p_pos), (pad_c + size_c, p_pos)], fill=(120, 120, 120), width=2)
        res_c = parse_bead_image(np.array(img_c, dtype=np.uint8), ParseOptions(cells_per_major=None))
        self.assertEqual(res_c.method, "uniform_grid")
        self.assertEqual((res_c.cols, res_c.rows), (30, 30))
        self.assertEqual(res_c.total_blocks, cnt_c)

        # (d) 暗黑主题（黑底 + 白细线 + 黑色豆子带白字 H7 + 蓝色豆子）
        cols_d, rows_d, cell_d, pad_d = 24, 24, 20, 20
        img_d = Image.new("RGB", (cols_d * cell_d + pad_d * 2, rows_d * cell_d + pad_d * 2), (20, 22, 28))
        dd = ImageDraw.Draw(img_d)
        cnt_d = 0
        for r in range(5, 19):
            for c in range(5, 19):
                x0, y0 = pad_d + c * cell_d, pad_d + r * cell_d
                if r in (5, 18) or c in (5, 18):
                    dd.rectangle([x0, y0, x0 + cell_d - 1, y0 + cell_d - 1], fill=(18, 20, 26))
                    dd.text((x0 + 4, y0 + 5), "H7", fill=(240, 240, 240), font=font)
                else:
                    dd.rectangle([x0, y0, x0 + cell_d - 1, y0 + cell_d - 1], fill=(55, 165, 235))
                cnt_d += 1
        for i in range(cols_d + 1):
            dd.line([(pad_d + i * cell_d, pad_d), (pad_d + i * cell_d, pad_d + rows_d * cell_d)], fill=(195, 200, 210), width=1)
        for i in range(rows_d + 1):
            dd.line([(pad_d, pad_d + i * cell_d), (pad_d + cols_d * cell_d, pad_d + i * cell_d)], fill=(195, 200, 210), width=1)
        res_d = parse_bead_image(np.array(img_d, dtype=np.uint8), ParseOptions())
        self.assertEqual(res_d.method, "uniform_grid")
        self.assertEqual((res_d.cols, res_d.rows), (24, 24))
        self.assertEqual(res_d.total_blocks, cnt_d)
        self.assertEqual(len(res_d.color_stats), 2)

        # (e) 透明背景 PNG（RGBA Alpha 通道 + 无字实体纯白豆子）
        cols_e, rows_e, cell_e = 20, 20, 16
        img_e = Image.new("RGBA", (cols_e * cell_e, rows_e * cell_e), (0, 0, 0, 0))
        de = ImageDraw.Draw(img_e)
        cnt_e_white = 0
        cnt_e_red = 0
        for r in range(4, 16):
            for c in range(4, 16):
                x0, y0 = c * cell_e, r * cell_e
                if 7 <= r <= 12 and 7 <= c <= 12:
                    de.rectangle([x0, y0, x0 + cell_e - 1, y0 + cell_e - 1], fill=(255, 255, 255, 255))
                    cnt_e_white += 1
                else:
                    de.rectangle([x0, y0, x0 + cell_e - 1, y0 + cell_e - 1], fill=(220, 55, 65, 255))
                    cnt_e_red += 1
        for i in range(cols_e + 1):
            de.line([(i * cell_e, 0), (i * cell_e, rows_e * cell_e)], fill=(150, 150, 150, 255), width=1)
        for i in range(rows_e + 1):
            de.line([(0, i * cell_e), (cols_e * cell_e, i * cell_e)], fill=(150, 150, 150, 255), width=1)
        with tempfile.TemporaryDirectory() as tmp:
            png_path = Path(tmp) / "alpha_beads.png"
            img_e.save(png_path)
            res_e = parse_bead_image(png_path, ParseOptions())
        self.assertEqual(res_e.method, "uniform_grid")
        self.assertEqual((res_e.cols, res_e.rows), (20, 20))
        self.assertEqual(res_e.total_blocks, cnt_e_white + cnt_e_red)
        self.assertEqual(sorted([cnt for _, cnt in res_e.color_stats], reverse=True), [cnt_e_red, cnt_e_white])

        # (f) 灰白棋盘格透明底图纸
        cols_f, rows_f, cell_f = 22, 22, 16
        img_f = Image.new("RGB", (cols_f * cell_f, rows_f * cell_f), (255, 255, 255))
        df = ImageDraw.Draw(img_f)
        cnt_f = 0
        for r in range(rows_f):
            for c in range(cols_f):
                x0, y0 = c * cell_f, r * cell_f
                if 5 <= r <= 16 and 5 <= c <= 16:
                    col = (60, 175, 195) if (r + c) % 2 == 0 else (245, 195, 65)
                    df.rectangle([x0, y0, x0 + cell_f - 1, y0 + cell_f - 1], fill=col)
                    cnt_f += 1
                else:
                    col = (242, 242, 242) if (r + c) % 2 == 0 else (204, 204, 204)
                    df.rectangle([x0, y0, x0 + cell_f - 1, y0 + cell_f - 1], fill=col)
        for i in range(cols_f + 1):
            df.line([(i * cell_f, 0), (i * cell_f, rows_f * cell_f)], fill=(160, 160, 160), width=1)
            df.line([(0, i * cell_f), (cols_f * cell_f, i * cell_f)], fill=(160, 160, 160), width=1)
        res_f = parse_bead_image(np.array(img_f, dtype=np.uint8), ParseOptions())
        self.assertEqual(res_f.method, "uniform_grid")
        self.assertEqual((res_f.cols, res_f.rows), (22, 22))
        self.assertEqual(res_f.total_blocks, cnt_f)
        self.assertEqual(len(res_f.color_stats), 2)

        # (g) 圆形带孔珠子图纸（Perler 圆珠外观 + 白色网格线底 + 珠心空心孔）
        cols_g, rows_g, cell_g, pad_g = 20, 20, 22, 16
        img_g = Image.new("RGB", (cols_g * cell_g + pad_g * 2, rows_g * cell_g + pad_g * 2), (245, 246, 248))
        dg = ImageDraw.Draw(img_g)
        cnt_g = 0
        for r in range(3, 17):
            for c in range(3, 17):
                cx = pad_g + c * cell_g + cell_g // 2
                cy = pad_g + r * cell_g + cell_g // 2
                rad = int(cell_g * 0.43)
                hole = max(2, int(cell_g * 0.14))
                bead_col = (225, 70, 120) if (r in (3, 16) or c in (3, 16)) else (85, 190, 120)
                dg.ellipse([cx - rad, cy - rad, cx + rad, cy + rad], fill=bead_col)
                dg.ellipse([cx - hole, cy - hole, cx + hole, cy + hole], fill=(245, 246, 248))
                cnt_g += 1
        for i in range(cols_g + 1):
            dg.line([(pad_g + i * cell_g, pad_g), (pad_g + i * cell_g, pad_g + rows_g * cell_g)], fill=(205, 208, 214), width=1)
            dg.line([(pad_g, pad_g + i * cell_g), (pad_g + cols_g * cell_g, pad_g + i * cell_g)], fill=(205, 208, 214), width=1)
        res_g = parse_bead_image(np.array(img_g, dtype=np.uint8), ParseOptions())
        self.assertEqual(res_g.method, "uniform_grid")
        self.assertEqual((res_g.cols, res_g.rows), (20, 20))
        self.assertEqual(res_g.total_blocks, cnt_g)
        self.assertEqual(len(res_g.color_stats), 2)

        # (h) 无网格线纯像素画：8x 放大像素块 + 原生 1:1 像素图
        px_grid = np.zeros((16, 16, 3), dtype=np.uint8)
        px_grid[:, :] = (255, 255, 255)
        for r in range(2, 14):
            for c in range(2, 14):
                px_grid[r, c] = (230, 140, 40) if (r + c) % 2 == 0 else (65, 125, 220)
        # h1) 8x 放大像素块（无任何网格线）
        big_px = np.repeat(np.repeat(px_grid, 8, axis=0), 8, axis=1)
        res_h1 = parse_bead_image(big_px, ParseOptions())
        self.assertEqual(res_h1.method, "pixel_grid")
        self.assertEqual((res_h1.cols, res_h1.rows), (12, 12))
        self.assertEqual(res_h1.total_blocks, 144)
        self.assertEqual(len(res_h1.color_stats), 2)

        # h2) 原生 1:1 像素图（1px = 1 格无损还原）
        res_h2 = parse_bead_image(px_grid, ParseOptions())
        self.assertEqual(res_h2.method, "pixel_grid")
        self.assertEqual((res_h2.cols, res_h2.rows), (12, 12))
        self.assertEqual(res_h2.total_blocks, 144)
        self.assertEqual(len(res_h2.color_stats), 2)

        # (i) 不规则大格线（红线 & 深灰/蓝粗线 29x29 分板模式 + 四周浅灰坐标表头）：34x34
        for major_col, exp_method in [((215, 65, 55), "red_grid"), ((45, 95, 185), "uniform_grid")]:
            cols_i, rows_i, cell_i = 34, 34, 14
            hdr_px = 14
            top_pad, bot_pad = 64, 56
            Wi = (cols_i + 2) * cell_i + 20
            Hi = top_pad + (rows_i + 2) * cell_i + bot_pad
            ox, oy = 10 + hdr_px, top_pad + hdr_px
            img_i = Image.new("RGB", (Wi, Hi), (252, 252, 252))
            di = ImageDraw.Draw(img_i)
            di.text((16, 18), "IRREGULAR MAJOR GRID CHART 34x34", fill=(30, 30, 30), font=font)
            # 四边 1 格浅灰坐标标尺条
            di.rectangle([10, top_pad, 10 + (cols_i + 2) * cell_i, top_pad + hdr_px - 1], fill=(214, 214, 214))
            di.rectangle([10, oy + rows_i * cell_i, 10 + (cols_i + 2) * cell_i, oy + rows_i * cell_i + hdr_px - 1], fill=(214, 214, 214))
            di.rectangle([10, top_pad, 10 + hdr_px - 1, oy + rows_i * cell_i + hdr_px - 1], fill=(214, 214, 214))
            di.rectangle([ox + cols_i * cell_i, top_pad, ox + cols_i * cell_i + hdr_px - 1, oy + rows_i * cell_i + hdr_px - 1], fill=(214, 214, 214))
            for k in range(1, cols_i + 1):
                di.text((ox + (k - 1) * cell_i + 2, top_pad + 2), str(k), fill=(40, 40, 40), font=font)
                di.text((ox + (k - 1) * cell_i + 2, oy + rows_i * cell_i + 2), str(k), fill=(40, 40, 40), font=font)
            cnt_i = 0
            for r in range(5, 29):
                for c in range(5, 29):
                    x0, y0 = ox + c * cell_i, oy + r * cell_i
                    if r in (5, 28) or c in (5, 28):
                        di.rectangle([x0, y0, x0 + cell_i - 1, y0 + cell_i - 1], fill=(25, 25, 28))
                        di.text((x0 + 2, y0 + 2), "H7", fill=(235, 235, 235), font=font)
                    else:
                        di.rectangle([x0, y0, x0 + cell_i - 1, y0 + cell_i - 1], fill=(80, 170, 230))
                    cnt_i += 1
            major_marks = {0, 1, 6, 11, 16, 21, 26, 30, 34}
            for k in range(cols_i + 1):
                col = major_col if k in major_marks else (210, 210, 210)
                di.line([(ox + k * cell_i, oy), (ox + k * cell_i, oy + rows_i * cell_i)], fill=col, width=1)
                di.line([(ox, oy + k * cell_i), (ox + cols_i * cell_i, oy + k * cell_i)], fill=col, width=1)
            res_i = parse_bead_image(np.array(img_i, dtype=np.uint8), ParseOptions())
            self.assertEqual(res_i.method, exp_method)
            self.assertEqual((res_i.cols, res_i.rows), (34, 34))
            self.assertEqual(res_i.total_blocks, cnt_i)
            self.assertEqual(len(res_i.color_stats), 2)

    def test_real_luna_irregular_red_grid_chart(self) -> None:
        """
        验证颂拼豆「露娜 [61x77/24色/共2638颗]」真实图纸：
        - 四边自带 1 格浅灰坐标标尺条；
        - 红线大格为混合不规则分板间距（1/5/10/2/3 混排）；
        - 角色主体含大片黑色/深灰块带白色色号。
        """
        if not LUNA_IMAGE.is_file():
            self.skipTest(f"未找到露娜示例图纸: {LUNA_IMAGE}")

        res = parse_bead_image(LUNA_IMAGE, ParseOptions())
        self.assertEqual(res.method, "red_grid")
        self.assertEqual((res.cols, res.rows), (61, 77))
        self.assertTrue(2636 <= res.total_blocks <= 2639)

        # 关闭孤立 1px 杂点清理时精确等于标称 2,638 颗
        res_raw_cnt = parse_bead_image(LUNA_IMAGE, ParseOptions(clean_isolated_specks=False))
        self.assertEqual((res_raw_cnt.cols, res_raw_cnt.rows), (61, 77))
        self.assertEqual(res_raw_cnt.total_blocks, 2638)

        # 三大主色 (H5=684, H6=488, H7=456) 数量与图例基本一致
        top3 = [cnt for _, cnt in res.color_stats[:3]]
        self.assertLessEqual(abs(top3[0] - 684), 15)
        self.assertLessEqual(abs(top3[1] - 488), 15)
        self.assertLessEqual(abs(top3[2] - 456), 5)

        SCRATCH_DIR.mkdir(parents=True, exist_ok=True)
        overlay = render_grid_overlay(res)
        cv2.imwrite(str(SCRATCH_DIR / "luna_overlay.png"), cv2.cvtColor(overlay, cv2.COLOR_RGB2BGR))
        pix = render_pixel_preview(res)
        pix_big = cv2.resize(pix, (res.cols * 8, res.rows * 8), interpolation=cv2.INTER_NEAREST)
        cv2.imwrite(str(SCRATCH_DIR / "luna_pixels.png"), cv2.cvtColor(pix_big, cv2.COLOR_RGB2BGR))

    def test_high_resolution_scale_invariance(self) -> None:
        """
        验证高清原图（> 1600px, 如 2K/3K/4K 微信原图与 1px 极细淡灰线高清矢量导出图）
        在全尺度下保持 100% 网格定位与色彩还原一致性。
        """
        if LUNA_IMAGE.is_file():
            src = cv2.cvtColor(cv2.imdecode(np.fromfile(str(LUNA_IMAGE), np.uint8), cv2.IMREAD_COLOR), cv2.COLOR_BGR2RGB)
            for sc in (0.75, 1.5, 2.0, 3.0, 4.0):
                nw = int(round(src.shape[1] * sc))
                nh = int(round(src.shape[0] * sc))
                scaled = cv2.resize(src, (nw, nh), interpolation=cv2.INTER_CUBIC if sc > 1.0 else cv2.INTER_AREA)
                res_s = parse_bead_image(scaled, ParseOptions())
                self.assertEqual(res_s.method, "red_grid", f"scale={sc} ({nw}x{nh})")
                self.assertEqual((res_s.cols, res_s.rows), (61, 77), f"scale={sc} ({nw}x{nh})")
                self.assertTrue(2635 <= res_s.total_blocks <= 2639, f"scale={sc}: blocks={res_s.total_blocks}")

        # 2200x3400 高清矢量图（34px 格宽 + 1px 极细淡灰线 (235,235,235) + 1px 不规则红线 + 四边浅灰坐标表头）
        W, H = 2200, 3400
        cols_h, rows_h, cell_h, hdr_h = 61, 77, 34, 34
        ox, oy = 60 + hdr_h, 420 + hdr_h
        hd = Image.new("RGB", (W, H), (255, 255, 255))
        dh = ImageDraw.Draw(hd)
        dh.rectangle([60, 420, ox + cols_h * cell_h + hdr_h - 1, 420 + hdr_h - 1], fill=(214, 214, 214))
        dh.rectangle([60, oy + rows_h * cell_h, ox + cols_h * cell_h + hdr_h - 1, oy + rows_h * cell_h + hdr_h - 1], fill=(214, 214, 214))
        dh.rectangle([60, 420, 60 + hdr_h - 1, oy + rows_h * cell_h + hdr_h - 1], fill=(214, 214, 214))
        dh.rectangle([ox + cols_h * cell_h, 420, ox + cols_h * cell_h + hdr_h - 1, oy + rows_h * cell_h + hdr_h - 1], fill=(214, 214, 214))
        cnt_h = 0
        for r in range(8, 68):
            for c in range(8, 53):
                x0, y0 = ox + c * cell_h, oy + r * cell_h
                dh.rectangle([x0, y0, x0 + cell_h - 1, y0 + cell_h - 1], fill=(42, 44, 50) if (r + c) % 2 == 0 else (240, 185, 65))
                cnt_h += 1
        red_x = {0, 1, 6, 11, 16, 21, 26, 31, 36, 41, 46, 51, 53, 58, 61}
        red_y = {0, 1, 6, 11, 16, 21, 26, 31, 36, 41, 46, 51, 53, 58, 63, 68, 73, 77}
        for k in range(cols_h + 1):
            col = (210, 80, 65) if k in red_x else (235, 235, 235)
            dh.line([(ox + k * cell_h, oy), (ox + k * cell_h, oy + rows_h * cell_h)], fill=col, width=1)
        for k in range(rows_h + 1):
            col = (210, 80, 65) if k in red_y else (235, 235, 235)
            dh.line([(ox, oy + k * cell_h), (ox + cols_h * cell_h, oy + k * cell_h)], fill=col, width=1)
        res_hd = parse_bead_image(np.array(hd, dtype=np.uint8), ParseOptions())
        self.assertEqual(res_hd.method, "red_grid")
        self.assertEqual((res_hd.cols, res_hd.rows), (cols_h, rows_h))
        self.assertEqual(res_hd.total_blocks, cnt_h)
        self.assertEqual(len(res_hd.color_stats), 2)

    def test_real_goggle_43x52_chart_and_scaling(self) -> None:
        """
        验证 43x52 护目镜人物图纸（无红线灰格 + 四边浅灰坐标标尺 + 截图暗边 + 底部渐变阴影）：
        在 1.0x / 2.0x / 3.0x 全尺度下精确剥离四边标尺并还原 43x52 格，
        不误劈成 225x270，也不因底部渐变阴影产生假浅灰拼豆。
        """
        if not GOGGLE_43X52_IMAGE.is_file():
            self.skipTest(f"未找到 43x52 示例图纸: {GOGGLE_43X52_IMAGE}")

        src = cv2.cvtColor(
            cv2.imdecode(np.fromfile(str(GOGGLE_43X52_IMAGE), np.uint8), cv2.IMREAD_COLOR),
            cv2.COLOR_BGR2RGB,
        )
        for sc in (1.0, 2.0, 3.0):
            if sc == 1.0:
                img_in = src
            else:
                nw = int(round(src.shape[1] * sc))
                nh = int(round(src.shape[0] * sc))
                img_in = cv2.resize(src, (nw, nh), interpolation=cv2.INTER_CUBIC)
            res = parse_bead_image(img_in, ParseOptions())
            self.assertEqual(res.method, "uniform_grid", f"scale={sc}")
            self.assertEqual((res.cols, res.rows), (43, 52), f"scale={sc}")
            self.assertEqual(int(res.mask[0].sum()), 0, f"第 1 行为纯白空行不应含豆 (scale={sc})")
            self.assertEqual(int(res.mask[1].sum()), 6, f"第 2 行应有 6 颗头顶黑豆 (scale={sc})")
            self.assertEqual(int(res.mask[-1].sum()), 4, f"第 52 行应精确有 4 颗豆 (scale={sc})")
            self.assertTrue(1420 <= res.total_blocks <= 1426, f"scale={sc}: total={res.total_blocks}")

            if sc == 1.0:
                SCRATCH_DIR.mkdir(parents=True, exist_ok=True)
                overlay = render_grid_overlay(res)
                cv2.imwrite(str(SCRATCH_DIR / "goggle_43x52_overlay.png"), cv2.cvtColor(overlay, cv2.COLOR_RGB2BGR))
                pix = render_pixel_preview(res)
                pix_big = cv2.resize(pix, (res.cols * 8, res.rows * 8), interpolation=cv2.INTER_NEAREST)
                cv2.imwrite(str(SCRATCH_DIR / "goggle_43x52_pixels.png"), cv2.cvtColor(pix_big, cv2.COLOR_RGB2BGR))


if __name__ == "__main__":
    unittest.main(verbosity=2)

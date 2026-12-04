"""
拼豆图纸识别引擎：
1. 自动定位图纸网格区域（自动剔除顶部标题、底部超长图例、侧边水印、装饰线与行列坐标轴）。
2. 三级自适应网格识别管线：
   - Tier 1 (`red_grid`): 红色 5x5 / 10x10 大格线识别（支持非均匀拉伸防盗图与模糊低清图），并自动推断大格细分数。
   - Tier 2 (`uniform_grid`): 通用对称细线脊周期引擎，适配灰线、黑线、蓝线、白线（暗黑底）及仅粗大格线图纸。
   - Tier 3 (`pixel_grid`): 无网格像素图 / 圆形带孔珠子点阵 / 原生 1:1 像素画自动切分。
3. 双环 12 点 6-NN Medoid 子像素采样，同时避开网格线、居中色号文字、圆珠中心孔与圆珠四角空隙。
4. 自适应背景与双向文字检测（支持 Alpha 透明通道、灰白棋盘格底、暖米白/深色/彩色底、浅底黑字与深底白字）。
5. CIE L*a*b* 原色聚类去噪（保留稀有高对比色号）+ 孤立 1px 杂点清理。
"""

from __future__ import annotations

from collections import deque
from dataclasses import dataclass, field
from pathlib import Path
from typing import Literal

import cv2
import numpy as np


@dataclass
class ParseOptions:
    cells_per_major: int | None = None
    merge_delta_e: float = 14.5
    white_bg_mode: Literal["all_white", "outer_only"] = "all_white"
    white_threshold: int = 228
    detect_white_text: bool = True
    clean_isolated_specks: bool = True
    manual_cols: int | None = None
    manual_rows: int | None = None


@dataclass
class BeadPatternResult:
    source_rgb: np.ndarray
    grid_rgb: np.ndarray  # (rows, cols, 3) uint8
    mask: np.ndarray  # (rows, cols) bool, True = 彩色方块, False = 空气
    bbox: tuple[int, int, int, int]  # (gx0, gy0, gx1, gy1)
    x_major: list[float] = field(default_factory=list)
    y_major: list[float] = field(default_factory=list)
    x_bounds: np.ndarray = field(default_factory=lambda: np.zeros(0))
    y_bounds: np.ndarray = field(default_factory=lambda: np.zeros(0))
    color_stats: list[tuple[int, int]] = field(default_factory=list)  # [(0xRRGGBB, count), ...]
    method: str = "red_grid"
    note: str = ""

    @property
    def rows(self) -> int:
        return int(self.mask.shape[0])

    @property
    def cols(self) -> int:
        return int(self.mask.shape[1])

    @property
    def total_blocks(self) -> int:
        return int(self.mask.sum())


def _split_alpha_composite(img_rgba: np.ndarray) -> tuple[np.ndarray, np.ndarray | None]:
    """将 RGBA uint8 数组拆分为白底合成后的 RGB 与有效 Alpha 通道（仅当图内同时含透明与不透明区时保留）。"""
    rgb = img_rgba[:, :, :3].copy()
    alpha = img_rgba[:, :, 3].copy()
    trans_ratio = float((alpha < 128).mean())
    opaque_ratio = float((alpha >= 128).mean())
    if trans_ratio >= 0.005 and opaque_ratio >= 0.005:
        a_f = (alpha.astype(np.float32) / 255.0)[:, :, None]
        comp = rgb.astype(np.float32) * a_f + 255.0 * (1.0 - a_f)
        return np.clip(np.round(comp), 0, 255).astype(np.uint8), alpha
    return rgb, None


def load_image_rgba(path: str | Path) -> tuple[np.ndarray, np.ndarray | None]:
    """支持 Windows 中文/Unicode 路径读取图片，返回 (RGB uint8, 有效 Alpha 或 None)。"""
    raw = np.fromfile(str(path), dtype=np.uint8)
    img = cv2.imdecode(raw, cv2.IMREAD_UNCHANGED)
    if img is None:
        raise ValueError(f"无法读取图片文件: {path}")
    if img.ndim == 2:
        return cv2.cvtColor(img, cv2.COLOR_GRAY2RGB), None
    if img.shape[2] == 4:
        rgba = cv2.cvtColor(img, cv2.COLOR_BGRA2RGBA)
        return _split_alpha_composite(rgba)
    return cv2.cvtColor(img[:, :, :3], cv2.COLOR_BGR2RGB), None


def load_image_rgb(path: str | Path) -> np.ndarray:
    """支持 Windows 中文/Unicode 路径读取图片并转为 RGB uint8。"""
    rgb, _ = load_image_rgba(path)
    return rgb


def rgb_to_cielab(rgb_arr: np.ndarray) -> np.ndarray:
    """将 (..., 3) RGB uint8/float 转为标准 CIE L*a*b* (L* in [0,100], a*,b* in [-128,127])。"""
    shape = rgb_arr.shape
    flat = np.clip(rgb_arr, 0, 255).astype(np.uint8).reshape(-1, 1, 3)
    lab = cv2.cvtColor(flat, cv2.COLOR_RGB2LAB).astype(np.float32).reshape(-1, 3)
    lab[:, 0] *= 100.0 / 255.0
    lab[:, 1] -= 128.0
    lab[:, 2] -= 128.0
    return lab.reshape(shape)


# ==================== Tier 1: 红线大格引擎 ====================

def _compute_line_maps(rgb_f: np.ndarray) -> dict[str, np.ndarray]:
    r, g, b = rgb_f[:, :, 0], rgb_f[:, :, 1], rgb_f[:, :, 2]
    bright = (r + g + b) / 3.0
    chroma = np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b)
    redness = r - 0.5 * (g + b)
    # 纯红度（非负截断）：R 必须同时显著高于 G 与 B，彻底屏蔽蓝/绿/灰线旁白边的假差分正峰
    pure_red = np.maximum(0.0, np.minimum(r - g, r - b))
    near_white = cv2.dilate((bright > 205).astype(np.uint8), np.ones((5, 5), np.uint8)) > 0
    nl = (bright > 195.0) & (chroma < 32.0)
    nl_v = np.zeros_like(nl)
    if nl.shape[1] > 4:
        nl_v[:, 2:-2] = nl[:, :-4] & nl[:, 4:]
    if min(rgb_f.shape[:2]) >= 850 and nl.shape[1] > 8:
        nl_v[:, 4:-4] |= nl[:, :-8] & nl[:, 8:]
    nl_h = np.zeros_like(nl)
    if nl.shape[0] > 4:
        nl_h[2:-2, :] = nl[:-4, :] & nl[4:, :]
    if min(rgb_f.shape[:2]) >= 850 and nl.shape[0] > 8:
        nl_h[4:-4, :] |= nl[:-8, :] & nl[8:, :]

    def ridge_xy(field: np.ndarray) -> tuple[np.ndarray, np.ndarray, np.ndarray, np.ndarray]:
        vx2 = np.zeros_like(field)
        vx2[:, 2:-2] = field[:, 2:-2] - 0.5 * (field[:, :-4] + field[:, 4:])
        vx = vx2
        if field.shape[1] > 10:
            vx4 = np.zeros_like(field)
            vx4[:, 4:-4] = field[:, 4:-4] - 0.5 * (field[:, :-8] + field[:, 8:])
            vx = np.maximum(vx2, vx4)
        hy2 = np.zeros_like(field)
        hy2[2:-2, :] = field[2:-2, :] - 0.5 * (field[:-4, :] + field[4:, :])
        hy = hy2
        if field.shape[0] > 10:
            hy4 = np.zeros_like(field)
            hy4[4:-4, :] = field[4:-4, :] - 0.5 * (field[:-8, :] + field[8:, :])
            hy = np.maximum(hy2, hy4)
        return vx, hy, vx2, hy2

    vx, hy, vx2, hy2 = ridge_xy(redness)
    pvx, phy, _, _ = ridge_xy(pure_red)

    v_dark = np.zeros_like(bright)
    v_dark[:, 2:-2] = 0.5 * (bright[:, :-4] + bright[:, 4:]) - bright[:, 2:-2]
    h_dark = np.zeros_like(bright)
    h_dark[2:-2, :] = 0.5 * (bright[:-4, :] + bright[4:, :]) - bright[2:-2, :]

    return {
        "bright": bright,
        "redness": redness,
        "near_white": near_white,
        "nl_v": nl_v,
        "nl_h": nl_h,
        "vx": vx,
        "hy": hy,
        "pvx": pvx,
        "phy": phy,
        "vx2": vx2,
        "hy2": hy2,
        "v_dark": v_dark,
        "h_dark": h_dark,
    }


def _detect_grid_bbox(maps: dict[str, np.ndarray], w: int, h: int) -> tuple[int, int, int, int] | None:
    """利用红线起止区间自动定位网格主框，排除标题、底部图例与侧边文字。"""
    nw = maps["near_white"]
    vx = maps["vx"]
    hy = maps["hy"]
    v_dark = maps["v_dark"]
    h_dark = maps["h_dark"]

    # 尺度不变纯红线峰计数门控：要求中性浅底夹持区存在至少 2 条独立垂直与水平红线峰
    # （避免高清图中红线总列宽不足 1% 时 percentile(99) 失效，同时屏蔽米色/黄橙图）
    v_pure = np.where(maps["nl_v"], np.maximum(0.0, maps["pvx"]), 0.0).mean(axis=0)
    h_pure = np.where(maps["nl_h"], np.maximum(0.0, maps["phy"]), 0.0).mean(axis=1)

    def _top_k_peaks(sig: np.ndarray, min_dist: int, k: int = 3) -> list[float]:
        idx = np.argsort(sig)[::-1]
        picked: list[int] = []
        for p in idx:
            if sig[p] <= 0.0:
                break
            if all(abs(int(p) - q) >= min_dist for q in picked):
                picked.append(int(p))
                if len(picked) >= k:
                    break
        return [float(sig[p]) for p in picked]

    tv = _top_k_peaks(v_pure, max(10, w // 50), k=3)
    th = _top_k_peaks(h_pure, max(10, h // 50), k=3)
    if len(tv) < 2 or len(th) < 2 or tv[0] < 1.8 or th[0] < 1.8 or tv[1] < 1.3 or th[1] < 1.3:
        return None

    v_red_score = np.where(nw, np.maximum(0.0, vx), np.maximum(0.0, vx) * 0.4).sum(axis=0)
    h_red_score = np.where(nw, np.maximum(0.0, hy), np.maximum(0.0, hy) * 0.4).sum(axis=1)

    if v_red_score.max() < h * 0.5 or h_red_score.max() < w * 0.5:
        return None

    def strong_peaks(sig: np.ndarray, min_dist: int = 16, k: int = 10) -> list[int]:
        idx = np.argsort(sig)[::-1]
        picked: list[int] = []
        thr = sig.max() * 0.25
        for p in idx:
            if sig[p] < thr:
                break
            if all(abs(int(p) - q) >= min_dist for q in picked):
                picked.append(int(p))
                if len(picked) >= k:
                    break
        return picked

    v_cols = strong_peaks(v_red_score, min_dist=max(12, w // 45), k=10)
    h_rows = strong_peaks(h_red_score, min_dist=max(12, h // 45), k=10)
    if len(v_cols) < 2 or len(h_rows) < 2:
        return None

    y_starts, y_ends = [], []
    for c in v_cols:
        col_strip = np.maximum(0.0, vx[:, max(0, c - 1) : min(w, c + 2)]).max(axis=1)
        ys = np.where(col_strip > 4.5)[0]
        if ys.size >= max(20, h // 8):
            y_starts.append(int(ys[0]))
            y_ends.append(int(ys[-1]))

    x_starts, x_ends = [], []
    for r in h_rows:
        row_strip = np.maximum(0.0, hy[max(0, r - 1) : min(h, r + 2), :]).max(axis=0)
        xs = np.where(row_strip > 4.5)[0]
        if xs.size >= max(20, w // 8):
            x_starts.append(int(xs[0]))
            x_ends.append(int(xs[-1]))

    if not y_starts or not x_starts:
        return None

    gy0 = int(np.median(y_starts))
    gy1 = int(np.median(y_ends))
    gx0 = int(np.median(x_starts))
    gx1 = int(np.median(x_ends))

    h_border_sig = (nw & ((h_dark > 8) | (maps["hy2"] > 4))).mean(axis=1)
    v_border_sig = (nw & ((v_dark > 8) | (maps["vx2"] > 4))).mean(axis=0)

    def snap_edge(pos: int, sig: np.ndarray, lo_off: int, hi_off: int) -> int:
        a = max(0, pos + lo_off)
        b = min(len(sig), pos + hi_off + 1)
        if a >= b:
            return pos
        window = sig[a:b]
        best_rel = int(np.argmax(window))
        return a + best_rel if window[best_rel] > 0.12 else pos

    gy0 = snap_edge(gy0, h_border_sig, -8, 4)
    gy1 = snap_edge(gy1, h_border_sig, -8, 4)
    gx0 = snap_edge(gx0, v_border_sig, -4, 10)
    gx1 = snap_edge(gx1, v_border_sig, -4, 4)

    if gx1 - gx0 < 20 or gy1 - gy0 < 20:
        return None
    return gx0, gy0, gx1, gy1


def _extract_major_chain(
    red_sig: np.ndarray,
    dark_sig: np.ndarray,
    start_coord: int,
    end_coord: int,
) -> list[float] | None:
    """
    在 [start_coord, end_coord] 区间内提取平滑有序的红线大格序列（相对偏移坐标）。
    """
    span = len(red_sig)
    if span < 20:
        return None

    med = float(np.median(red_sig))
    mx = float(red_sig.max())
    if mx <= med + 0.5:
        return None

    thr = med + (mx - med) * 0.16
    raw_peaks = [
        i
        for i in range(span)
        if red_sig[i] > thr
        and (i == 0 or red_sig[i] >= red_sig[i - 1])
        and (i == span - 1 or red_sig[i] >= red_sig[i + 1])
    ]
    if len(raw_peaks) < 2:
        return None

    raw_peaks.sort(key=lambda i: float(red_sig[i]), reverse=True)
    kept: list[int] = []
    min_nms = max(10, int(span * 0.015))
    for p in raw_peaks:
        if all(abs(p - k) >= min_nms for k in kept):
            kept.append(p)
    kept.sort()
    if len(kept) < 2:
        return None

    strong_k = sorted(kept, key=lambda i: float(red_sig[i]), reverse=True)[: min(14, len(kept))]
    strong_k.sort()
    raw_diffs = np.diff(strong_k)
    valid_diffs = raw_diffs[(raw_diffs >= 14) & (raw_diffs <= span * 0.55)]
    if valid_diffs.size == 0:
        return None
    nominal_step = float(np.median(valid_diffs))

    candidates = kept[:]
    if candidates[0] > nominal_step * 0.55:
        if dark_sig[0] > 0.12 or candidates[0] <= nominal_step * 1.35:
            candidates.insert(0, 0)

    n = len(candidates)
    peak_scores = np.array(
        [float(red_sig[c]) / max(mx, 1e-6) + (0.35 if c == 0 else 0.0) for c in candidates],
        dtype=np.float64,
    )

    dp_score = peak_scores.copy()
    dp_prev = [-1] * n
    dp_step = [nominal_step] * n

    for i in range(1, n):
        ci = candidates[i]
        best_s = dp_score[i]
        best_p = -1
        best_st = nominal_step
        for j in range(i - 1, -1, -1):
            d = ci - candidates[j]
            ref = dp_step[j]
            if d > ref * 3.3:
                break
            k_step = int(round(d / ref))
            if k_step < 1 or k_step > 3:
                continue
            unit = d / k_step
            ratio = unit / ref
            if ratio < 0.58 or ratio > 1.65:
                continue
            jump_pen = (k_step - 1) * 0.35
            smooth_pen = abs(np.log(ratio)) * 1.4
            cand_s = dp_score[j] + peak_scores[i] - jump_pen - smooth_pen
            if cand_s > best_s:
                best_s = cand_s
                best_p = j
                best_st = 0.65 * unit + 0.35 * ref
        dp_score[i] = best_s
        dp_prev[i] = best_p
        dp_step[i] = best_st

    best_chain: list[int] = []
    cur = int(np.argmax(dp_score))
    while cur != -1:
        best_chain.append(candidates[cur])
        cur = dp_prev[cur]
    best_chain.reverse()

    if len(best_chain) < 2:
        return None

    majors: list[float] = [float(best_chain[0])]
    med_step = float(np.median(np.diff(best_chain)))

    for idx in range(1, len(best_chain)):
        a = majors[-1]
        b = float(best_chain[idx])
        local_ref = (majors[-1] - majors[-2]) if len(majors) >= 2 else med_step
        d = b - a
        k_step = max(1, int(round(d / max(local_ref, 1e-3))))
        if k_step > 1 and d / k_step >= local_ref * 0.6:
            for s in range(1, k_step):
                est = a + d * (s / k_step)
                lo = max(0, int(est - 6))
                hi = min(span, int(est + 7))
                if hi > lo and red_sig[lo:hi].max() > med + (mx - med) * 0.08:
                    snapped = float(lo + int(np.argmax(red_sig[lo:hi])))
                else:
                    snapped = est
                majors.append(snapped)
        majors.append(b)

    first_step = majors[1] - majors[0]
    if majors[0] >= first_step * 0.78:
        k_pre = max(1, int(round(majors[0] / first_step)))
        pre_lines = [max(0.0, majors[0] - first_step * s) for s in range(k_pre, 0, -1)]
        majors = pre_lines + majors

    last_step = majors[-1] - majors[-2]
    rem_end = (span - 1) - majors[-1]
    if rem_end >= last_step * 0.85:
        k_post = int(round(rem_end / last_step))
        if k_post >= 1 and abs(rem_end / k_post - last_step) <= last_step * 0.35:
            for s in range(1, k_post + 1):
                majors.append(majors[-1] + rem_end / k_post)

    return majors


def _subdivide_major_chain(
    majors: list[float],
    dark_sig: np.ndarray,
    start_coord: int,
    cells_per_major: int,
) -> tuple[list[float], np.ndarray]:
    """将红线大格序列细分为逐格边界，并利用 5 格虚线校准首尾残余格数。"""
    span = len(dark_sig)
    bounds: list[float] = []

    if majors[0] > (majors[1] - majors[0]) * 0.14:
        cw = (majors[1] - majors[0]) / cells_per_major
        rem = max(1, min(cells_per_major - 1, int(round(majors[0] / cw))))
        for s in range(rem):
            bounds.append(start_coord + majors[0] * (s / rem))

    for k in range(len(majors) - 1):
        a, b = majors[k], majors[k + 1]
        for s in range(cells_per_major):
            bounds.append(start_coord + a + (b - a) * (s / cells_per_major))
    bounds.append(start_coord + majors[-1])

    tail_px = (span - 1) - majors[-1]
    last_cw = (majors[-1] - majors[-2]) / cells_per_major
    if tail_px > last_cw * 0.8:
        half_cells = cells_per_major // 2
        half_est = majors[-1] + last_cw * half_cells
        if half_cells >= 2 and half_est < span - 3:
            lo = max(int(majors[-1] + last_cw * (half_cells - 1.5)), 0)
            hi = min(int(majors[-1] + last_cw * (half_cells + 1.5)) + 1, span)
            if hi > lo and dark_sig[lo:hi].max() > 0.25:
                half_pos = float(lo + int(np.argmax(dark_sig[lo:hi])))
                refined_cw = (half_pos - majors[-1]) / half_cells
                if 0.65 * last_cw <= refined_cw <= 1.45 * last_cw:
                    last_cw = refined_cw
        rem = max(1, min(cells_per_major, int(round(tail_px / last_cw))))
        for s in range(1, rem + 1):
            bounds.append(start_coord + majors[-1] + tail_px * (s / rem))

    major_abs = [start_coord + m for m in majors]
    return major_abs, np.asarray(bounds, dtype=np.float64)


# ==================== Tier 2: 通用对称细线脊网格引擎 ====================

def _compute_symmetric_ridge_maps(rgb_f: np.ndarray) -> tuple[np.ndarray, np.ndarray]:
    """
    计算多通道同号对称细线脊响应（vr 检竖线, hr 检横线）。
    对暗线（白底灰/黑/蓝线）、亮线（黑底白/灰线）与彩色细线均敏感，而对纯色块阶跃边界为 0。
    """
    h, w = rgb_f.shape[:2]
    vr = np.zeros((h, w), dtype=np.float32)
    hr = np.zeros((h, w), dtype=np.float32)
    scales = (1, 2, 3) if min(h, w) >= 1200 else (1, 2)
    for d in scales:
        if w > 2 * d:
            dl = rgb_f[:, d:-d, :] - rgb_f[:, :-2 * d, :]
            dr = rgb_f[:, d:-d, :] - rgb_f[:, 2 * d:, :]
            mag = np.where((dl * dr) > 0, np.minimum(np.abs(dl), np.abs(dr)), 0.0).max(axis=2)
            vr[:, d:-d] = np.maximum(vr[:, d:-d], mag)
        if h > 2 * d:
            dt = rgb_f[d:-d, :, :] - rgb_f[:-2 * d, :, :]
            db = rgb_f[d:-d, :, :] - rgb_f[2 * d:, :, :]
            mag = np.where((dt * db) > 0, np.minimum(np.abs(dt), np.abs(db)), 0.0).max(axis=2)
            hr[d:-d, :] = np.maximum(hr[d:-d, :], mag)
    return vr, hr


def _infer_cells_per_major(
    vr: np.ndarray,
    hr: np.ndarray,
    bbox: tuple[int, int, int, int],
    majors_x: list[float],
    majors_y: list[float],
) -> int:
    """在红线大格内部利用细线脊自动推断大格包含 5 格还是 10 格（无明显 5 格特征时默认 10）。"""
    gx0, gy0, gx1, gy1 = bbox
    col_ridge = np.clip(vr[gy0 : gy1 + 1, gx0 : gx1 + 1], 0, 25.0).mean(axis=0)
    row_ridge = np.clip(hr[gy0 : gy1 + 1, gx0 : gx1 + 1], 0, 25.0).mean(axis=1)

    def axis_votes(sig: np.ndarray, majors: list[float]) -> tuple[float, float, float]:
        line5, line10_odd, mid = [], [], []
        n = len(sig)
        for idx in range(len(majors) - 1):
            a, b = majors[idx], majors[idx + 1]
            span = b - a
            if span < 30:
                continue
            for s in range(1, 5):
                pos = int(round(a + span * (s / 5.0)))
                if 1 <= pos < n - 1:
                    line5.append(float(sig[pos - 1 : pos + 2].max()))
            for s in (1, 3, 5, 7, 9):
                pos = int(round(a + span * (s / 10.0)))
                if 1 <= pos < n - 1:
                    line10_odd.append(float(sig[pos - 1 : pos + 2].max()))
            for s in range(10):
                pos = int(round(a + span * ((s + 0.5) / 10.0)))
                if 0 <= pos < n:
                    mid.append(float(sig[pos]))
        if not line5 or not mid:
            return 0.0, 0.0, 0.0
        return float(np.median(line5)), float(np.median(line10_odd)), float(np.median(mid))

    l5x, l10x, mx = axis_votes(col_ridge, majors_x)
    l5y, l10y, my = axis_votes(row_ridge, majors_y)
    l5 = 0.5 * (l5x + l5y)
    l10 = 0.5 * (l10x + l10y)
    mm = max(0.05, 0.5 * (mx + my))

    if l5 > mm * 1.45 and l10 < mm * 1.25 and l5 > l10 * 1.35:
        return 5
    return 10


def _comb_valid(sig: np.ndarray, period: float) -> tuple[bool, float]:
    """校验周期在最佳相位下偶数线与奇数线是否同时显著高于格心（防止半格文字引起 p/2 误判）。"""
    p_int = max(2, int(round(period)))
    n = len(sig)
    if n < p_int * 4:
        return False, 0.0
    best_score = 0.0
    for ph in range(p_int):
        line_idx = np.round(np.arange(ph, n, period)).astype(np.int32)
        line_idx = line_idx[(line_idx >= 0) & (line_idx < n)]
        mid_idx = np.round(np.arange(ph + period * 0.5, n, period)).astype(np.int32)
        mid_idx = mid_idx[(mid_idx >= 0) & (mid_idx < n)]
        if line_idx.size < 4 or mid_idx.size < 4:
            continue
        even_v = float(np.median(sig[line_idx[0::2]]))
        odd_v = float(np.median(sig[line_idx[1::2]]))
        mv = float(np.median(sig[mid_idx]))
        min_eo = min(even_v, odd_v)
        max_eo = max(even_v, odd_v)
        ratio = min_eo / max(mv, 1e-4)
        if max_eo > 1e-4 and (min_eo / max_eo) >= 0.58 and ratio > best_score:
            best_score = ratio
    return best_score >= 1.28, best_score


def _refine_ac_peak(ac: np.ndarray, p: int) -> float:
    """对自相关峰做抛物线亚像素精炼。"""
    if 1 <= p < len(ac) - 1:
        y0, y1, y2 = float(ac[p - 1]), float(ac[p]), float(ac[p + 1])
        denom = y0 - 2.0 * y1 + y2
        if abs(denom) > 1e-9 and y1 >= y0 and y1 >= y2:
            delta = 0.5 * (y0 - y2) / denom
            if abs(delta) <= 0.6:
                return float(p) + delta
    return float(p)


def _estimate_period_1d(
    sig: np.ndarray,
    min_p: int,
    max_p: int,
    min_ac: float = 0.16,
    require_comb: bool = False,
) -> tuple[float, float] | None:
    """利用归一化自相关与整数倍亚谐波基频下钻（带局部极大值与偶奇梳状校验）估计 1D 基频。"""
    n = len(sig)
    if n < max(16, min_p * 3):
        return None
    s = np.maximum(0.0, sig.astype(np.float64) - float(np.median(sig)))
    if float(np.std(s)) < 1e-5:
        return None

    ac = np.correlate(s, s, mode="full")[n - 1 :]
    if ac[0] <= 1e-9:
        return None
    ac = ac / ac[0]

    hi = min(len(ac) - 1, max_p)
    if hi <= min_p:
        return None

    p_best = min_p + int(np.argmax(ac[min_p:hi]))
    v_best = float(ac[p_best])
    if v_best < min_ac:
        return None

    p_ref = _refine_ac_peak(ac, p_best)

    # 亚谐波基频下钻（支持 2..16 倍谐波，防止小数像素格宽在 6x/7x 等处共振）
    for div in range(16, 1, -1):
        sub = p_ref / div
        if sub < min_p:
            continue
        lo = max(min_p, int(round(sub)) - 1)
        h_sub = min(hi - 1, int(round(sub)) + 1)
        cand_ps = [
            p
            for p in range(lo, h_sub + 1)
            if 1 <= p < len(ac) - 1 and ac[p] >= ac[p - 1] and ac[p] >= ac[p + 1]
        ]
        if not cand_ps:
            continue
        p_sub = max(cand_ps, key=lambda p: float(ac[p]))
        if abs(_refine_ac_peak(ac, p_sub) - sub) > 0.65:
            continue
        v_sub = float(ac[p_sub])
        if v_sub >= max(min_ac, v_best * 0.48):
            ok, _ = _comb_valid(sig, sub)
            if ok:
                return sub, v_sub

    if require_comb:
        ok, _ = _comb_valid(sig, p_ref)
        if not ok:
            return None
    return p_ref, v_best


def _compute_light_masked_ridge_signals(
    rgb_f: np.ndarray,
    bbox: tuple[int, int, int, int],
    vr: np.ndarray,
    hr: np.ndarray,
) -> tuple[np.ndarray, np.ndarray, float, float]:
    """仅在浅底空白区域统计细线脊均值投影，彻底屏蔽深色色块内白字造成的伪周期干扰。"""
    gx0, gy0, gx1, gy1 = bbox
    sub_rgb = rgb_f[gy0 : gy1 + 1, gx0 : gx1 + 1]
    bright = sub_rgb.mean(axis=2)
    chroma = sub_rgb.max(axis=2) - sub_rgb.min(axis=2)
    lm = cv2.dilate(((bright > 215.0) & (chroma < 30.0)).astype(np.uint8), np.ones((5, 5), np.uint8)) > 0

    col_cnt = lm.sum(axis=0)
    row_cnt = lm.sum(axis=1)
    min_vc = max(18, int((gy1 - gy0 + 1) * 0.04))
    min_hc = max(18, int((gx1 - gx0 + 1) * 0.04))

    vs = np.where(lm, np.clip(vr[gy0 : gy1 + 1, gx0 : gx1 + 1], 0.0, 12.0), 0.0).sum(axis=0) / np.maximum(1, col_cnt)
    hs = np.where(lm, np.clip(hr[gy0 : gy1 + 1, gx0 : gx1 + 1], 0.0, 12.0), 0.0).sum(axis=1) / np.maximum(1, row_cnt)

    valid_v = col_cnt >= min_vc
    valid_h = row_cnt >= min_hc
    if valid_v.any():
        vs[~valid_v] = float(np.median(vs[valid_v]))
    if valid_h.any():
        hs[~valid_h] = float(np.median(hs[valid_h]))
    return vs, hs, float(valid_v.mean()), float(valid_h.mean())


def _estimate_light_fine_pitch(
    rgb_f: np.ndarray,
    bbox: tuple[int, int, int, int],
    vr: np.ndarray,
    hr: np.ndarray,
) -> tuple[float, float] | None:
    """从浅底区域检测高置信度均匀 1x1 细网格像素步长 (fine_px, fine_py)。"""
    gx0, gy0, gx1, gy1 = bbox
    sw, sh = gx1 - gx0 + 1, gy1 - gy0 + 1
    if sw < 24 or sh < 24:
        return None
    vs, hs, rv, rh = _compute_light_masked_ridge_signals(rgb_f, bbox, vr, hr)
    if rv < 0.20 or rh < 0.20:
        return None
    ex = _estimate_period_1d(vs, 4, max(6, sw // 3), min_ac=0.22, require_comb=True)
    ey = _estimate_period_1d(hs, 4, max(6, sh // 3), min_ac=0.22, require_comb=True)
    if ex is None or ey is None:
        return None
    px, sx = ex
    py, sy = ey
    if sx < 0.35 or sy < 0.35 or not (0.88 <= px / max(py, 1e-6) <= 1.14):
        return None
    return px, py


def _trim_border_header_strips(
    rgb_f: np.ndarray,
    bbox: tuple[int, int, int, int],
    px: float,
    py: float,
) -> tuple[int, int, int, int]:
    """自动识别并剥离紧贴主网格四边的浅灰数字坐标标尺栏（容忍外侧少量纯白留白与条带内黑色数字笔画）。"""
    gx0, gy0, gx1, gy1 = bbox
    h, w = rgb_f.shape[:2]
    bright = rgb_f.mean(axis=2)
    chroma = rgb_f.max(axis=2) - rgb_f.min(axis=2)
    lim_y = max(6, int(round(py * 2.2)))
    lim_x = max(6, int(round(px * 2.2)))
    skip_y = max(3, int(round(py * 1.1)))
    skip_x = max(3, int(round(px * 1.1)))
    min_y_len = max(3, int(round(py * 0.45)))
    min_x_len = max(3, int(round(px * 0.45)))

    def is_gray_row(y: int) -> bool:
        if y < 0 or y >= h or gx1 <= gx0:
            return False
        b = bright[y, gx0 : gx1 + 1]
        c = chroma[y, gx0 : gx1 + 1]
        return float(((c <= 18.0) & (b <= 232.0)).mean()) >= 0.78 and (175.0 <= float(np.median(b)) <= 232.0)

    def is_gray_col(x: int) -> bool:
        if x < 0 or x >= w or gy1 <= gy0:
            return False
        b = bright[gy0 : gy1 + 1, x]
        c = chroma[gy0 : gy1 + 1, x]
        return float(((c <= 18.0) & (b <= 232.0)).mean()) >= 0.78 and (175.0 <= float(np.median(b)) <= 232.0)

    def is_light_margin_row(y: int) -> bool:
        if y < 0 or y >= h or gx1 <= gx0:
            return False
        return float(np.median(bright[y, gx0 : gx1 + 1])) >= 232.0 and float(np.median(chroma[y, gx0 : gx1 + 1])) <= 20.0

    def is_light_margin_col(x: int) -> bool:
        if x < 0 or x >= w or gy1 <= gy0:
            return False
        return float(np.median(bright[gy0 : gy1 + 1, x])) >= 232.0 and float(np.median(chroma[gy0 : gy1 + 1, x])) <= 20.0

    def contiguous_run(coords: list[int], is_strip, is_margin, max_skip: int) -> list[int]:
        run: list[int] = []
        for idx, c in enumerate(coords):
            if is_strip(c):
                run.append(c)
            elif not run and idx <= max_skip and (idx <= 2 or is_margin(c)):
                continue
            else:
                break
        return run

    # 上边
    top_run = contiguous_run(list(range(gy0, min(gy1, gy0 + lim_y))), is_gray_row, is_light_margin_row, skip_y)
    if len(top_run) >= min_y_len:
        in_y = min(gy1, top_run[-1] + 2)
        if float(np.percentile(bright[in_y, gx0 : gx1 + 1], 80)) >= float(np.median(bright[top_run[-1], gx0 : gx1 + 1])) + 18.0:
            gy0 = top_run[-1] + 1

    # 下边
    bot_run = contiguous_run(list(range(gy1, max(gy0, gy1 - lim_y), -1)), is_gray_row, is_light_margin_row, skip_y)
    if len(bot_run) >= min_y_len:
        in_y = max(gy0, bot_run[-1] - 2)
        if float(np.percentile(bright[in_y, gx0 : gx1 + 1], 80)) >= float(np.median(bright[bot_run[-1], gx0 : gx1 + 1])) + 18.0:
            gy1 = bot_run[-1] - 1

    # 左边
    left_run = contiguous_run(list(range(gx0, min(gx1, gx0 + lim_x))), is_gray_col, is_light_margin_col, skip_x)
    if len(left_run) >= min_x_len:
        in_x = min(gx1, left_run[-1] + 2)
        if float(np.percentile(bright[gy0 : gy1 + 1, in_x], 80)) >= float(np.median(bright[gy0 : gy1 + 1, left_run[-1]])) + 18.0:
            gx0 = left_run[-1] + 1

    # 右边
    right_run = contiguous_run(list(range(gx1, max(gx0, gx1 - lim_x), -1)), is_gray_col, is_light_margin_col, skip_x)
    if len(right_run) >= min_x_len:
        in_x = max(gx0, right_run[-1] - 2)
        if float(np.percentile(bright[gy0 : gy1 + 1, in_x], 80)) >= float(np.median(bright[gy0 : gy1 + 1, right_run[-1]])) + 18.0:
            gx1 = right_run[-1] - 1

    return gx0, gy0, gx1, gy1


def _subdivide_irregular_anchors(
    anchor_sig: np.ndarray,
    start_coord: int,
    span: int,
    fine_p: float,
) -> tuple[list[float], np.ndarray]:
    """
    提取所有不规则大格锚点（如 1/5/2/3 混合间距或分板拼豆图红线），
    以 fine_p 相位一致性过滤伪峰后，在每对相邻锚点区间内独立推算格数并线性细分。
    """
    med = float(np.median(anchor_sig))
    mx = float(anchor_sig.max())
    pts = [0.0]
    if mx > med + 1e-4:
        thr = med + (mx - med) * 0.22
        raw = [
            i
            for i in range(1, span - 1)
            if anchor_sig[i] > thr
            and anchor_sig[i] >= anchor_sig[i - 1]
            and anchor_sig[i] >= anchor_sig[i + 1]
        ]
        raw.sort(key=lambda i: float(anchor_sig[i]), reverse=True)
        anchors: list[int] = []
        min_d = max(3, int(round(fine_p * 0.8)))
        for p in raw:
            if all(abs(p - a) >= min_d for a in anchors):
                anchors.append(p)
        anchors.sort()

        for a in anchors:
            if a - pts[-1] < fine_p * 0.72 or (span - 1) - a < fine_p * 0.72:
                continue
            d = float(a) - pts[-1]
            k_float = d / fine_p
            if abs(k_float - round(k_float)) <= 0.28:
                pts.append(float(a))

    pts.append(float(span - 1))

    bounds: list[float] = []
    for i in range(len(pts) - 1):
        a, b = pts[i], pts[i + 1]
        k = max(1, int(round((b - a) / fine_p)))
        for s in range(k):
            bounds.append(start_coord + a + (b - a) * (s / k))
    bounds.append(start_coord + pts[-1])
    major_abs = [start_coord + p for p in pts]
    return major_abs, np.asarray(bounds, dtype=np.float64)


def _extract_regular_lines(sig: np.ndarray, pitch_est: float) -> tuple[np.ndarray, float] | None:
    """从 1D 网格线投影信号中提取等距（容许轻微非均匀或局部缺失）的网格线位置序列。"""
    n = len(sig)
    if n < 12 or pitch_est < 3.0:
        return None

    med = float(np.median(sig))
    mx = float(sig.max())
    if mx <= med + 1e-4:
        return None

    thr = med + (mx - med) * 0.20
    peaks = [
        i
        for i in range(n)
        if sig[i] > thr
        and (i == 0 or sig[i] >= sig[i - 1])
        and (i == n - 1 or sig[i] >= sig[i + 1])
    ]
    if len(peaks) < 4:
        return None

    peaks.sort(key=lambda i: float(sig[i]), reverse=True)
    kept: list[int] = []
    min_d = max(2, int(round(pitch_est * 0.55)))
    for p in peaks:
        if all(abs(p - k) >= min_d for k in kept):
            kept.append(p)
    kept.sort()
    if len(kept) < 4:
        return None

    tol = max(2.0, pitch_est * 0.18)
    best_chain: list[int] = []
    # 动态规划找出覆盖最多等距峰值的长链（允许跨过最多 3 个缺失线）
    m = len(kept)
    dp_len = [1] * m
    dp_prev = [-1] * m
    for i in range(m):
        for j in range(i - 1, -1, -1):
            d = kept[i] - kept[j]
            if d > pitch_est * 3.4:
                break
            k = int(round(d / pitch_est))
            if 1 <= k <= 3 and abs(d / k - pitch_est) <= tol:
                if dp_len[j] + 1 > dp_len[i]:
                    dp_len[i] = dp_len[j] + 1
                    dp_prev[i] = j

    cur = int(np.argmax(dp_len))
    while cur != -1:
        best_chain.append(kept[cur])
        cur = dp_prev[cur]
    best_chain.reverse()

    if len(best_chain) < 3:
        return None

    diffs = np.diff(best_chain)
    unit_diffs = [d / max(1, int(round(d / pitch_est))) for d in diffs]
    unit_diffs = [u for u in unit_diffs if abs(u - pitch_est) <= tol]
    pitch = float(np.median(unit_diffs)) if unit_diffs else float(pitch_est)

    lines: list[float] = [float(best_chain[0])]
    for p in best_chain[1:]:
        prev = lines[-1]
        d = p - prev
        k = max(1, int(round(d / pitch)))
        for s in range(1, k):
            est = prev + d * (s / k)
            lo = max(0, int(round(est)) - 2)
            hi = min(n, int(round(est)) + 3)
            if hi > lo and sig[lo:hi].max() > med + (mx - med) * 0.08:
                lines.append(float(lo + int(np.argmax(sig[lo:hi]))))
            else:
                lines.append(est)
        lines.append(float(p))

    # 首尾按 pitch 顺延（拾回被高亮色块拉低阈值而漏掉的淡灰线外延段）
    weak_thr = med + (mx - med) * 0.04
    while lines[0] - pitch >= 0:
        est = lines[0] - pitch
        lo = max(0, int(round(est)) - 2)
        hi = min(n, int(round(est)) + 3)
        if hi > lo and sig[lo:hi].max() > weak_thr:
            lines.insert(0, float(lo + int(np.argmax(sig[lo:hi]))))
        else:
            break
    while lines[-1] + pitch < n:
        est = lines[-1] + pitch
        lo = max(0, int(round(est)) - 2)
        hi = min(n, int(round(est)) + 3)
        if hi > lo and sig[lo:hi].max() > weak_thr:
            lines.append(float(lo + int(np.argmax(sig[lo:hi]))))
        else:
            break

    return np.asarray(lines, dtype=np.float64), pitch


def _longest_true_run(cond: np.ndarray, max_gap: int = 2) -> tuple[int, int] | None:
    """在允许极短断点 (<= max_gap) 的前提下找出最长连续 True 区间 [start, end]。"""
    n = len(cond)
    if n == 0 or not cond.any():
        return None
    filled = cond.copy()
    if max_gap > 0:
        idx = np.where(cond)[0]
        for i in range(len(idx) - 1):
            if 1 < idx[i + 1] - idx[i] <= max_gap + 1:
                filled[idx[i] : idx[i + 1] + 1] = True

    best_s, best_e, best_len = 0, -1, 0
    cur_s = -1
    for i, val in enumerate(filled.tolist()):
        if val:
            if cur_s == -1:
                cur_s = i
        else:
            if cur_s != -1 and i - cur_s > best_len:
                best_s, best_e, best_len = cur_s, i - 1, i - cur_s
            cur_s = -1
    if cur_s != -1 and n - cur_s > best_len:
        best_s, best_e, best_len = cur_s, n - 1, n - cur_s
    return (best_s, best_e) if best_len > 0 else None


def _try_subdivide_coarse_grid(
    rgb_f: np.ndarray,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
    cells_per_major: int | None,
) -> tuple[np.ndarray, np.ndarray, list[float], list[float]] | None:
    """
    当通用网格仅检出粗大格线（如 10x10 或 5x5 线清晰但 1x1 细线缺失）时，
    检查格内颜色方差与子边界梯度以决定是否在大格内自动细分。
    """
    cw = float(np.median(np.diff(x_bounds)))
    ch = float(np.median(np.diff(y_bounds)))
    if cw < 20.0 or ch < 20.0:
        return None

    nrows = len(y_bounds) - 1
    ncols = len(x_bounds) - 1

    # 物理不变量：未细分的 5x5/10x10 粗大格内 4 个外角包含不同豆子颜色；
    # 已经精确切分的单格（即便格子宽大且中心有清晰色号文字）4 个外角仍属于同一种底色
    xc = x_bounds[:-1]
    xw = np.diff(x_bounds)
    yc = y_bounds[:-1]
    yw = np.diff(y_bounds)
    corners = ((0.16, 0.16), (0.84, 0.16), (0.16, 0.84), (0.84, 0.84))
    c_cols = np.zeros((nrows, ncols, 4, 3), dtype=np.float32)
    for k, (u, v) in enumerate(corners):
        mx = np.broadcast_to((xc + u * xw)[None, :], (nrows, ncols)).astype(np.float32)
        my = np.broadcast_to((yc + v * yw)[:, None], (nrows, ncols)).astype(np.float32)
        c_cols[:, :, k, :] = cv2.remap(rgb_f, mx, my, cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE)
    c_lab = rgb_to_cielab(c_cols)
    c_diff = c_lab[:, :, :, None, :] - c_lab[:, :, None, :, :]
    max_corner_de = np.sqrt((c_diff * c_diff).sum(axis=-1)).max(axis=(-1, -2))
    if float((max_corner_de > 24.0).mean()) < 0.25 or float(np.percentile(max_corner_de, 75)) < 20.0:
        return None

    # 计算当前格内中心区域的标准差中位数
    stds = []
    step_r = max(1, nrows // 12)
    step_c = max(1, ncols // 12)
    for r in range(0, nrows, step_r):
        y0 = int(round(y_bounds[r] + ch * 0.18))
        y1 = int(round(y_bounds[r + 1] - ch * 0.18))
        if y1 <= y0 + 2:
            continue
        for c in range(0, ncols, step_c):
            x0 = int(round(x_bounds[c] + cw * 0.18))
            x1 = int(round(x_bounds[c + 1] - cw * 0.18))
            if x1 <= x0 + 2:
                continue
            patch = rgb_f[y0:y1, x0:x1]
            stds.append(float(patch.std(axis=(0, 1)).max()))

    if not stds or float(np.median(stds)) <= 18.0:
        return None

    base_std = float(np.median(stds))
    cand_ks = [cells_per_major] if cells_per_major else [5, 10, 8]
    gx_map = np.abs(np.diff(rgb_f, axis=1)).max(axis=2)
    gy_map = np.abs(np.diff(rgb_f, axis=0)).max(axis=2)

    for k in cand_ks:
        if k is None or k < 2 or cw / k < 3.0 or ch / k < 3.0:
            continue
        sub_stds = []
        edge_grads = []
        inner_grads = []
        for r in range(0, nrows, step_r):
            ya, yb = float(y_bounds[r]), float(y_bounds[r + 1])
            for c in range(0, ncols, step_c):
                xa, xb = float(x_bounds[c]), float(x_bounds[c + 1])
                for sr in range(k):
                    sy0 = ya + (yb - ya) * (sr / k)
                    sy1 = ya + (yb - ya) * ((sr + 1) / k)
                    iy0 = int(round(sy0 + (sy1 - sy0) * 0.22))
                    iy1 = int(round(sy1 - (sy1 - sy0) * 0.22))
                    if iy1 <= iy0:
                        continue
                    for sc in range(k):
                        sx0 = xa + (xb - xa) * (sc / k)
                        sx1 = xa + (xb - xa) * ((sc + 1) / k)
                        ix0 = int(round(sx0 + (sx1 - sx0) * 0.22))
                        ix1 = int(round(sx1 - (sx1 - sx0) * 0.22))
                        if ix1 <= ix0:
                            continue
                        sub_stds.append(float(rgb_f[iy0:iy1, ix0:ix1].std(axis=(0, 1)).max()))
                        if sc > 0:
                            bx = int(round(sx0))
                            if 1 <= bx < gx_map.shape[1] - 1:
                                edge_grads.append(float(gx_map[iy0:iy1, bx - 1 : bx + 2].max()))
                        if ix1 > ix0 + 1:
                            inner_grads.append(float(gx_map[iy0:iy1, ix0:ix1].mean()))
                        if sr > 0:
                            by = int(round(sy0))
                            if 1 <= by < gy_map.shape[0] - 1:
                                edge_grads.append(float(gy_map[by - 1 : by + 2, ix0:ix1].max()))
                        if iy1 > iy0 + 1:
                            inner_grads.append(float(gy_map[iy0:iy1, ix0:ix1].mean()))

        if not sub_stds or not edge_grads or not inner_grads:
            continue
        sub_std_med = float(np.median(sub_stds))
        edge_g = float(np.mean(edge_grads))
        inner_g = max(0.2, float(np.mean(inner_grads)))
        if sub_std_med <= base_std * 0.60 and edge_g >= inner_g * 1.45:
            # 细分成立：保留原粗线作为 major，在大格内等分 k 份
            new_xb: list[float] = []
            for idx in range(ncols):
                a, b = float(x_bounds[idx]), float(x_bounds[idx + 1])
                for s in range(k):
                    new_xb.append(a + (b - a) * (s / k))
            new_xb.append(float(x_bounds[-1]))

            new_yb: list[float] = []
            for idx in range(nrows):
                a, b = float(y_bounds[idx]), float(y_bounds[idx + 1])
                for s in range(k):
                    new_yb.append(a + (b - a) * (s / k))
            new_yb.append(float(y_bounds[-1]))
            return (
                np.asarray(new_xb, dtype=np.float64),
                np.asarray(new_yb, dtype=np.float64),
                x_bounds.tolist(),
                y_bounds.tolist(),
            )
    return None


def _detect_uniform_grid(
    rgb_f: np.ndarray,
    cells_per_major: int | None,
) -> tuple[tuple[int, int, int, int], np.ndarray, np.ndarray, list[float], list[float]] | None:
    """
    通用周期网格线识别：
    通过多窗口抗图例自相关、正方形联合约束、双向交叉支撑 bbox 裁剪与局部精炼，
    适配各种颜色网格线、带标题图例海报、暗黑主题及仅粗大格线图纸。
    """
    h, w = rgb_f.shape[:2]
    vr, hr = _compute_symmetric_ridge_maps(rgb_f)
    vr_clip = np.clip(vr, 0.0, 8.0)
    hr_clip = np.clip(hr, 0.0, 8.0)

    def best_axis_period(ridge_clip: np.ndarray, along_axis: int) -> tuple[float, float, np.ndarray] | None:
        dim_other = ridge_clip.shape[along_axis]
        dim_self = ridge_clip.shape[1 - along_axis]
        windows = [(0, dim_other)]
        if dim_other >= 80:
            windows.extend([
                (0, int(round(dim_other * 0.65))),
                (int(round(dim_other * 0.18)), int(round(dim_other * 0.82))),
                (int(round(dim_other * 0.35)), dim_other),
            ])
        best: tuple[float, float, np.ndarray] | None = None
        min_p = 4
        max_p = max(min_p + 3, dim_self // 2 - 2)
        for a, b in windows:
            if b - a < 16:
                continue
            sub = ridge_clip[a:b, :] if along_axis == 0 else ridge_clip[:, a:b]
            sig = sub.mean(axis=along_axis)
            est = _estimate_period_1d(sig, min_p, max_p)
            if est is None:
                continue
            p, sc = est
            if best is None or sc > best[1]:
                best = (p, sc, sig)

        # 额外加入浅底掩码细线候选（应对大面积深色色块+白色色号干扰网格投影的场景）
        vs_l, hs_l, rv_l, rh_l = _compute_light_masked_ridge_signals(
            rgb_f, (0, 0, w - 1, h - 1), vr, hr
        )
        sig_l = vs_l if along_axis == 0 else hs_l
        ratio_l = rv_l if along_axis == 0 else rh_l
        if ratio_l >= 0.22:
            est_l = _estimate_period_1d(sig_l, min_p, max(min_p + 3, dim_self // 3), min_ac=0.22, require_comb=True)
            if est_l is not None and (best is None or est_l[1] > best[1]):
                best = (est_l[0], est_l[1], sig_l)
        return best

    rx = best_axis_period(vr_clip, along_axis=0)
    ry = best_axis_period(hr_clip, along_axis=1)

    if rx is None and ry is None:
        return None

    # 正方形联合约束与弱轴修复
    def probe_prior(sig: np.ndarray, prior_p: float) -> tuple[float, float] | None:
        best_res: tuple[float, float] | None = None
        for mul in (1.0, 0.5, 2.0, 0.2, 5.0, 0.1, 10.0):
            cand = prior_p * mul
            if cand < 4.0 or cand > len(sig) // 4:
                continue
            est = _estimate_period_1d(sig, max(4, int(round(cand * 0.78))), int(round(cand * 1.22)) + 2, min_ac=0.14)
            if est is not None:
                if best_res is None or est[1] > best_res[1]:
                    best_res = est
        return best_res

    if rx is None and ry is not None:
        sig_x = vr_clip.mean(axis=0)
        pr = probe_prior(sig_x, ry[0])
        if pr is None:
            return None
        rx = (pr[0], pr[1], sig_x)
    elif ry is None and rx is not None:
        sig_y = hr_clip.mean(axis=1)
        pr = probe_prior(sig_y, rx[0])
        if pr is None:
            return None
        ry = (pr[0], pr[1], sig_y)

    assert rx is not None and ry is not None
    px, sx, v_sig = rx
    py, sy, h_sig = ry

    ratio = px / max(py, 1e-6)
    if not (0.75 <= ratio <= 1.35):
        if sx >= sy:
            pr = probe_prior(h_sig, px)
            if pr is not None and 0.75 <= px / pr[0] <= 1.35:
                py, sy = pr
        else:
            pr = probe_prior(v_sig, py)
            if pr is not None and 0.75 <= pr[0] / py <= 1.35:
                px, sx = pr

    ratio = px / max(py, 1e-6)
    if not (0.70 <= ratio <= 1.43):
        return None
    if max(sx, sy) < 0.22 or min(sx, sy) < 0.14:
        return None

    res_x0 = _extract_regular_lines(v_sig, px)
    res_y0 = _extract_regular_lines(h_sig, py)
    if res_x0 is None or res_y0 is None:
        return None
    cand_xs, px = res_x0
    cand_ys, py = res_y0

    # 双向交叉支撑定位精确图纸 bbox，彻底切掉标题、底部色卡、坐标数字与装饰线
    xs_int = np.clip(np.round(cand_xs).astype(np.int32), 1, w - 2)
    ys_int = np.clip(np.round(cand_ys).astype(np.int32), 1, h - 2)

    v_hits = np.stack([vr[:, np.clip(xs_int + off, 0, w - 1)] for off in (-1, 0, 1)], axis=-1).max(axis=-1)
    v_support = (v_hits > 1.0).mean(axis=1).astype(np.float32)

    h_hits = np.stack([hr[np.clip(ys_int + off, 0, h - 1), :] for off in (-1, 0, 1)], axis=-1).max(axis=-1)
    h_support = (h_hits > 1.0).mean(axis=0).astype(np.float32)

    k_y = max(3, int(round(py * 0.45)) | 1)
    k_x = max(3, int(round(px * 0.45)) | 1)
    v_smooth = np.convolve(v_support, np.ones(k_y, dtype=np.float32) / k_y, mode="same")
    h_smooth = np.convolve(h_support, np.ones(k_x, dtype=np.float32) / k_x, mode="same")

    y_run = _longest_true_run(v_smooth >= max(0.14, float(v_smooth.max()) * 0.30), max_gap=max(2, int(round(py * 0.4))))
    x_run = _longest_true_run(h_smooth >= max(0.14, float(h_smooth.max()) * 0.30), max_gap=max(2, int(round(px * 0.4))))
    if y_run is None or x_run is None:
        return None

    gy0, gy1 = y_run
    gx0, gx1 = x_run

    # 将 bbox 边界向两侧适当搜索以吸附至真实外框线
    pad_y = max(3, int(round(py * 0.55)))
    pad_x = max(3, int(round(px * 0.55)))
    sub_h_sig_full = hr_clip[:, max(0, gx0) : min(w, gx1 + 1)].mean(axis=1)
    sub_v_sig_full = vr_clip[max(0, gy0) : min(h, gy1 + 1), :].mean(axis=0)

    def snap_outer(pos: int, sig: np.ndarray, lo_d: int, hi_d: int) -> int:
        a, b = max(0, pos + lo_d), min(len(sig), pos + hi_d + 1)
        if a >= b:
            return pos
        rel = int(np.argmax(sig[a:b]))
        return a + rel if sig[a + rel] > float(np.median(sig)) * 1.4 else pos

    gy0 = snap_outer(gy0, sub_h_sig_full, -pad_y, max(2, int(round(py * 0.25))))
    gy1 = snap_outer(gy1, sub_h_sig_full, -max(2, int(round(py * 0.25))), pad_y)
    gx0 = snap_outer(gx0, sub_v_sig_full, -pad_x, max(2, int(round(px * 0.25))))
    gx1 = snap_outer(gx1, sub_v_sig_full, -max(2, int(round(px * 0.25))), pad_x)

    if gx1 - gx0 < 20 or gy1 - gy0 < 20:
        return None

    # 在精确 bbox 内二次精炼网格线位置
    sub_v_sig = vr_clip[gy0 : gy1 + 1, gx0 : gx1 + 1].mean(axis=0)
    sub_h_sig = hr_clip[gy0 : gy1 + 1, gx0 : gx1 + 1].mean(axis=1)
    ref_x = _extract_regular_lines(sub_v_sig, px)
    ref_y = _extract_regular_lines(sub_h_sig, py)
    if ref_x is None or ref_y is None:
        return None

    xb_rel, px = ref_x
    yb_rel, py = ref_y

    # 首尾外框补全（允许跨过多格深色遮挡直达精确 bbox 边缘）
    def pad_outer_bounds(arr: np.ndarray, span: int, pitch: float) -> np.ndarray:
        vals = arr.tolist()
        if vals[0] >= 0.72 * pitch:
            k0 = max(1, int(round(vals[0] / pitch)))
            vals = [vals[0] * (s / k0) for s in range(k0)] + vals
        rem_end = (span - 1) - vals[-1]
        if rem_end >= 0.72 * pitch:
            k1 = max(1, int(round(rem_end / pitch)))
            last = vals[-1]
            vals.extend([last + rem_end * (s / k1) for s in range(1, k1 + 1)])
        return np.asarray(vals, dtype=np.float64)

    xb = gx0 + pad_outer_bounds(xb_rel, gx1 - gx0 + 1, px)
    yb = gy0 + pad_outer_bounds(yb_rel, gy1 - gy0 + 1, py)
    if len(xb) < 3 or len(yb) < 3:
        return None

    subdiv = _try_subdivide_coarse_grid(rgb_f, xb, yb, cells_per_major)
    if subdiv is not None:
        xb, yb, x_major, y_major = subdiv
    else:
        if len(xb) < 5 or len(yb) < 5:
            return None
        step = cells_per_major if cells_per_major and cells_per_major >= 2 else (10 if len(xb) - 1 >= 40 else 5)
        x_major = [float(xb[i]) for i in range(0, len(xb), step)]
        if x_major[-1] != float(xb[-1]):
            x_major.append(float(xb[-1]))
        y_major = [float(yb[i]) for i in range(0, len(yb), step)]
        if y_major[-1] != float(yb[-1]):
            y_major.append(float(yb[-1]))

    final_bbox = (
        int(round(xb[0])),
        int(round(yb[0])),
        int(round(xb[-1])),
        int(round(yb[-1])),
    )
    return final_bbox, xb, yb, x_major, y_major


# ==================== Tier 3: 无网格像素图与圆珠点阵引擎 ====================

def _estimate_outer_canvas_mask(rgb_f: np.ndarray) -> np.ndarray:
    """从图像四边 2px 采样估计底色（支持单色底或灰白棋盘格底），返回前景布尔掩码。"""
    h, w = rgb_f.shape[:2]
    edges = np.concatenate(
        [
            rgb_f[:2, :, :].reshape(-1, 3),
            rgb_f[-2:, :, :].reshape(-1, 3),
            rgb_f[:, :2, :].reshape(-1, 3),
            rgb_f[:, -2:, :].reshape(-1, 3),
        ],
        axis=0,
    )
    bg1 = np.median(edges, axis=0)
    d1 = np.linalg.norm(rgb_f - bg1[None, None, :], axis=2)

    # 检测边界是否存在第二种棋盘格底色
    edge_d1 = np.linalg.norm(edges - bg1[None, :], axis=1)
    rem_edges = edges[edge_d1 > 16.0]
    if len(rem_edges) >= len(edges) * 0.25:
        bg2 = np.median(rem_edges, axis=0)
        edge_d2 = np.linalg.norm(edges - bg2[None, :], axis=1)
        if float(((edge_d1 <= 16.0) | (edge_d2 <= 16.0)).mean()) >= 0.75:
            d2 = np.linalg.norm(rgb_f - bg2[None, None, :], axis=2)
            return np.minimum(d1, d2) > 18.0
    return d1 > 18.0


def _align_phase_bounds(sig: np.ndarray, start: int, end: int, pitch: float) -> np.ndarray:
    """在 [start, end] 区间内寻找最佳相位使网格边界对齐到边缘/间隙峰。"""
    span = end - start + 1
    cols = max(4, min(320, int(round(span / pitch))))
    p_exact = span / cols
    best_off = 0.0
    best_score = -1.0
    steps = max(4, min(20, int(round(p_exact))))
    for s in range(steps):
        off = (s / steps) * p_exact
        pts = np.round(np.arange(0, cols + 1) * p_exact + off).astype(np.int32)
        pts = pts[(pts >= 0) & (pts < len(sig))]
        if pts.size == 0:
            continue
        score = float(sig[pts].mean())
        if score > best_score:
            best_score = score
            best_off = off
    # 以周期中心为原点微调线性切分
    if best_off > p_exact * 0.5:
        best_off -= p_exact
    b0 = float(start) + best_off
    b1 = float(start) + best_off + cols * p_exact
    # 保证边界不严重越出前景框
    if b0 < start - p_exact * 0.45:
        b0 += p_exact
    if b1 > end + 1 + p_exact * 0.45:
        b1 -= p_exact
    n_cells = max(4, min(320, int(round((b1 - b0) / p_exact))))
    return np.linspace(b0, b1, n_cells + 1)


def _detect_pixel_or_bead_grid(
    rgb_f: np.ndarray,
    alpha: np.ndarray | None,
    manual_cols: int | None,
    manual_rows: int | None,
) -> tuple[tuple[int, int, int, int], np.ndarray, np.ndarray, list[float], list[float]]:
    """无网格纯像素画、放大像素块、原生 1:1 像素图与圆珠点阵图的自适应切分。"""
    h, w = rgb_f.shape[:2]
    fg = (alpha >= 128) if alpha is not None else _estimate_outer_canvas_mask(rgb_f)

    # 去除游离的极小 1~2px 噪点以防止外框扩得过大
    if fg.any():
        num_lbl, labels, stats, _ = cv2.connectedComponentsWithStats(fg.astype(np.uint8), connectivity=8)
        if num_lbl > 2:
            areas = stats[1:, cv2.CC_STAT_AREA]
            max_area = int(areas.max())
            keep = np.zeros(num_lbl, dtype=bool)
            for idx_l in range(1, num_lbl):
                if stats[idx_l, cv2.CC_STAT_AREA] >= max(3, int(max_area * 0.004)):
                    keep[idx_l] = True
            if keep.any():
                fg = keep[labels]

    ys, xs = np.where(fg)
    if xs.size > 0 and ys.size > 0:
        gx0, gx1 = int(xs.min()), int(xs.max())
        gy0, gy1 = int(ys.min()), int(ys.max())
    else:
        gx0, gy0, gx1, gy1 = 0, 0, w - 1, h - 1

    sw, sh = gx1 - gx0 + 1, gy1 - gy0 + 1
    sub_rgb = rgb_f[gy0 : gy1 + 1, gx0 : gx1 + 1]

    if manual_cols and manual_cols > 0 and manual_rows and manual_rows > 0:
        xb = np.linspace(float(gx0), float(gx1 + 1), manual_cols + 1)
        yb = np.linspace(float(gy0), float(gy1 + 1), manual_rows + 1)
        return (gx0, gy0, gx1, gy1), xb, yb, [], []

    gx_grad = np.zeros(sw, dtype=np.float32)
    if sw > 1:
        gx_grad[:-1] = np.abs(np.diff(sub_rgb, axis=1)).max(axis=2).mean(axis=0)
    gy_grad = np.zeros(sh, dtype=np.float32)
    if sh > 1:
        gy_grad[:-1] = np.abs(np.diff(sub_rgb, axis=0)).max(axis=2).mean(axis=1)

    # 原生 1:1 像素画检测：尺寸不大、无放大块周期峰且 1px 阶跃丰富
    if manual_cols is None and manual_rows is None and sw <= 128 and sh <= 128 and sw >= 4 and sh >= 4:
        est_x_2 = _estimate_period_1d(gx_grad, 2, max(4, sw // 3), min_ac=0.25)
        est_y_2 = _estimate_period_1d(gy_grad, 2, max(4, sh // 3), min_ac=0.25)
        dx1_rate = float((np.abs(np.diff(sub_rgb, axis=1)).max(axis=2) > 12.0).mean())
        dy1_rate = float((np.abs(np.diff(sub_rgb, axis=0)).max(axis=2) > 12.0).mean())
        if est_x_2 is None and est_y_2 is None and dx1_rate > 0.04 and dy1_rate > 0.04:
            xb = np.linspace(float(gx0) - 0.5, float(gx1) + 0.5, sw + 1)
            yb = np.linspace(float(gy0) - 0.5, float(gy1) + 0.5, sh + 1)
            return (gx0, gy0, gx1, gy1), xb, yb, [], []

    # 结合前景间隙谷信号（对无网格圆珠图非常有效，可避免圆边双峰导致周期减半）
    sub_fg = fg[gy0 : gy1 + 1, gx0 : gx1 + 1].astype(np.float32)
    col_gap = 1.0 - sub_fg.mean(axis=0)
    row_gap = 1.0 - sub_fg.mean(axis=1)

    def combine_sig(grad: np.ndarray, gap: np.ndarray) -> np.ndarray:
        g_norm = grad / max(float(grad.max()), 1.0)
        # 当间隙谷变化明显时叠加谷信号强化珠心距周期
        if float(gap.max() - gap.min()) > 0.15:
            return g_norm + np.maximum(0.0, gap - float(np.median(gap))) * 2.5
        return g_norm

    sig_x = combine_sig(gx_grad, col_gap)
    sig_y = combine_sig(gy_grad, row_gap)

    est_x = _estimate_period_1d(sig_x, max(3, sw // 260), max(5, sw // 4), min_ac=0.14)
    est_y = _estimate_period_1d(sig_y, max(3, sh // 260), max(5, sh // 4), min_ac=0.14)

    px = est_x[0] if est_x is not None else max(4.0, sw / 64.0)
    py = est_y[0] if est_y is not None else max(4.0, sh / 64.0)
    if est_x is not None and est_y is None:
        py = px
    elif est_y is not None and est_x is None:
        px = py
    elif est_x is not None and est_y is not None and not (0.75 <= px / max(py, 1e-6) <= 1.35):
        if est_x[1] >= est_y[1]:
            py = px
        else:
            px = py

    if manual_cols and manual_cols > 0:
        xb = np.linspace(float(gx0), float(gx1 + 1), manual_cols + 1)
    else:
        xb = _align_phase_bounds(sig_x, gx0, gx1, px)

    if manual_rows and manual_rows > 0:
        yb = np.linspace(float(gy0), float(gy1 + 1), manual_rows + 1)
    else:
        yb = _align_phase_bounds(sig_y, gy0, gy1, py)

    return (gx0, gy0, gx1, gy1), xb, yb, [], []


# ==================== 采样、自适应背景与双向文字检测 ====================

def _sample_cells_medoid(
    rgb_f: np.ndarray,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
) -> np.ndarray:
    """
    在每个格子内部以半径 r∈[0.278, 0.300] 的双环 12 点进行子像素采样，
    取最紧密的 6-NN Medoid 均值。同时完美避开网格线、居中色号文字、圆珠中心空心孔与四角背景。
    """
    ncols = len(x_bounds) - 1
    nrows = len(y_bounds) - 1
    xc = x_bounds[:-1]
    xw = np.diff(x_bounds)
    yc = y_bounds[:-1]
    yw = np.diff(y_bounds)

    # 原生 1:1 或极小像素格（<= 2.2px）：直接中心最近邻采样避免跨像素插值污染边缘
    if float(np.median(xw)) <= 2.2 or float(np.median(yw)) <= 2.2:
        mx = np.broadcast_to((xc + 0.5 * xw)[None, :], (nrows, ncols)).astype(np.float32)
        my = np.broadcast_to((yc + 0.5 * yw)[:, None], (nrows, ncols)).astype(np.float32)
        return cv2.remap(rgb_f, mx, my, cv2.INTER_NEAREST, borderMode=cv2.BORDER_REPLICATE)

    pts_uv = [
        (0.24, 0.24),
        (0.50, 0.20),
        (0.76, 0.24),
        (0.20, 0.50),
        (0.80, 0.50),
        (0.24, 0.76),
        (0.50, 0.80),
        (0.76, 0.76),
        (0.32, 0.28),
        (0.68, 0.28),
        (0.32, 0.72),
        (0.68, 0.72),
    ]
    k_pts = len(pts_uv)

    samples = np.zeros((nrows, ncols, k_pts, 3), dtype=np.float32)
    for k, (u, v) in enumerate(pts_uv):
        mx = np.broadcast_to((xc + u * xw)[None, :], (nrows, ncols)).astype(np.float32)
        my = np.broadcast_to((yc + v * yw)[:, None], (nrows, ncols)).astype(np.float32)
        samples[:, :, k, :] = cv2.remap(
            rgb_f, mx, my, cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE
        )

    diff = samples[:, :, :, None, :] - samples[:, :, None, :, :]
    dist_sq = (diff * diff).sum(axis=-1)
    sorted_d = np.sort(dist_sq, axis=-1)
    best_k = np.argmin(sorted_d[:, :, :, :6].sum(axis=-1), axis=-1)

    r_idx = np.arange(nrows)[:, None]
    c_idx = np.arange(ncols)[None, :]
    best_dists = dist_sq[r_idx, c_idx, best_k, :]
    nn6_idx = np.argpartition(best_dists, 6, axis=-1)[:, :, :6]
    gathered = np.take_along_axis(samples, nn6_idx[:, :, :, None], axis=2)
    return gathered.mean(axis=2)


def _classify_white_like(cell_colors: np.ndarray, white_threshold: int) -> np.ndarray:
    """识别外观接近白色的格子（纯白格或被模糊红线轻微晕染的白格；肤色等浅色色块彩度通常 >= 30）。"""
    c_min = cell_colors.min(axis=2)
    c_max = cell_colors.max(axis=2)
    c_mean = cell_colors.mean(axis=2)
    chroma = c_max - c_min
    return (
        ((c_min >= white_threshold) & (chroma <= 18.0))
        | ((c_mean >= max(white_threshold + 1, 229)) & (chroma <= 26.0) & (c_min >= 215))
    )


def _detect_cell_text(
    rgb_f: np.ndarray,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
    candidate_mask: np.ndarray,
    mode: Literal["dark", "light"] = "dark",
    dip_threshold: float = 32.0,
) -> np.ndarray:
    """
    双向居中色号文字检测：
    - mode='dark'：浅色/白色底上的黑色或深色色号文字（使用 max(R,G,B) 免疫红线）。
    - mode='light'：深色/黑色底上的白色或浅色色号文字（使用 255 - min(R,G,B)）。
    """
    nrows, ncols = candidate_mask.shape
    has_text = np.zeros((nrows, ncols), dtype=bool)
    if not candidate_mask.any():
        return has_text

    val = (rgb_f.max(axis=2) if mode == "dark" else (255.0 - rgb_f.min(axis=2))).astype(np.float32)
    xc = x_bounds[:-1]
    xw = np.diff(x_bounds)
    yc = y_bounds[:-1]
    yw = np.diff(y_bounds)
    med_cw = float(np.median(xw))
    med_ch = float(np.median(yw))

    if med_cw < 12.0 or med_ch < 12.0:
        us = np.linspace(0.18, 0.82, 11, dtype=np.float32)
        vs_top = np.array([0.12, 0.20, 0.27], dtype=np.float32)
        vs_mid = np.array([0.34, 0.42, 0.50, 0.58, 0.66], dtype=np.float32)
        vs_bot = np.array([0.73, 0.80, 0.88], dtype=np.float32)

        def sample_band(vs: np.ndarray) -> np.ndarray:
            out = np.empty((nrows, ncols, len(vs), len(us)), dtype=np.float32)
            for iv, v in enumerate(vs):
                my = np.broadcast_to((yc + v * yw)[:, None], (nrows, ncols)).astype(np.float32)
                for iu, u in enumerate(us):
                    mx = np.broadcast_to((xc + u * xw)[None, :], (nrows, ncols)).astype(np.float32)
                    out[:, :, iv, iu] = cv2.remap(
                        val, mx, my, cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE
                    )
            return out

        top = sample_band(vs_top).max(axis=2)
        mid = sample_band(vs_mid).min(axis=2)
        bot = sample_band(vs_bot).max(axis=2)
        dip = np.minimum(top, bot) - mid
        top2_mean = np.sort(dip, axis=2)[:, :, -2:].mean(axis=2)
        has_text = candidate_mask & (top2_mean > dip_threshold)
    else:
        h_img, w_img = val.shape
        for r, c in np.argwhere(candidate_mask):
            x0, x1 = float(x_bounds[c]), float(x_bounds[c + 1])
            y0, y1 = float(y_bounds[r]), float(y_bounds[r + 1])
            cw, ch = x1 - x0, y1 - y0
            ix0 = max(0, int(np.floor(x0 + cw * 0.16)))
            ix1 = min(w_img, int(np.ceil(x0 + cw * 0.84)))
            t0 = max(0, max(int(np.floor(y0)) + 1, int(np.floor(y0 + ch * 0.08))))
            t1 = min(h_img, int(np.ceil(y0 + ch * 0.28)))
            m0 = max(0, int(np.floor(y0 + ch * 0.30)))
            m1 = min(h_img, int(np.ceil(y0 + ch * 0.70)))
            b0 = max(0, int(np.floor(y0 + ch * 0.72)))
            b1 = min(h_img, min(int(np.ceil(y1)) - 1, int(np.ceil(y0 + ch * 0.92))))
            if ix1 <= ix0 or t1 <= t0 or m1 <= m0 or b1 <= b0:
                continue
            # 中高分辨率采用上下带中位数抵抗噪点，同时保持中带极小值对细笔画的灵敏度
            top = np.median(val[t0:t1, ix0:ix1], axis=0)
            mid = val[m0:m1, ix0:ix1].min(axis=0)
            bot = np.median(val[b0:b1, ix0:ix1], axis=0)
            dip = np.minimum(top, bot) - mid
            score = float(np.partition(dip, -2)[-2:].mean()) if dip.size >= 2 else float(dip[0])
            if score > dip_threshold:
                has_text[r, c] = True

    return has_text


def _detect_dark_text_cells(
    rgb_f: np.ndarray,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
    candidate_mask: np.ndarray,
    dip_threshold: float = 32.0,
) -> np.ndarray:
    """兼容旧调用：在候选浅色格内检测黑色/深色色号文字。"""
    return _detect_cell_text(
        rgb_f, x_bounds, y_bounds, candidate_mask, mode="dark", dip_threshold=dip_threshold
    )


def _detect_background_and_text(
    rgb_f: np.ndarray,
    alpha: np.ndarray | None,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
    cell_colors: np.ndarray,
    opts: ParseOptions,
    has_grid_lines: bool = True,
) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    """
    统一背景识别与居中文字检测，返回:
      (is_bg_like, has_bg_text, white_like_for_cluster)
    支持：Alpha 透明底、灰白棋盘格底、纯白/暖米白底、深黑/暗灰底与任意单色画布底。
    """
    nrows, ncols = cell_colors.shape[:2]
    white_like = _classify_white_like(cell_colors, opts.white_threshold)

    # 1. Alpha 透明通道模式（透明格=空气，不透明白格=实体白豆）
    if alpha is not None:
        h_img, w_img = alpha.shape
        is_bg_like = np.zeros((nrows, ncols), dtype=bool)
        for r in range(nrows):
            y0 = max(0, int(round(y_bounds[r] + (y_bounds[r + 1] - y_bounds[r]) * 0.25)))
            y1 = min(h_img, max(y0 + 1, int(round(y_bounds[r] + (y_bounds[r + 1] - y_bounds[r]) * 0.75))))
            for c in range(ncols):
                x0 = max(0, int(round(x_bounds[c] + (x_bounds[c + 1] - x_bounds[c]) * 0.25)))
                x1 = min(w_img, max(x0 + 1, int(round(x_bounds[c] + (x_bounds[c + 1] - x_bounds[c]) * 0.75))))
                if float(np.median(alpha[y0:y1, x0:x1])) < 128.0:
                    is_bg_like[r, c] = True
        has_bg_text = np.zeros((nrows, ncols), dtype=bool)
        return is_bg_like, has_bg_text, white_like

    # 提取网格最外一圈单元格作为背景采样锚点
    border_mask = np.zeros((nrows, ncols), dtype=bool)
    if nrows >= 3 and ncols >= 3:
        border_mask[0, :] = True
        border_mask[-1, :] = True
        border_mask[:, 0] = True
        border_mask[:, -1] = True
    else:
        border_mask[:, :] = True

    cells_lab = rgb_to_cielab(cell_colors)
    c_chroma = cell_colors.max(axis=2) - cell_colors.min(axis=2)
    c_bright = cell_colors.mean(axis=2)

    # 2. 检测灰白棋盘格背景（按 (r+c)%2 奇偶分组）
    rr, cc = np.indices((nrows, ncols))
    checker_cand = border_mask & (c_chroma <= 14.0) & (c_bright >= 165.0)
    even_m = checker_cand & (((rr + cc) % 2) == 0)
    odd_m = checker_cand & (((rr + cc) % 2) == 1)
    n_border = int(border_mask.sum())
    if (
        int(even_m.sum()) >= 4
        and int(odd_m.sum()) >= 4
        and int(checker_cand.sum()) >= n_border * 0.50
    ):
        even_pts = cell_colors[even_m]
        odd_pts = cell_colors[odd_m]
        if (
            float(even_pts.std(axis=0).max()) <= 10.0
            and float(odd_pts.std(axis=0).max()) <= 10.0
            and abs(float(even_pts.mean()) - float(odd_pts.mean())) >= 12.0
        ):
            e_lab = rgb_to_cielab(np.median(even_pts, axis=0).reshape(1, 1, 3))[0, 0]
            o_lab = rgb_to_cielab(np.median(odd_pts, axis=0).reshape(1, 1, 3))[0, 0]
            de_e = np.linalg.norm(cells_lab - e_lab[None, None, :], axis=2)
            de_o = np.linalg.norm(cells_lab - o_lab[None, None, :], axis=2)
            is_bg_like = (c_chroma <= 18.0) & ((de_e <= 8.0) | (de_o <= 8.0))
            # 为防止网格内部无字实体白格被棋盘格误删，若棋盘格包含纯白格且开启文字检测则检查黑字
            has_bg_text = (
                _detect_cell_text(rgb_f, x_bounds, y_bounds, is_bg_like, mode="dark")
                if opts.detect_white_text
                else np.zeros((nrows, ncols), dtype=bool)
            )
            return is_bg_like, has_bg_text, white_like | is_bg_like

    # 3. 外圈主导单色背景探测（先剔除带反色色号文字的外圈格，防止白边有字豆干扰）
    b_labs = cells_lab[border_mask]
    b_rgbs = cell_colors[border_mask]
    b_coords = np.argwhere(border_mask)

    # 粗聚类找外圈最大簇
    clusters: list[tuple[np.ndarray, list[int]]] = []
    for idx in range(len(b_labs)):
        lab = b_labs[idx]
        placed = False
        for c_lab, idxs in clusters:
            if float(np.linalg.norm(lab - c_lab)) <= 9.0:
                idxs.append(idx)
                placed = True
                break
        if not placed:
            clusters.append((lab, [idx]))

    clusters.sort(key=lambda x: -len(x[1]))
    if clusters:
        main_idxs = clusters[0][1]
        main_rgb = np.median(b_rgbs[main_idxs], axis=0)
        text_mode: Literal["dark", "light"] = "dark" if float(main_rgb.mean()) >= 128.0 else "light"

        main_border_mask = np.zeros((nrows, ncols), dtype=bool)
        for idx in main_idxs:
            r, c = int(b_coords[idx, 0]), int(b_coords[idx, 1])
            main_border_mask[r, c] = True

        # 检查主簇外圈格里是否带着居中色号文字（带文字的是实体豆子，不计入空白画布占比）
        text_on_border = (
            _detect_cell_text(rgb_f, x_bounds, y_bounds, main_border_mask, mode=text_mode)
            if opts.detect_white_text
            else np.zeros((nrows, ncols), dtype=bool)
        )
        clean_border = main_border_mask & (~text_on_border)
        clean_ratio = float(clean_border.sum()) / max(1, n_border)

        if clean_ratio >= 0.28:
            bg_rgb = np.median(cell_colors[clean_border], axis=0)
            bg_lab = rgb_to_cielab(bg_rgb.reshape(1, 1, 3))[0, 0]
            bg_chroma = float(bg_rgb.max() - bg_rgb.min())

            # 区分「空白画布底色」与「无网格像素画的纯色外轮廓前景」：
            # 只有中性低彩度底色，或（有网格线且）与外围画布色一致的底色才视为空白空气
            h_img, w_img = rgb_f.shape[:2]
            outer_edges = np.concatenate(
                [
                    rgb_f[:2, :, :].reshape(-1, 3),
                    rgb_f[-2:, :, :].reshape(-1, 3),
                    rgb_f[:, :2, :].reshape(-1, 3),
                    rgb_f[:, -2:, :].reshape(-1, 3),
                ],
                axis=0,
            )
            outer_lab = rgb_to_cielab(np.median(outer_edges, axis=0).reshape(1, 1, 3))[0, 0]
            matches_outer_canvas = float(np.linalg.norm(bg_lab - outer_lab)) <= 16.0

            if bg_chroma <= 26.0 or (has_grid_lines and matches_outer_canvas):
                dist_bg = np.linalg.norm(cells_lab - bg_lab[None, None, :], axis=2)
                is_near_white_bg = float(bg_rgb.min()) >= (opts.white_threshold - 15) and bg_chroma <= 24.0
                if is_near_white_bg:
                    is_bg_like = ((dist_bg <= 10.5) & (c_chroma <= max(26.0, bg_chroma + 12.0))) | white_like
                else:
                    is_bg_like = dist_bg <= 9.5

                has_bg_text = (
                    _detect_cell_text(rgb_f, x_bounds, y_bounds, is_bg_like, mode=text_mode)
                    if opts.detect_white_text
                    else np.zeros((nrows, ncols), dtype=bool)
                )

                # 浅白底平滑渐变阴影扩展（抵抗截图底部/边缘半透明渐变阴影压暗空白格，同时保护带字灰豆与突变灰豆）
                if is_near_white_bg:
                    is_empty_seed = is_bg_like & (~has_bg_text)
                    shad_cand = (~is_bg_like) & (c_chroma <= 16.0) & (c_bright >= 175.0)
                    if is_empty_seed.any() and shad_cand.any():
                        shad_txt = (
                            _detect_cell_text(rgb_f, x_bounds, y_bounds, shad_cand, mode="dark")
                            if opts.detect_white_text
                            else np.zeros((nrows, ncols), dtype=bool)
                        )
                        expanded_bg = is_empty_seed.copy()
                        q_sh: deque[tuple[int, int]] = deque(
                            zip(*np.nonzero(is_empty_seed))  # type: ignore[arg-type]
                        )
                        while q_sh:
                            sr, sc = q_sh.popleft()
                            ref_b = float(c_bright[sr, sc])
                            for dr, dc in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                                nr, nc = sr + dr, sc + dc
                                if (
                                    0 <= nr < nrows
                                    and 0 <= nc < ncols
                                    and not expanded_bg[nr, nc]
                                    and shad_cand[nr, nc]
                                    and not shad_txt[nr, nc]
                                    and abs(float(c_bright[nr, nc]) - ref_b) <= 18.0
                                ):
                                    expanded_bg[nr, nc] = True
                                    q_sh.append((nr, nc))
                        is_bg_like = is_bg_like | expanded_bg

                return is_bg_like, has_bg_text, (white_like | (is_bg_like & is_near_white_bg))

    # 4. 满铺画布回退：传统浅白背景 + 黑字检测
    has_bg_text = (
        _detect_cell_text(rgb_f, x_bounds, y_bounds, white_like, mode="dark")
        if opts.detect_white_text
        else np.zeros((nrows, ncols), dtype=bool)
    )
    return white_like, has_bg_text, white_like


def _compute_foreground_mask(
    cell_colors: np.ndarray,
    white_bg_mode: Literal["all_white", "outer_only"],
    white_threshold: int,
    clean_isolated_specks: bool,
    is_white_like: np.ndarray | None = None,
    has_white_text: np.ndarray | None = None,
) -> np.ndarray:
    """区分有效色块与空白背景（空气）；带有居中色号文字的底色格子将作为有效方块保留。"""
    if is_white_like is None:
        is_white_like = _classify_white_like(cell_colors, white_threshold)

    is_empty_bg = is_white_like & (~has_white_text) if has_white_text is not None else is_white_like

    if white_bg_mode == "all_white":
        mask = ~is_empty_bg
    else:
        nrows, ncols = is_empty_bg.shape
        visited = np.zeros((nrows, ncols), dtype=bool)
        q: deque[tuple[int, int]] = deque()
        for c in range(ncols):
            if is_empty_bg[0, c]:
                visited[0, c] = True
                q.append((0, c))
            if is_empty_bg[nrows - 1, c] and not visited[nrows - 1, c]:
                visited[nrows - 1, c] = True
                q.append((nrows - 1, c))
        for r in range(nrows):
            if is_empty_bg[r, 0] and not visited[r, 0]:
                visited[r, 0] = True
                q.append((r, 0))
            if is_empty_bg[r, ncols - 1] and not visited[r, ncols - 1]:
                visited[r, ncols - 1] = True
                q.append((r, ncols - 1))

        while q:
            r, c = q.popleft()
            for dr, dc in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                nr, nc = r + dr, c + dc
                if 0 <= nr < nrows and 0 <= nc < ncols and not visited[nr, nc] and is_empty_bg[nr, nc]:
                    visited[nr, nc] = True
                    q.append((nr, nc))
        mask = ~visited

    if clean_isolated_specks and mask.any():
        kernel = np.array([[1, 1, 1], [1, 0, 1], [1, 1, 1]], dtype=np.uint8)
        neighbor_count = cv2.filter2D(mask.astype(np.uint8), -1, kernel, borderType=cv2.BORDER_CONSTANT)
        mask = mask & (neighbor_count > 0)

    return mask


# ==================== 原色聚类与统计 ====================

def _purify_color_subset(
    pts_rgb: np.ndarray,
    merge_delta_e: float,
    min_cluster_cnt: int,
) -> np.ndarray:
    """
    在 CIE L*a*b* 空间对模糊/JPEG 压缩引起的杂色做原色归并聚类，返回对应 uint8 RGB 数组。
    先由大样本分桶建立主色簇，再允许高对比度稀有色号（如仅数颗的腮红/高光）独立成簇而不被吞并。
    """
    if merge_delta_e <= 0.5 or pts_rgb.shape[0] <= 1:
        return np.clip(np.round(pts_rgb), 0, 255).astype(np.uint8)

    nb_lab = rgb_to_cielab(pts_rgb)
    bin_step = max(1.5, merge_delta_e * 0.35)
    q = np.round(nb_lab / bin_step).astype(np.int32)

    bins: dict[tuple[int, int, int], list] = {}
    for idx in range(len(pts_rgb)):
        key = (int(q[idx, 0]), int(q[idx, 1]), int(q[idx, 2]))
        entry = bins.get(key)
        if entry is None:
            bins[key] = [1, pts_rgb[idx].copy(), nb_lab[idx].copy()]
        else:
            entry[0] += 1
            entry[1] += pts_rgb[idx]
            entry[2] += nb_lab[idx]

    sorted_bins = sorted(bins.values(), key=lambda x: -x[0])
    centers_lab: list[np.ndarray] = []
    centers_rgb: list[np.ndarray] = []
    small_bins: list[list] = []

    # 第一轮：主色簇
    for cnt, srgb, slab in sorted_bins:
        if cnt >= min_cluster_cnt or len(centers_lab) == 0:
            mlab = slab / cnt
            if all(float(np.linalg.norm(mlab - c)) > merge_delta_e for c in centers_lab):
                centers_lab.append(mlab)
                centers_rgb.append(srgb / cnt)
        else:
            small_bins.append([cnt, srgb.copy(), slab.copy()])

    # 第二轮：恢复因量化网格边界被拆碎的紧凑小簇，以及极端高对比度稀有孤立色号
    tight_groups: list[list] = []
    for cnt, srgb, slab in small_bins:
        mlab = slab / cnt
        if any(float(np.linalg.norm(mlab - c)) <= merge_delta_e for c in centers_lab):
            continue
        placed = False
        for g in tight_groups:
            if float(np.linalg.norm(mlab - g[2] / g[0])) <= 3.2:
                g[0] += cnt
                g[1] += srgb
                g[2] += slab
                placed = True
                break
        if not placed:
            tight_groups.append([cnt, srgb, slab])

    for cnt, srgb, slab in sorted(tight_groups, key=lambda x: -x[0]):
        if cnt < min_cluster_cnt:
            break
        mlab = slab / cnt
        if all(float(np.linalg.norm(mlab - c)) > merge_delta_e for c in centers_lab):
            centers_lab.append(mlab)
            centers_rgb.append(srgb / cnt)

    if not centers_lab:
        return np.clip(np.round(pts_rgb), 0, 255).astype(np.uint8)

    c_lab_arr = np.asarray(centers_lab, dtype=np.float32)
    dists = np.linalg.norm(nb_lab[:, None, :] - c_lab_arr[None, :, :], axis=2)
    labels = np.argmin(dists, axis=1)

    final_rgb = np.zeros((len(centers_rgb), 3), dtype=np.uint8)
    for k in range(len(centers_rgb)):
        pts = pts_rgb[labels == k]
        if pts.shape[0] > 0:
            final_rgb[k] = np.clip(np.round(np.median(pts, axis=0)), 0, 255).astype(np.uint8)
        else:
            final_rgb[k] = np.clip(np.round(centers_rgb[k]), 0, 255).astype(np.uint8)

    return final_rgb[labels]


def _purify_original_colors(
    cell_colors: np.ndarray,
    mask: np.ndarray,
    merge_delta_e: float,
    white_mask: np.ndarray | None = None,
) -> np.ndarray:
    """
    在标准 CIE L*a*b* 空间对模糊/JPEG 压缩引起的杂色做原色归并聚类，
    保留拼豆原图原本的真实 RGB 色彩（支持 merge_delta_e <= 0 时保留逐格原始颜色）。
    """
    out = np.full(cell_colors.shape, 255, dtype=np.uint8)
    if not mask.any():
        return out

    white_fg = (mask & white_mask) if white_mask is not None else np.zeros_like(mask)
    colored_fg = mask & (~white_fg)

    if colored_fg.any():
        colored_pts = cell_colors[colored_fg]
        min_cnt = max(4, int(len(colored_pts) * 0.0012))
        out[colored_fg] = _purify_color_subset(colored_pts, merge_delta_e, min_cnt)

    if white_fg.any():
        white_pts = cell_colors[white_fg]
        white_de = min(merge_delta_e, 4.0) if merge_delta_e > 0.5 else merge_delta_e
        out[white_fg] = _purify_color_subset(white_pts, white_de, min_cluster_cnt=1)

    return out


def compute_color_stats(grid_rgb: np.ndarray, mask: np.ndarray) -> list[tuple[int, int]]:
    """统计每个精确 RGB 颜色 (0xRRGGBB) 对应的彩色方块数量，按数量降序排列。"""
    if not mask.any():
        return []
    rgbs = grid_rgb[mask]
    ints = (
        (rgbs[:, 0].astype(np.int32) << 16)
        | (rgbs[:, 1].astype(np.int32) << 8)
        | rgbs[:, 2].astype(np.int32)
    )
    vals, cnts = np.unique(ints, return_counts=True)
    pairs = [(int(v), int(c)) for v, c in zip(vals.tolist(), cnts.tolist())]
    pairs.sort(key=lambda x: (-x[1], x[0]))
    return pairs


def _strip_header_rows_cols(
    rgb_f: np.ndarray,
    x_bounds: np.ndarray,
    y_bounds: np.ndarray,
    cell_colors: np.ndarray,
    bbox: tuple[int, int, int, int],
    x_major: list[float],
    y_major: list[float],
) -> tuple[np.ndarray, np.ndarray, np.ndarray, tuple[int, int, int, int], list[float], list[float]]:
    """
    在单元格级别自动检测并剥离四边（1~4 边）坐标数字标尺行/列。
    基于相对内侧亮底反差、底色均一性与居中数字指纹，天然免疫截图暗边与渐变阴影压暗。
    """
    nrows, ncols = cell_colors.shape[:2]
    if nrows < 8 or ncols < 8:
        return x_bounds, y_bounds, cell_colors, bbox, x_major, y_major

    cand = np.zeros((nrows, ncols), dtype=bool)
    cand[0, :] = True
    cand[-1, :] = True
    cand[:, 0] = True
    cand[:, -1] = True
    has_dark = _detect_cell_text(rgb_f, x_bounds, y_bounds, cand, mode="dark", dip_threshold=22.0)

    def check_side(
        line_cells: np.ndarray,
        adj_cells: np.ndarray,
        line_txt: np.ndarray,
    ) -> tuple[bool, bool, float]:
        med_rgb = np.median(line_cells, axis=0)
        chroma = float(med_rgb.max() - med_rgb.min())
        bright = float(med_rgb.mean())
        if chroma > 24.0 or not (90.0 <= bright <= 236.0):
            return False, False, 0.0
        llab = rgb_to_cielab(line_cells)
        med_lab = rgb_to_cielab(med_rgb.reshape(1, 1, 3))[0, 0]
        same_frac = float((np.linalg.norm(llab - med_lab, axis=1) <= 10.0).mean())
        if same_frac < 0.82:
            return False, False, same_frac

        adj_bright = adj_cells.mean(axis=1)
        adj_chroma = adj_cells.max(axis=1) - adj_cells.min(axis=1)
        brighter_mask = (adj_chroma <= 24.0) & (adj_bright >= bright + 10.0)
        if float(brighter_mask.mean()) < 0.30:
            return False, False, same_frac

        adj_bg_rgb = np.percentile(adj_cells[brighter_mask], 75, axis=0)
        adj_bg_lab = rgb_to_cielab(adj_bg_rgb.reshape(1, 1, 3))[0, 0]
        if float(adj_bg_rgb.mean()) - bright < 12.0 or float(np.linalg.norm(adj_bg_lab - med_lab)) < 6.5:
            return False, False, same_frac

        has_text_fp = float(line_txt.mean()) >= 0.45
        return True, has_text_fp, same_frac

    sides = [
        check_side(cell_colors[0, 1:-1], cell_colors[1, 1:-1], has_dark[0, 1:-1]),
        check_side(cell_colors[-1, 1:-1], cell_colors[-2, 1:-1], has_dark[-1, 1:-1]),
        check_side(cell_colors[1:-1, 0], cell_colors[1:-1, 1], has_dark[1:-1, 0]),
        check_side(cell_colors[1:-1, -1], cell_colors[1:-1, -2], has_dark[1:-1, -1]),
    ]
    any_text_hdr = any(ok and txt_fp for ok, txt_fp, _ in sides)
    flags = [
        ok and (txt_fp or (any_text_hdr and same_f >= 0.95))
        for ok, txt_fp, same_f in sides
    ]
    t_ok, b_ok, l_ok, r_ok = flags
    if not any(flags):
        return x_bounds, y_bounds, cell_colors, bbox, x_major, y_major

    r0 = 1 if t_ok else 0
    r1 = nrows - (1 if b_ok else 0)
    c0 = 1 if l_ok else 0
    c1 = ncols - (1 if r_ok else 0)
    if r1 - r0 < 4 or c1 - c0 < 4:
        return x_bounds, y_bounds, cell_colors, bbox, x_major, y_major

    xb_new = x_bounds[c0 : c1 + 1]
    yb_new = y_bounds[r0 : r1 + 1]
    cc_new = cell_colors[r0:r1, c0:c1]
    new_bbox = (
        int(round(xb_new[0])),
        int(round(yb_new[0])),
        int(round(xb_new[-1])),
        int(round(yb_new[-1])),
    )
    xm_new = [m for m in x_major if new_bbox[0] - 1 <= m <= new_bbox[2] + 1]
    ym_new = [m for m in y_major if new_bbox[1] - 1 <= m <= new_bbox[3] + 1]
    return xb_new, yb_new, cc_new, new_bbox, xm_new, ym_new


# ==================== 主解析入口与预览渲染 ====================

def parse_bead_image(
    image_or_path: str | Path | np.ndarray,
    options: ParseOptions | None = None,
) -> BeadPatternResult:
    """解析拼豆图纸图片，返回网格、原色阵列与统计信息。"""
    opts = options or ParseOptions()
    if isinstance(image_or_path, (str, Path)):
        rgb, alpha = load_image_rgba(image_or_path)
    elif image_or_path.ndim == 3 and image_or_path.shape[2] == 4:
        rgb, alpha = _split_alpha_composite(image_or_path)
    else:
        rgb, alpha = image_or_path[:, :, :3].copy(), None

    h, w = rgb.shape[:2]
    rgb_f = rgb.astype(np.float32)

    # 网格检测工作分辨率归一化（长边 > 1600px 时等比缩小至 1600px 做尺度不变网格定位，
    # 下游颜色采样与文字检测仍完整保留在原始高清图上执行）
    work_max_dim = 1600
    if max(h, w) > work_max_dim:
        sc = work_max_dim / float(max(h, w))
        work_w = max(64, int(round(w * sc)))
        work_h = max(64, int(round(h * sc)))
        sx = work_w / float(w)
        sy = work_h / float(h)
        work_rgb = cv2.resize(rgb, (work_w, work_h), interpolation=cv2.INTER_AREA)
        work_rgb_f = work_rgb.astype(np.float32)
        work_alpha = (
            cv2.resize(alpha, (work_w, work_h), interpolation=cv2.INTER_NEAREST)
            if alpha is not None
            else None
        )
    else:
        work_w, work_h = w, h
        sx = sy = 1.0
        work_rgb_f = rgb_f
        work_alpha = alpha

    maps = _compute_line_maps(work_rgb_f)
    red_bbox = _detect_grid_bbox(maps, work_w, work_h)

    bbox: tuple[int, int, int, int] | None = None
    x_major: list[float] = []
    y_major: list[float] = []
    x_bounds: np.ndarray | None = None
    y_bounds: np.ndarray | None = None
    method = "red_grid"

    # Tier 1: 红线大格识别（同时支持均匀 5x5/10x10、防盗拉伸与不规则分板间距）
    if red_bbox is not None and opts.manual_cols is None and opts.manual_rows is None:
        vr_map, hr_map = _compute_symmetric_ridge_maps(work_rgb_f)
        fine_pitch = _estimate_light_fine_pitch(work_rgb_f, red_bbox, vr_map, hr_map)

        used_irregular = False
        if fine_pitch is not None:
            fine_px, fine_py = fine_pitch
            clean_bbox = _trim_border_header_strips(work_rgb_f, red_bbox, fine_px, fine_py)
            cx0, cy0, cx1, cy1 = clean_bbox
            sub_nw_c = maps["near_white"][cy0 : cy1 + 1, cx0 : cx1 + 1]
            col_r_p = np.where(
                sub_nw_c,
                np.maximum(0.0, maps["pvx"][cy0 : cy1 + 1, cx0 : cx1 + 1]),
                np.maximum(0.0, maps["pvx"][cy0 : cy1 + 1, cx0 : cx1 + 1]) * 0.25,
            ).mean(axis=0)
            row_r_p = np.where(
                sub_nw_c,
                np.maximum(0.0, maps["phy"][cy0 : cy1 + 1, cx0 : cx1 + 1]),
                np.maximum(0.0, maps["phy"][cy0 : cy1 + 1, cx0 : cx1 + 1]) * 0.25,
            ).mean(axis=1)
            cand_xm, cand_xb = _subdivide_irregular_anchors(col_r_p, cx0, cx1 - cx0 + 1, fine_px)
            cand_ym, cand_yb = _subdivide_irregular_anchors(row_r_p, cy0, cy1 - cy0 + 1, fine_py)

            # 验证确实存在多格跨度的真红线大格（排除把 10x10 红线自己误当 1x1 细线的情况）
            dx_m = np.diff(cand_xm) if len(cand_xm) >= 2 else np.array([])
            dy_m = np.diff(cand_ym) if len(cand_ym) >= 2 else np.array([])
            has_real_major_span = (
                len(cand_xm) >= 4
                and len(cand_ym) >= 4
                and float(np.median(dx_m)) >= fine_px * 2.2
                and float(np.median(dy_m)) >= fine_py * 2.2
            )
            is_irregular = (
                (len(dx_m) >= 3 and float(dx_m.min()) / max(float(dx_m.max()), 1.0) < 0.72)
                or (len(dy_m) >= 3 and float(dy_m.min()) / max(float(dy_m.max()), 1.0) < 0.72)
                or clean_bbox != red_bbox
            )
            if has_real_major_span and (opts.cells_per_major is None or is_irregular):
                med_cw = float(np.median(np.diff(cand_xb))) if len(cand_xb) > 1 else 0.0
                med_ch = float(np.median(np.diff(cand_yb))) if len(cand_yb) > 1 else 0.0
                if med_cw >= 3.2 and med_ch >= 3.2 and 0.70 <= med_cw / med_ch <= 1.43:
                    x_major, x_bounds = cand_xm, cand_xb
                    y_major, y_bounds = cand_ym, cand_yb
                    bbox = clean_bbox
                    method = "red_grid"
                    used_irregular = True

        if not used_irregular:
            gx0, gy0, gx1, gy1 = red_bbox
            sub_nw = maps["near_white"][gy0 : gy1 + 1, gx0 : gx1 + 1]
            sub_vx = maps["vx"][gy0 : gy1 + 1, gx0 : gx1 + 1]
            sub_hy = maps["hy"][gy0 : gy1 + 1, gx0 : gx1 + 1]
            sub_vd = maps["v_dark"][gy0 : gy1 + 1, gx0 : gx1 + 1]
            sub_hd = maps["h_dark"][gy0 : gy1 + 1, gx0 : gx1 + 1]

            col_red = np.where(sub_nw, np.maximum(0.0, sub_vx), np.maximum(0.0, sub_vx) * 0.4).mean(axis=0)
            row_red = np.where(sub_nw, np.maximum(0.0, sub_hy), np.maximum(0.0, sub_hy) * 0.4).mean(axis=1)
            col_dark = (sub_nw & (sub_vd > 8)).mean(axis=0)
            row_dark = (sub_nw & (sub_hd > 8)).mean(axis=1)

            maj_x = _extract_major_chain(col_red, col_dark, gx0, gx1)
            maj_y = _extract_major_chain(row_red, row_dark, gy0, gy1)

            # 若图内红色方块干扰导致大格链步长偏小（如误锁 1x1 细线），改用中性浅底纯红信号重提
            def _is_too_dense(maj: list[float] | None) -> bool:
                return maj is None or (len(maj) >= 2 and float(np.median(np.diff(maj))) < 26.0)

            if _is_too_dense(maj_x) or _is_too_dense(maj_y):
                sub_nl_v = maps["nl_v"][gy0 : gy1 + 1, gx0 : gx1 + 1]
                sub_nl_h = maps["nl_h"][gy0 : gy1 + 1, gx0 : gx1 + 1]
                sub_pvx = maps["pvx"][gy0 : gy1 + 1, gx0 : gx1 + 1]
                sub_phy = maps["phy"][gy0 : gy1 + 1, gx0 : gx1 + 1]
                p_col_red = np.where(sub_nl_v, np.maximum(0.0, sub_pvx), 0.0).mean(axis=0)
                p_row_red = np.where(sub_nl_h, np.maximum(0.0, sub_phy), 0.0).mean(axis=1)
                maj_x_p = _extract_major_chain(p_col_red, col_dark, gx0, gx1)
                maj_y_p = _extract_major_chain(p_row_red, row_dark, gy0, gy1)
                if maj_x_p is not None and not _is_too_dense(maj_x_p):
                    maj_x = maj_x_p
                if maj_y_p is not None and not _is_too_dense(maj_y_p):
                    maj_y = maj_y_p

            if maj_x is not None and maj_y is not None:
                cpm = opts.cells_per_major
                if cpm is None or cpm <= 0:
                    cpm = _infer_cells_per_major(vr_map, hr_map, red_bbox, maj_x, maj_y)
                cand_xm, cand_xb = _subdivide_major_chain(maj_x, col_dark, gx0, cpm)
                cand_ym, cand_yb = _subdivide_major_chain(maj_y, row_dark, gy0, cpm)
                med_cw = float(np.median(np.diff(cand_xb))) if len(cand_xb) > 1 else 0.0
                med_ch = float(np.median(np.diff(cand_yb))) if len(cand_yb) > 1 else 0.0
                if med_cw >= 3.2 and med_ch >= 3.2 and 0.55 <= med_cw / med_ch <= 1.82:
                    x_major, x_bounds = cand_xm, cand_xb
                    y_major, y_bounds = cand_ym, cand_yb
                    bbox = red_bbox
                    method = "red_grid"

    # Tier 2: 通用对称细线脊周期网格识别
    uni_bbox: tuple[int, int, int, int] | None = None
    if x_bounds is None or y_bounds is None:
        uni_res = _detect_uniform_grid(work_rgb_f, opts.cells_per_major)
        if uni_res is not None:
            uni_bbox, u_xb, u_yb, u_xm, u_ym = uni_res
            if opts.manual_cols is None and opts.manual_rows is None:
                bbox, x_bounds, y_bounds, x_major, y_major = uni_bbox, u_xb, u_yb, u_xm, u_ym
                method = "uniform_grid"

    # 手动网格或 Tier 3: 无网格像素图/圆珠点阵引擎
    if x_bounds is None or y_bounds is None:
        anchor_bbox = red_bbox or uni_bbox
        if anchor_bbox is not None and (opts.manual_cols or opts.manual_rows):
            gx0, gy0, gx1, gy1 = anchor_bbox
            cols = opts.manual_cols or max(4, int(round((gx1 - gx0) / 6.0)))
            rows = opts.manual_rows or max(4, int(round((gy1 - gy0) / 6.0)))
            x_bounds = np.linspace(float(gx0), float(gx1), cols + 1)
            y_bounds = np.linspace(float(gy0), float(gy1), rows + 1)
            bbox = anchor_bbox
            method = "manual_in_bbox"
        else:
            bbox, x_bounds, y_bounds, x_major, y_major = _detect_pixel_or_bead_grid(
                work_rgb_f, work_alpha, opts.manual_cols, opts.manual_rows
            )
            method = (
                "pixel_grid"
                if (opts.manual_cols is None and opts.manual_rows is None)
                else "manual_uniform"
            )

    assert bbox is not None and x_bounds is not None and y_bounds is not None

    # 将工作图尺度下检出的网格坐标映射回原图坐标系
    if sx != 1.0 or sy != 1.0:
        inv_x = 1.0 / sx
        inv_y = 1.0 / sy
        x_bounds = x_bounds * inv_x
        y_bounds = y_bounds * inv_y
        x_major = [m * inv_x for m in x_major]
        y_major = [m * inv_y for m in y_major]
        bbox = (
            max(0, min(w - 1, int(round(bbox[0] * inv_x)))),
            max(0, min(h - 1, int(round(bbox[1] * inv_y)))),
            max(0, min(w - 1, int(round(bbox[2] * inv_x)))),
            max(0, min(h - 1, int(round(bbox[3] * inv_y)))),
        )

    cell_colors = _sample_cells_medoid(rgb_f, x_bounds, y_bounds)
    if method in ("red_grid", "uniform_grid") and opts.manual_cols is None and opts.manual_rows is None:
        x_bounds, y_bounds, cell_colors, bbox, x_major, y_major = _strip_header_rows_cols(
            rgb_f, x_bounds, y_bounds, cell_colors, bbox, x_major, y_major
        )

    is_bg_like, has_bg_text, white_for_cluster = _detect_background_and_text(
        rgb_f,
        alpha,
        x_bounds,
        y_bounds,
        cell_colors,
        opts,
        has_grid_lines=(method in ("red_grid", "uniform_grid", "manual_in_bbox")),
    )
    mask = _compute_foreground_mask(
        cell_colors,
        white_bg_mode=opts.white_bg_mode,
        white_threshold=opts.white_threshold,
        clean_isolated_specks=opts.clean_isolated_specks,
        is_white_like=is_bg_like,
        has_white_text=has_bg_text,
    )
    grid_rgb = _purify_original_colors(
        cell_colors, mask, opts.merge_delta_e, white_mask=white_for_cluster
    )
    stats = compute_color_stats(grid_rgb, mask)

    method_label = {
        "red_grid": "红线大格自动识别",
        "uniform_grid": "通用网格线自动识别",
        "pixel_grid": "无网格像素/圆珠自动识别",
        "manual_in_bbox": "手动网格尺寸(自动框选)",
        "manual_uniform": "手动网格尺寸",
    }.get(method, method)

    note = (
        f"{method_label}: {grid_rgb.shape[1]} × {grid_rgb.shape[0]} 格 | "
        f"共 {len(stats)} 种原色 | {int(mask.sum()):,} 个彩色方块"
    )
    return BeadPatternResult(
        source_rgb=rgb,
        grid_rgb=grid_rgb,
        mask=mask,
        bbox=bbox,
        x_major=x_major,
        y_major=y_major,
        x_bounds=x_bounds,
        y_bounds=y_bounds,
        color_stats=stats,
        method=method,
        note=note,
    )


def render_grid_overlay(result: BeadPatternResult) -> np.ndarray:
    """在原图上绘制识别到的网格框与大格参考线，方便玩家核对对齐情况。"""
    vis = result.source_rgb.copy()
    gx0, gy0, gx1, gy1 = result.bbox
    cv2.rectangle(vis, (gx0, gy0), (gx1, gy1), (0, 220, 255), 2)
    for xm in result.x_major:
        ix = int(round(xm))
        cv2.line(vis, (ix, gy0), (ix, gy1), (0, 255, 120), 1)
    for ym in result.y_major:
        iy = int(round(ym))
        cv2.line(vis, (gx0, iy), (gx1, iy), (0, 255, 120), 1)
    return vis


def render_pixel_preview(result: BeadPatternResult, bg_rgb: tuple[int, int, int] = (24, 26, 36)) -> np.ndarray:
    """渲染彩色方块原色像素化预览图（含浅色棋盘背景以区分白色方块与空气）。"""
    rows, cols = result.rows, result.cols
    out = np.empty((rows, cols, 3), dtype=np.uint8)
    rr, cc = np.indices((rows, cols))
    checker = ((rr // 2 + cc // 2) % 2) == 0
    bg_a = np.array(bg_rgb, dtype=np.uint8)
    bg_b = np.clip(bg_a.astype(np.int16) + 12, 0, 255).astype(np.uint8)
    out[checker] = bg_a
    out[~checker] = bg_b
    out[result.mask] = result.grid_rgb[result.mask]
    return out

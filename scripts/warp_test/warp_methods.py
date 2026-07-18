"""
Five warp strategies for piecewise document rectification.

Method 0: Current approach — independent per-cell homography, hard tile assembly.
           Baseline to show the seam problem.
Method 1: Dense bilinear mesh remap — C0 at seams, no artifacts, single remap pass.
Method 2: Overlap + alpha feathering — cells extend blend_px into neighbors, weighted blend.
           Hides kink via cross-fade; slight blur in blend zone.
Method 3: Bicubic (RectBivariateSpline) — smooth spline over control grid, C2 where
           enough control points exist.
Method 4: Thin-plate spline (RBFInterpolator) — globally smooth, minimises bending energy,
           works with any number of scattered control points.

Common interface
----------------
All warp functions accept:
    src        : np.ndarray (H, W, C) uint8 — the source ("photographed") image
    src_grid   : np.ndarray (cols+1, rows+1, 2) float — source pixel coords at each grid node
                 src_grid[c, r] = [sx, sy]
    col_widths : np.ndarray (cols,)  float — output pixel width of each column
    row_heights: np.ndarray (rows,)  float — output pixel height of each row

Returns np.ndarray (out_h, out_w, C) uint8.
"""

import cv2
import numpy as np
from scipy.interpolate import RectBivariateSpline, RBFInterpolator


# ---------------------------------------------------------------------------
# Shared helpers
# ---------------------------------------------------------------------------

def _cell_edges(col_widths, row_heights):
    col_edges = np.concatenate([[0.0], np.cumsum(col_widths)])
    row_edges = np.concatenate([[0.0], np.cumsum(row_heights)])
    return col_edges, row_edges


def _out_size(col_widths, row_heights):
    return int(round(col_widths.sum())), int(round(row_heights.sum()))


# ---------------------------------------------------------------------------
# Method 0: current (independent homographies, hard tile assembly)
# ---------------------------------------------------------------------------

def warp_v0_current(src, src_grid, col_widths, row_heights):
    """
    Exact equivalent of the Java applyPerspectiveCorrectionWithPolygon loop.
    Each cell gets its own getPerspectiveTransform; tiles are placed side-by-side.
    The seam artifacts arise because the LOCAL transform (angle/scale of text)
    changes abruptly at each cell boundary.
    """
    cols = len(col_widths)
    rows = len(row_heights)
    out_w, out_h = _out_size(col_widths, row_heights)
    col_edges, row_edges = _cell_edges(col_widths, row_heights)

    output = np.full((out_h, out_w, src.shape[2]), 255, dtype=np.uint8)

    for r in range(rows):
        y0 = int(round(row_edges[r]))
        y1 = int(round(row_edges[r + 1]))
        cell_h = y1 - y0
        for c in range(cols):
            x0 = int(round(col_edges[c]))
            x1 = int(round(col_edges[c + 1]))
            cell_w = x1 - x0

            src_pts = np.float32([
                src_grid[c,     r],
                src_grid[c + 1, r],
                src_grid[c + 1, r + 1],
                src_grid[c,     r + 1],
            ])
            dst_pts = np.float32([
                [0, 0], [cell_w, 0], [cell_w, cell_h], [0, cell_h]
            ])
            H = cv2.getPerspectiveTransform(src_pts, dst_pts)
            warped = cv2.warpPerspective(src, H, (cell_w, cell_h),
                                         borderMode=cv2.BORDER_REPLICATE)
            output[y0:y1, x0:x1] = warped

    return output


# ---------------------------------------------------------------------------
# Method 1: Dense bilinear mesh remap (C0 at seams)
# ---------------------------------------------------------------------------

def warp_v1_mesh_remap(src, src_grid, col_widths, row_heights):
    """
    Build a per-pixel (map_x, map_y) table by bilinear interpolation within
    each cell's source quad, then call cv2.remap once.

    C0 continuity at seams: both sides of a seam sample from the SAME source
    edge, so there is no pixel discontinuity. The local transform still changes
    at seams (C1 discontinuous), which may show as subtle kinks in diagonal
    lines but not as hard cuts.

    Complexity: O(out_h * out_w) — fast, single pass.
    """
    cols = len(col_widths)
    rows = len(row_heights)
    out_w, out_h = _out_size(col_widths, row_heights)
    col_edges, row_edges = _cell_edges(col_widths, row_heights)

    map_x = np.empty((out_h, out_w), dtype=np.float32)
    map_y = np.empty((out_h, out_w), dtype=np.float32)

    for r in range(rows):
        y0 = row_edges[r]
        y1 = row_edges[r + 1]
        iy0 = int(round(y0))
        iy1 = int(round(y1))
        oy = np.arange(iy0, iy1)
        v = (oy - y0) / (y1 - y0)          # shape (cellH,)

        for c in range(cols):
            x0 = col_edges[c]
            x1 = col_edges[c + 1]
            ix0 = int(round(x0))
            ix1 = int(round(x1))
            ox = np.arange(ix0, ix1)
            u = (ox - x0) / (x1 - x0)      # shape (cellW,)

            tl = src_grid[c,     r]         # [sx, sy]
            tr = src_grid[c + 1, r]
            br = src_grid[c + 1, r + 1]
            bl = src_grid[c,     r + 1]

            U, V = np.meshgrid(u, v)        # (cellH, cellW)

            # Bilinear interpolation: output → source
            sx = ((1 - U) * (1 - V) * tl[0]
                  + U     * (1 - V) * tr[0]
                  + U     * V       * br[0]
                  + (1 - U) * V     * bl[0])
            sy = ((1 - U) * (1 - V) * tl[1]
                  + U     * (1 - V) * tr[1]
                  + U     * V       * br[1]
                  + (1 - U) * V     * bl[1])

            map_x[iy0:iy1, ix0:ix1] = sx.astype(np.float32)
            map_y[iy0:iy1, ix0:ix1] = sy.astype(np.float32)

    return cv2.remap(src, map_x, map_y, cv2.INTER_LINEAR,
                     borderMode=cv2.BORDER_REPLICATE)


# ---------------------------------------------------------------------------
# Method 2: Overlap + alpha feathering
# ---------------------------------------------------------------------------

def warp_v2_overlap_blend(src, src_grid, col_widths, row_heights, blend_px=20):
    """
    Each cell is warped with a blend_px extension into its neighbors' output
    territory (the same homography is applied to a larger output region, so it
    naturally samples from beyond the cell boundary in source space).

    In the extended strips, a linear alpha ramp fades the cell contribution
    to zero. Adjacent cells' contributions in the overlap zone are normalised
    so their weights sum to 1, producing a smooth cross-fade.

    The cross-fade spans 2*blend_px pixels. There is slight blur in the blend
    zone because each side samples source pixels from the OTHER cell's source
    region (via its own homography extrapolated beyond its boundary).
    """
    cols = len(col_widths)
    rows = len(row_heights)
    out_w, out_h = _out_size(col_widths, row_heights)
    col_edges, row_edges = _cell_edges(col_widths, row_heights)

    C = src.shape[2]
    canvas = np.zeros((out_h, out_w, C), dtype=np.float64)
    weight_map = np.zeros((out_h, out_w), dtype=np.float64)

    for r in range(rows):
        y0 = int(round(row_edges[r]))
        y1 = int(round(row_edges[r + 1]))
        cell_h = y1 - y0

        for c in range(cols):
            x0 = int(round(col_edges[c]))
            x1 = int(round(col_edges[c + 1]))
            cell_w = x1 - x0

            # Extension amounts for interior seams only
            lx = blend_px if c > 0       else 0
            rx = blend_px if c < cols - 1 else 0
            ty = blend_px if r > 0       else 0
            by = blend_px if r < rows - 1 else 0

            warp_w = cell_w + lx + rx
            warp_h = cell_h + ty + by

            # Shift dst_pts so the cell's natural region lands at [lx..lx+cell_w, ty..ty+cell_h]
            src_pts = np.float32([
                src_grid[c,     r],
                src_grid[c + 1, r],
                src_grid[c + 1, r + 1],
                src_grid[c,     r + 1],
            ])
            dst_pts = np.float32([
                [lx,         ty        ],
                [lx + cell_w, ty       ],
                [lx + cell_w, ty + cell_h],
                [lx,         ty + cell_h],
            ])
            H = cv2.getPerspectiveTransform(src_pts, dst_pts)
            warped = cv2.warpPerspective(src, H, (warp_w, warp_h),
                                         borderMode=cv2.BORDER_REPLICATE).astype(np.float64)

            # Weight mask: 1.0 in the cell core, ramps to 0 in extensions
            w = np.ones((warp_h, warp_w), dtype=np.float64)
            if lx: w[:, :lx]         *= np.linspace(0.0, 1.0, lx)
            if rx: w[:, warp_w - rx:] *= np.linspace(1.0, 0.0, rx)
            if ty: w[:ty, :]         *= np.linspace(0.0, 1.0, ty)[:, None]
            if by: w[warp_h - by:, :] *= np.linspace(1.0, 0.0, by)[:, None]

            # Canvas origin for this extended cell
            cx0 = x0 - lx
            cy0 = y0 - ty

            # Clamp to canvas bounds
            py0 = max(cy0, 0);          py1 = min(cy0 + warp_h, out_h)
            px0 = max(cx0, 0);          px1 = min(cx0 + warp_w, out_w)
            wy0 = py0 - cy0;            wy1 = wy0 + (py1 - py0)
            wx0 = px0 - cx0;            wx1 = wx0 + (px1 - px0)

            canvas[py0:py1, px0:px1]     += warped[wy0:wy1, wx0:wx1] * w[wy0:wy1, wx0:wx1, None]
            weight_map[py0:py1, px0:px1] += w[wy0:wy1, wx0:wx1]

    safe_w = np.maximum(weight_map, 1e-9)
    result = (canvas / safe_w[:, :, None]).clip(0, 255).astype(np.uint8)
    return result


# ---------------------------------------------------------------------------
# Method 3: Bicubic spline over the control-point grid
# ---------------------------------------------------------------------------

def warp_v3_bicubic(src, src_grid, col_widths, row_heights):
    """
    Fit a separable bicubic (or highest available order) spline through the
    (cols+1) x (rows+1) control points using scipy.RectBivariateSpline.
    Evaluate at every output pixel to build remap tables, then call remap.

    Degree used: kx = min(3, cols), ky = min(3, rows).
    True cubic (k=3) requires ≥4 points in that dimension.  With only 2 or 3
    points the spline degrades to quadratic or linear — still C1/C0 — which is
    noted in the printed summary.  Adding more inner edges gives full bicubic.

    Globally smooth: no seam artifacts of any kind.
    """
    cols = len(col_widths)
    rows = len(row_heights)
    out_w, out_h = _out_size(col_widths, row_heights)
    col_edges, row_edges = _cell_edges(col_widths, row_heights)

    # RectBivariateSpline(x, y, z):
    #   x = strictly increasing row-edge values   (output y-coords)
    #   y = strictly increasing col-edge values   (output x-coords)
    #   z[i, j] = value at (x[i], y[j])  → shape (rows+1, cols+1)
    #
    # src_grid[c, r, 0/1] → transpose to [r, c] for z.
    src_grid_sx = src_grid[:, :, 0].T   # (rows+1, cols+1): source x
    src_grid_sy = src_grid[:, :, 1].T   # (rows+1, cols+1): source y

    kx = min(3, rows)    # degree along output-y (row) axis
    ky = min(3, cols)    # degree along output-x (col) axis

    spline_sx = RectBivariateSpline(row_edges, col_edges, src_grid_sx, kx=kx, ky=ky)
    spline_sy = RectBivariateSpline(row_edges, col_edges, src_grid_sy, kx=kx, ky=ky)

    oy_vals = np.arange(out_h, dtype=np.float64)
    ox_vals = np.arange(out_w, dtype=np.float64)

    # spline(oy, ox) → shape (out_h, out_w): source coordinate for each output pixel
    map_x = spline_sx(oy_vals, ox_vals).astype(np.float32)
    map_y = spline_sy(oy_vals, ox_vals).astype(np.float32)

    print(f"  [v3] spline degree: kx={kx} (row/y), ky={ky} (col/x)"
          f"  — {'bicubic' if kx==3 and ky==3 else 'reduced order (need ≥4 pts per axis for cubic)'}")

    return cv2.remap(src, map_x, map_y, cv2.INTER_LINEAR,
                     borderMode=cv2.BORDER_REPLICATE)


# ---------------------------------------------------------------------------
# Method 4: Thin-plate spline (RBFInterpolator)
# ---------------------------------------------------------------------------

def warp_v4_tps(src, src_grid, col_widths, row_heights, coarse_step=4):
    """
    Fit a 2-D thin-plate spline through all control-point pairs:
        (dst_y, dst_x)  →  (src_x, src_y)
    using scipy.RBFInterpolator with kernel='thin_plate_spline'.

    TPS minimises the bending energy integral, giving a globally C2-smooth
    mapping that passes exactly through every control point.  No grid structure
    is assumed, so it degrades gracefully with any number of points.

    Performance: evaluating at every pixel is O(n_pixels × n_ctrl_pts).
    coarse_step evaluates on a 1/coarse_step subgrid and upsamples with
    cv2.resize (bilinear), which is accurate enough for the remap maps and
    much faster for large images.
    """
    cols = len(col_widths)
    rows = len(row_heights)
    out_w, out_h = _out_size(col_widths, row_heights)
    col_edges, row_edges = _cell_edges(col_widths, row_heights)

    # Control points: output grid nodes → source coordinates
    dst_pts = []
    src_sx = []
    src_sy = []
    for r in range(rows + 1):
        for c in range(cols + 1):
            dst_pts.append([row_edges[r], col_edges[c]])   # (y, x) ordering
            src_sx.append(src_grid[c, r, 0])
            src_sy.append(src_grid[c, r, 1])

    dst_pts = np.array(dst_pts, dtype=np.float64)
    src_sx  = np.array(src_sx,  dtype=np.float64)
    src_sy  = np.array(src_sy,  dtype=np.float64)

    rbf_sx = RBFInterpolator(dst_pts, src_sx, kernel='thin_plate_spline')
    rbf_sy = RBFInterpolator(dst_pts, src_sy, kernel='thin_plate_spline')

    # Evaluate on a coarse grid then resize to full resolution
    c_h = max(1, out_h // coarse_step) + 1
    c_w = max(1, out_w // coarse_step) + 1
    oy_coarse = np.linspace(0, out_h - 1, c_h)
    ox_coarse = np.linspace(0, out_w - 1, c_w)
    OY, OX = np.meshgrid(oy_coarse, ox_coarse, indexing='ij')
    query = np.column_stack([OY.ravel(), OX.ravel()])

    map_x_coarse = rbf_sx(query).reshape(c_h, c_w).astype(np.float32)
    map_y_coarse = rbf_sy(query).reshape(c_h, c_w).astype(np.float32)

    map_x = cv2.resize(map_x_coarse, (out_w, out_h), interpolation=cv2.INTER_LINEAR)
    map_y = cv2.resize(map_y_coarse, (out_w, out_h), interpolation=cv2.INTER_LINEAR)

    return cv2.remap(src, map_x, map_y, cv2.INTER_LINEAR,
                     borderMode=cv2.BORDER_REPLICATE)

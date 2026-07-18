"""
Warp method comparison test runner.

Creates two synthetic "photographed document" test scenarios, runs all 5 warp
methods (0=current baseline, 1-4=candidates), and saves:
  out/<scenario>/source_annotated.png   — source with grid overlay
  out/<scenario>/v0_current.png
  out/<scenario>/v1_mesh_remap.png
  out/<scenario>/v2_overlap_blend.png
  out/<scenario>/v3_bicubic.png
  out/<scenario>/v4_tps.png
  out/<scenario>/seam_zoom.png          — 200-px strip around each seam, all methods
  out/<scenario>/comparison_grid.png    — full composite

Run with:
    nix-shell -p python3 python3Packages.opencv4 python3Packages.numpy python3Packages.scipy \\
              --run "python3 run_comparison.py"
"""

import os
import time
import numpy as np
import cv2

from warp_methods import (
    warp_v0_current,
    warp_v1_mesh_remap,
    warp_v2_overlap_blend,
    warp_v3_bicubic,
    warp_v4_tps,
)

# ---------------------------------------------------------------------------
# Test image generation
# ---------------------------------------------------------------------------

def _grid_pt(src_grid, u, v):
    """
    Bilinear interpolation over the control grid.

    u, v ∈ [0, 1]: normalised document coordinates (u=col, v=row).
    Returns (sx, sy) in source-image pixel space.
    """
    cols = src_grid.shape[0] - 1
    rows = src_grid.shape[1] - 1
    c = min(int(u * cols), cols - 1)
    r = min(int(v * rows), rows - 1)
    lu = u * cols - c
    lv = v * rows - r
    tl = src_grid[c,     r]
    tr = src_grid[c + 1, r]
    br = src_grid[c + 1, r + 1]
    bl = src_grid[c,     r + 1]
    sx = (1-lu)*(1-lv)*tl[0] + lu*(1-lv)*tr[0] + lu*lv*br[0] + (1-lu)*lv*bl[0]
    sy = (1-lu)*(1-lv)*tl[1] + lu*(1-lv)*tr[1] + lu*lv*br[1] + (1-lu)*lv*bl[1]
    return sx, sy


def create_source_image(src_grid, canvas_w, canvas_h,
                         n_hlines=25, n_vlines=12):
    """
    Draw a synthetic "photographed ruled page" by tracing document grid lines
    through the source control grid.  After a perfect warp, all lines should
    become straight horizontal/vertical.
    """
    canvas = np.full((canvas_h, canvas_w, 3), 245, dtype=np.uint8)

    # Horizontal lines (simulating text lines)
    for i in range(n_hlines + 1):
        v = i / n_hlines
        pts = []
        for j in range(200):
            u = j / 199
            x, y = _grid_pt(src_grid, u, v)
            pts.append([int(round(x)), int(round(y))])
        pts = np.array(pts, dtype=np.int32).reshape(-1, 1, 2)
        cv2.polylines(canvas, [pts], False, (20, 20, 20), 1, cv2.LINE_AA)

    # Lighter vertical lines (column guides)
    for i in range(n_vlines + 1):
        u = i / n_vlines
        pts = []
        for j in range(100):
            v = j / 99
            x, y = _grid_pt(src_grid, u, v)
            pts.append([int(round(x)), int(round(y))])
        pts = np.array(pts, dtype=np.int32).reshape(-1, 1, 2)
        cv2.polylines(canvas, [pts], False, (180, 180, 180), 1, cv2.LINE_AA)

    # Diagonal accent lines (make kinks painfully obvious)
    for i in range(8):
        t = i / 7
        pts = []
        for j in range(200):
            u = j / 199
            v = t + (u - 0.5) * 0.3    # diagonal across the page
            v = max(0.0, min(1.0, v))
            x, y = _grid_pt(src_grid, u, v)
            pts.append([int(round(x)), int(round(y))])
        pts = np.array(pts, dtype=np.int32).reshape(-1, 1, 2)
        cv2.polylines(canvas, [pts], False, (80, 120, 200), 1, cv2.LINE_AA)

    return canvas


def annotate_source(src_img, src_grid, col_widths, row_heights):
    """Draw control point grid + corner labels on a copy of the source image."""
    img = src_img.copy()
    cols = src_grid.shape[0] - 1
    rows = src_grid.shape[1] - 1

    # Grid edges
    for r in range(rows + 1):
        for c in range(cols):
            p1 = tuple(src_grid[c, r].astype(int))
            p2 = tuple(src_grid[c + 1, r].astype(int))
            cv2.line(img, p1, p2, (0, 200, 0), 1, cv2.LINE_AA)
    for c in range(cols + 1):
        for r in range(rows):
            p1 = tuple(src_grid[c, r].astype(int))
            p2 = tuple(src_grid[c, r + 1].astype(int))
            cv2.line(img, p1, p2, (0, 200, 0), 1, cv2.LINE_AA)

    # Control point dots + labels
    for r in range(rows + 1):
        for c in range(cols + 1):
            pt = src_grid[c, r].astype(int)
            cv2.circle(img, tuple(pt), 6, (0, 0, 220), -1)
            label = f"({c},{r})"
            cv2.putText(img, label, (pt[0] + 8, pt[1] - 6),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.4, (0, 0, 180), 1, cv2.LINE_AA)

    # Expected output size
    out_w = int(round(col_widths.sum()))
    out_h = int(round(row_heights.sum()))
    cv2.putText(img, f"Output: {out_w}x{out_h}", (10, img.shape[0] - 10),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 100, 0), 1, cv2.LINE_AA)
    return img


# ---------------------------------------------------------------------------
# Composition helpers
# ---------------------------------------------------------------------------

LABELS = {
    "v0_current":      "v0  current (hard seam)",
    "v1_mesh_remap":   "v1  bilinear mesh remap",
    "v2_overlap_blend": "v2  overlap + feather",
    "v3_bicubic":      "v3  bicubic spline",
    "v4_tps":          "v4  thin-plate spline",
}


def _label_image(img, text, font_scale=0.55, thickness=1):
    """Add a black label bar at the top of the image."""
    bar_h = 22
    bar = np.full((bar_h, img.shape[1], 3), 30, dtype=np.uint8)
    cv2.putText(bar, text, (6, 15),
                cv2.FONT_HERSHEY_SIMPLEX, font_scale, (220, 220, 220),
                thickness, cv2.LINE_AA)
    return np.vstack([bar, img])


def make_seam_zoom(results, col_widths, zoom_half=120, zoom_scale=2):
    """
    For each vertical seam between columns, extract a vertical strip of width
    2*zoom_half centred on the seam from every method output, scale up 2×,
    and tile them side by side.
    """
    cols = len(col_widths)
    if cols < 2:
        return None

    col_edges = np.concatenate([[0], np.cumsum(col_widths)]).astype(int)
    seams = [col_edges[c] for c in range(1, cols)]

    strips_per_seam = []
    for seam_x in seams:
        strips = []
        for key, img in results.items():
            x0 = max(0, seam_x - zoom_half)
            x1 = min(img.shape[1], seam_x + zoom_half)
            strip = img[:, x0:x1]
            # Draw a red line at the seam position
            rel_seam = seam_x - x0
            strip = strip.copy()
            cv2.line(strip, (rel_seam, 0), (rel_seam, strip.shape[0] - 1),
                     (0, 0, 220), 1)
            strip = cv2.resize(strip,
                               (strip.shape[1] * zoom_scale, strip.shape[0] * zoom_scale),
                               interpolation=cv2.INTER_NEAREST)
            strip = _label_image(strip, LABELS.get(key, key), font_scale=0.45)
            strips.append(strip)

        # Pad strips to the same height
        max_h = max(s.shape[0] for s in strips)
        padded = []
        for s in strips:
            if s.shape[0] < max_h:
                pad = np.full((max_h - s.shape[0], s.shape[1], 3), 200, dtype=np.uint8)
                s = np.vstack([s, pad])
            padded.append(s)

        row = np.hstack(padded)
        strips_per_seam.append(row)

    return np.vstack(strips_per_seam)


def make_comparison_grid(results, target_w=900):
    """Resize all method outputs to the same width and tile vertically."""
    rows = []
    for key, img in results.items():
        scale = target_w / img.shape[1]
        h = int(round(img.shape[0] * scale))
        resized = cv2.resize(img, (target_w, h), interpolation=cv2.INTER_AREA)
        labelled = _label_image(resized, LABELS.get(key, key))
        rows.append(labelled)

    # Pad to same width (they should all be target_w, but be safe)
    max_w = max(r.shape[1] for r in rows)
    padded = []
    for r in rows:
        if r.shape[1] < max_w:
            pad = np.full((r.shape[0], max_w - r.shape[1], 3), 200, dtype=np.uint8)
            r = np.hstack([r, pad])
        padded.append(r)

    return np.vstack(padded)


# ---------------------------------------------------------------------------
# Scenario definitions
# ---------------------------------------------------------------------------

def scenario_book_spine():
    """
    Open book photographed from above.  Two columns (left page / right page).
    The spine ridge causes the centre control points to appear higher in the
    image (smaller y) than the outer edges — a concave-up V shape.
    """
    # Source canvas size
    canvas_w, canvas_h = 900, 680

    # Control grid: shape (3, 2, 2) = (cols+1=3, rows+1=2, xy=2)
    # src_grid[c, r] = [sx, sy]
    src_grid = np.array([
        # col 0 (left edge)       col 1 (spine)        col 2 (right edge)
        [[85,  95], [445,  55], [820,  95]],   # row 0 (top)
        [[85, 595], [455, 625], [820, 595]],   # row 1 (bottom)
    ], dtype=np.float64).transpose(1, 0, 2)
    # After transpose: src_grid[c, r] is correct — shape (3, 2, 2)

    # Compute output cell sizes from mean edge lengths
    def dist(a, b): return np.hypot(a[0]-b[0], a[1]-b[1])

    col_widths = np.array([
        (dist(src_grid[0,0], src_grid[1,0]) + dist(src_grid[0,1], src_grid[1,1])) / 2,
        (dist(src_grid[1,0], src_grid[2,0]) + dist(src_grid[1,1], src_grid[2,1])) / 2,
    ])
    row_heights = np.array([
        (dist(src_grid[0,0], src_grid[0,1]) + dist(src_grid[2,0], src_grid[2,1])) / 2,
    ])

    return canvas_w, canvas_h, src_grid, col_widths, row_heights


def scenario_curved_grid():
    """
    Three columns, two rows — a curved page with a horizontal fold line as well.
    This exercises a full 4x3 grid of control points (enough for true bicubic).
    The distortion is more complex: each cell has a distinctly different skew.
    """
    canvas_w, canvas_h = 1100, 800

    # src_grid[c, r], cols+1=4, rows+1=3 → shape (4, 3, 2)
    #
    # The layout simulates a wide curved page photographed at an angle:
    #   - Left edge leans forward (top y smaller)
    #   - Right edge leans back  (top y larger)
    #   - Middle row sags slightly
    src_grid = np.array([
        #  col 0            col 1            col 2            col 3
        [[60,  80], [380,  60], [720,  90], [1040, 120]],   # row 0
        [[70, 390], [390, 415], [730, 400], [1040, 380]],   # row 1 (mid)
        [[80, 710], [395, 730], [725, 720], [1040, 700]],   # row 2 (bot)
    ], dtype=np.float64).transpose(1, 0, 2)
    # shape after transpose: (4, 3, 2) = (cols+1, rows+1, xy)

    def dist(a, b): return np.hypot(a[0]-b[0], a[1]-b[1])

    col_widths = np.array([
        np.mean([dist(src_grid[c,r], src_grid[c+1,r]) for r in range(3)])
        for c in range(3)
    ])
    row_heights = np.array([
        np.mean([dist(src_grid[c,r], src_grid[c,r+1]) for c in range(4)])
        for r in range(2)
    ])

    return canvas_w, canvas_h, src_grid, col_widths, row_heights


# ---------------------------------------------------------------------------
# Main runner
# ---------------------------------------------------------------------------

SCENARIOS = {
    "book_spine":    scenario_book_spine,
    "curved_grid":   scenario_curved_grid,
}

METHODS = [
    ("v0_current",       warp_v0_current),
    ("v1_mesh_remap",    warp_v1_mesh_remap),
    ("v2_overlap_blend", warp_v2_overlap_blend),
    ("v3_bicubic",       warp_v3_bicubic),
    ("v4_tps",           warp_v4_tps),
]


def run_scenario(name, scenario_fn, out_base):
    print(f"\n{'='*60}")
    print(f"Scenario: {name}")
    print('='*60)

    canvas_w, canvas_h, src_grid, col_widths, row_heights = scenario_fn()

    cols = src_grid.shape[0] - 1
    rows = src_grid.shape[1] - 1
    out_w = int(round(col_widths.sum()))
    out_h = int(round(row_heights.sum()))

    print(f"  Grid:   {cols} col(s) × {rows} row(s)   "
          f"({cols+1}×{rows+1} = {(cols+1)*(rows+1)} control points)")
    print(f"  Source: {canvas_w}×{canvas_h}  →  Output: {out_w}×{out_h}")
    print(f"  col_widths:  {col_widths.round(1)}")
    print(f"  row_heights: {row_heights.round(1)}")

    # Generate source image
    src_img = create_source_image(src_grid, canvas_w, canvas_h)
    ann_img = annotate_source(src_img, src_grid, col_widths, row_heights)

    out_dir = os.path.join(out_base, name)
    os.makedirs(out_dir, exist_ok=True)
    cv2.imwrite(os.path.join(out_dir, "source_annotated.png"), ann_img)

    # Run all methods
    results = {}
    for key, fn in METHODS:
        print(f"\n  Running {LABELS.get(key, key)} ...")
        t0 = time.perf_counter()
        out = fn(src_img, src_grid, col_widths.copy(), row_heights.copy())
        elapsed = time.perf_counter() - t0
        print(f"    → {out.shape[1]}×{out.shape[0]}  ({elapsed*1000:.1f} ms)")

        path = os.path.join(out_dir, f"{key}.png")
        cv2.imwrite(path, out)
        print(f"    saved: {path}")
        results[key] = out

    # Seam zoom strip
    zoom = make_seam_zoom(results, col_widths, zoom_half=150, zoom_scale=2)
    if zoom is not None:
        zoom_path = os.path.join(out_dir, "seam_zoom.png")
        cv2.imwrite(zoom_path, zoom)
        print(f"\n  Seam zoom: {zoom_path}")

    # Full comparison grid
    grid = make_comparison_grid(results, target_w=min(out_w, 900))
    grid_path = os.path.join(out_dir, "comparison_grid.png")
    cv2.imwrite(grid_path, grid)
    print(f"  Grid:      {grid_path}")

    # Also save source at same width for easy side-by-side
    src_scaled_path = os.path.join(out_dir, "source_scaled.png")
    tw = min(canvas_w, 900)
    th = int(round(canvas_h * tw / canvas_w))
    cv2.imwrite(src_scaled_path, cv2.resize(ann_img, (tw, th)))


def main():
    out_base = os.path.join(os.path.dirname(__file__), "out")
    os.makedirs(out_base, exist_ok=True)

    for name, fn in SCENARIOS.items():
        run_scenario(name, fn, out_base)

    print(f"\n\nAll results written to: {out_base}/")
    print("Open out/<scenario>/comparison_grid.png for the side-by-side view.")
    print("Open out/<scenario>/seam_zoom.png for a 2× zoom on the seam area.")


if __name__ == "__main__":
    main()

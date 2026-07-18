# Plan: Replace piecewise cell warp with bilinear mesh remap (v1)

## Problem

`applyPerspectiveCorrectionWithPolygon` in `OpenCVUtils.java` currently warps each
grid cell independently with `getPerspectiveTransform` / `warpPerspective` and
assembles the results on a `Canvas`.  The local transform (angle, scale) changes
abruptly at every cell boundary, producing a visible kink in text lines that cross
a seam.

## Solution

Replace **Step 3 only** (lines 436–490 in the current file).  Steps 1 and 2 are
unchanged — the `gx`/`gy` grid and `colWidths`/`rowHeights` are computed
identically.

Instead of warping each cell separately, build two `Mat` remap tables
(`mapX`, `mapY`, both `CV_32FC1`) covering the entire output image, then call
`Imgproc.remap` once.  For every output pixel `(ox, oy)`:

1. Determine which cell `(c, r)` it belongs to from `colEdges`/`rowEdges`.
2. Compute local normalised coordinates within the cell:
   - `u = (ox - colEdges[c]) / (colEdges[c+1] - colEdges[c])`
   - `v = (oy - rowEdges[r]) / (rowEdges[r+1] - rowEdges[r])`
3. Bilinearly interpolate the source coordinates from the four cell corners:
   ```
   sx = (1-u)(1-v)·gx[c][r]   + u(1-v)·gx[c+1][r]
      +    u·v ·gx[c+1][r+1]  + (1-u)v ·gx[c][r+1]
   sy = same with gy
   ```
4. Write `sx → mapX`, `sy → mapY`.

After filling both maps call:
```java
Imgproc.remap(srcMat, dstMat, mapX, mapY,
              Imgproc.INTER_LINEAR, Core.BORDER_REPLICATE, new Scalar(255,255,255,255));
```

## Safe-mode fallback

`isSafeMode()` disables OpenCV SIMD ops on low-end devices; `Imgproc.remap` is
fine there (it is a very basic operation), but to be safe keep the existing
cell-by-cell Canvas path as the safe-mode branch — same as today.

Structure of the new Step 3:

```
if (!isSafeMode()) {
    // --- remap path ---
    build colEdges[], rowEdges[] from colWidths/rowHeights
    allocate mapX (CV_32FC1, outW×outH), mapY (CV_32FC1, outW×outH)
    fill mapX/mapY via nested loops over cells → pixels (bilinear formula above)
    convert originalBitmap → srcMat
    Imgproc.remap(srcMat, dstMat, mapX, mapY, INTER_LINEAR, BORDER_REPLICATE, white)
    convert dstMat → output Bitmap
    release srcMat, dstMat, mapX, mapY
} else {
    // --- existing safe-mode path (unchanged) ---
    Canvas canvas = new Canvas(output);
    ... (current cell loop, keep verbatim) ...
}
```

## WarpMode note

In the current cell loop, `mode` and `cellRatio` are passed to
`applyPerspectiveCorrection` but the result is immediately scaled back to
`cellW × cellH` anyway — so `mode` only affected intermediate resolution, not
final geometry.  The remap path maps directly to `colWidths[c] × rowHeights[r]`
and ignores `mode`, which matches the net effect.  No caller-visible behaviour
change.

## File to edit

```
app/src/main/java/de/schliweb/makeacopy/utils/image/OpenCVUtils.java
```

Method: `applyPerspectiveCorrectionWithPolygon` (starts at line 299).

### Lines to replace

Remove the current **Step 3** block (lines 436–490):
```java
    // ── Step 3: Warp each cell and assemble into output bitmap ──
    Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(output);
    ... (entire loop) ...
    return output;
```

Replace with the new Step 3 described above.

## Invariants to preserve

- `state.columnWidths = colWidths` must be assigned **before** the Step 3 block
  (already done at line 434 — do not move it).
- The method must still return `originalBitmap` on any exception inside Step 3
  (wrap in try/catch, release Mats in finally).
- `release(Mat...)` helper already exists in the file — use it for cleanup.
- The existing `ensureBitmapToMatCompatible` helper should be used before
  converting the source bitmap to a Mat.

## Tests

Run the existing instrumented test suite after the change:
```
./gradlew compilePaddleDebugJavaWithJavac
```
(No pixel-exact tests exist for this path; the change is visual-only.)

/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.crop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.schliweb.makeacopy.ui.crop.geom.ParallelEdgeSnap;
import de.schliweb.makeacopy.ui.crop.geom.ParallelEdgeSnap.Pt;
import de.schliweb.makeacopy.ui.crop.geom.ParallelEdgeSnap.Result;
import de.schliweb.makeacopy.ui.crop.geom.PolyGeom;
import org.junit.Test;

/** JVM unit tests for {@link ParallelEdgeSnap}. */
public class ParallelEdgeSnapTest {

  private static final double EPS = 1e-6;
  private static final float FEPS = 1e-3f;

  /** TL, TR, BR, BL — axis-aligned rectangle. */
  private static Pt[] rect() {
    return new Pt[] {
      Pt.of(0, 0),
      Pt.of(100, 0),
      Pt.of(100, 60),
      Pt.of(0, 60)
    };
  }

  @Test
  public void oppositeIndex_quadPairs() {
    assertEquals(2, ParallelEdgeSnap.oppositeIndex(0, 4));
    assertEquals(3, ParallelEdgeSnap.oppositeIndex(1, 4));
    assertEquals(0, ParallelEdgeSnap.oppositeIndex(2, 4));
    assertEquals(1, ParallelEdgeSnap.oppositeIndex(3, 4));
  }

  @Test
  public void oppositeIndex_hexPairs() {
    assertEquals(3, ParallelEdgeSnap.oppositeIndex(0, 6));
    assertEquals(4, ParallelEdgeSnap.oppositeIndex(1, 6));
    assertEquals(5, ParallelEdgeSnap.oppositeIndex(2, 6));
  }

  @Test
  public void parallelDeltaDeg_parallelAndPerpendicular() {
    assertEquals(0.0, ParallelEdgeSnap.parallelDeltaDeg(1, 0, 2, 0), EPS);
    assertEquals(0.0, ParallelEdgeSnap.parallelDeltaDeg(1, 0, -3, 0), EPS);
    assertEquals(90.0, ParallelEdgeSnap.parallelDeltaDeg(1, 0, 0, 1), EPS);
  }

  @Test
  public void evaluateCorner_nearParallelTopSnapsToBottomAngle() {
    // Bottom edge is horizontal (2→3: BR→BL). Skew TR slightly so top edge is ~0.5° off.
    // Right edge also stays near-vertical (parallel to left), so both edges engage and the
    // corner lands at the parallelogram intersection (100, 0).
    Pt[] q = rect();
    double newX = 100;
    double newY = Math.tan(Math.toRadians(0.5)) * 100; // ~0.87

    Result r = ParallelEdgeSnap.evaluateCorner(q, 1, newX, newY, false, false);

    assertTrue("prev (top) edge should snap to bottom angle", r.prevEdgeSnapped);
    assertTrue("next (right) edge should snap to left angle", r.nextEdgeSnapped);
    assertEquals(0.0, r.y, EPS);
    assertEquals(newX, r.x, EPS);
  }

  @Test
  public void evaluateCorner_largeSkewDoesNotSnap() {
    // Non-rectangular: left edge is slanted so the right edge is not near-parallel to it.
    Pt[] q =
        new Pt[] {
          Pt.of(0, 0),
          Pt.of(100, 0),
          Pt.of(100, 60),
          Pt.of(20, 60) // BL inset → left edge slanted
        };
    double newX = 100;
    double newY = Math.tan(Math.toRadians(5.0)) * 100;

    Result r = ParallelEdgeSnap.evaluateCorner(q, 1, newX, newY, false, false);

    assertFalse("prev edge must not snap at 5°", r.prevEdgeSnapped);
    assertEquals("y must remain unsnapped", newY, r.y, EPS);
  }

  @Test
  public void orientEdgeParallelToOpposite_tiltedTopMatchesBottom() {
    // Trapezoid: top tilted, bottom horizontal.
    float[] xs = {10f, 90f, 100f, 0f};
    float[] ys = {5f, 15f, 60f, 60f};
    float midX = 0.5f * (xs[0] + xs[1]);
    float midY = 0.5f * (ys[0] + ys[1]);
    float lenBefore =
        (float) Math.hypot(xs[1] - xs[0], ys[1] - ys[0]);

    assertTrue(ParallelEdgeSnap.orientEdgeParallelToOpposite(xs, ys, 0));

    // Top edge should be horizontal (parallel to bottom).
    assertEquals(ys[0], ys[1], FEPS);
    // Midpoint and length preserved.
    assertEquals(midX, 0.5f * (xs[0] + xs[1]), FEPS);
    assertEquals(midY, 0.5f * (ys[0] + ys[1]), FEPS);
    float lenAfter = (float) Math.hypot(xs[1] - xs[0], ys[1] - ys[0]);
    assertEquals(lenBefore, lenAfter, FEPS);
    // Bottom corners untouched.
    assertEquals(100f, xs[2], FEPS);
    assertEquals(0f, xs[3], FEPS);
    assertEquals(60f, ys[2], FEPS);
    assertEquals(60f, ys[3], FEPS);
  }

  @Test
  public void orientEdgeParallelToOpposite_doesNotMoveOppositeEdge() {
    float[] xs = {0f, 100f, 110f, -10f};
    float[] ys = {0f, 0f, 60f, 50f}; // left edge slanted; right is vertical-ish target
    float oppAx = xs[3], oppAy = ys[3], oppBx = xs[0], oppBy = ys[0];

    assertTrue(ParallelEdgeSnap.orientEdgeParallelToOpposite(xs, ys, 1)); // right edge 1→2

    assertEquals(oppAx, xs[3], FEPS);
    assertEquals(oppAy, ys[3], FEPS);
    assertEquals(oppBx, xs[0], FEPS);
    assertEquals(oppBy, ys[0], FEPS);
  }

  // ---------------------------------------------------------------------------
  // n=6 tests
  // ---------------------------------------------------------------------------

  /** Convex hexagon used in n=6 tests. Clockwise regular hexagon centered at (200,200) r=100. */
  private static Pt[] hexagon() {
    int n = 6;
    Pt[] pts = new Pt[n];
    for (int i = 0; i < n; i++) {
      double angle = -2 * Math.PI * i / n; // clockwise
      pts[i] = Pt.of(200 + 100 * Math.cos(angle), 200 + 100 * Math.sin(angle));
    }
    return pts;
  }

  @Test
  public void evaluateCorner_n6_noSnapFarAway() {
    // Move vertex 0 of a regular hexagon far from any parallel alignment — should not snap.
    Pt[] h = hexagon();
    // Displace vertex 0 by 20° extra tilt (well beyond SNAP_ENTER_DEG of 1.5°)
    double newX = h[0].x + 40;
    double newY = h[0].y + 40;

    Result r = ParallelEdgeSnap.evaluateCorner(h, 0, newX, newY, false, false);

    // At this position there should be no snap engagement because the angular deviation to any
    // opposing edge direction is >> 1.5°. The result coordinates must be unchanged.
    assertFalse("prev edge must not snap far from parallel", r.prevEdgeSnapped);
    assertFalse("next edge must not snap far from parallel", r.nextEdgeSnapped);
    assertEquals(newX, r.x, EPS);
    assertEquals(newY, r.y, EPS);
  }

  @Test
  public void evaluateCorner_n6_snapsWhenNearParallel() {
    // Build a hexagon where edge 0→1 is horizontal (oppose = edge 3→4, which for n=6 also
    // horizontal). Tilt vertex 1 by 0.5° so that the prev edge (0→1) is nearly parallel.
    // We use a flat hexagon: vertices arranged so opposing edges are exactly parallel.
    Pt[] flat = new Pt[] {
      Pt.of(0, 0),
      Pt.of(200, 0),
      Pt.of(300, 100),
      Pt.of(200, 200),
      Pt.of(0, 200),
      Pt.of(-100, 100),
    };
    // Move vertex 1 slightly off the horizontal (0.5° tilt upward) — still within SNAP_ENTER_DEG
    double tinyDy = Math.tan(Math.toRadians(0.5)) * 200; // ~1.75
    double newX = flat[1].x;
    double newY = flat[1].y + tinyDy;

    Result r = ParallelEdgeSnap.evaluateCorner(flat, 1, newX, newY, false, false);

    // The prev edge (0→1) is now ~0.5° off horizontal; the opposing edge (3→4) is horizontal.
    // Snap should engage for prevEdge and project vertex 1 back to y=0.
    assertTrue("prev edge should snap when near-parallel to opposite", r.prevEdgeSnapped);
    assertEquals("y should be snapped back to 0", 0.0, r.y, EPS);
  }

  @Test
  public void orientEdgeParallelToOpposite_n6() {
    // 6-vertex polygon: edge 0 is top, opposing edge (index 3 = opposite(0,6)) is the
    // bottom-facing edge. Tilt edge 0 and verify it gets snapped parallel.
    float[] xs = {10f, 190f, 280f, 200f, 20f, -80f};
    float[] ys = {5f,  15f,  100f, 200f, 200f, 100f}; // edge 0 is tilted vs edge 3

    float midXbefore = 0.5f * (xs[0] + xs[1]);
    float midYbefore = 0.5f * (ys[0] + ys[1]);
    float lenBefore  = (float) Math.hypot(xs[1] - xs[0], ys[1] - ys[0]);

    boolean result = ParallelEdgeSnap.orientEdgeParallelToOpposite(xs, ys, 6, 0);

    assertTrue("orientEdgeParallelToOpposite should succeed for n=6", result);
    // Midpoint and length preserved
    assertEquals(midXbefore, 0.5f * (xs[0] + xs[1]), FEPS);
    assertEquals(midYbefore, 0.5f * (ys[0] + ys[1]), FEPS);
    float lenAfter = (float) Math.hypot(xs[1] - xs[0], ys[1] - ys[0]);
    assertEquals(lenBefore, lenAfter, FEPS);
    // Edge 0 and opposite edge 3 (index 3 for n=6) should now be parallel:
    // direction of edge 0: (xs[1]-xs[0], ys[1]-ys[0])
    // direction of opposite edge (3→4): (xs[4]-xs[3], ys[4]-ys[3])
    double parallelDeg = ParallelEdgeSnap.parallelDeltaDeg(
        xs[1] - xs[0], ys[1] - ys[0],
        xs[4] - xs[3], ys[4] - ys[3]);
    assertEquals("edge 0 must be parallel to its opposite", 0.0, parallelDeg, 1e-3);
  }

  @Test
  public void isSimpleConvexQuad_delegatesToPolyGeom_n6() {
    // Verify via PolyGeom directly (isSimpleConvexQuad is package-private on ParallelEdgeSnap).
    // Regular hexagon → valid convex polygon
    Pt[] h = hexagon();
    int n = h.length;
    double[] hxs = new double[n], hys = new double[n];
    for (int i = 0; i < n; i++) { hxs[i] = h[i].x; hys[i] = h[i].y; }
    assertTrue(PolyGeom.isSimpleConvex(hxs, hys, n));

    // Non-convex: move vertex 0 to the centre → creates a reflex angle
    double[] rxs = hxs.clone(), rys = hys.clone();
    rxs[0] = 200; rys[0] = 200;
    assertFalse(PolyGeom.isSimpleConvex(rxs, rys, n));

    // n=3 triangle → valid
    assertTrue(PolyGeom.isSimpleConvex(new double[]{0,100,50}, new double[]{0,0,80}, 3));

    // Verify evaluateCorner rejects a snap that would break convexity on n=6:
    // Move vertex 0 of the hexagon to the centre while near-parallel — snap must be discarded.
    Result r = ParallelEdgeSnap.evaluateCorner(h, 0, 200, 200, true, true);
    assertFalse("snap must be rejected when resulting polygon is non-convex", r.prevEdgeSnapped);
    assertFalse(r.nextEdgeSnapped);
    assertEquals(200.0, r.x, EPS);
    assertEquals(200.0, r.y, EPS);
  }
}

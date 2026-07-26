/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.crop.geom;

/**
 * Pure-geometry utility for parallelogram angle-snap in the crop view.
 *
 * <p>Android-framework free so it can be exercised by JVM unit tests. Operates on a quadrilateral
 * with 4 corners in cyclic order (this codebase: TL=0, TR=1, BR=2, BL=3).
 *
 * <p>Opposing edge/vertex pairs use modular half-count offset: {@code opposite(i) = (i + n/2) % n}.
 * For n=4 that is 0↔2 and 1↔3 (edges and diagonal vertices).
 *
 * <ul>
 *   <li>Corner drag: soft-snap each adjacent edge onto the angle of its opposing edge when within
 *       enter/exit hysteresis (same thresholds as {@link RightAngleSnap}).
 *   <li>Edge drag: hard-reorient the active edge to match its opposing edge's angle while
 *       preserving the active edge's midpoint and length.
 * </ul>
 */
public final class ParallelEdgeSnap {

  /** Angular tolerance (degrees) below which a near-parallel edge engages the snap. */
  public static final float SNAP_ENTER_DEG = 1.5f;

  /** Angular tolerance (degrees) above which an active snap is released. */
  public static final float SNAP_EXIT_DEG = 3.0f;

  private ParallelEdgeSnap() {
    // utility
  }

  /** A 2D point with double precision. Independent of the Android framework. */
  public static final class Pt {
    public final double x;
    public final double y;

    public Pt(double x, double y) {
      this.x = x;
      this.y = y;
    }

    public static Pt of(double x, double y) {
      return new Pt(x, y);
    }
  }

  /**
   * Result of a corner-drag snap evaluation: the (possibly adjusted) corner position plus updated
   * state bits for the two adjacent edges.
   */
  public static final class Result {
    public final double x;
    public final double y;
    public final boolean prevEdgeSnapped;
    public final boolean nextEdgeSnapped;

    public Result(double x, double y, boolean prevEdgeSnapped, boolean nextEdgeSnapped) {
      this.x = x;
      this.y = y;
      this.prevEdgeSnapped = prevEdgeSnapped;
      this.nextEdgeSnapped = nextEdgeSnapped;
    }
  }

  /** Opposite index for an n-vertex cyclic polygon: {@code (i + n/2) % n}. */
  public static int oppositeIndex(int index, int vertexCount) {
    if (vertexCount <= 0) {
      throw new IllegalArgumentException("vertexCount must be positive");
    }
    int half = vertexCount / 2;
    int i = index % vertexCount;
    if (i < 0) i += vertexCount;
    return (i + half) % vertexCount;
  }

  /**
   * Undirected angular deviation (degrees in {@code [0, 90]}) between two direction vectors.
   * {@code 0} means parallel (or anti-parallel).
   */
  public static double parallelDeltaDeg(double ax, double ay, double bx, double by) {
    double aLen = Math.hypot(ax, ay);
    double bLen = Math.hypot(bx, by);
    if (aLen < 1e-12 || bLen < 1e-12) {
      return Double.NaN;
    }
    double dot = Math.abs((ax * bx + ay * by) / (aLen * bLen));
    if (dot > 1.0) dot = 1.0;
    return Math.toDegrees(Math.acos(dot));
  }

  /**
   * Evaluates soft parallel-snap for a single corner-drag step.
   *
   * <p>For the previous edge {@code (prev → moving)} and next edge {@code (moving → next)},
   * compares each edge's angle to its opposing edge and, when engaged, projects the moving corner
   * onto the line through the fixed neighbor that is parallel to that opposing edge.
   *
   * <p>Supports arbitrary n-vertex polygons (n ≥ 3). The opposing edge is determined by
   * {@link #oppositeIndex(int, int)} using the polygon's vertex count.
   *
   * @param corners current corners in cyclic order (not modified); length may be any n ≥ 3
   * @param movingIndex corner being moved (0..n-1)
   * @param newX desired new x of the moving corner
   * @param newY desired new y of the moving corner
   * @param prevEdgeActive previous snap state for the prev edge
   * @param nextEdgeActive previous snap state for the next edge
   */
  public static Result evaluateCorner(
      Pt[] corners,
      int movingIndex,
      double newX,
      double newY,
      boolean prevEdgeActive,
      boolean nextEdgeActive) {
    if (corners == null || corners.length < 3) {
      return new Result(newX, newY, false, false);
    }
    final int n = corners.length;
    if (movingIndex < 0 || movingIndex >= n) {
      return new Result(newX, newY, prevEdgeActive, nextEdgeActive);
    }

    final int prev = (movingIndex + n - 1) % n;
    final int next = (movingIndex + 1) % n;
    final int prevEdge = prev; // edge prev → moving
    final int nextEdge = movingIndex; // edge moving → next

    final Pt prevFixed = corners[prev];
    final Pt nextFixed = corners[next];

    double[] prevOpp = opposingEdgeDirN(corners, n, prevEdge);
    double[] nextOpp = opposingEdgeDirN(corners, n, nextEdge);

    EdgeDecision prevDec =
        decide(prevFixed, newX, newY, prevOpp[0], prevOpp[1], prevEdgeActive);
    EdgeDecision nextDec =
        decide(nextFixed, newX, newY, nextOpp[0], nextOpp[1], nextEdgeActive);

    double cx = newX;
    double cy = newY;

    if (prevDec.active && nextDec.active) {
      // Both edges near-parallel to their opposites: place the corner at the intersection of
      // the two constraint lines (parallelogram completion). If the opposing directions are
      // themselves nearly parallel, the intersection is ill-conditioned — keep the closer edge.
      double dirsDelta =
          parallelDeltaDeg(prevOpp[0], prevOpp[1], nextOpp[0], nextOpp[1]);
      double[] hit = null;
      if (!Double.isNaN(dirsDelta) && dirsDelta > 5.0) {
        hit =
            lineIntersection(
                prevFixed, prevOpp[0], prevOpp[1], nextFixed, nextOpp[0], nextOpp[1]);
      }
      if (hit != null) {
        cx = hit[0];
        cy = hit[1];
      } else if (prevDec.deltaDeg <= nextDec.deltaDeg) {
        nextDec = new EdgeDecision(false, nextDec.deltaDeg);
        double[] p = projectOntoParallel(prevFixed, cx, cy, prevOpp[0], prevOpp[1]);
        cx = p[0];
        cy = p[1];
      } else {
        prevDec = new EdgeDecision(false, prevDec.deltaDeg);
        double[] p = projectOntoParallel(nextFixed, cx, cy, nextOpp[0], nextOpp[1]);
        cx = p[0];
        cy = p[1];
      }
    } else if (prevDec.active) {
      double[] p = projectOntoParallel(prevFixed, cx, cy, prevOpp[0], prevOpp[1]);
      cx = p[0];
      cy = p[1];
    } else if (nextDec.active) {
      double[] p = projectOntoParallel(nextFixed, cx, cy, nextOpp[0], nextOpp[1]);
      cx = p[0];
      cy = p[1];
    }

    if (prevDec.active || nextDec.active) {
      Pt[] cand = new Pt[n];
      for (int i = 0; i < n; i++) cand[i] = corners[i];
      cand[movingIndex] = new Pt(cx, cy);
      if (!isSimpleConvexQuad(cand)) {
        return new Result(newX, newY, false, false);
      }
    }

    return new Result(cx, cy, prevDec.active, nextDec.active);
  }

  /**
   * Reorients edge {@code edgeIndex} so it is parallel to its opposing edge, preserving the
   * active edge's midpoint and length. Chooses the orientation (forward vs reversed) that best
   * matches the edge's current direction.
   *
   * <p>This overload operates on a 4-vertex polygon. See
   * {@link #orientEdgeParallelToOpposite(float[], float[], int, int)} for arbitrary n.
   *
   * @param xs corner x coordinates (length ≥ 4); modified in place on success
   * @param ys corner y coordinates (length ≥ 4); modified in place on success
   * @param edgeIndex edge to reorient (0..3)
   * @return {@code true} if the edge was reoriented; {@code false} if inputs were degenerate
   */
  public static boolean orientEdgeParallelToOpposite(float[] xs, float[] ys, int edgeIndex) {
    return orientEdgeParallelToOpposite(xs, ys, 4, edgeIndex);
  }

  /**
   * Reorients edge {@code edgeIndex} in an n-vertex polygon so it is parallel to its opposing
   * edge, preserving the active edge's midpoint and length.
   *
   * @param xs corner x coordinates (length ≥ n); modified in place on success
   * @param ys corner y coordinates (length ≥ n); modified in place on success
   * @param n vertex count (must be ≥ 3)
   * @param edgeIndex edge to reorient (0..n-1)
   * @return {@code true} if the edge was reoriented; {@code false} if inputs were degenerate
   */
  public static boolean orientEdgeParallelToOpposite(
      float[] xs, float[] ys, int n, int edgeIndex) {
    if (xs == null || ys == null || xs.length < n || ys.length < n) {
      return false;
    }
    if (edgeIndex < 0 || edgeIndex >= n) {
      return false;
    }
    int a = edgeIndex;
    int b = (edgeIndex + 1) % n;
    int opp = oppositeIndex(edgeIndex, n);
    int c = opp;
    int d = (opp + 1) % n;

    float ox = xs[d] - xs[c];
    float oy = ys[d] - ys[c];
    float oLen = (float) Math.hypot(ox, oy);
    if (oLen < 1e-6f) {
      return false;
    }
    float ux = ox / oLen;
    float uy = oy / oLen;

    float ex = xs[b] - xs[a];
    float ey = ys[b] - ys[a];
    float eLen = (float) Math.hypot(ex, ey);
    if (eLen < 1e-6f) {
      return false;
    }
    // Match orientation to current edge direction (anti-parallel is still parallel).
    if (ex * ux + ey * uy < 0f) {
      ux = -ux;
      uy = -uy;
    }

    float midX = 0.5f * (xs[a] + xs[b]);
    float midY = 0.5f * (ys[a] + ys[b]);
    float half = 0.5f * eLen;
    xs[a] = midX - ux * half;
    ys[a] = midY - uy * half;
    xs[b] = midX + ux * half;
    ys[b] = midY + uy * half;
    return true;
  }

  // ---------------------------------------------------------------------------
  // Internals
  // ---------------------------------------------------------------------------

  private static final class EdgeDecision {
    final boolean active;
    final double deltaDeg;

    EdgeDecision(boolean active, double deltaDeg) {
      this.active = active;
      this.deltaDeg = deltaDeg;
    }
  }

  /** Direction vector of the edge opposite {@code edgeIndex} in a 4-vertex polygon. */
  private static double[] opposingEdgeDir(Pt[] corners, int edgeIndex) {
    return opposingEdgeDirN(corners, 4, edgeIndex);
  }

  /** Direction vector of the edge opposite {@code edgeIndex} in an n-vertex polygon. */
  private static double[] opposingEdgeDirN(Pt[] vertices, int n, int edgeIndex) {
    int opp = oppositeIndex(edgeIndex, n);
    int c = opp;
    int d = (opp + 1) % n;
    return new double[] {vertices[d].x - vertices[c].x, vertices[d].y - vertices[c].y};
  }

  private static EdgeDecision decide(
      Pt fixed, double mx, double my, double oppDx, double oppDy, boolean wasActive) {
    double delta = parallelDeltaDeg(mx - fixed.x, my - fixed.y, oppDx, oppDy);
    if (Double.isNaN(delta)) {
      return new EdgeDecision(false, 90.0);
    }
    boolean active;
    if (wasActive) {
      active = delta <= SNAP_EXIT_DEG;
    } else {
      active = delta <= SNAP_ENTER_DEG;
    }
    return new EdgeDecision(active, delta);
  }

  /**
   * Projects {@code (mx, my)} onto the line through {@code fixed} parallel to {@code (dx, dy)}.
   */
  static double[] projectOntoParallel(Pt fixed, double mx, double my, double dx, double dy) {
    double len = Math.hypot(dx, dy);
    if (len < 1e-12) {
      return new double[] {mx, my};
    }
    double ux = dx / len;
    double uy = dy / len;
    double vx = mx - fixed.x;
    double vy = my - fixed.y;
    double t = vx * ux + vy * uy;
    return new double[] {fixed.x + t * ux, fixed.y + t * uy};
  }

  /**
   * Intersection of the line through {@code p1} with direction {@code (d1x,d1y)} and the line
   * through {@code p2} with direction {@code (d2x,d2y)}. Returns {@code null} if parallel.
   */
  static double[] lineIntersection(
      Pt p1, double d1x, double d1y, Pt p2, double d2x, double d2y) {
    double den = d1x * d2y - d1y * d2x;
    if (Math.abs(den) < 1e-12) {
      return null;
    }
    double ex = p2.x - p1.x;
    double ey = p2.y - p1.y;
    double t = (ex * d2y - ey * d2x) / den;
    return new double[] {p1.x + t * d1x, p1.y + t * d1y};
  }

  /**
   * Validates that the points (in cyclic order) form a simple convex polygon. Supports any n ≥ 3.
   * Delegates to {@link PolyGeom#isSimpleConvex}.
   */
  static boolean isSimpleConvexQuad(Pt[] q) {
    if (q == null || q.length < 3) return false;
    int n = q.length;
    double[] xs = new double[n], ys = new double[n];
    for (int i = 0; i < n; i++) {
      xs[i] = q[i].x;
      ys[i] = q[i].y;
    }
    return PolyGeom.isSimpleConvex(xs, ys, n);
  }
}

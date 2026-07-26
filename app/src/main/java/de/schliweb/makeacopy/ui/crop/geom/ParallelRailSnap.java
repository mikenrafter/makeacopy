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
 * Pure-geometry utility for the "Parallel-Rail Snap" feature in the crop view.
 *
 * <p>Android-framework free so it can be exercised by JVM unit tests.
 *
 * <p>When a corner vertex is dragged, its movement is constrained to one of two "rails" defined by
 * the adjacent edge directions at drag-start:
 *
 * <ul>
 *   <li><b>Rail 0 (incoming)</b>: line through the drag-start position in the direction of the
 *       incoming edge (from previous vertex to drag-start).
 *   <li><b>Rail 1 (outgoing)</b>: line through the drag-start position in the direction of the
 *       outgoing edge (from drag-start toward next vertex).
 * </ul>
 *
 * <p>The candidate is projected onto the closer qualifying rail when the angular deviation from
 * that rail direction is within {@link #SNAP_DEG}.
 */
public final class ParallelRailSnap {

  /** Angular tolerance (degrees) within which the candidate engages the snap. */
  public static final float SNAP_DEG = 1.5f;

  private ParallelRailSnap() {
    // utility
  }

  /** Result of a rail-snap evaluation. */
  public static final class Result {
    /** Adjusted x-coordinate (snapped or original). */
    public final float x;
    /** Adjusted y-coordinate (snapped or original). */
    public final float y;
    /**
     * Index of the rail the candidate was snapped to: 0 = incoming edge rail, 1 = outgoing edge
     * rail, -1 = no snap.
     */
    public final int snappedRailIndex;

    public Result(float x, float y, int snappedRailIndex) {
      this.x = x;
      this.y = y;
      this.snappedRailIndex = snappedRailIndex;
    }
  }

  /**
   * Evaluates parallel-rail snap for a single corner-drag step.
   *
   * @param px previous vertex x (fixed)
   * @param py previous vertex y (fixed)
   * @param ox drag-start x of the moving vertex (rail anchor)
   * @param oy drag-start y of the moving vertex (rail anchor)
   * @param nx next vertex x (fixed)
   * @param ny next vertex y (fixed)
   * @param cx candidate new x of the moving vertex
   * @param cy candidate new y of the moving vertex
   * @return snap result with adjusted position and rail index
   */
  public static Result evaluate(
      float px, float py,
      float ox, float oy,
      float nx, float ny,
      float cx, float cy) {

    // Rail 0 direction: incoming edge direction (prev -> origin)
    float r0dx = ox - px;
    float r0dy = oy - py;

    // Rail 1 direction: outgoing edge direction (origin -> next)
    float r1dx = nx - ox;
    float r1dy = ny - oy;

    // Vector from anchor to candidate
    float cdx = cx - ox;
    float cdy = cy - oy;

    // Compute angular deviation of candidate from each rail
    double dev0 = parallelDeltaDeg(cdx, cdy, r0dx, r0dy);
    double dev1 = parallelDeltaDeg(cdx, cdy, r1dx, r1dy);

    boolean qualifies0 = !Double.isNaN(dev0) && dev0 <= SNAP_DEG;
    boolean qualifies1 = !Double.isNaN(dev1) && dev1 <= SNAP_DEG;

    if (!qualifies0 && !qualifies1) {
      return new Result(cx, cy, -1);
    }

    // Pick the rail with smaller deviation; when tied, prefer rail 0
    int winningRail;
    float[] railDir;
    if (qualifies0 && qualifies1) {
      winningRail = (dev0 <= dev1) ? 0 : 1;
    } else if (qualifies0) {
      winningRail = 0;
    } else {
      winningRail = 1;
    }

    if (winningRail == 0) {
      railDir = new float[]{r0dx, r0dy};
    } else {
      railDir = new float[]{r1dx, r1dy};
    }

    // Project candidate onto the winning rail's line through (ox, oy)
    float[] snapped = projectOntoRail(ox, oy, railDir[0], railDir[1], cx, cy);
    return new Result(snapped[0], snapped[1], winningRail);
  }

  /**
   * Undirected angular deviation (degrees in [0, 90]) between two direction vectors.
   * Returns {@code Double.NaN} if either vector is degenerate.
   */
  static double parallelDeltaDeg(float ax, float ay, float bx, float by) {
    double aLen = Math.hypot(ax, ay);
    double bLen = Math.hypot(bx, by);
    if (aLen < 1e-9 || bLen < 1e-9) {
      return Double.NaN;
    }
    double dot = Math.abs((ax * bx + ay * by) / (aLen * bLen));
    if (dot > 1.0) dot = 1.0;
    return Math.toDegrees(Math.acos(dot));
  }

  /**
   * Projects {@code (cx, cy)} onto the line through {@code (ox, oy)} with direction
   * {@code (dx, dy)}.
   */
  private static float[] projectOntoRail(float ox, float oy, float dx, float dy, float cx, float cy) {
    double len = Math.hypot(dx, dy);
    if (len < 1e-9) {
      return new float[]{cx, cy};
    }
    double ux = dx / len;
    double uy = dy / len;
    double vx = cx - ox;
    double vy = cy - oy;
    double t = vx * ux + vy * uy;
    return new float[]{(float) (ox + t * ux), (float) (oy + t * uy)};
  }
}

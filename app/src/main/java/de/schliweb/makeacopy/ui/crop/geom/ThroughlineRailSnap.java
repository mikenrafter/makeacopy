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
 * Pure-geometry utility for the "Throughline-Rail Snap" feature in the crop view.
 *
 * <p>Android-framework free so it can be exercised by JVM unit tests.
 *
 * <p>For vertex {@code i} in an n-vertex polygon, the throughline rail is the line passing through
 * vertex {@code i}'s drag-start position {@code (ox, oy)} and the opposite vertex
 * {@code (i + n/2) % n}. The candidate is projected onto this line when the angular deviation
 * between the candidate direction (from anchor) and the rail direction is within {@link #SNAP_DEG}.
 */
public final class ThroughlineRailSnap {

  /** Angular tolerance (degrees) within which the candidate engages the snap. */
  public static final float SNAP_DEG = 1.5f;

  private ThroughlineRailSnap() {
    // utility
  }

  /** Result of a throughline-rail snap evaluation. */
  public static final class Result {
    /** Adjusted x-coordinate (snapped or original). */
    public final float x;
    /** Adjusted y-coordinate (snapped or original). */
    public final float y;
    /** Whether the candidate was snapped to the throughline rail. */
    public final boolean snapped;

    public Result(float x, float y, boolean snapped) {
      this.x = x;
      this.y = y;
      this.snapped = snapped;
    }
  }

  /**
   * Evaluates throughline-rail snap for a single corner-drag step.
   *
   * @param ox drag-start x of the moving vertex (rail anchor)
   * @param oy drag-start y of the moving vertex (rail anchor)
   * @param oppX opposite vertex x ({@code (i + n/2) % n})
   * @param oppY opposite vertex y
   * @param cx candidate new x of the moving vertex
   * @param cy candidate new y of the moving vertex
   * @return snap result with adjusted position and snapped flag
   */
  public static Result evaluate(
      float ox, float oy,
      float oppX, float oppY,
      float cx, float cy) {

    // Rail direction: from opposite vertex through anchor
    float rdx = ox - oppX;
    float rdy = oy - oppY;

    double railLen = Math.hypot(rdx, rdy);
    if (railLen < 1e-9) {
      // Degenerate: anchor equals opposite — return candidate unchanged
      return new Result(cx, cy, false);
    }

    // Vector from anchor to candidate
    float cdx = cx - ox;
    float cdy = cy - oy;

    double candLen = Math.hypot(cdx, cdy);
    if (candLen < 1e-9) {
      // Candidate is at anchor, trivially on the rail
      return new Result(cx, cy, true);
    }

    // Angular deviation between candidate direction and rail direction
    double dot = Math.abs((cdx * rdx + cdy * rdy) / (candLen * railLen));
    if (dot > 1.0) dot = 1.0;
    double devDeg = Math.toDegrees(Math.acos(dot));

    if (devDeg > SNAP_DEG) {
      return new Result(cx, cy, false);
    }

    // Project candidate onto the rail (infinite line through anchor in rail direction)
    double ux = rdx / railLen;
    double uy = rdy / railLen;
    double t = cdx * ux + cdy * uy;
    float snappedX = (float) (ox + t * ux);
    float snappedY = (float) (oy + t * uy);
    return new Result(snappedX, snappedY, true);
  }
}

/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.image;

import androidx.annotation.Nullable;
import lombok.experimental.UtilityClass;

/**
 * Lightweight float-precision geometry helpers for the piecewise warp engine (Feature 2b).
 *
 * <p>All coordinates are in image-pixel space (same coordinate system as the four outer corners
 * stored in {@code CropPolygonState.relativeCorners} after the call-site has converted them from
 * view-relative fractions to absolute pixel positions).
 *
 * <p>The {@link #intersectLines} math is a float-precision port of the double-precision version in
 * {@code EdgeSnapCornerRefiner.intersectLines}.
 */
@UtilityClass
public final class CropGeomUtils {

  /**
   * Computes the intersection of two lines given in point-direction form
   * {@code {px, py, dx, dy}}.
   *
   * <p>Line 1 is parameterised as {@code (l1[0] + t*l1[2], l1[1] + t*l1[3])} and
   * line 2 as {@code (l2[0] + s*l2[2], l2[1] + s*l2[3])}.
   *
   * @param px1 x-coordinate of a point on line 1
   * @param py1 y-coordinate of a point on line 1
   * @param dx1 x-component of the direction vector of line 1 (need not be unit-length)
   * @param dy1 y-component of the direction vector of line 1
   * @param px2 x-coordinate of a point on line 2
   * @param py2 y-coordinate of a point on line 2
   * @param dx2 x-component of the direction vector of line 2
   * @param dy2 y-component of the direction vector of line 2
   * @return {@code float[]{x, y}} of the intersection point, or {@code null} when the lines are
   *     (nearly) parallel (cross-product magnitude {@literal <} 1e-6)
   */
  @Nullable
  public static float[] intersectLines(
      float px1, float py1, float dx1, float dy1,
      float px2, float py2, float dx2, float dy2) {
    // cross = dx1 * dy2 - dy1 * dx2
    float cross = dx1 * dy2 - dy1 * dx2;
    if (Math.abs(cross) < 1e-6f) {
      return null; // parallel or degenerate
    }
    float qpx = px2 - px1;
    float qpy = py2 - py1;
    float t = (qpx * dy2 - qpy * dx2) / cross;
    return new float[]{px1 + t * dx1, py1 + t * dy1};
  }

  /**
   * Euclidean distance between two points.
   *
   * @param x1 x-coordinate of point 1
   * @param y1 y-coordinate of point 1
   * @param x2 x-coordinate of point 2
   * @param y2 y-coordinate of point 2
   * @return Euclidean distance (always non-negative)
   */
  public static float distance(float x1, float y1, float x2, float y2) {
    float dx = x2 - x1;
    float dy = y2 - y1;
    return (float) Math.hypot(dx, dy);
  }

  /**
   * Midpoint between two points.
   *
   * @param x1 x-coordinate of point 1
   * @param y1 y-coordinate of point 1
   * @param x2 x-coordinate of point 2
   * @param y2 y-coordinate of point 2
   * @return {@code float[]{mx, my}}
   */
  public static float[] midpoint(float x1, float y1, float x2, float y2) {
    return new float[]{(x1 + x2) * 0.5f, (y1 + y2) * 0.5f};
  }
}

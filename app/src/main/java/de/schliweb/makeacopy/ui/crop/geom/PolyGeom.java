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

/** Shared pure-geometry utilities for polygon validation. Android-framework free. */
public final class PolyGeom {
  private PolyGeom() {}

  /**
   * Returns true iff the n-vertex polygon with vertices (xs[0],ys[0])..(xs[n-1],ys[n-1]) in cyclic
   * order is simple (no self-intersection) and convex, determined by consistent cross-product sign.
   */
  public static boolean isSimpleConvex(double[] xs, double[] ys, int n) {
    if (xs == null || ys == null || n < 3 || xs.length < n || ys.length < n) return false;
    int sign = 0;
    for (int i = 0; i < n; i++) {
      int a = i, b = (i + 1) % n, c = (i + 2) % n;
      double cross = (xs[b] - xs[a]) * (ys[c] - ys[b]) - (ys[b] - ys[a]) * (xs[c] - xs[b]);
      if (cross == 0.0) return false;
      int s = cross > 0 ? 1 : -1;
      if (sign == 0) sign = s;
      else if (sign != s) return false;
    }
    return true;
  }

  /**
   * Projects point (px, py) onto the infinite line through (ax, ay)→(bx, by).
   * Returns {px, py} unchanged if the line is degenerate (A == B).
   */
  public static float[] projectOntoLine(
      float px, float py, float ax, float ay, float bx, float by) {
    double dx = bx - ax, dy = by - ay;
    double len2 = dx * dx + dy * dy;
    if (len2 < 1e-12) return new float[]{px, py};
    double t = ((px - ax) * dx + (py - ay) * dy) / len2;
    return new float[]{(float) (ax + t * dx), (float) (ay + t * dy)};
  }

  /**
   * Maps a clockwise polygon index back to the internal vertex ID used by TrapezoidSelectionView.
   *
   * <p>Internal IDs: 0-3 = outer corners (TL/TR/BR/BL), 100+i = topInserted[i],
   * 200+i = bottomInserted[i], 300+j = rightInserted[j], 400+j = leftInserted[j].
   *
   * <p>Clockwise order: corners[0], topInserted[0..nTop-1], corners[1], rightInserted[0..nRight-1],
   * corners[2], bottomInserted[nBot-1..0], corners[3], leftInserted[nLeft-1..0].
   *
   * @return internal vertex ID, or -1 if cwIdx is out of range
   */
  public static int clockwiseIndexToInternalId(
      int cwIdx, int nTop, int nRight, int nBot, int nLeft) {
    if (cwIdx < 0) return -1;
    // corners[0]
    if (cwIdx == 0) return 0;
    // topInserted[0..nTop-1]
    if (cwIdx <= nTop) return 100 + (cwIdx - 1);
    // corners[1]
    if (cwIdx == nTop + 1) return 1;
    // rightInserted[0..nRight-1]
    if (cwIdx <= nTop + nRight + 1) return 300 + (cwIdx - nTop - 2);
    // corners[2]
    if (cwIdx == nTop + nRight + 2) return 2;
    // bottomInserted[nBot-1..0] (reversed)
    if (cwIdx <= nTop + nRight + nBot + 2) return 200 + (nBot - 1 - (cwIdx - nTop - nRight - 3));
    // corners[3]
    if (cwIdx == nTop + nRight + nBot + 3) return 3;
    // leftInserted[nLeft-1..0] (reversed)
    if (cwIdx <= nTop + nRight + nBot + nLeft + 3)
      return 400 + (nLeft - 1 - (cwIdx - nTop - nRight - nBot - 4));
    return -1;
  }

  /**
   * Returns a mapping from each CW edge index to its structurally-paired opposite edge index.
   *
   * <p>Edges on the top side pair with edges on the bottom side (reversed), and right pairs with
   * left (reversed). Each side has (n_side + 1) sub-segment edges. An edge at natural position k
   * on a side pairs with position k on the opposite side, using the inverted-offset convention that
   * accounts for the reversed traversal of bottom/left in CW order.
   *
   * <p>Pairing formula:
   * <ul>
   *   <li>Top edge at CW index k → bottom CW index = nTop + nRight + 2 + (nBot - k)
   *   <li>Right edge at CW index nTop + 1 + k → left CW index = nTop + nRight + nBot + 3 + (nLeft - k)
   * </ul>
   *
   * @return array of length (total CW edges) where result[i] = paired CW edge index
   */
  public static int[] getEdgeThroughlinePairs(int nTop, int nRight, int nBot, int nLeft) {
    int totalEdges = (nTop + 1) + (nRight + 1) + (nBot + 1) + (nLeft + 1);
    int[] pairs = new int[totalEdges];
    java.util.Arrays.fill(pairs, -1);

    // Top side: nTop+1 edges at CW indices 0..nTop
    // Bottom side: nBot+1 edges at CW indices (nTop+nRight+2)..(nTop+nRight+nBot+2)
    for (int k = 0; k <= nTop; k++) {
      int topIdx = k;
      int botIdx = nTop + nRight + 2 + (nBot - k);
      pairs[topIdx] = botIdx;
      pairs[botIdx] = topIdx;
    }

    // Right side: nRight+1 edges at CW indices (nTop+1)..(nTop+nRight+1)
    // Left side: nLeft+1 edges at CW indices (nTop+nRight+nBot+3)..(nTop+nRight+nBot+nLeft+3)
    for (int k = 0; k <= nRight; k++) {
      int rightIdx = nTop + 1 + k;
      int leftIdx = nTop + nRight + nBot + 3 + (nLeft - k);
      pairs[rightIdx] = leftIdx;
      pairs[leftIdx] = rightIdx;
    }

    return pairs;
  }
}

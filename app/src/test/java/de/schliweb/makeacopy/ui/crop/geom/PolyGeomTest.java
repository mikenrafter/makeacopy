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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** JVM unit tests for {@link PolyGeom}. */
public class PolyGeomTest {

  // ---------------------------------------------------------------------------
  // isSimpleConvex
  // ---------------------------------------------------------------------------

  @Test
  public void isSimpleConvex_validConvexQuadClockwise_returnsTrue() {
    // Clockwise rectangle: TL→TR→BR→BL
    double[] xs = {0, 100, 100, 0};
    double[] ys = {0, 0, 60, 60};
    assertTrue(PolyGeom.isSimpleConvex(xs, ys, 4));
  }

  @Test
  public void isSimpleConvex_validConvexQuadCounterClockwise_returnsTrue() {
    // Counter-clockwise rectangle: TL→BL→BR→TR
    double[] xs = {0, 0, 100, 100};
    double[] ys = {0, 60, 60, 0};
    assertTrue(PolyGeom.isSimpleConvex(xs, ys, 4));
  }

  @Test
  public void isSimpleConvex_collinearTriple_returnsFalse() {
    // Three collinear points on the top edge
    double[] xs = {0, 50, 100, 100, 0};
    double[] ys = {0, 0, 0, 60, 60};
    assertFalse(PolyGeom.isSimpleConvex(xs, ys, 5));
  }

  @Test
  public void isSimpleConvex_selfIntersecting_returnsFalse() {
    // Bowtie / figure-eight: TL→BR→TR→BL
    double[] xs = {0, 100, 100, 0};
    double[] ys = {0, 60, 0, 60};
    assertFalse(PolyGeom.isSimpleConvex(xs, ys, 4));
  }

  @Test
  public void isSimpleConvex_triangle_returnsTrue() {
    double[] xs = {0, 100, 50};
    double[] ys = {0, 0, 80};
    assertTrue(PolyGeom.isSimpleConvex(xs, ys, 3));
  }

  @Test
  public void isSimpleConvex_convexHexagon_returnsTrue() {
    // Regular hexagon (clockwise approximation)
    int n = 6;
    double[] xs = new double[n];
    double[] ys = new double[n];
    for (int i = 0; i < n; i++) {
      double angle = -2 * Math.PI * i / n; // clockwise
      xs[i] = 100 + 50 * Math.cos(angle);
      ys[i] = 100 + 50 * Math.sin(angle);
    }
    assertTrue(PolyGeom.isSimpleConvex(xs, ys, n));
  }

  @Test
  public void isSimpleConvex_nLessThan3_returnsFalse() {
    assertFalse(PolyGeom.isSimpleConvex(new double[]{0, 1}, new double[]{0, 1}, 2));
    assertFalse(PolyGeom.isSimpleConvex(new double[]{0}, new double[]{0}, 1));
    assertFalse(PolyGeom.isSimpleConvex(new double[0], new double[0], 0));
  }

  @Test
  public void isSimpleConvex_nullInputs_returnsFalse() {
    assertFalse(PolyGeom.isSimpleConvex(null, new double[]{0, 1, 2}, 3));
    assertFalse(PolyGeom.isSimpleConvex(new double[]{0, 1, 2}, null, 3));
  }

  // ---------------------------------------------------------------------------
  // clockwiseIndexToInternalId
  // ---------------------------------------------------------------------------

  @Test
  public void clockwiseIndexToInternalId_noInserts_4vertex() {
    // 4 vertices, no inserts: cw order = 0,1,2,3
    assertEquals(0, PolyGeom.clockwiseIndexToInternalId(0, 0, 0, 0, 0));
    assertEquals(1, PolyGeom.clockwiseIndexToInternalId(1, 0, 0, 0, 0));
    assertEquals(2, PolyGeom.clockwiseIndexToInternalId(2, 0, 0, 0, 0));
    assertEquals(3, PolyGeom.clockwiseIndexToInternalId(3, 0, 0, 0, 0));
    assertEquals(-1, PolyGeom.clockwiseIndexToInternalId(4, 0, 0, 0, 0));
  }

  @Test
  public void clockwiseIndexToInternalId_6vertex_1top_1bot() {
    // nTop=1, nRight=0, nBot=1, nLeft=0
    // Order: corners[0], topInserted[0], corners[1], corners[2], bottomInserted[0], corners[3]
    // cwIdx: 0 → 0 (corners[0])
    //        1 → 100 (topInserted[0])
    //        2 → 1 (corners[1])
    //        3 → 2 (corners[2])
    //        4 → 200 (bottomInserted[0], reversed from list[0])
    //        5 → 3 (corners[3])
    assertEquals(0,   PolyGeom.clockwiseIndexToInternalId(0, 1, 0, 1, 0));
    assertEquals(100, PolyGeom.clockwiseIndexToInternalId(1, 1, 0, 1, 0));
    assertEquals(1,   PolyGeom.clockwiseIndexToInternalId(2, 1, 0, 1, 0));
    assertEquals(2,   PolyGeom.clockwiseIndexToInternalId(3, 1, 0, 1, 0));
    assertEquals(200, PolyGeom.clockwiseIndexToInternalId(4, 1, 0, 1, 0));
    assertEquals(3,   PolyGeom.clockwiseIndexToInternalId(5, 1, 0, 1, 0));
    assertEquals(-1,  PolyGeom.clockwiseIndexToInternalId(6, 1, 0, 1, 0));
  }

  @Test
  public void clockwiseIndexToInternalId_8vertex_1top_1bot_1right_1left() {
    // nTop=1, nRight=1, nBot=1, nLeft=1 → total 8
    // cw: 0=corners[0], 1=topInserted[0](100), 2=corners[1], 3=rightInserted[0](300),
    //     4=corners[2], 5=bottomInserted[0](200, reversed so index 0), 6=corners[3],
    //     7=leftInserted[0](400, reversed so index 0)
    assertEquals(0,   PolyGeom.clockwiseIndexToInternalId(0, 1, 1, 1, 1));
    assertEquals(100, PolyGeom.clockwiseIndexToInternalId(1, 1, 1, 1, 1));
    assertEquals(1,   PolyGeom.clockwiseIndexToInternalId(2, 1, 1, 1, 1));
    assertEquals(300, PolyGeom.clockwiseIndexToInternalId(3, 1, 1, 1, 1));
    assertEquals(2,   PolyGeom.clockwiseIndexToInternalId(4, 1, 1, 1, 1));
    assertEquals(200, PolyGeom.clockwiseIndexToInternalId(5, 1, 1, 1, 1));
    assertEquals(3,   PolyGeom.clockwiseIndexToInternalId(6, 1, 1, 1, 1));
    assertEquals(400, PolyGeom.clockwiseIndexToInternalId(7, 1, 1, 1, 1));
    assertEquals(-1,  PolyGeom.clockwiseIndexToInternalId(8, 1, 1, 1, 1));
  }

  @Test
  public void clockwiseIndexToInternalId_negativeIndex_returnsMinusOne() {
    assertEquals(-1, PolyGeom.clockwiseIndexToInternalId(-1, 0, 0, 0, 0));
  }

  // ---------------------------------------------------------------------------
  // projectOntoLine
  // ---------------------------------------------------------------------------

  @Test
  public void projectOntoLine_horizontalLine_pointAbove_projectsToLineY() {
    // Line: (0,10) → (100,10); point at (50, 0) should project to (50, 10)
    float[] result = PolyGeom.projectOntoLine(50f, 0f, 0f, 10f, 100f, 10f);
    assertEquals(50f, result[0], 1e-4f);
    assertEquals(10f, result[1], 1e-4f);
  }

  @Test
  public void projectOntoLine_diagonalLine_projectsCorrectly() {
    // Line: (0,0) → (4,4); point at (3,1).
    // t = ((3-0)*4 + (1-0)*4) / (16+16) = (12+4)/32 = 0.5
    // proj = (0 + 0.5*4, 0 + 0.5*4) = (2, 2)
    float[] result = PolyGeom.projectOntoLine(3f, 1f, 0f, 0f, 4f, 4f);
    assertEquals(2f, result[0], 1e-4f);
    assertEquals(2f, result[1], 1e-4f);
  }

  @Test
  public void projectOntoLine_degenerateLine_returnsPointUnchanged() {
    // A == B → degenerate line; should return P unchanged
    float[] result = PolyGeom.projectOntoLine(7f, 3f, 5f, 5f, 5f, 5f);
    assertEquals(7f, result[0], 1e-4f);
    assertEquals(3f, result[1], 1e-4f);
  }

  // ---------------------------------------------------------------------------
  // getEdgeThroughlinePairs
  // ---------------------------------------------------------------------------

  @Test
  public void getEdgeThroughlinePairs_simpleQuad() {
    // nTop=0, nRight=0, nBot=0, nLeft=0 → 4 edges, 0↔2 and 1↔3
    int[] pairs = PolyGeom.getEdgeThroughlinePairs(0, 0, 0, 0);
    assertEquals(4, pairs.length);
    assertEquals(2, pairs[0]); assertEquals(3, pairs[1]);
    assertEquals(0, pairs[2]); assertEquals(1, pairs[3]);
  }

  @Test
  public void getEdgeThroughlinePairs_sixVertex() {
    // nTop=1, nRight=0, nBot=1, nLeft=0 → 6 edges
    // A(0)↔E(4), B(1)↔D(3), C(2)↔F(5)
    int[] pairs = PolyGeom.getEdgeThroughlinePairs(1, 0, 1, 0);
    assertEquals(6, pairs.length);
    assertEquals(4, pairs[0]); assertEquals(3, pairs[1]); assertEquals(5, pairs[2]);
    assertEquals(1, pairs[3]); assertEquals(0, pairs[4]); assertEquals(2, pairs[5]);
  }

  @Test
  public void getEdgeThroughlinePairs_symmetry() {
    // Verify pairs[pairs[i]] == i for all i
    int[] pairs = PolyGeom.getEdgeThroughlinePairs(2, 1, 2, 1);
    for (int i = 0; i < pairs.length; i++) {
      if (pairs[i] >= 0) assertEquals(i, pairs[pairs[i]]);
    }
  }

  @Test
  public void clockwiseIndexToInternalId_2top_2bot_reversesMappingCorrectly() {
    // nTop=2, nRight=0, nBot=2, nLeft=0 → total 8
    // cw: 0=corners[0], 1=topInserted[0](100), 2=topInserted[1](101), 3=corners[1],
    //     4=corners[2], 5=bottomInserted[1](201), 6=bottomInserted[0](200), 7=corners[3]
    assertEquals(0,   PolyGeom.clockwiseIndexToInternalId(0, 2, 0, 2, 0));
    assertEquals(100, PolyGeom.clockwiseIndexToInternalId(1, 2, 0, 2, 0));
    assertEquals(101, PolyGeom.clockwiseIndexToInternalId(2, 2, 0, 2, 0));
    assertEquals(1,   PolyGeom.clockwiseIndexToInternalId(3, 2, 0, 2, 0));
    assertEquals(2,   PolyGeom.clockwiseIndexToInternalId(4, 2, 0, 2, 0));
    // bottom reversed: bottomInserted[1] first (index 1 → 200+1=201)
    assertEquals(201, PolyGeom.clockwiseIndexToInternalId(5, 2, 0, 2, 0));
    assertEquals(200, PolyGeom.clockwiseIndexToInternalId(6, 2, 0, 2, 0));
    assertEquals(3,   PolyGeom.clockwiseIndexToInternalId(7, 2, 0, 2, 0));
    assertEquals(-1,  PolyGeom.clockwiseIndexToInternalId(8, 2, 0, 2, 0));
  }
}

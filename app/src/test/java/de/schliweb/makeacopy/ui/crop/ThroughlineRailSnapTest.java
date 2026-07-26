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

import de.schliweb.makeacopy.ui.crop.geom.ThroughlineRailSnap;
import org.junit.Test;

/**
 * Unit tests for {@link ThroughlineRailSnap}.
 *
 * <p>Setup: anchor (drag-start) at (100,0), opposite vertex at (0,0).
 * Rail direction: anchor - opposite = (100,0) → horizontal.
 */
public class ThroughlineRailSnapTest {

  // Common geometry
  private static final float OX = 100f, OY = 0f;   // anchor (drag-start)
  private static final float OPPX = 0f, OPPY = 0f; // opposite vertex

  private static final float DELTA = 0.01f;

  @Test
  public void evaluate_noSnap_candidateOrthogonalToThroughline() {
    // Throughline is horizontal. Candidate is directly above anchor (90° off) → no snap.
    float cx = OX;
    float cy = OY + 50f;

    ThroughlineRailSnap.Result r = ThroughlineRailSnap.evaluate(OX, OY, OPPX, OPPY, cx, cy);

    assertFalse(r.snapped);
    assertEquals(cx, r.x, DELTA);
    assertEquals(cy, r.y, DELTA);
  }

  @Test
  public void evaluate_snaps_whenNearThroughlineDirection() {
    // Throughline is horizontal. Candidate is nearly horizontal: 0.5° off.
    double angleRad = Math.toRadians(0.5);
    float len = 60f;
    float cx = OX + len * (float) Math.cos(angleRad);
    float cy = OY + len * (float) Math.sin(angleRad);

    ThroughlineRailSnap.Result r = ThroughlineRailSnap.evaluate(OX, OY, OPPX, OPPY, cx, cy);

    assertTrue(r.snapped);
    // Projected onto the horizontal throughline through anchor → y = OY
    assertEquals(OY, r.y, DELTA);
    // x should be approximately cx (slight projection)
    assertEquals(cx, r.x, 1.0f);
  }

  @Test
  public void evaluate_projectsOntoInfiniteLine() {
    // Candidate is past the anchor, beyond the opposite vertex direction.
    // Rail direction is (1,0). Candidate at large positive x (past anchor from opposite).
    double smallAngle = Math.toRadians(0.3);
    float len = 200f;
    float cx = OX + len * (float) Math.cos(smallAngle);
    float cy = OY + len * (float) Math.sin(smallAngle);

    ThroughlineRailSnap.Result r = ThroughlineRailSnap.evaluate(OX, OY, OPPX, OPPY, cx, cy);

    assertTrue(r.snapped);
    // Should project onto horizontal line: y = OY
    assertEquals(OY, r.y, DELTA);
  }

  @Test
  public void evaluate_degenerateLine_anchorEqualsOpposite() {
    // Anchor == opposite → degenerate throughline → return candidate unchanged, no snap.
    float cx = OX + 30f;
    float cy = OY + 20f;

    ThroughlineRailSnap.Result r = ThroughlineRailSnap.evaluate(OX, OY, OX, OY, cx, cy);

    assertFalse(r.snapped);
    assertEquals(cx, r.x, DELTA);
    assertEquals(cy, r.y, DELTA);
  }
}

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

import de.schliweb.makeacopy.ui.crop.geom.ParallelRailSnap;
import org.junit.Test;

/**
 * Unit tests for {@link ParallelRailSnap}.
 *
 * <p>Setup: previous vertex at (0,0), drag-start (anchor) at (100,0), next vertex at (100,100).
 * Rail 0 (incoming) direction: (100-0, 0-0) = (1,0) → horizontal.
 * Rail 1 (outgoing) direction: (100-100, 100-0) = (0,1) → vertical.
 */
public class ParallelRailSnapTest {

  // Common geometry
  private static final float PX = 0f, PY = 0f;     // previous vertex
  private static final float OX = 100f, OY = 0f;   // drag-start anchor
  private static final float NX = 100f, NY = 100f; // next vertex

  private static final float DELTA = 0.01f;

  @Test
  public void evaluate_noSnapFarFromRails() {
    // Candidate at 45° from anchor — far from both rails (horizontal and vertical)
    // 45° is 43.5° from each rail, well beyond 1.5°
    float cx = OX + 50f, cy = OY + 50f;
    ParallelRailSnap.Result r = ParallelRailSnap.evaluate(PX, PY, OX, OY, NX, NY, cx, cy);
    assertEquals(-1, r.snappedRailIndex);
    assertEquals(cx, r.x, DELTA);
    assertEquals(cy, r.y, DELTA);
  }

  @Test
  public void evaluate_snapsToRail0_whenNearIncomingEdgeDirection() {
    // Rail 0 is horizontal (direction (1,0)). Candidate is almost horizontal: angle ~0.5°.
    double angleDeg = 0.5;
    double angleRad = Math.toRadians(angleDeg);
    float len = 80f;
    float cx = OX + len * (float) Math.cos(angleRad);
    float cy = OY + len * (float) Math.sin(angleRad);

    ParallelRailSnap.Result r = ParallelRailSnap.evaluate(PX, PY, OX, OY, NX, NY, cx, cy);

    assertEquals(0, r.snappedRailIndex);
    // Projected onto horizontal line y=OY
    assertEquals(OY, r.y, DELTA);
    // x should be approximately cx projected onto horizontal through anchor
    assertEquals(OX + len * (float) Math.cos(angleRad), r.x, 1.0f);
  }

  @Test
  public void evaluate_snapsToRail1_whenNearOutgoingEdgeDirection() {
    // Rail 1 is vertical (direction (0,1)). Candidate is almost vertical: angle ~0.5°.
    double angleDeg = 0.5;
    double angleRad = Math.toRadians(angleDeg);
    float len = 60f;
    // Nearly vertical: small x offset, large y offset
    float cx = OX + len * (float) Math.sin(angleRad);
    float cy = OY + len * (float) Math.cos(angleRad);

    ParallelRailSnap.Result r = ParallelRailSnap.evaluate(PX, PY, OX, OY, NX, NY, cx, cy);

    assertEquals(1, r.snappedRailIndex);
    // Projected onto vertical line x=OX
    assertEquals(OX, r.x, DELTA);
    // y should be close to cy
    assertEquals(cy, r.y, 1.0f);
  }

  @Test
  public void evaluate_snapsToBetterRail_whenBothQualify() {
    // A candidate at a very small angle (0.3°) from horizontal (rail 0) and 89.7° from rail 1.
    // Only rail 0 qualifies within 1.5°. But let's make a scenario where both qualify:
    // If prev→anchor is (1,0) and anchor→next is also (1,0), then both rails are parallel.
    // Candidate along (1,0.01) is within 1.5° of both. Rail 0 deviation is slightly less.
    float px2 = 0f, py2 = 0f;
    float ox2 = 100f, oy2 = 0f;
    float nx2 = 200f, ny2 = 0f; // next vertex continues in the same direction as incoming

    // Rail 0 direction: (1,0); Rail 1 direction: (1,0). Both rails are the same.
    // Candidate: slightly off horizontal
    double smallAngleRad = Math.toRadians(0.5);
    float len = 50f;
    float cx = ox2 + len * (float) Math.cos(smallAngleRad);
    float cy = oy2 + len * (float) Math.sin(smallAngleRad);

    ParallelRailSnap.Result r = ParallelRailSnap.evaluate(px2, py2, ox2, oy2, nx2, ny2, cx, cy);

    // Both rails qualify (same direction), should snap to rail 0 (tied = prefer rail 0)
    assertEquals(0, r.snappedRailIndex);
    // Should project onto horizontal line y=oy2
    assertEquals(oy2, r.y, DELTA);
  }

  @Test
  public void evaluate_projectsOntoLineNotSegment() {
    // Candidate is BEHIND the anchor in rail 0 direction (negative t).
    // Rail 0 is horizontal (direction prev→anchor = +x). Candidate at x < OX but nearly on rail.
    double smallAngle = Math.toRadians(0.5);
    float len = 70f;
    // Negative x direction from anchor: this is anti-parallel to rail 0, but parallelDeltaDeg
    // is undirected (uses abs dot), so deviation is still small.
    float cx = OX - len * (float) Math.cos(smallAngle);
    float cy = OY + len * (float) Math.sin(smallAngle);

    ParallelRailSnap.Result r = ParallelRailSnap.evaluate(PX, PY, OX, OY, NX, NY, cx, cy);

    // Should snap to rail 0 (horizontal) since deviation is small
    assertEquals(0, r.snappedRailIndex);
    // Projected y should be OY
    assertEquals(OY, r.y, DELTA);
    // x can be negative offset from anchor — projection on infinite line, not segment
    assertEquals(OX - len * (float) Math.cos(smallAngle), r.x, 1.0f);
  }
}

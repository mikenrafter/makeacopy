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

public enum EdgeAdjustmentMode {
  /** Perp-drag translates the edge; tangential drag scales it from the anchor midpoint (default). */
  PERP_RAIL_SCALE,
  /** Inverse: tangential drag translates; perp-drag scales from anchor midpoint. */
  PARALLEL_RAIL_SCALE,
  /**
   * Throughline rail: translate along the line from this edge's midpoint to its structurally-paired
   * opposite edge's midpoint ({@code PolyGeom.getEdgeThroughlinePairs}); alt axis scales. Only the
   * active edge's two endpoints move — the opposite edge is a rail reference only.
   */
  THROUGHLINE_RAIL_SCALE,
  /** Free 2-D drag: edge midpoint translates both endpoints in any direction (was FREEFORM). */
  FREE;

  public EdgeAdjustmentMode next() {
    EdgeAdjustmentMode[] v = values();
    return v[(ordinal() + 1) % v.length];
  }
}

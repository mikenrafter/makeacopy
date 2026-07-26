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

/**
 * Controls the angle-snapping behaviour of the crop trapezoid. Declaration order matches the
 * toggle cycle in the toolbar:
 * {@code FREE → RIGHT_ANGLE → PARALLELOGRAM → PARALLEL_RAIL → THROUGHLINE_RAIL → FREE}.
 */
public enum AngleSnapMode {
  /** No angle constraint: corners and edges move freely. */
  FREE,
  /**
   * Snap-to-right-angle: edges are snapped to the nearest 0°/90° axis when within the engagement
   * threshold (see {@link de.schliweb.makeacopy.ui.crop.geom.RightAngleSnap}).
   */
  RIGHT_ANGLE,
  /**
   * Parallelogram angle-snap: the actively adjusted edge is snapped to the same angle as its
   * opposing edge ({@code opposite(i) = (i + n/2) % n}; for the outer quad, 0↔2 and 1↔3). Opposing
   * edges are not translated in lockstep.
   */
  PARALLELOGRAM,
  /**
   * Parallel-rail snap: when dragging a corner, constrains it to slide along one of the two rails
   * defined by the adjacent edge directions at drag-start (incoming or outgoing). Snaps to the
   * closer rail when within the engagement threshold.
   */
  PARALLEL_RAIL,
  /**
   * Throughline-rail snap: when dragging a corner, constrains it to slide along the line passing
   * through the drag-start position and the opposite vertex, i.e. the diagonal throughline.
   */
  THROUGHLINE_RAIL;

  /** Returns the next mode in the toolbar toggle cycle. */
  public AngleSnapMode next() {
    AngleSnapMode[] values = values();
    return values[(ordinal() + 1) % values.length];
  }
}

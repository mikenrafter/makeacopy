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
 * toggle cycle in the toolbar: {@code FREE → RIGHT_ANGLE → PARALLELOGRAM → FREE}.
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
   * Parallelogram constraint: opposite edges are always kept parallel. Dragging any edge
   * translates the opposite edge by the same delta; dragging a corner moves the opposite corner
   * by the same delta so all four interior angles are preserved as-is.
   */
  PARALLELOGRAM;

  /** Returns the next mode in the toolbar toggle cycle. */
  public AngleSnapMode next() {
    AngleSnapMode[] values = values();
    return values[(ordinal() + 1) % values.length];
  }
}

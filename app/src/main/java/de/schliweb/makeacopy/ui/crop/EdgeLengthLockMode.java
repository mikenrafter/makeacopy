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
 * Controls which pair of edges has its length locked during corner-drag interactions. When a pair
 * is locked, dragging a corner is constrained to a circular arc whose radius equals the locked
 * edge length, so that edge cannot shorten or lengthen.
 */
public enum EdgeLengthLockMode {
  /** No length constraint: corners move freely (default). */
  NONE,
  /**
   * Lock the horizontal (top and bottom) edge lengths. Dragging a corner is constrained to a
   * circle centred on its horizontal neighbour with radius equal to the locked edge length.
   */
  LOCK_HORIZONTAL,
  /**
   * Lock the vertical (left and right) edge lengths. Dragging a corner is constrained to a
   * circle centred on its vertical neighbour.
   */
  LOCK_VERTICAL,
  /**
   * Freeform edge drag: edge midpoint handles translate both endpoints freely in 2D (no
   * rail/scale direction detection). Applies to outer and inner edges. Corner drag is unconstrained.
   */
  FREEFORM
}

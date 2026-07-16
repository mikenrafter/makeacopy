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
 * Active interaction mode for the crop view. Determines how touch events are interpreted in
 * {@link TrapezoidSelectionView}. Only one mode is active at a time; {@link #STANDARD} is the
 * default and encompasses all existing corner-drag and edge-translate behaviours.
 */
public enum CropInteractionMode {
  /** Default: corner drag, edge parallel-translate, pan/zoom. All existing interactions. */
  STANDARD,
  /**
   * Add-Vertex mode: tapping on an outer edge bisects it with a new control vertex. The mirrored
   * vertex on the opposing edge is inserted automatically at the same parametric position. No
   * corner/edge dragging is possible while this mode is active.
   */
  ADD_VERTEX,
  /**
   * Remove-Vertex mode: tapping on an inner grid edge removes the associated vertex pair from
   * both outer edge lists. No corner/edge dragging while active.
   */
  REMOVE_VERTEX,
  /**
   * Scale-Edges mode: all edge midpoints (outer and inner) become scale handles. Dragging a
   * midpoint along the edge's axis scales that edge's length; dragging perpendicular scales the
   * neighbouring edges' spacing. No corner/edge translate while active.
   */
  SCALE_EDGES,
  /**
   * Columnar-Split mode: all corners and edges are locked. Tapping an inner vertical grid edge
   * toggles it as a post-deskew OCR column boundary. Horizontal inner edges are not selectable.
   */
  COLUMNAR_SPLIT
}

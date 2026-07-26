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

import androidx.annotation.Nullable;
import java.util.ArrayDeque;

/**
 * One reusable crop-shape preset: the last known polygon plus its undo/redo stacks.
 *
 * <p>Used while batch-scanning (e.g. left/right book pages) so the user can keep several shapes
 * and switch between them. History lifetime matches the single-shape case: stacks are cleared
 * when a new scan arrives (see {@link CropFragment}'s clearHistory path) and capped at the same
 * size as {@link TrapezoidSelectionView}'s in-view history.
 */
public final class CropShapeSlot {

  /** Last polygon captured for this slot; {@code null} until the slot has been saved once. */
  @Nullable public CropPolygonState polygon;

  public final ArrayDeque<CropPolygonState> undo = new ArrayDeque<>();
  public final ArrayDeque<CropPolygonState> redo = new ArrayDeque<>();

  public void clearHistory() {
    undo.clear();
    redo.clear();
  }
}

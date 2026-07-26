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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores {@code n} crop-shape presets for batch reuse (book left/right pages, etc.).
 *
 * <p>Defaults to a single slot that is reused across pages (same behaviour as before). The user
 * can add more slots; each keeps its own polygon and undo/redo history.
 */
public final class CropShapeStore {

  /** Soft cap so the toolbar chip strip stays usable. */
  public static final int MAX_SHAPES = 8;

  private final ArrayList<CropShapeSlot> slots = new ArrayList<>();
  private int selectedIndex = 0;

  public CropShapeStore() {
    slots.add(new CropShapeSlot());
  }

  public int size() {
    return slots.size();
  }

  public int getSelectedIndex() {
    return selectedIndex;
  }

  @NonNull
  public CropShapeSlot getSelected() {
    return slots.get(selectedIndex);
  }

  @NonNull
  public CropShapeSlot get(int index) {
    return slots.get(index);
  }

  @NonNull
  public List<CropShapeSlot> getSlots() {
    return Collections.unmodifiableList(slots);
  }

  public boolean canAdd() {
    return slots.size() < MAX_SHAPES;
  }

  /**
   * Selects {@code index}. Caller must persist the previously active view state into the old slot
   * before calling this, then apply the newly selected slot to the view.
   */
  public void select(int index) {
    if (index < 0 || index >= slots.size()) {
      throw new IndexOutOfBoundsException("shape index " + index + " of " + slots.size());
    }
    selectedIndex = index;
  }

  /**
   * Appends a new slot seeded with {@code seedPolygon} (may be {@code null}) and empty history,
   * then selects it. Returns the new index, or {@code -1} if at capacity.
   */
  public int addShape(@Nullable CropPolygonState seedPolygon) {
    if (!canAdd()) return -1;
    CropShapeSlot slot = new CropShapeSlot();
    slot.polygon = seedPolygon;
    slots.add(slot);
    selectedIndex = slots.size() - 1;
    return selectedIndex;
  }

  /** Clears undo/redo for every slot (matches single-shape clear-on-new-scan lifetime). */
  public void clearAllHistories() {
    for (CropShapeSlot slot : slots) {
      slot.clearHistory();
    }
  }

  /** Resets to a single empty slot (e.g. end of a batch session). */
  public void reset() {
    slots.clear();
    slots.add(new CropShapeSlot());
    selectedIndex = 0;
  }
}

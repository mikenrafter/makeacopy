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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Snapshot of the full polygon state from {@link TrapezoidSelectionView}, including the four
 * outer corners plus any inserted edge vertices and columnar-split markers. This object is the
 * authoritative contract between the crop screen and downstream consumers (OCR, warp engine,
 * re-edit restore).
 *
 * <p>All coordinate fields use the same relative (0..1) convention as {@code
 * TrapezoidSelectionView.relativeCorners}: each {@code float[2]} is {@code {xFraction,
 * yFraction}} of the view dimensions at the time the state was captured.
 *
 * <p>Vertex pair cap: at most 2 inserted pairs per axis direction (top/bottom, left/right),
 * yielding a maximum of 12 control points total.
 */
public class CropPolygonState {

  /**
   * The four outer corners in relative view coordinates, order [TL, TR, BR, BL]. Each element is
   * a {@code float[2]} of {@code {xFraction, yFraction}}.
   */
  public float[][] relativeCorners;

  /**
   * Inserted vertices on the top outer edge, sorted left-to-right by parametric position.
   * 0–2 entries; always the same count as {@link #bottomInserted}.
   */
  public List<float[]> topInserted = new ArrayList<>();

  /**
   * Inserted vertices on the bottom outer edge, sorted left-to-right. Mirrors {@link #topInserted}
   * at the same parametric positions.
   */
  public List<float[]> bottomInserted = new ArrayList<>();

  /**
   * Inserted vertices on the right outer edge, sorted top-to-bottom. 0–2 entries; always the
   * same count as {@link #leftInserted}.
   */
  public List<float[]> rightInserted = new ArrayList<>();

  /**
   * Inserted vertices on the left outer edge, sorted top-to-bottom. Mirrors {@link #rightInserted}
   * at the same parametric positions.
   */
  public List<float[]> leftInserted = new ArrayList<>();

  /**
   * Indices into {@link #topInserted}/{@link #bottomInserted} that are marked as post-deskew OCR
   * column-split boundaries. The corresponding vertical inner edges will be used to slice the
   * warped image into columns before OCR. Horizontal inner edges are never marked.
   *
   * <p>When this set is non-empty, the automatic {@code ColumnDetector} is bypassed for this scan.
   */
  public Set<Integer> columnSplitIndices = new HashSet<>();

  /**
   * Pixel widths of each output column in the warped image, left→right. Populated by {@code
   * OpenCVUtils.applyPerspectiveCorrectionWithPolygon}; {@code null} until that method has run.
   * Used by {@code OCRFragment.sliceAtManualSplits} to determine column X positions.
   */
  public float[] columnWidths;

  /** Returns true if no extra vertices have been inserted on any edge. */
  public boolean isSimpleQuad() {
    return topInserted.isEmpty() && rightInserted.isEmpty();
  }

  /** Deep-copies this state so slots / history stacks own independent data. */
  public CropPolygonState copy() {
    CropPolygonState out = new CropPolygonState();
    if (relativeCorners != null) {
      out.relativeCorners = new float[relativeCorners.length][2];
      for (int i = 0; i < relativeCorners.length; i++) {
        out.relativeCorners[i][0] = relativeCorners[i][0];
        out.relativeCorners[i][1] = relativeCorners[i][1];
      }
    }
    for (float[] p : topInserted) out.topInserted.add(new float[] {p[0], p[1]});
    for (float[] p : bottomInserted) out.bottomInserted.add(new float[] {p[0], p[1]});
    for (float[] p : rightInserted) out.rightInserted.add(new float[] {p[0], p[1]});
    for (float[] p : leftInserted) out.leftInserted.add(new float[] {p[0], p[1]});
    out.columnSplitIndices.addAll(columnSplitIndices);
    if (columnWidths != null) {
      out.columnWidths = columnWidths.clone();
    }
    return out;
  }
}

/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.profiles;

/**
 * Plain-old Java object that captures a complete snapshot of all user preferences. Serialized to
 * and from JSON via Gson when persisting a {@link de.schliweb.makeacopy.data.library.SettingsProfileEntity}.
 *
 * <p>{@code schemaVersion} is used by {@link SettingsSnapshotHelper#applyToPrefs} to handle
 * graceful upgrades from older exports. Current schema version is {@code 2} (schema 1 used a
 * legacy boolean for angle snap; schema 2 stores the {@code AngleSnapMode} enum name).
 */
public class SettingsSnapshot {

  // ── Schema version ────────────────────────────────────────────────────────
  /** Increment this when adding fields that require migration logic on import. */
  public int schemaVersion = 2;

  // ── export_options SharedPreferences ──────────────────────────────────────
  /** Key: {@code include_ocr} */
  public boolean includeOcr;

  /** Key: {@code export_as_jpeg} */
  public boolean exportAsJpeg;

  /** Key: {@code skip_ocr} */
  public boolean skipOcr;

  /**
   * Key: {@code pdf_bw_mode} — stored as the string value (e.g. "CLASSIC", "ROBUST",
   * "GRAYSCALE"), or {@code null} for color.
   */
  public String pdfBwMode;

  /** Key: {@code pdf_preset} — {@link de.schliweb.makeacopy.utils.export.PdfQualityPreset} name. */
  public String pdfPreset;

  /** Key: {@code page_format} — {@link de.schliweb.makeacopy.utils.export.PageFormat} name. */
  public String pageFormat;

  /**
   * Key: {@code pdf_text_layer_mode} — {@link de.schliweb.makeacopy.utils.export.PdfCreator.TextLayerMode}
   * name.
   */
  public String pdfTextLayerMode;

  /**
   * Key: {@code jpeg_mode} — {@link de.schliweb.makeacopy.utils.export.jpeg.JpegExportOptions.Mode}
   * name.
   */
  public String jpegMode;

  /** Key: {@code jpeg_output_grayscale} */
  public boolean jpegOutputGrayscale;

  /**
   * Key: {@code document_cleanup_mode} — {@link de.schliweb.makeacopy.utils.image.DocumentCleanupMode}
   * name.
   */
  public String documentCleanupMode;

  /** Key: {@code inbox_enabled} */
  public boolean inboxEnabled;

  /** Key: {@code inbox_uri} */
  public String inboxUri;

  /** Key: {@code inbox_filename_template} */
  public String inboxFilenameTemplate;

  /** Key: {@code inbox_auto_new_scan} */
  public boolean inboxAutoNewScan;

  // ── crop_options SharedPreferences ────────────────────────────────────────
  /**
   * Key: {@code aspect} — {@link de.schliweb.makeacopy.ui.crop.CropAspectRatio} name.
   */
  public String cropAspect;

  /** Key: {@code aspect_custom_w} */
  public float cropCustomW;

  /** Key: {@code aspect_custom_h} */
  public float cropCustomH;

  /**
   * Key: {@code angle_snap_mode} — {@link de.schliweb.makeacopy.ui.crop.AngleSnapMode} name.
   * (Schema v2+; in schema v1 this was the boolean {@code snap_right_angle}.)
   */
  public String angleSnapMode;

  /**
   * Key: {@code edge_length_lock_mode} — {@link de.schliweb.makeacopy.ui.crop.EdgeLengthLockMode}
   * name.
   */
  public String edgeLengthLockMode;

  // ── export_options SharedPreferences (OCR / PaddleOCR) ───────────────────
  /**
   * Key: {@code pref_ocr_paddle_enabled} — stored in the same {@code export_options} file as
   * {@link de.schliweb.makeacopy.utils.ocr.PaddleOcrPrefs}.
   */
  public boolean paddleOcrEnabled;

  // ── export_options SharedPreferences (camera options) ────────────────────
  /** Key: {@code skip_cropping} */
  public boolean skipCropping;

  /** Key: {@code skip_edge_detection} */
  public boolean skipEdgeDetection;

  /** Key: {@code analysis_enabled} */
  public boolean analysisEnabled;

  /** Key: {@code accessibility_mode} */
  public boolean accessibilityMode;

  /** Key: {@code exposure_compensation_enabled} */
  public boolean exposureCompensationEnabled;

  /** Key: {@code manual_focus_enabled} */
  public boolean manualFocusEnabled;

  /** Key: {@code focus_quality_indicator_enabled} */
  public boolean focusQualityIndicatorEnabled;

  /** Key: {@code camera_zoom_ratio} */
  public float cameraZoomRatio;

  /** Key: {@code exposure_compensation_index} */
  public int exposureCompensationIndex;

  /** Key: {@code manual_focus_progress} */
  public int manualFocusProgress;

  /** Key: {@code manual_focus_position} */
  public int manualFocusPosition;

  // ── export_options SharedPreferences (OCR options) ────────────────────────
  /** Key: {@code ocr_language} */
  public String ocrLanguage;

  /** Key: {@code ocr_prep_mode} — 0=Original, 1=Quick, 2=Robust */
  public int ocrPrepMode;

  /** Key: {@code ocr_auto_rotate_apply_export} */
  public boolean ocrAutoRotateApplyExport;

  /** Key: {@code layout_analysis} */
  public boolean layoutAnalysis;

  /** Key: {@code ocr_post_processing} */
  public boolean ocrPostProcessing;

  /** Key: {@code paddle_best_ocr} — use Paddle "best" model instead of "det" model. */
  public boolean paddleBestOcr;
}

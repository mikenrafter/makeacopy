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

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.Gson;
import de.schliweb.makeacopy.ui.crop.CropPrefsHelper;
import de.schliweb.makeacopy.ui.export.ExportPrefsHelper;
import de.schliweb.makeacopy.utils.ocr.PaddleOcrPrefs;

/**
 * Utility class that converts between live {@link SharedPreferences} values and a
 * {@link SettingsSnapshot} POJO, and serializes/deserializes the snapshot to/from JSON.
 */
public final class SettingsSnapshotHelper {

  private static final String TAG = "SettingsSnapshotHelper";

  private SettingsSnapshotHelper() {}

  // ── Public API ────────────────────────────────────────────────────────────

  /**
   * Reads all tracked preferences from the device and returns a populated {@link SettingsSnapshot}.
   */
  @NonNull
  public static SettingsSnapshot captureFromPrefs(@NonNull Context ctx) {
    SettingsSnapshot s = new SettingsSnapshot();

    // ── export_options ──────────────────────────────────────────────────────
    SharedPreferences export = ExportPrefsHelper.getPrefs(ctx);
    s.includeOcr = export.getBoolean("include_ocr", false);
    s.exportAsJpeg = export.getBoolean("export_as_jpeg", false);
    s.skipOcr = export.getBoolean("skip_ocr", false);
    s.pdfBwMode = export.getString("pdf_bw_mode", null);
    s.pdfPreset = export.getString("pdf_preset", null);
    s.pageFormat = export.getString("page_format", null);
    s.pdfTextLayerMode = export.getString("pdf_text_layer_mode", null);
    s.jpegMode = export.getString("jpeg_mode", null);
    s.jpegOutputGrayscale = export.getBoolean("jpeg_output_grayscale", false);
    s.documentCleanupMode = export.getString("document_cleanup_mode", null);
    s.inboxEnabled = export.getBoolean("inbox_enabled", false);
    s.inboxUri = export.getString("inbox_uri", null);
    s.inboxFilenameTemplate = export.getString("inbox_filename_template", "date_scan");
    s.inboxAutoNewScan = export.getBoolean("inbox_auto_new_scan", false);
    s.paddleOcrEnabled = export.getBoolean(PaddleOcrPrefs.KEY, false);
    s.skipCropping = export.getBoolean("skip_cropping", false);
    s.skipEdgeDetection = export.getBoolean("skip_edge_detection", false);
    s.analysisEnabled = export.getBoolean("analysis_enabled", false);
    s.accessibilityMode = export.getBoolean("accessibility_mode", false);
    s.exposureCompensationEnabled = export.getBoolean("exposure_compensation_enabled", false);
    s.manualFocusEnabled = export.getBoolean("manual_focus_enabled", false);
    s.focusQualityIndicatorEnabled = export.getBoolean("focus_quality_indicator_enabled", false);
    s.cameraZoomRatio = export.getFloat("camera_zoom_ratio", 1.0f);
    s.exposureCompensationIndex = export.getInt("exposure_compensation_index", 0);
    s.manualFocusProgress = export.getInt("manual_focus_progress", 0);
    s.manualFocusPosition = export.getInt("manual_focus_position", 50);
    s.ocrLanguage = export.getString("ocr_language", null);
    s.ocrPrepMode = export.getInt("ocr_prep_mode", 2); // 2 = Robust default
    s.ocrAutoRotateApplyExport = export.getBoolean("ocr_auto_rotate_apply_export", false);
    s.layoutAnalysis = export.getBoolean("layout_analysis", false);
    s.ocrPostProcessing = export.getBoolean("ocr_post_processing", true);
    s.paddleBestOcr = export.getBoolean("paddle_best_ocr", false);

    // ── crop_options ────────────────────────────────────────────────────────
    SharedPreferences crop =
        ctx.getApplicationContext().getSharedPreferences(CropPrefsHelper.PREFS_NAME, Context.MODE_PRIVATE);
    s.cropAspect = crop.getString(CropPrefsHelper.KEY_ASPECT, null);
    s.cropCustomW = crop.getFloat(CropPrefsHelper.KEY_CUSTOM_W, 0f);
    s.cropCustomH = crop.getFloat(CropPrefsHelper.KEY_CUSTOM_H, 0f);
    s.angleSnapMode = crop.getString(CropPrefsHelper.KEY_ANGLE_SNAP_MODE, null);
    s.edgeLengthLockMode = crop.getString(CropPrefsHelper.KEY_EDGE_LENGTH_LOCK, null);

    return s;
  }

  /**
   * Writes all fields from the snapshot back into the matching {@link SharedPreferences} files.
   * Handles schema migration: if {@code schemaVersion < 2} and {@code angleSnapMode} is absent,
   * the legacy boolean {@code snap_right_angle} is ignored (defaults to FREE).
   */
  public static void applyToPrefs(@NonNull Context ctx, @NonNull SettingsSnapshot s) {
    // ── export_options ──────────────────────────────────────────────────────
    SharedPreferences.Editor export = ExportPrefsHelper.getPrefs(ctx).edit();
    export.putBoolean("include_ocr", s.includeOcr);
    export.putBoolean("export_as_jpeg", s.exportAsJpeg);
    export.putBoolean("skip_ocr", s.skipOcr);
    putStringOrRemove(export, "pdf_bw_mode", s.pdfBwMode);
    putStringOrRemove(export, "pdf_preset", s.pdfPreset);
    putStringOrRemove(export, "page_format", s.pageFormat);
    putStringOrRemove(export, "pdf_text_layer_mode", s.pdfTextLayerMode);
    putStringOrRemove(export, "jpeg_mode", s.jpegMode);
    export.putBoolean("jpeg_output_grayscale", s.jpegOutputGrayscale);
    putStringOrRemove(export, "document_cleanup_mode", s.documentCleanupMode);
    export.putBoolean("inbox_enabled", s.inboxEnabled);
    putStringOrRemove(export, "inbox_uri", s.inboxUri);
    putStringOrRemove(export, "inbox_filename_template", s.inboxFilenameTemplate);
    export.putBoolean("inbox_auto_new_scan", s.inboxAutoNewScan);
    export.putBoolean(PaddleOcrPrefs.KEY, s.paddleOcrEnabled);
    export.putBoolean("skip_cropping", s.skipCropping);
    export.putBoolean("skip_edge_detection", s.skipEdgeDetection);
    export.putBoolean("analysis_enabled", s.analysisEnabled);
    export.putBoolean("accessibility_mode", s.accessibilityMode);
    export.putBoolean("exposure_compensation_enabled", s.exposureCompensationEnabled);
    export.putBoolean("manual_focus_enabled", s.manualFocusEnabled);
    export.putBoolean("focus_quality_indicator_enabled", s.focusQualityIndicatorEnabled);
    export.putFloat("camera_zoom_ratio", s.cameraZoomRatio);
    export.putInt("exposure_compensation_index", s.exposureCompensationIndex);
    export.putInt("manual_focus_progress", s.manualFocusProgress);
    export.putInt("manual_focus_position", s.manualFocusPosition);
    putStringOrRemove(export, "ocr_language", s.ocrLanguage);
    export.putInt("ocr_prep_mode", s.ocrPrepMode);
    export.putBoolean("ocr_auto_rotate_apply_export", s.ocrAutoRotateApplyExport);
    export.putBoolean("layout_analysis", s.layoutAnalysis);
    export.putBoolean("ocr_post_processing", s.ocrPostProcessing);
    export.putBoolean("paddle_best_ocr", s.paddleBestOcr);
    export.apply();

    // ── crop_options ────────────────────────────────────────────────────────
    SharedPreferences.Editor cropEdit =
        ctx.getApplicationContext()
            .getSharedPreferences(CropPrefsHelper.PREFS_NAME, Context.MODE_PRIVATE)
            .edit();
    putStringOrRemove(cropEdit, CropPrefsHelper.KEY_ASPECT, s.cropAspect);
    if (s.cropCustomW > 0f && s.cropCustomH > 0f) {
      cropEdit.putFloat(CropPrefsHelper.KEY_CUSTOM_W, s.cropCustomW);
      cropEdit.putFloat(CropPrefsHelper.KEY_CUSTOM_H, s.cropCustomH);
    } else {
      cropEdit.remove(CropPrefsHelper.KEY_CUSTOM_W);
      cropEdit.remove(CropPrefsHelper.KEY_CUSTOM_H);
    }

    // Schema migration: schema v1 stored a boolean; schema v2 stores the enum name
    if (s.schemaVersion < 2 || s.angleSnapMode == null) {
      // Leave the existing device value untouched so we don't regress the user's setting
      Log.d(TAG, "applyToPrefs: skipping angleSnapMode (schema v" + s.schemaVersion + ")");
    } else {
      cropEdit.putString(CropPrefsHelper.KEY_ANGLE_SNAP_MODE, s.angleSnapMode);
      // Remove legacy key if present
      cropEdit.remove("snap_right_angle");
    }

    putStringOrRemove(cropEdit, CropPrefsHelper.KEY_EDGE_LENGTH_LOCK, s.edgeLengthLockMode);
    cropEdit.apply();
  }

  /** Serializes a {@link SettingsSnapshot} to JSON. */
  @NonNull
  public static String toJson(@NonNull SettingsSnapshot snapshot) {
    return new Gson().toJson(snapshot);
  }

  /**
   * Deserializes a JSON string to a {@link SettingsSnapshot}. Returns {@code null} on failure.
   */
  @Nullable
  public static SettingsSnapshot fromJson(@Nullable String json) {
    if (json == null || json.isEmpty()) return null;
    try {
      return new Gson().fromJson(json, SettingsSnapshot.class);
    } catch (Throwable t) {
      Log.e(TAG, "fromJson failed", t);
      return null;
    }
  }

  // ── Private helpers ───────────────────────────────────────────────────────

  private static void putStringOrRemove(
      @NonNull SharedPreferences.Editor editor, @NonNull String key, @Nullable String value) {
    if (value != null) {
      editor.putString(key, value);
    } else {
      editor.remove(key);
    }
  }
}

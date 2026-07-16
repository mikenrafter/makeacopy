/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.infra;

import java.util.concurrent.atomic.AtomicReference;
import lombok.experimental.UtilityClass;

/**
 * A utility class for handling feature flags within the application.
 *
 * <p>This class provides methods to dynamically check whether specific features are enabled or
 * disabled based on the application's build configuration. The feature flags are assumed to be
 * defined as static fields in the BuildConfig class.
 *
 * <p>This class is not intended to be instantiated or extended.
 */
@UtilityClass
public class FeatureFlags {

  /**
   * Test-only override for the layout analysis feature flag. When non-null, this value takes
   * precedence over the BuildConfig value. Must be reset to null after each test.
   */
  private static final AtomicReference<Boolean> layoutAnalysisOverride =
      new AtomicReference<>(null);

  /**
   * Sets a test-only override for the layout analysis feature flag. Pass {@code null} to clear the
   * override and revert to the BuildConfig default.
   *
   * <p>This method is intended exclusively for use in test code. Production code must not call it.
   *
   * @param enabled {@code true} to force-enable, {@code false} to force-disable, {@code null} to
   *     use the BuildConfig default
   */
  public static void setLayoutAnalysisOverride(Boolean enabled) {
    layoutAnalysisOverride.set(enabled);
  }

  /**
   * Determines whether the OCR review feature is enabled in the application's build configuration.
   * The method checks for the presence of the "FEATURE_REVIEW_OCR" field in the application's
   * BuildConfig class and retrieves its boolean value.
   *
   * @return true if the "FEATURE_REVIEW_OCR" field exists and is set to true; false otherwise,
   *     including cases where the field is not found or an exception occurs.
   */
  public static boolean isOcrReviewEnabled() {
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_REVIEW_OCR");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Determines whether the scan library feature is enabled in the application's build
   * configuration. The method checks for the presence of the "FEATURE_SCAN_LIBRARY" field in the
   * application's BuildConfig class and retrieves its boolean value.
   *
   * @return true if the "FEATURE_SCAN_LIBRARY" field exists and is set to true; false otherwise,
   *     including cases where the field is not found or an exception occurs.
   */
  public static boolean isScanLibraryEnable() {
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_SCAN_LIBRARY");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Feature flag: enables logging of FramingEngine results during camera analysis. This does not
   * change any UI behavior and is safe for experimental builds.
   */
  public static boolean isFramingLoggingEnabled() {
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_FRAMING_LOGGING");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Feature flag: enables experimental Accessibility Guidance based on FramingEngine results. When
   * disabled, no additional announcements are produced during preview.
   */
  public static boolean isA11yGuidanceEnabled() {
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_A11Y_GUIDANCE");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Feature flag: enables Inbox Mode for automatic export to a default directory. When enabled,
   * users can configure a default export folder and skip the file picker during export.
   */
  public static boolean isInboxModeEnabled() {
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_INBOX_MODE");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Process-wide cached state for the angle-snap mode in the crop view. Persisted via {@link
   * de.schliweb.makeacopy.ui.crop.CropPrefsHelper}; {@code CropFragment} hydrates this cache on
   * view-creation and updates it on toggle so framework-free callers (e.g. {@code
   * TrapezoidSelectionView}) can read the current mode without holding a {@link
   * android.content.Context}. Default {@link de.schliweb.makeacopy.ui.crop.AngleSnapMode#FREE}
   * when unset.
   *
   * <p>See {@code docs/fr72_edit_shape_from_export_concept.md} §5.
   */
  private static final AtomicReference<de.schliweb.makeacopy.ui.crop.AngleSnapMode>
      cropAngleSnapModeState = new AtomicReference<>(null);

  /**
   * Returns the current angle-snap mode. Falls back to {@link
   * de.schliweb.makeacopy.ui.crop.AngleSnapMode#FREE} when the cache has not been hydrated yet.
   */
  public static de.schliweb.makeacopy.ui.crop.AngleSnapMode getCropAngleSnapMode() {
    de.schliweb.makeacopy.ui.crop.AngleSnapMode m = cropAngleSnapModeState.get();
    return m != null ? m : de.schliweb.makeacopy.ui.crop.AngleSnapMode.FREE;
  }

  /**
   * Updates the in-memory angle-snap mode. Persistence is the caller's responsibility (typically
   * via {@code CropPrefsHelper#setAngleSnapMode}).
   */
  public static void setCropAngleSnapMode(
      de.schliweb.makeacopy.ui.crop.AngleSnapMode mode) {
    cropAngleSnapModeState.set(mode);
  }

  /**
   * Back-compat shim: returns {@code true} iff the current mode is {@link
   * de.schliweb.makeacopy.ui.crop.AngleSnapMode#RIGHT_ANGLE}.
   *
   * @deprecated Use {@link #getCropAngleSnapMode()} instead.
   */
  @Deprecated
  public static boolean isCropSnapRightAngleEnabled() {
    return getCropAngleSnapMode()
        == de.schliweb.makeacopy.ui.crop.AngleSnapMode.RIGHT_ANGLE;
  }

  /**
   * Back-compat shim: maps a boolean toggle to {@link
   * de.schliweb.makeacopy.ui.crop.AngleSnapMode#RIGHT_ANGLE} / {@link
   * de.schliweb.makeacopy.ui.crop.AngleSnapMode#FREE}.
   *
   * @deprecated Use {@link #setCropAngleSnapMode} instead.
   */
  @Deprecated
  public static void setCropSnapRightAngleEnabled(boolean enabled) {
    setCropAngleSnapMode(
        enabled
            ? de.schliweb.makeacopy.ui.crop.AngleSnapMode.RIGHT_ANGLE
            : de.schliweb.makeacopy.ui.crop.AngleSnapMode.FREE);
  }

  /**
   * Test/runtime override for the focus-quality indicator feature flag. When non-null, this value
   * takes precedence over the BuildConfig value.
   */
  private static final AtomicReference<Boolean> focusQualityIndicatorOverride =
      new AtomicReference<>(null);

  /**
   * Sets a runtime override for the focus-quality indicator feature flag. Pass {@code null} to
   * clear the override and revert to the BuildConfig default. Intended for tests and developer
   * toggles.
   *
   * @param enabled {@code true} to force-enable, {@code false} to force-disable, {@code null} to
   *     use the BuildConfig default
   */
  public static void setFocusQualityIndicatorOverride(Boolean enabled) {
    focusQualityIndicatorOverride.set(enabled);
  }

  /**
   * Feature flag: enables the live focus-quality (sharpness) indicator in the camera preview (see
   * docs/focus_quality_indicator_design.md). Disabled by default; when disabled, no UI is shown and
   * no sharpness computation runs.
   */
  public static boolean isFocusQualityIndicatorEnabled() {
    Boolean override = focusQualityIndicatorOverride.get();
    if (override != null) {
      return override;
    }
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_FOCUS_QUALITY_INDICATOR");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }

  /**
   * Feature flag: enables layout analysis for complex documents. When enabled, OCR can detect and
   * process multi-column documents and tables with optimized settings for each region.
   */
  public static boolean isLayoutAnalysisEnabled() {
    Boolean override = layoutAnalysisOverride.get();
    if (override != null) {
      return override;
    }
    try {
      Class<?> c = de.schliweb.makeacopy.BuildConfig.class;
      java.lang.reflect.Field f = c.getField("FEATURE_LAYOUT_ANALYSIS");
      return f.getBoolean(null);
    } catch (Throwable ignore) {
      return false;
    }
  }
}

/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.data.library;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Represents a named settings profile stored in the application's local database. Each profile
 * captures a complete snapshot of the user's preferences (export, crop, OCR, etc.) and can be
 * activated to restore those preferences at any time.
 *
 * <p>At most one row has {@code isActive = true} at any given time.
 */
@Entity(tableName = "settings_profiles")
public class SettingsProfileEntity {

  /** Unique identifier for this profile (UUID string). */
  @PrimaryKey
  @NonNull
  public String id;

  /** Human-readable name chosen by the user. */
  @NonNull
  public String name;

  /**
   * Whether this profile is currently active. At most one row in the table should have this set to
   * {@code true}.
   */
  public boolean isActive;

  /** Creation timestamp (epoch milliseconds). */
  public long createdAt;

  /** Last-modified timestamp (epoch milliseconds). */
  public long updatedAt;

  /**
   * Gson-serialized {@link de.schliweb.makeacopy.ui.profiles.SettingsSnapshot} capturing all
   * preference values at the time the profile was created or last updated.
   */
  @NonNull
  public String settingsJson;

  /** Required no-arg constructor for Room. */
  public SettingsProfileEntity() {
    this.id = "";
    this.name = "";
    this.settingsJson = "{}";
  }

  public SettingsProfileEntity(
      @NonNull String id,
      @NonNull String name,
      boolean isActive,
      long createdAt,
      long updatedAt,
      @NonNull String settingsJson) {
    this.id = id;
    this.name = name;
    this.isActive = isActive;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.settingsJson = settingsJson;
  }
}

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

import java.util.List;

/**
 * Repository interface for managing {@link SettingsProfileEntity} records. All methods are
 * synchronous — callers are responsible for running them off the main thread.
 */
public interface SettingsProfileRepository {

  /** Inserts a new profile. Throws on conflict. */
  void insert(SettingsProfileEntity profile);

  /** Updates an existing profile. */
  void update(SettingsProfileEntity profile);

  /** Returns all profiles ordered by {@code updatedAt} descending. */
  List<SettingsProfileEntity> getAll();

  /** Returns the profile with the given id, or {@code null} if not found. */
  SettingsProfileEntity getById(String id);

  /** Deletes the profile with the given id. */
  void deleteById(String id);

  /** Deletes all profiles (used during merge=false import). */
  void deleteAll();

  /**
   * Atomically clears the active flag on all rows then marks the profile with {@code id} as active
   * and updates its {@code updatedAt} timestamp.
   */
  void setActive(String id, long updatedAt);

  /** Returns the total number of profiles in the database. */
  int count();
}

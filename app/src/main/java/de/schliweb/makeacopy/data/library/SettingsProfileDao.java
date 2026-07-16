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

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

/**
 * Data Access Object (DAO) interface for performing database operations on the
 * {@code settings_profiles} table.
 */
@Dao
public interface SettingsProfileDao {

  @Insert(onConflict = OnConflictStrategy.ABORT)
  void insert(SettingsProfileEntity profile);

  @Update
  void update(SettingsProfileEntity profile);

  @Query("SELECT * FROM settings_profiles ORDER BY updatedAt DESC")
  List<SettingsProfileEntity> getAll();

  @Query("SELECT * FROM settings_profiles WHERE id = :id LIMIT 1")
  SettingsProfileEntity getById(String id);

  @Query("DELETE FROM settings_profiles WHERE id = :id")
  void deleteById(String id);

  @Query("DELETE FROM settings_profiles")
  void deleteAll();

  /** Clears the active flag on all profiles. Call before setting a new active profile. */
  @Query("UPDATE settings_profiles SET isActive = 0")
  void clearActive();

  /** Marks a single profile as active. */
  @Query("UPDATE settings_profiles SET isActive = 1, updatedAt = :updatedAt WHERE id = :id")
  void setActive(String id, long updatedAt);

  @Query("SELECT COUNT(*) FROM settings_profiles")
  int count();
}

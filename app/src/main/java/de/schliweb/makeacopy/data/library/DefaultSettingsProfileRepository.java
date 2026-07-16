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

import android.util.Log;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;

/**
 * Default implementation of {@link SettingsProfileRepository} backed by the Room
 * {@link SettingsProfileDao}.
 */
public class DefaultSettingsProfileRepository implements SettingsProfileRepository {

  private static final String TAG = "SettingsProfileRepo";

  private final SettingsProfileDao dao;

  @Inject
  public DefaultSettingsProfileRepository(SettingsProfileDao dao) {
    this.dao = dao;
  }

  @Override
  public void insert(SettingsProfileEntity profile) {
    try {
      dao.insert(profile);
    } catch (Throwable t) {
      Log.e(TAG, "insert failed", t);
    }
  }

  @Override
  public void update(SettingsProfileEntity profile) {
    try {
      dao.update(profile);
    } catch (Throwable t) {
      Log.e(TAG, "update failed", t);
    }
  }

  @Override
  public List<SettingsProfileEntity> getAll() {
    try {
      return dao.getAll();
    } catch (Throwable t) {
      Log.e(TAG, "getAll failed", t);
      return Collections.emptyList();
    }
  }

  @Override
  public SettingsProfileEntity getById(String id) {
    try {
      return dao.getById(id);
    } catch (Throwable t) {
      Log.e(TAG, "getById failed", t);
      return null;
    }
  }

  @Override
  public void deleteById(String id) {
    try {
      dao.deleteById(id);
    } catch (Throwable t) {
      Log.e(TAG, "deleteById failed", t);
    }
  }

  @Override
  public void deleteAll() {
    try {
      dao.deleteAll();
    } catch (Throwable t) {
      Log.e(TAG, "deleteAll failed", t);
    }
  }

  @Override
  public void setActive(String id, long updatedAt) {
    try {
      dao.clearActive();
      dao.setActive(id, updatedAt);
    } catch (Throwable t) {
      Log.e(TAG, "setActive failed", t);
    }
  }

  @Override
  public int count() {
    try {
      return dao.count();
    } catch (Throwable t) {
      Log.e(TAG, "count failed", t);
      return 0;
    }
  }
}

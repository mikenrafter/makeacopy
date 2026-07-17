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
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dagger.hilt.android.lifecycle.HiltViewModel;
import de.schliweb.makeacopy.data.library.SettingsProfileEntity;
import de.schliweb.makeacopy.data.library.SettingsProfileRepository;
import de.schliweb.makeacopy.ui.BaseViewModel;
import java.lang.reflect.Type;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.inject.Inject;

/**
 * ViewModel for the Settings Profiles screen. All database operations run on a single background
 * thread; results are posted back to LiveData via {@link MutableLiveData#postValue}.
 */
@HiltViewModel
public class ProfilesViewModel extends BaseViewModel {

  private static final String TAG = "ProfilesViewModel";

  private final SettingsProfileRepository repository;
  private final ExecutorService executor = Executors.newSingleThreadExecutor();

  private final MutableLiveData<List<SettingsProfileEntity>> profilesLiveData =
      new MutableLiveData<>();
  private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
  /** Emits a one-shot JSON string when an export has been prepared. */
  private final MutableLiveData<String> exportJsonLiveData = new MutableLiveData<>();

  @Inject
  public ProfilesViewModel(SettingsProfileRepository repository) {
    super("Profiles");
    this.repository = repository;
  }

  // ── LiveData accessors ────────────────────────────────────────────────────

  public LiveData<List<SettingsProfileEntity>> getProfiles() {
    return profilesLiveData;
  }

  public LiveData<String> getError() {
    return errorLiveData;
  }

  public LiveData<String> getExportJson() {
    return exportJsonLiveData;
  }

  // ── Data loading ──────────────────────────────────────────────────────────

  /** Loads all profiles from the database and posts the result to {@link #getProfiles()}. */
  public void loadProfiles() {
    executor.execute(
        () -> {
          try {
            List<SettingsProfileEntity> list = repository.getAll();
            profilesLiveData.postValue(list);
          } catch (Throwable t) {
            Log.e(TAG, "loadProfiles failed", t);
            errorLiveData.postValue("Failed to load profiles");
          }
        });
  }

  // ── CRUD ──────────────────────────────────────────────────────────────────

  /**
   * Captures the current app preferences and inserts them as a new profile with the given name.
   * Reloads the profile list on completion.
   */
  public void createProfile(@NonNull Context ctx, @NonNull String name) {
    executor.execute(
        () -> {
          try {
            SettingsSnapshot snapshot = SettingsSnapshotHelper.captureFromPrefs(ctx);
            String json = SettingsSnapshotHelper.toJson(snapshot);
            long now = System.currentTimeMillis();
            SettingsProfileEntity entity =
                new SettingsProfileEntity(
                    UUID.randomUUID().toString(), name, false, now, now, json);
            repository.insert(entity);
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "createProfile failed", t);
            errorLiveData.postValue("Failed to create profile");
          }
        });
  }

  /**
   * Copies the settings JSON from the source profile into a new profile with the given name.
   * Reloads the profile list on completion.
   */
  public void duplicateProfile(
      @NonNull Context ctx, @NonNull String sourceId, @NonNull String newName) {
    executor.execute(
        () -> {
          try {
            SettingsProfileEntity source = repository.getById(sourceId);
            if (source == null) {
              errorLiveData.postValue("Source profile not found");
              return;
            }
            long now = System.currentTimeMillis();
            SettingsProfileEntity copy =
                new SettingsProfileEntity(
                    UUID.randomUUID().toString(),
                    newName,
                    false,
                    now,
                    now,
                    source.settingsJson);
            repository.insert(copy);
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "duplicateProfile failed", t);
            errorLiveData.postValue("Failed to duplicate profile");
          }
        });
  }

  /** Renames the profile with the given id. Reloads the profile list on completion. */
  public void renameProfile(@NonNull String id, @NonNull String newName) {
    executor.execute(
        () -> {
          try {
            SettingsProfileEntity entity = repository.getById(id);
            if (entity == null) {
              errorLiveData.postValue("Profile not found");
              return;
            }
            entity.name = newName;
            entity.updatedAt = System.currentTimeMillis();
            repository.update(entity);
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "renameProfile failed", t);
            errorLiveData.postValue("Failed to rename profile");
          }
        });
  }

  /**
   * Deletes the profile with the given id, unless it is the only profile remaining. Reloads the
   * profile list on completion.
   */
  public void deleteProfile(@NonNull String id) {
    executor.execute(
        () -> {
          try {
            int total = repository.count();
            if (total <= 1) {
              errorLiveData.postValue("Cannot delete the last profile");
              return;
            }
            repository.deleteById(id);
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "deleteProfile failed", t);
            errorLiveData.postValue("Failed to delete profile");
          }
        });
  }

  /**
   * Activates the profile with the given id: saves the current prefs back to whatever profile is
   * currently active, then applies the new profile's settings to SharedPreferences. Reloads the
   * profile list on completion.
   */
  public void activateProfile(@NonNull Context ctx, @NonNull String id) {
    executor.execute(
        () -> {
          try {
            // Save current prefs into the departing profile so in-session changes survive.
            List<SettingsProfileEntity> all = repository.getAll();
            for (SettingsProfileEntity e : all) {
              if (e.isActive && !e.id.equals(id)) {
                e.settingsJson = SettingsSnapshotHelper.toJson(
                    SettingsSnapshotHelper.captureFromPrefs(ctx));
                e.updatedAt = System.currentTimeMillis();
                repository.update(e);
                break;
              }
            }

            SettingsProfileEntity entity = repository.getById(id);
            if (entity == null) {
              errorLiveData.postValue("Profile not found");
              return;
            }
            SettingsSnapshot snapshot = SettingsSnapshotHelper.fromJson(entity.settingsJson);
            if (snapshot != null) {
              SettingsSnapshotHelper.applyToPrefs(ctx, snapshot);
            }
            repository.setActive(id, System.currentTimeMillis());
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "activateProfile failed", t);
            errorLiveData.postValue("Failed to activate profile");
          }
        });
  }

  /**
   * Silently saves the current SharedPreferences state into whichever profile is currently marked
   * {@code isActive = true} in the database. Intended to be called from lifecycle hooks (e.g.
   * {@code onStop}) so that in-session changes are persisted even if the user never switches
   * profiles. Does NOT post to {@link #profilesLiveData} — this is a background-only operation.
   *
   * <p>If no active profile exists, this is a no-op.
   */
  public void saveCurrentToActiveProfile(@NonNull Context ctx) {
    executor.execute(
        () -> {
          try {
            List<SettingsProfileEntity> all = repository.getAll();
            for (SettingsProfileEntity e : all) {
              if (e.isActive) {
                e.settingsJson =
                    SettingsSnapshotHelper.toJson(SettingsSnapshotHelper.captureFromPrefs(ctx));
                e.updatedAt = System.currentTimeMillis();
                repository.update(e);
                Log.d(TAG, "saveCurrentToActiveProfile: saved prefs into profile '" + e.name + "'");
                break;
              }
            }
          } catch (Throwable t) {
            Log.e(TAG, "saveCurrentToActiveProfile failed", t);
          }
        });
  }

  /**
   * Prepares the JSON for a single profile and posts it to {@link #getExportJson()}. The fragment
   * observes this LiveData and triggers the SAF file-creation dialog.
   */
  public void exportProfileJson(@NonNull String id) {
    executor.execute(
        () -> {
          try {
            SettingsProfileEntity entity = repository.getById(id);
            if (entity == null) {
              errorLiveData.postValue("Profile not found");
              return;
            }
            exportJsonLiveData.postValue(entity.settingsJson);
          } catch (Throwable t) {
            Log.e(TAG, "exportProfileJson failed", t);
            errorLiveData.postValue("Failed to prepare export");
          }
        });
  }

  /**
   * Prepares the JSON array of all profiles and posts it to {@link #getExportJson()}.
   */
  public void exportAllJson() {
    executor.execute(
        () -> {
          try {
            List<SettingsProfileEntity> all = repository.getAll();
            String json = new Gson().toJson(all);
            exportJsonLiveData.postValue(json);
          } catch (Throwable t) {
            Log.e(TAG, "exportAllJson failed", t);
            errorLiveData.postValue("Failed to prepare export");
          }
        });
  }

  /**
   * Imports profiles from a JSON string.
   *
   * <p>If {@code merge = false}, all existing profiles are deleted first. The JSON may be either a
   * single {@link SettingsSnapshot} object (from a single-profile export) or a JSON array of
   * {@link SettingsProfileEntity} objects (from an all-profiles export). Reloads the profile list
   * on completion.
   *
   * @param ctx application context
   * @param json raw JSON content from the imported file
   * @param merge {@code true} to add to existing profiles; {@code false} to replace all
   */
  public void importFromJson(@NonNull Context ctx, @NonNull String json, boolean merge) {
    executor.execute(
        () -> {
          try {
            if (!merge) {
              repository.deleteAll();
            }

            // Try to parse as a JSON array of SettingsProfileEntity first
            if (json.trim().startsWith("[")) {
              Type listType = new TypeToken<List<SettingsProfileEntity>>() {}.getType();
              List<SettingsProfileEntity> entities = new Gson().fromJson(json, listType);
              if (entities != null) {
                long now = System.currentTimeMillis();
                for (SettingsProfileEntity e : entities) {
                  if (e == null) continue;
                  // Ensure valid fields
                  if (e.id == null || e.id.isEmpty()) e.id = UUID.randomUUID().toString();
                  if (e.name == null || e.name.isEmpty()) e.name = "Imported";
                  if (e.settingsJson == null || e.settingsJson.isEmpty()) e.settingsJson = "{}";
                  if (e.createdAt == 0) e.createdAt = now;
                  if (e.updatedAt == 0) e.updatedAt = now;
                  e.isActive = false; // don't auto-activate on import
                  repository.insert(e);
                }
              }
            } else {
              // Try to parse as a single SettingsSnapshot (single-profile export)
              SettingsSnapshot snapshot = SettingsSnapshotHelper.fromJson(json);
              if (snapshot != null) {
                long now = System.currentTimeMillis();
                SettingsProfileEntity entity =
                    new SettingsProfileEntity(
                        UUID.randomUUID().toString(),
                        "Imported",
                        false,
                        now,
                        now,
                        json);
                repository.insert(entity);
              } else {
                errorLiveData.postValue("Invalid profile JSON");
                return;
              }
            }
            profilesLiveData.postValue(repository.getAll());
          } catch (Throwable t) {
            Log.e(TAG, "importFromJson failed", t);
            errorLiveData.postValue("Failed to import profiles");
          }
        });
  }

  @Override
  protected void onCleared() {
    super.onCleared();
    executor.shutdown();
  }
}

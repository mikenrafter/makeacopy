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

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import dagger.hilt.android.AndroidEntryPoint;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.data.library.SettingsProfileEntity;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Fragment that displays the list of saved settings profiles. Provides a FAB to create a new
 * profile, long-press per item to access Rename / Duplicate / Delete / Export, a toolbar Import
 * action, and tap-to-activate behaviour.
 */
@AndroidEntryPoint
public class ProfilesFragment extends Fragment {

  private static final String TAG = "ProfilesFragment";

  private ProfilesViewModel viewModel;
  private ProfilesAdapter adapter;
  private View emptyText;
  private View progress;

  /** Pending JSON to write once the SAF CreateDocument dialog returns a URI. */
  private String pendingExportJson;

  private final ActivityResultLauncher<String> exportLauncher =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument("application/json"),
          uri -> {
            if (uri == null) return;
            writeJsonToUri(uri, pendingExportJson);
            pendingExportJson = null;
          });

  private final ActivityResultLauncher<String[]> importLauncher =
      registerForActivityResult(
          new ActivityResultContracts.OpenDocument(),
          uri -> {
            if (uri == null) return;
            String json = readJsonFromUri(uri);
            if (json != null && !json.isEmpty()) {
              viewModel.importFromJson(requireContext(), json, true);
            } else {
              showToast(R.string.profile_import_failed);
            }
          });

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    View root = inflater.inflate(R.layout.fragment_profiles, container, false);

    emptyText = root.findViewById(R.id.emptyProfiles);
    progress = root.findViewById(R.id.progressProfiles);

    RecyclerView recyclerView = root.findViewById(R.id.profilesList);
    recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

    adapter = new ProfilesAdapter();
    adapter.setOnItemClickListener(
        item -> viewModel.activateProfile(requireContext(), item.id));
    adapter.setOnItemLongClickListener(
        (item, anchor) -> showContextMenu(item, anchor));
    recyclerView.setAdapter(adapter);

    FloatingActionButton fab = root.findViewById(R.id.fabNewProfile);
    if (fab != null) {
      fab.setOnClickListener(v -> showNewProfileDialog());
    }

    View backButton = root.findViewById(R.id.buttonBackProfiles);
    if (backButton != null) {
      backButton.setOnClickListener(
          v -> {
            try {
              Navigation.findNavController(requireView()).navigateUp();
            } catch (Throwable t) {
              requireActivity().getOnBackPressedDispatcher().onBackPressed();
            }
          });
    }

    View importButton = root.findViewById(R.id.buttonImportProfile);
    if (importButton != null) {
      importButton.setOnClickListener(v -> importLauncher.launch(new String[]{"application/json", "*/*"}));
    }

    View bottomBar = root.findViewById(R.id.bottomBarProfiles);
    if (bottomBar != null) {
      int basePb = bottomBar.getPaddingBottom();
      ViewCompat.setOnApplyWindowInsetsListener(
          bottomBar,
          (v, insets) -> {
            int navBar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), basePb + navBar);
            return insets;
          });
    }

    setHasOptionsMenu(true);
    return root;
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);

    viewModel = new ViewModelProvider(this).get(ProfilesViewModel.class);

    viewModel.getProfiles().observe(getViewLifecycleOwner(), this::onProfilesLoaded);
    viewModel.getError().observe(getViewLifecycleOwner(), this::onError);
    viewModel
        .getExportJson()
        .observe(
            getViewLifecycleOwner(),
            json -> {
              if (json == null) return;
              pendingExportJson = json;
              exportLauncher.launch("profile_settings.json");
            });

    if (progress != null) progress.setVisibility(View.VISIBLE);
    viewModel.loadProfiles();
  }

  @Override
  public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
    menu.add(Menu.NONE, R.id.action_import_profile, Menu.NONE, R.string.profile_import)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
    super.onCreateOptionsMenu(menu, inflater);
  }

  @Override
  public boolean onOptionsItemSelected(@NonNull MenuItem item) {
    if (item.getItemId() == R.id.action_import_profile) {
      importLauncher.launch(new String[]{"application/json", "*/*"});
      return true;
    }
    return super.onOptionsItemSelected(item);
  }

  // ── UI callbacks ──────────────────────────────────────────────────────────

  private void onProfilesLoaded(@Nullable List<SettingsProfileEntity> profiles) {
    if (progress != null) progress.setVisibility(View.GONE);
    if (profiles == null || profiles.isEmpty()) {
      if (emptyText != null) emptyText.setVisibility(View.VISIBLE);
      adapter.submitList(java.util.Collections.emptyList());
    } else {
      if (emptyText != null) emptyText.setVisibility(View.GONE);
      adapter.submitList(profiles);
    }
  }

  private void onError(@Nullable String message) {
    if (message == null) return;
    showToast(message);
  }

  private void showNewProfileDialog() {
    EditText input = new EditText(requireContext());
    input.setHint(R.string.profile_name_hint);
    input.setSingleLine(true);
    new AlertDialog.Builder(requireContext())
        .setTitle(R.string.profile_new)
        .setView(input)
        .setPositiveButton(
            R.string.profile_create,
            (d, w) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) {
                showToast(R.string.profile_name_required);
                return;
              }
              viewModel.createProfile(requireContext(), name);
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showRenameDialog(@NonNull SettingsProfileEntity item) {
    EditText input = new EditText(requireContext());
    input.setText(item.name);
    input.setSingleLine(true);
    new AlertDialog.Builder(requireContext())
        .setTitle(R.string.profile_rename)
        .setView(input)
        .setPositiveButton(
            R.string.profile_rename_confirm,
            (d, w) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) {
                showToast(R.string.profile_name_required);
                return;
              }
              viewModel.renameProfile(item.id, name);
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showDuplicateDialog(@NonNull SettingsProfileEntity item) {
    EditText input = new EditText(requireContext());
    input.setText(item.name + " (2)");
    input.setSingleLine(true);
    new AlertDialog.Builder(requireContext())
        .setTitle(R.string.profile_duplicate)
        .setView(input)
        .setPositiveButton(
            R.string.profile_duplicate_confirm,
            (d, w) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) {
                showToast(R.string.profile_name_required);
                return;
              }
              viewModel.duplicateProfile(requireContext(), item.id, name);
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showDeleteConfirmation(@NonNull SettingsProfileEntity item) {
    new AlertDialog.Builder(requireContext())
        .setTitle(R.string.profile_delete)
        .setMessage(getString(R.string.profile_delete_confirm, item.name))
        .setPositiveButton(
            R.string.profile_delete_action, (d, w) -> viewModel.deleteProfile(item.id))
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showContextMenu(
      @NonNull SettingsProfileEntity item, @NonNull View anchor) {
    PopupMenu popup = new PopupMenu(requireContext(), anchor);
    popup.getMenu().add(Menu.NONE, 1, 1, R.string.profile_rename);
    popup.getMenu().add(Menu.NONE, 2, 2, R.string.profile_duplicate);
    popup.getMenu().add(Menu.NONE, 3, 3, R.string.profile_delete);
    popup.getMenu().add(Menu.NONE, 4, 4, R.string.profile_export_this);
    popup.setOnMenuItemClickListener(
        menuItem -> {
          int id = menuItem.getItemId();
          if (id == 1) {
            showRenameDialog(item);
            return true;
          } else if (id == 2) {
            showDuplicateDialog(item);
            return true;
          } else if (id == 3) {
            showDeleteConfirmation(item);
            return true;
          } else if (id == 4) {
            viewModel.exportProfileJson(item.id);
            return true;
          }
          return false;
        });
    popup.show();
  }

  // ── SAF helpers ───────────────────────────────────────────────────────────

  private void writeJsonToUri(@NonNull Uri uri, @Nullable String json) {
    if (json == null) return;
    try {
      try (OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
        if (os != null) {
          os.write(json.getBytes(StandardCharsets.UTF_8));
          showToast(R.string.profile_exported);
        }
      }
    } catch (Throwable t) {
      Log.e(TAG, "writeJsonToUri failed", t);
      showToast(R.string.profile_export_failed);
    }
  }

  @Nullable
  private String readJsonFromUri(@NonNull Uri uri) {
    try {
      try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
          BufferedReader reader =
              new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
          sb.append(line).append('\n');
        }
        return sb.toString();
      }
    } catch (Throwable t) {
      Log.e(TAG, "readJsonFromUri failed", t);
      return null;
    }
  }

  private void showToast(int resId) {
    Toast.makeText(requireContext(), resId, Toast.LENGTH_SHORT).show();
  }

  private void showToast(String message) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
  }
}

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

import android.content.DialogInterface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
 * Single bottom-sheet implementation for all profile management: list, activate, create, rename,
 * duplicate, delete, export, and import. Used from the camera toolbar and from the profiles
 * navigation destination so there is only one implementation.
 */
@AndroidEntryPoint
public class ProfilePickerBottomSheetFragment extends BottomSheetDialogFragment {

  private static final String TAG = "ProfilePickerSheet";

  /** Called when the sheet is dismissed so callers can react (e.g. navigate back). */
  public interface OnDismissCallback {
    void onDismissed();
  }

  private ProfilesViewModel viewModel;
  private ProfilesAdapter adapter;
  private String pendingExportJson;

  @Nullable private OnDismissCallback dismissCallback;

  private ActivityResultLauncher<String> exportLauncher;
  private ActivityResultLauncher<String[]> importLauncher;

  public static ProfilePickerBottomSheetFragment newInstance() {
    return new ProfilePickerBottomSheetFragment();
  }

  public void setOnDismissCallback(@Nullable OnDismissCallback callback) {
    this.dismissCallback = callback;
  }

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    exportLauncher =
        registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"),
            uri -> {
              if (uri == null) return;
              writeJsonToUri(uri, pendingExportJson);
              pendingExportJson = null;
            });
    importLauncher =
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
  }

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.fragment_profile_picker_sheet, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);

    viewModel = new ViewModelProvider(requireActivity()).get(ProfilesViewModel.class);

    View emptyText = view.findViewById(R.id.pickerEmpty);
    RecyclerView rv = view.findViewById(R.id.pickerProfilesList);
    rv.setLayoutManager(new LinearLayoutManager(requireContext()));
    adapter = new ProfilesAdapter();
    adapter.setOnItemClickListener(
        item -> {
          viewModel.activateProfile(requireContext(), item.id);
          dismiss();
        });
    adapter.setOnItemLongClickListener((item, anchor) -> showContextMenu(item, anchor));
    rv.setAdapter(adapter);

    viewModel
        .getProfiles()
        .observe(
            getViewLifecycleOwner(),
            profiles -> {
              boolean empty = profiles == null || profiles.isEmpty();
              emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
              rv.setVisibility(empty ? View.GONE : View.VISIBLE);
              if (!empty) adapter.submitList(profiles);
            });

    viewModel
        .getError()
        .observe(
            getViewLifecycleOwner(),
            err -> {
              if (err != null) showToast(err);
            });

    viewModel
        .getExportJson()
        .observe(
            getViewLifecycleOwner(),
            json -> {
              if (json == null) return;
              pendingExportJson = json;
              exportLauncher.launch("profile_settings.json");
            });

    view.findViewById(R.id.buttonPickerNewProfile)
        .setOnClickListener(v -> showNewProfileDialog());
    view.findViewById(R.id.buttonPickerImport)
        .setOnClickListener(
            v -> importLauncher.launch(new String[] {"application/json", "*/*"}));

    View bottomBar = view.findViewById(R.id.pickerBottomBar);
    int basePb = bottomBar.getPaddingBottom();
    ViewCompat.setOnApplyWindowInsetsListener(
        bottomBar,
        (v, insets) -> {
          int navBar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
          v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), basePb + navBar);
          return insets;
        });

    viewModel.loadProfiles();
  }

  @Override
  public void onDismiss(@NonNull DialogInterface dialog) {
    super.onDismiss(dialog);
    if (dismissCallback != null) dismissCallback.onDismissed();
  }

  // ── Context menu ──────────────────────────────────────────────────────────

  private void showContextMenu(@NonNull SettingsProfileEntity item, @NonNull View anchor) {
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

  // ── Dialogs ───────────────────────────────────────────────────────────────

  private void showNewProfileDialog() {
    EditText input = new EditText(requireContext());
    input.setHint(R.string.profile_name_hint);
    input.setSingleLine(true);
    new MaterialAlertDialogBuilder(requireContext())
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
    new MaterialAlertDialogBuilder(requireContext())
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
    new MaterialAlertDialogBuilder(requireContext())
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
    new MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.profile_delete)
        .setMessage(getString(R.string.profile_delete_confirm, item.name))
        .setPositiveButton(
            R.string.profile_delete_action,
            (d, w) -> viewModel.deleteProfile(item.id))
        .setNegativeButton(android.R.string.cancel, null)
        .show();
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
        while ((line = reader.readLine()) != null) sb.append(line).append('\n');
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

  private void showToast(@NonNull String message) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
  }
}

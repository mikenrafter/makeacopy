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

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.data.library.SettingsProfileEntity;
import java.lang.reflect.Type;
import java.util.List;

/**
 * Bottom sheet that shows the profile list using the same {@link ProfilesAdapter} / item layout as
 * the profiles management screen. Posts fragment results back to the caller:
 *
 * <ul>
 *   <li>{@link #RESULT_KEY_SELECTED} — user tapped a profile; bundle contains {@link
 *       #RESULT_PROFILE_ID} and {@link #RESULT_PROFILE_NAME}.
 *   <li>{@link #RESULT_KEY_NEW} — user tapped "New Profile".
 * </ul>
 */
public class ProfilePickerBottomSheetFragment extends BottomSheetDialogFragment {

  public static final String RESULT_KEY_SELECTED = "profile_picker_selected";
  public static final String RESULT_KEY_NEW = "profile_picker_new";
  public static final String RESULT_PROFILE_ID = "profile_id";
  public static final String RESULT_PROFILE_NAME = "profile_name";

  private static final String ARG_PROFILES_JSON = "profiles_json";

  public static ProfilePickerBottomSheetFragment newInstance(
      @NonNull List<SettingsProfileEntity> profiles) {
    Bundle args = new Bundle();
    args.putString(ARG_PROFILES_JSON, new Gson().toJson(profiles));
    ProfilePickerBottomSheetFragment f = new ProfilePickerBottomSheetFragment();
    f.setArguments(args);
    return f;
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

    String json = requireArguments().getString(ARG_PROFILES_JSON, "[]");
    Type listType = new TypeToken<List<SettingsProfileEntity>>() {}.getType();
    List<SettingsProfileEntity> profiles = new Gson().fromJson(json, listType);

    RecyclerView rv = view.findViewById(R.id.pickerProfilesList);
    rv.setLayoutManager(new LinearLayoutManager(requireContext()));
    ProfilesAdapter adapter = new ProfilesAdapter();
    adapter.setOnItemClickListener(
        item -> {
          Bundle result = new Bundle();
          result.putString(RESULT_PROFILE_ID, item.id);
          result.putString(RESULT_PROFILE_NAME, item.name);
          getParentFragmentManager().setFragmentResult(RESULT_KEY_SELECTED, result);
          dismiss();
        });
    adapter.submitList(profiles);
    rv.setAdapter(adapter);

    view.findViewById(R.id.buttonPickerNewProfile)
        .setOnClickListener(
            v -> {
              getParentFragmentManager().setFragmentResult(RESULT_KEY_NEW, new Bundle());
              dismiss();
            });

    // Pad the bottom bar for the navigation bar so the button isn't clipped.
    View bottomBar = view.findViewById(R.id.pickerBottomBar);
    int basePb = bottomBar.getPaddingBottom();
    ViewCompat.setOnApplyWindowInsetsListener(
        bottomBar,
        (v, insets) -> {
          int navBar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
          v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), basePb + navBar);
          return insets;
        });
  }
}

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
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import dagger.hilt.android.AndroidEntryPoint;

/**
 * Navigation destination for the profiles screen. Delegates all UI to
 * {@link ProfilePickerBottomSheetFragment} and navigates back when the sheet is dismissed.
 */
@AndroidEntryPoint
public class ProfilesFragment extends Fragment {

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater,
      @Nullable ViewGroup container,
      @Nullable Bundle savedInstanceState) {
    return new FrameLayout(requireContext());
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);
    ProfilePickerBottomSheetFragment sheet = ProfilePickerBottomSheetFragment.newInstance();
    sheet.setOnDismissCallback(
        () -> {
          try {
            Navigation.findNavController(requireView()).navigateUp();
          } catch (Throwable t) {
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
          }
        });
    sheet.show(getChildFragmentManager(), "profiles");
  }
}

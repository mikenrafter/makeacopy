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

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.Chip;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.data.library.SettingsProfileEntity;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter for the profiles screen. Displays each profile's name, active state (via a
 * chip), and last-modified timestamp.
 */
public class ProfilesAdapter extends RecyclerView.Adapter<ProfilesAdapter.VH> {

  public interface OnItemClickListener {
    void onItemClick(@NonNull SettingsProfileEntity item);
  }

  public interface OnItemLongClickListener {
    void onItemLongClick(@NonNull SettingsProfileEntity item, @NonNull View anchor);
  }

  private final List<SettingsProfileEntity> items = new ArrayList<>();
  private OnItemClickListener clickListener;
  private OnItemLongClickListener longClickListener;

  public void setOnItemClickListener(OnItemClickListener listener) {
    this.clickListener = listener;
  }

  public void setOnItemLongClickListener(OnItemLongClickListener listener) {
    this.longClickListener = listener;
  }

  public void submitList(@NonNull List<SettingsProfileEntity> data) {
    items.clear();
    items.addAll(data);
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View v =
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_profile, parent, false);
    return new VH(v);
  }

  @Override
  public void onBindViewHolder(@NonNull VH h, int position) {
    SettingsProfileEntity e = items.get(position);

    h.name.setText(e.name);

    if (h.activeChip != null) {
      h.activeChip.setVisibility(e.isActive ? View.VISIBLE : View.GONE);
    }

    String dateStr =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(new Date(e.updatedAt));
    if (h.modified != null) {
      h.modified.setText(
          h.itemView.getContext().getString(R.string.profile_last_modified, dateStr));
    }

    h.itemView.setOnClickListener(
        v -> {
          if (clickListener != null) clickListener.onItemClick(e);
        });
    h.itemView.setOnLongClickListener(
        v -> {
          if (longClickListener != null) {
            longClickListener.onItemLongClick(e, v);
            return true;
          }
          return false;
        });
  }

  @Override
  public int getItemCount() {
    return items.size();
  }

  static class VH extends RecyclerView.ViewHolder {
    TextView name;
    Chip activeChip;
    TextView modified;

    VH(@NonNull View itemView) {
      super(itemView);
      name = itemView.findViewById(R.id.profileName);
      activeChip = itemView.findViewById(R.id.chipActive);
      modified = itemView.findViewById(R.id.profileModified);
    }
  }
}

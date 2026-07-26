/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.camera;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.ui.UIUtils;
import java.io.IOException;

/**
 * Helper class that encapsulates PDF import logic extracted from CameraFragment. Handles rendering
 * PDF pages as bitmaps, showing page selection dialogs for multi-page PDFs, and thumbnail
 * generation.
 */
final class PdfImportHelper {

  private static final String TAG = "PdfImportHelper";

  /** Callback for single-page delivery (kept for backwards compat with share-intent flow). */
  interface PdfBitmapCallback {
    void onBitmapReady(Bitmap bitmap);
  }

  /** Callback for multi-page delivery (batch import). */
  interface PdfBatchCallback {
    void onBitmapsReady(List<Bitmap> bitmaps);
  }

  private PdfImportHelper() {}

  /**
   * Handles PDF import. For single-page PDFs, renders directly. For multi-page PDFs, shows a page
   * selection dialog. When {@code batchMode} is true the dialog allows multi-select; otherwise only
   * one page can be chosen at a time.
   */
  static void handlePdfImport(
      @NonNull Fragment fragment,
      @NonNull Uri pdfUri,
      boolean batchMode,
      @NonNull PdfBatchCallback batchCallback) {
    handlePdfImportInternal(fragment, pdfUri, batchMode, batchCallback);
  }

  private static void handlePdfImportInternal(
      @NonNull Fragment fragment,
      @NonNull Uri pdfUri,
      boolean batchMode,
      @NonNull PdfBatchCallback batchCallback) {
    new Thread(
            () -> {
              ParcelFileDescriptor pfd = null;
              android.graphics.pdf.PdfRenderer renderer = null;
              try {
                Context ctx = fragment.getContext();
                if (ctx == null || !fragment.isAdded()) return;

                pfd = ctx.getContentResolver().openFileDescriptor(pdfUri, "r");
                if (pfd == null) {
                  runOnUiThread(
                      fragment,
                      () ->
                          UIUtils.showToast(
                              fragment.requireContext(),
                              R.string.error_cannot_open_pdf,
                              Toast.LENGTH_SHORT));
                  return;
                }

                renderer = new android.graphics.pdf.PdfRenderer(pfd);
                int pageCount = renderer.getPageCount();

                if (pageCount == 0) {
                  runOnUiThread(
                      fragment,
                      () ->
                          UIUtils.showToast(
                              fragment.requireContext(),
                              R.string.error_pdf_empty,
                              Toast.LENGTH_SHORT));
                  return;
                }

                if (pageCount == 1) {
                  // Single page: render directly and deliver as a single-item list
                  Bitmap bitmap = renderPdfPage(renderer, 0);
                  runOnUiThread(
                      fragment, () -> batchCallback.onBitmapsReady(java.util.List.of(bitmap)));
                } else {
                  // Multiple pages: show page selection dialog
                  runOnUiThread(
                      fragment,
                      () ->
                          showPageSelectionDialog(
                              fragment, pdfUri, pageCount, batchMode, batchCallback));
                }
              } catch (IOException | SecurityException e) {
                Log.e(TAG, "PDF import error", e);
                runOnUiThread(
                    fragment,
                    () ->
                        UIUtils.showToast(
                            fragment.requireContext(),
                            R.string.error_pdf_import_failed,
                            Toast.LENGTH_SHORT));
              } finally {
                try {
                  if (renderer != null) renderer.close();
                  if (pfd != null) pfd.close();
                } catch (IOException ignored) {
                  // Best-effort; failure is non-critical
                }
              }
            })
        .start();
  }

  /** Renders a single PDF page as a high-resolution bitmap suitable for OCR. */
  static Bitmap renderPdfPage(android.graphics.pdf.PdfRenderer renderer, int pageIndex) {
    android.graphics.pdf.PdfRenderer.Page page = renderer.openPage(pageIndex);

    // Target DPI for OCR quality (300 DPI recommended)
    final int TARGET_DPI = 300;
    final float PDF_DPI = 72f; // Standard PDF resolution
    float scale = TARGET_DPI / PDF_DPI;

    int width = (int) (page.getWidth() * scale);
    int height = (int) (page.getHeight() * scale);

    // Memory limit: max 4096x4096 pixels
    final int MAX_DIMENSION = 4096;
    if (width > MAX_DIMENSION || height > MAX_DIMENSION) {
      float downScale = Math.min((float) MAX_DIMENSION / width, (float) MAX_DIMENSION / height);
      width = (int) (width * downScale);
      height = (int) (height * downScale);
      scale *= downScale;
    }

    Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    bitmap.eraseColor(android.graphics.Color.WHITE); // White background for transparent PDFs

    android.graphics.Matrix matrix = new android.graphics.Matrix();
    matrix.setScale(scale, scale);

    page.render(
        bitmap, null, matrix, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
    page.close();

    return bitmap;
  }

  /** Shows a dialog for selecting pages from a multi-page PDF with thumbnail previews. */
  private static void showPageSelectionDialog(
      @NonNull Fragment fragment,
      @NonNull Uri pdfUri,
      int pageCount,
      boolean batchMode,
      @NonNull PdfBatchCallback batchCallback) {
    if (!fragment.isAdded()) return;

    // Inflate custom dialog layout
    View dialogView =
        LayoutInflater.from(fragment.requireContext())
            .inflate(R.layout.dialog_pdf_page_selection, null);
    RecyclerView recyclerView = dialogView.findViewById(R.id.recycler_pages);
    View progressBar = dialogView.findViewById(R.id.progress_loading);
    View toolbarRow = dialogView.findViewById(R.id.toolbar_row);
    Button selectAllBtn = dialogView.findViewById(R.id.button_select_all);
    Button rangeBtn = dialogView.findViewById(R.id.button_select_range);
    Button confirmBtn = dialogView.findViewById(R.id.button_confirm_pages);
    Button cancelBtn = dialogView.findViewById(R.id.button_cancel_pages);

    recyclerView.setLayoutManager(new GridLayoutManager(fragment.requireContext(), 2));

    // Full-screen bottom sheet: expanded, non-collapsible, sheet height = MATCH_PARENT.
    BottomSheetDialog dialog = new BottomSheetDialog(fragment.requireContext());
    dialog.setContentView(dialogView);
    dialog.setOnShowListener(
        dlg -> {
          View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
          if (sheet != null) {
            sheet.getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
            sheet.requestLayout();
          }
          BottomSheetBehavior<?> behavior = dialog.getBehavior();
          behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
          behavior.setSkipCollapsed(true);
          behavior.setFitToContents(false);
        });

    // Shared mutable selection state (0-indexed page indices)
    Set<Integer> selectedIndices = new HashSet<>();

    Runnable updateConfirmButton =
        () -> {
          int n = selectedIndices.size();
          confirmBtn.setEnabled(n > 0);
          if (batchMode) {
            confirmBtn.setText(
                n > 0
                    ? fragment.getString(R.string.pdf_confirm_pages_n, n)
                    : fragment.getString(R.string.pdf_confirm_pages));
          }
        };

    // Array wrapper so the lambda can reference adapter before its local variable is assigned.
    PdfPageThumbnailAdapter[] adapterRef = new PdfPageThumbnailAdapter[1];
    PdfPageThumbnailAdapter adapter =
        new PdfPageThumbnailAdapter(
            pageCount,
            fragment,
            pageIndex -> {
              if (batchMode) {
                // Multi-select: toggle the tapped page
                if (!selectedIndices.remove(pageIndex)) selectedIndices.add(pageIndex);
              } else {
                // Single-select: only one page allowed at a time
                selectedIndices.clear();
                selectedIndices.add(pageIndex);
                if (adapterRef[0] != null) adapterRef[0].notifyDataSetChanged();
              }
              updateConfirmButton.run();
            });
    adapterRef[0] = adapter;
    adapter.setSelectionState(selectedIndices);

    recyclerView.setAdapter(adapter);

    // Batch-only toolbar: Select All / Select Range
    if (batchMode && toolbarRow != null) {
      selectAllBtn.setOnClickListener(
          v -> {
            if (selectedIndices.size() == pageCount) {
              selectedIndices.clear();
            } else {
              for (int i = 0; i < pageCount; i++) selectedIndices.add(i);
            }
            adapter.notifyDataSetChanged();
            updateConfirmButton.run();
          });

      rangeBtn.setOnClickListener(
          v -> {
            EditText input = new EditText(fragment.requireContext());
            input.setHint(R.string.pdf_range_hint);
            new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(R.string.pdf_select_range)
                .setView(input)
                .setPositiveButton(
                    android.R.string.ok,
                    (d, w) -> {
                      List<Integer> parsed =
                          PdfRangeParser.parse(input.getText().toString(), pageCount);
                      selectedIndices.addAll(parsed);
                      adapter.notifyDataSetChanged();
                      updateConfirmButton.run();
                    })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
          });
    }

    cancelBtn.setOnClickListener(v -> dialog.dismiss());

    // Confirm: render selected pages and deliver batch
    confirmBtn.setOnClickListener(
        v -> {
          dialog.dismiss();
          List<Integer> sortedIndices = new ArrayList<>(new java.util.TreeSet<>(selectedIndices));
          renderSelectedPages(fragment, pdfUri, sortedIndices, batchCallback);
        });

    // Load thumbnails in background
    new Thread(
            () -> {
              ParcelFileDescriptor pfd = null;
              android.graphics.pdf.PdfRenderer renderer = null;
              try {
                Context ctx = fragment.getContext();
                if (ctx == null || !fragment.isAdded()) return;

                pfd = ctx.getContentResolver().openFileDescriptor(pdfUri, "r");
                if (pfd == null) return;

                renderer = new android.graphics.pdf.PdfRenderer(pfd);

                for (int i = 0; i < pageCount; i++) {
                  if (!fragment.isAdded()) break;
                  final int pageIndex = i;
                  Bitmap thumbnail = renderPdfPageThumbnail(renderer, pageIndex);
                  runOnUiThread(fragment, () -> adapter.setThumbnail(pageIndex, thumbnail));
                }

                // Hide progress; show grid and (in batch mode) the toolbar
                runOnUiThread(
                    fragment,
                    () -> {
                      if (progressBar != null) progressBar.setVisibility(View.GONE);
                      recyclerView.setVisibility(View.VISIBLE);
                      if (batchMode && toolbarRow != null)
                        toolbarRow.setVisibility(View.VISIBLE);
                    });
              } catch (IOException e) {
                Log.e(TAG, "PDF thumbnail loading error", e);
              } finally {
                try {
                  if (renderer != null) renderer.close();
                  if (pfd != null) pfd.close();
                } catch (IOException ignored) {
                  // Best-effort; failure is non-critical
                }
              }
            })
        .start();

    dialog.show();
  }

  /** Renders all selected pages in background and delivers them via batch callback. */
  private static void renderSelectedPages(
      @NonNull Fragment fragment,
      @NonNull Uri pdfUri,
      @NonNull List<Integer> indices,
      @NonNull PdfBatchCallback batchCallback) {
    new Thread(
            () -> {
              ParcelFileDescriptor pfd = null;
              android.graphics.pdf.PdfRenderer renderer = null;
              try {
                Context ctx = fragment.getContext();
                if (ctx == null || !fragment.isAdded()) return;
                pfd = ctx.getContentResolver().openFileDescriptor(pdfUri, "r");
                if (pfd == null) return;
                renderer = new android.graphics.pdf.PdfRenderer(pfd);
                List<Bitmap> results = new ArrayList<>();
                for (int idx : indices) {
                  if (!fragment.isAdded()) return;
                  results.add(renderPdfPage(renderer, idx));
                }
                final List<Bitmap> finalResults = results;
                runOnUiThread(fragment, () -> batchCallback.onBitmapsReady(finalResults));
              } catch (IOException e) {
                Log.e(TAG, "PDF batch render error", e);
                runOnUiThread(
                    fragment,
                    () ->
                        UIUtils.showToast(
                            fragment.requireContext(),
                            R.string.error_pdf_page_render_failed,
                            Toast.LENGTH_SHORT));
              } finally {
                try {
                  if (renderer != null) renderer.close();
                  if (pfd != null) pfd.close();
                } catch (IOException ignored) {
                  // Best-effort; failure is non-critical
                }
              }
            })
        .start();
  }

  /** Renders a PDF page as a small thumbnail for preview. */
  static Bitmap renderPdfPageThumbnail(android.graphics.pdf.PdfRenderer renderer, int pageIndex) {
    android.graphics.pdf.PdfRenderer.Page page = renderer.openPage(pageIndex);

    // Thumbnail size: max 200px on longest side
    final int THUMBNAIL_SIZE = 200;
    int pageWidth = page.getWidth();
    int pageHeight = page.getHeight();

    float scale = Math.min((float) THUMBNAIL_SIZE / pageWidth, (float) THUMBNAIL_SIZE / pageHeight);
    int width = (int) (pageWidth * scale);
    int height = (int) (pageHeight * scale);

    Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    bitmap.eraseColor(android.graphics.Color.WHITE);

    android.graphics.Matrix matrix = new android.graphics.Matrix();
    matrix.setScale(scale, scale);

    page.render(
        bitmap, null, matrix, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
    page.close();

    return bitmap;
  }

  private static void runOnUiThread(@NonNull Fragment fragment, @NonNull Runnable r) {
    if (!fragment.isAdded()) return;
    fragment.requireActivity().runOnUiThread(r);
  }

  /** Adapter for displaying PDF page thumbnails in a RecyclerView with multi-select support. */
  static class PdfPageThumbnailAdapter extends RecyclerView.Adapter<PdfPageThumbnailAdapter.VH> {
    private final int pageCount;
    private final Bitmap[] thumbnails;
    private final OnPageSelectedListener listener;
    private final Fragment fragment;
    private Set<Integer> selectionState;

    interface OnPageSelectedListener {
      void onPageSelected(int pageIndex);
    }

    PdfPageThumbnailAdapter(int pageCount, Fragment fragment, OnPageSelectedListener listener) {
      this.pageCount = pageCount;
      this.thumbnails = new Bitmap[pageCount];
      this.listener = listener;
      this.fragment = fragment;
    }

    void setSelectionState(Set<Integer> state) {
      this.selectionState = state;
    }

    void setThumbnail(int pageIndex, Bitmap thumbnail) {
      if (pageIndex >= 0 && pageIndex < thumbnails.length) {
        thumbnails[pageIndex] = thumbnail;
        notifyItemChanged(pageIndex);
      }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
      View view =
          LayoutInflater.from(parent.getContext())
              .inflate(R.layout.item_pdf_page_thumbnail, parent, false);
      return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
      holder.pageLabel.setText(fragment.getString(R.string.pdf_page_number, position + 1));
      holder.pageNumberBadge.setText(String.valueOf(position + 1));

      if (thumbnails[position] != null) {
        holder.thumbnail.setImageBitmap(thumbnails[position]);
        holder.loadingIndicator.setVisibility(View.GONE);
      } else {
        holder.thumbnail.setImageBitmap(null);
        holder.loadingIndicator.setVisibility(View.VISIBLE);
      }

      if (holder.selectedCheck != null) {
        boolean inSelectionMode = selectionState != null;
        holder.selectedCheck.setVisibility(inSelectionMode ? View.VISIBLE : View.GONE);
        if (inSelectionMode) holder.selectedCheck.setChecked(selectionState.contains(position));
      }

      holder.itemView.setOnClickListener(
          v -> {
            if (listener != null) listener.onPageSelected(position);
            if (selectionState != null) notifyItemChanged(position);
          });
    }

    @Override
    public int getItemCount() {
      return pageCount;
    }

    static class VH extends RecyclerView.ViewHolder {
      final ImageView thumbnail;
      final TextView pageLabel;
      final TextView pageNumberBadge;
      final View loadingIndicator;
      final CheckBox selectedCheck;

      VH(@NonNull View itemView) {
        super(itemView);
        thumbnail = itemView.findViewById(R.id.page_thumbnail);
        pageLabel = itemView.findViewById(R.id.page_label);
        pageNumberBadge = itemView.findViewById(R.id.page_number_badge);
        loadingIndicator = itemView.findViewById(R.id.thumbnail_loading);
        selectedCheck = itemView.findViewById(R.id.page_selected_check);
      }
    }
  }
}

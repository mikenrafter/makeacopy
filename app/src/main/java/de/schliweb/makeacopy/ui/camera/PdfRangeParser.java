package de.schliweb.makeacopy.ui.camera;

import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/**
 * Parses a human-readable page-range string (e.g. "1-3, 5, 7-9") into a sorted, deduplicated
 * list of 0-indexed page indices suitable for use with {@link android.graphics.pdf.PdfRenderer}.
 *
 * <p>Input uses 1-based page numbers. Out-of-range and malformed tokens are silently ignored.
 */
final class PdfRangeParser {

  private PdfRangeParser() {}

  /**
   * @param input   Comma-separated list of page numbers and ranges (e.g. "1-3, 5, 7-9").
   *                May be null or empty.
   * @param pageCount Total number of pages in the PDF (1-indexed max value).
   * @return Sorted, deduplicated list of 0-indexed page indices; never null, may be empty.
   */
  static List<Integer> parse(@Nullable String input, int pageCount) {
    if (input == null || input.isBlank() || pageCount <= 0) return Collections.emptyList();

    TreeSet<Integer> result = new TreeSet<>();
    for (String token : input.split(",")) {
      token = token.trim();
      if (token.isEmpty()) continue;
      if (token.contains("-")) {
        String[] parts = token.split("-", 2);
        if (parts.length == 2) {
          int lo = parsePageNumber(parts[0].trim());
          int hi = parsePageNumber(parts[1].trim());
          if (lo > 0 && hi >= lo) {
            for (int p = lo; p <= Math.min(hi, pageCount); p++) {
              result.add(p - 1); // convert to 0-indexed
            }
          }
        }
      } else {
        int p = parsePageNumber(token);
        if (p >= 1 && p <= pageCount) {
          result.add(p - 1);
        }
      }
    }
    return new ArrayList<>(result);
  }

  private static int parsePageNumber(String s) {
    try {
      return Integer.parseInt(s.trim());
    } catch (NumberFormatException e) {
      return -1;
    }
  }
}

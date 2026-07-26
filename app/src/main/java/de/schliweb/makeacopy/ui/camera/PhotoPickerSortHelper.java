package de.schliweb.makeacopy.ui.camera;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java helper that sorts a list of keys (URI strings or any token) by parallel timestamp
 * values. Extracted from CameraFragment for testability.
 */
final class PhotoPickerSortHelper {

  static final int NEWEST_FIRST = 0;
  static final int OLDEST_FIRST = 1;
  static final int SELECTION_ORDER = 2;

  private PhotoPickerSortHelper() {}

  /**
   * Sorts {@code keys} according to the given {@code mode}.
   *
   * @param keys       ordered list of identifiers (one per item)
   * @param timestamps parallel array of epoch-millisecond timestamps; 0 means "unknown/oldest"
   * @param mode       one of {@link #NEWEST_FIRST}, {@link #OLDEST_FIRST}, {@link #SELECTION_ORDER}
   * @return new sorted list (does not modify input)
   */
  static <T> List<T> sort(List<T> keys, long[] timestamps, int mode) {
    List<T> result = new ArrayList<>(keys);
    if (mode == SELECTION_ORDER) return result;

    result.sort(
        (a, b) -> {
          long ta = timestamps[keys.indexOf(a)];
          long tb = timestamps[keys.indexOf(b)];
          return mode == NEWEST_FIRST ? Long.compare(tb, ta) : Long.compare(ta, tb);
        });
    return result;
  }
}

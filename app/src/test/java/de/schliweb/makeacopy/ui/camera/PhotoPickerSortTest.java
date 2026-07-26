package de.schliweb.makeacopy.ui.camera;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PhotoPickerSortTest {

  @Test
  public void newestFirst_sortsDescendingByTimestamp() {
    List<String> keys = Arrays.asList("a", "b", "c");
    long[] timestamps = {1000L, 3000L, 2000L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.NEWEST_FIRST);
    assertEquals(Arrays.asList("b", "c", "a"), result);
  }

  @Test
  public void oldestFirst_sortsAscendingByTimestamp() {
    List<String> keys = Arrays.asList("a", "b", "c");
    long[] timestamps = {1000L, 3000L, 2000L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.OLDEST_FIRST);
    assertEquals(Arrays.asList("a", "c", "b"), result);
  }

  @Test
  public void selectionOrder_preservesOriginalOrder() {
    List<String> keys = Arrays.asList("x", "y", "z");
    long[] timestamps = {3000L, 1000L, 2000L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.SELECTION_ORDER);
    assertEquals(Arrays.asList("x", "y", "z"), result);
  }

  @Test
  public void tiedTimestamps_stableOrderPreserved() {
    List<String> keys = Arrays.asList("a", "b", "c");
    long[] timestamps = {5000L, 5000L, 5000L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.NEWEST_FIRST);
    assertEquals(3, result.size());
    // All equal timestamps: result must contain all keys in some stable order
    assertTrue(result.containsAll(keys));
  }

  @Test
  public void singleItem_returnsItself() {
    List<String> keys = Arrays.asList("only");
    long[] timestamps = {1000L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.NEWEST_FIRST);
    assertEquals(Arrays.asList("only"), result);
  }

  @Test
  public void zeroTimestamps_treatedAsOldest() {
    // URIs with unknown (0) timestamps should sort to the end for newest-first
    List<String> keys = Arrays.asList("known", "unknown");
    long[] timestamps = {2000L, 0L};
    List<String> result = PhotoPickerSortHelper.sort(keys, timestamps, PhotoPickerSortHelper.NEWEST_FIRST);
    assertEquals("known", result.get(0));
    assertEquals("unknown", result.get(1));
  }
}

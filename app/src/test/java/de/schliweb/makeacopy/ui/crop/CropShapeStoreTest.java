package de.schliweb.makeacopy.ui.crop;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

public class CropShapeStoreTest {

  private CropShapeStore store;

  @Before
  public void setUp() {
    store = new CropShapeStore();
  }

  @Test
  public void defaultsToSingleReusableSlot() {
    assertEquals(1, store.size());
    assertEquals(0, store.getSelectedIndex());
    assertTrue(store.canAdd());
  }

  @Test
  public void addShapeSelectsNewSlotAndKeepsPrior() {
    CropPolygonState seed = new CropPolygonState();
    seed.relativeCorners = new float[][] {{0.1f, 0.1f}, {0.9f, 0.1f}, {0.9f, 0.9f}, {0.1f, 0.9f}};
    store.getSelected().polygon = seed.copy();

    int idx = store.addShape(seed.copy());
    assertEquals(1, idx);
    assertEquals(2, store.size());
    assertEquals(1, store.getSelectedIndex());
    assertNotNull(store.get(0).polygon);
    assertNotNull(store.get(1).polygon);
    assertNotSame(store.get(0).polygon, store.get(1).polygon);
  }

  @Test
  public void addShapeRespectsMax() {
    for (int i = 1; i < CropShapeStore.MAX_SHAPES; i++) {
      assertTrue(store.canAdd());
      assertEquals(i, store.addShape(null));
    }
    assertFalse(store.canAdd());
    assertEquals(-1, store.addShape(null));
    assertEquals(CropShapeStore.MAX_SHAPES, store.size());
  }

  @Test
  public void clearAllHistoriesClearsEverySlot() {
    store.addShape(null);
    store.get(0).undo.add(new CropPolygonState());
    store.get(1).redo.add(new CropPolygonState());
    store.clearAllHistories();
    assertTrue(store.get(0).undo.isEmpty());
    assertTrue(store.get(0).redo.isEmpty());
    assertTrue(store.get(1).undo.isEmpty());
    assertTrue(store.get(1).redo.isEmpty());
  }

  @Test
  public void resetReturnsToSingleEmptySlot() {
    store.addShape(null);
    store.addShape(null);
    store.getSelected().undo.add(new CropPolygonState());
    store.reset();
    assertEquals(1, store.size());
    assertEquals(0, store.getSelectedIndex());
    assertNull(store.getSelected().polygon);
    assertTrue(store.getSelected().undo.isEmpty());
  }

  @Test
  public void selectChangesActiveIndex() {
    store.addShape(null);
    store.select(0);
    assertEquals(0, store.getSelectedIndex());
    store.select(1);
    assertEquals(1, store.getSelectedIndex());
  }

  @Test(expected = IndexOutOfBoundsException.class)
  public void selectOutOfRangeThrows() {
    store.select(3);
  }
}

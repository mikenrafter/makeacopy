package de.schliweb.makeacopy.ui.batch;

import static org.junit.Assert.*;

import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class BatchQueueViewModelTest {

  private BatchQueueViewModel vm;

  /** Helper: creates a BatchItem with no Android objects — safe for JVM tests. */
  private static BatchItem item(String label) {
    return new BatchItem(null, null, label);
  }

  @Before
  public void setUp() {
    ArchTaskExecutor.getInstance()
        .setDelegate(
            new TaskExecutor() {
              @Override
              public void executeOnDiskIO(Runnable r) {
                r.run();
              }

              @Override
              public void postToMainThread(Runnable r) {
                r.run();
              }

              @Override
              public boolean isMainThread() {
                return true;
              }
            });
    vm = new BatchQueueViewModel();
  }

  @After
  public void tearDown() {
    ArchTaskExecutor.getInstance().setDelegate(null);
  }

  @Test
  public void initialState_isEmpty_notActive() {
    assertTrue(vm.isEmpty());
    assertEquals(0, (int) vm.getPendingCount().getValue());
    assertFalse(vm.isBatchActive());
  }

  @Test
  public void enqueue_singleItem_countBecomesOne() {
    vm.enqueue(item("A"));
    assertEquals(1, (int) vm.getPendingCount().getValue());
    assertFalse(vm.isEmpty());
  }

  @Test
  public void enqueue_null_isIgnored() {
    vm.enqueue(null);
    assertTrue(vm.isEmpty());
    assertEquals(0, (int) vm.getPendingCount().getValue());
  }

  @Test
  public void enqueueAll_preservesFifoOrder() {
    vm.enqueueAll(Arrays.asList(item("A"), item("B"), item("C")));
    assertEquals(3, (int) vm.getPendingCount().getValue());
    assertEquals("A", vm.dequeue().label());
    assertEquals("B", vm.dequeue().label());
    assertEquals("C", vm.dequeue().label());
    assertTrue(vm.isEmpty());
  }

  @Test
  public void enqueueAll_null_isIgnored() {
    vm.enqueueAll(null);
    assertTrue(vm.isEmpty());
  }

  @Test
  public void enqueueAll_emptyList_isIgnored() {
    vm.enqueueAll(List.of());
    assertTrue(vm.isEmpty());
  }

  @Test
  public void dequeue_fifoOrder() {
    vm.enqueue(item("X"));
    vm.enqueue(item("Y"));
    assertEquals("X", vm.dequeue().label());
    assertEquals("Y", vm.dequeue().label());
  }

  @Test
  public void dequeue_onEmpty_returnsNull() {
    assertNull(vm.dequeue());
  }

  @Test
  public void dequeue_decrementsCount() {
    vm.enqueueAll(Arrays.asList(item("A"), item("B")));
    vm.dequeue();
    assertEquals(1, (int) vm.getPendingCount().getValue());
    vm.dequeue();
    assertEquals(0, (int) vm.getPendingCount().getValue());
  }

  @Test
  public void peek_doesNotRemoveItem() {
    vm.enqueue(item("Z"));
    BatchItem peeked = vm.peek();
    assertNotNull(peeked);
    assertEquals("Z", peeked.label());
    assertEquals(1, (int) vm.getPendingCount().getValue());
  }

  @Test
  public void peek_onEmpty_returnsNull() {
    assertNull(vm.peek());
  }

  @Test
  public void clear_resetsQueueAndDeactivates() {
    vm.setActive(true);
    vm.enqueueAll(Arrays.asList(item("A"), item("B")));
    vm.clear();
    assertTrue(vm.isEmpty());
    assertEquals(0, (int) vm.getPendingCount().getValue());
    assertFalse(vm.isBatchActive());
  }

  @Test
  public void setActive_toggles() {
    assertFalse(vm.isBatchActive());
    vm.setActive(true);
    assertTrue(vm.isBatchActive());
    vm.setActive(false);
    assertFalse(vm.isBatchActive());
  }
}

package de.schliweb.makeacopy.ui.batch;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

/**
 * Activity-scoped ViewModel that manages the queue of items waiting to enter the crop pipeline
 * during a batch scanning session.
 *
 * <p>Each {@link BatchItem} is either a URI (camera capture / file import) or a pre-decoded Bitmap
 * (PDF page). Items are processed FIFO: the caller dequeues one item, loads it into CropFragment,
 * and after cropping enqueues the next item (or navigates to Export when the queue is empty).
 */
public class BatchQueueViewModel extends ViewModel {

  private final Queue<BatchItem> pending = new ArrayDeque<>();
  private final MutableLiveData<Integer> pendingCount = new MutableLiveData<>(0);
  private boolean batchActive = false;

  public LiveData<Integer> getPendingCount() {
    return pendingCount;
  }

  public boolean isBatchActive() {
    return batchActive;
  }

  public void setActive(boolean active) {
    this.batchActive = active;
  }

  public void enqueue(BatchItem item) {
    if (item == null) return;
    pending.add(item);
    pendingCount.setValue(pending.size());
  }

  public void enqueueAll(List<BatchItem> items) {
    if (items == null || items.isEmpty()) return;
    for (BatchItem item : items) {
      if (item != null) pending.add(item);
    }
    pendingCount.setValue(pending.size());
  }

  /** Removes and returns the head of the queue, or {@code null} if empty. */
  public BatchItem dequeue() {
    BatchItem item = pending.poll();
    pendingCount.setValue(pending.size());
    return item;
  }

  /** Returns the head of the queue without removing it, or {@code null} if empty. */
  public BatchItem peek() {
    return pending.peek();
  }

  public boolean isEmpty() {
    return pending.isEmpty();
  }

  /** Clears all pending items and marks the batch as inactive. */
  public void clear() {
    pending.clear();
    batchActive = false;
    pendingCount.setValue(0);
  }
}

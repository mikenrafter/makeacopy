package de.schliweb.makeacopy.ui.batch;

import android.graphics.Bitmap;
import android.net.Uri;
import androidx.annotation.Nullable;

/**
 * An item in the batch processing queue. Holds either a URI (camera capture or file import) or an
 * already-decoded Bitmap (PDF page). Exactly one of {@code uri} / {@code bitmap} is non-null for a
 * valid item; the other is null.
 */
public record BatchItem(@Nullable Uri uri, @Nullable Bitmap bitmap, @Nullable String label) {

  public static BatchItem fromUri(Uri uri, String label) {
    return new BatchItem(uri, null, label);
  }

  public static BatchItem fromBitmap(Bitmap bitmap, String label) {
    return new BatchItem(null, bitmap, label);
  }

  public boolean hasUri() {
    return uri != null;
  }

  public boolean hasBitmap() {
    return bitmap != null;
  }
}

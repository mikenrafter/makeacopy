package de.schliweb.makeacopy.ui.crop;

import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.ViewAssertion;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import de.schliweb.makeacopy.HiltTestActivity;
import de.schliweb.makeacopy.R;
import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Pixel-level smoke tests for the crop toolbar's mode icons. */
@RunWith(AndroidJUnit4.class)
public class CropToolbarVisualTest {

  private static final int[] MODE_BUTTONS = {
    R.id.crop_edge_lock_button,
    R.id.crop_add_vertex_button,
    R.id.crop_columnar_split_button
  };

  @Test
  public void modeIconsRemainVisibleWhenInactive() {
    launchToolbar();

    for (int id : MODE_BUTTONS) {
      Espresso.onView(withId(id)).check(hasRenderedIcon());
    }
  }

  @Test
  public void modeIconsRemainVisibleWhenActive() {
    launchToolbar();

    Espresso.onView(withId(R.id.crop_add_vertex_button)).perform(clickModeButton());
    Espresso.onView(withId(R.id.crop_edge_lock_button)).perform(clickModeButton());
    Espresso.onView(withId(R.id.crop_columnar_split_button)).perform(clickModeButton());

    for (int id : MODE_BUTTONS) {
      Espresso.onView(withId(id)).check(hasRenderedIcon());
    }
  }

  private static void launchToolbar() {
    ActivityScenario<HiltTestActivity> scenario = ActivityScenario.launch(HiltTestActivity.class);
    scenario.onActivity(
        activity -> {
          Fragment fragment = new CropFragment();
          activity
              .getSupportFragmentManager()
              .beginTransaction()
              .replace(android.R.id.content, fragment, "crop_fragment")
              .commitNow();
        });
    scenario.onActivity(
        activity -> {
          View toolbar = activity.findViewById(R.id.toolbar_strip);
          toolbar.setVisibility(View.VISIBLE);
          toolbar.requestLayout();
        });
    Espresso.onView(withId(R.id.toolbar_strip))
        .check(
            androidx.test.espresso.assertion.ViewAssertions.matches(
                androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
  }

  private static ViewAction clickModeButton() {
    return new ViewAction() {
      @Override
      public Matcher<View> getConstraints() {
        return org.hamcrest.Matchers.allOf(
            androidx.test.espresso.matcher.ViewMatchers.isClickable(),
            androidx.test.espresso.matcher.ViewMatchers.isDisplayed());
      }

      @Override
      public String getDescription() {
        return "click crop mode button";
      }

      @Override
      public void perform(UiController controller, View view) {
        view.performClick();
        controller.loopMainThreadUntilIdle();
      }
    };
  }

  private static ViewAssertion hasRenderedIcon() {
    return (view, noViewFoundException) -> {
      if (noViewFoundException != null) throw noViewFoundException;
      assertTrue(view.getWidth() > 0 && view.getHeight() > 0);

      Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
      view.draw(new Canvas(bitmap));
      int background = bitmap.getPixel(0, 0);
      int visiblePixels = 0;
      int left = Math.max(0, view.getWidth() / 6);
      int top = Math.max(0, view.getHeight() / 6);
      int right = Math.min(view.getWidth(), view.getWidth() * 5 / 6);
      int bottom = Math.min(view.getHeight(), view.getHeight() * 5 / 6);
      for (int y = top; y < bottom; y++) {
        for (int x = left; x < right; x++) {
          if (pixelDiffers(bitmap.getPixel(x, y), background)) visiblePixels++;
        }
      }
      bitmap.recycle();
      assertTrue("crop mode icon rendered no visible pixels", visiblePixels >= 8);
    };
  }

  private static boolean pixelDiffers(int pixel, int background) {
    return Color.alpha(pixel) > 20
        && (Math.abs(Color.red(pixel) - Color.red(background)) > 12
            || Math.abs(Color.green(pixel) - Color.green(background)) > 12
            || Math.abs(Color.blue(pixel) - Color.blue(background)) > 12);
  }
}

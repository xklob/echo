package com.klob.echo;

import static org.junit.Assert.*;

import android.content.*;
import android.content.res.Configuration;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.material.chip.Chip;
import com.google.android.material.navigation.NavigationBarView;
import com.klob.echo.settings.AppSettings;
import com.klob.echo.storage.*;
import com.klob.echo.ui.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class InterfaceDeviceTest {
  private Context context;

  private void shell(String command) throws Exception {
    try (ParcelFileDescriptor p =
            InstrumentationRegistry.getInstrumentation()
                .getUiAutomation()
                .executeShellCommand(command);
        InputStream in = new FileInputStream(p.getFileDescriptor())) {
      while (in.read() != -1) {}
    }
  }

  private void await(java.util.function.BooleanSupplier condition) throws Exception {
    long end = SystemClock.elapsedRealtime() + 10000;
    while (!condition.getAsBoolean() && SystemClock.elapsedRealtime() < end) Thread.sleep(30);
    assertTrue(condition.getAsBoolean());
  }

  private static View find(View root, String label) {
    if (root instanceof TextView && label.contentEquals(((TextView) root).getText())) return root;
    if (root instanceof ViewGroup)
      for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
        View found = find(((ViewGroup) root).getChildAt(i), label);
        if (found != null) return found;
      }
    return null;
  }

  @Before
  public void setup() throws Exception {
    context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    AppSettings.prefs(context).edit().clear().commit();
    shell("cmd uimode night no");
    InstrumentationRegistry.getInstrumentation()
        .runOnMainSync(() -> AppSettings.applyTheme(context));
  }

  @After
  public void restore() throws Exception {
    AppSettings.prefs(context).edit().putString("theme", "system").commit();
    InstrumentationRegistry.getInstrumentation()
        .runOnMainSync(() -> AppSettings.applyTheme(context));
    shell("cmd uimode night auto");
  }

  private void theme(ActivityScenario<MainActivity> activity, int choice) {
    activity.onActivity(
        a -> {
          a.findViewById(R.id.theme_choice).performClick();
          a.getSupportFragmentManager().executePendingTransactions();
          AlertDialog dialog =
              (AlertDialog)
                  ((DialogFragment) a.getSupportFragmentManager().findFragmentByTag("theme"))
                      .requireDialog();
          dialog.getListView().performItemClick(null, choice, choice);
        });
    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
  }

  @Test
  public void customDurationSurvivesPresetsNavigationRecreationAndRelaunch() throws Exception {
    // An older installation had only the active duration; preserve it during migration.
    AppSettings.prefs(context).edit().putInt("lookback_seconds", 137).commit();
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      activity.onActivity(
          a -> {
            assertTrue(((Chip) a.findViewById(R.id.record_custom_chip)).isChecked());
            find(a.getWindow().getDecorView(), "1 min").performClick();
            assertEquals(137, AppSettings.customLookbackSeconds(context));
            a.findViewById(R.id.record_custom_chip).performClick();
            assertEquals(137, AppSettings.lookbackSeconds(context));
            a.findViewById(R.id.record_duration).performClick();
            a.getSupportFragmentManager().executePendingTransactions();
            AlertDialog dialog =
                (AlertDialog)
                    ((DialogFragment) a.getSupportFragmentManager().findFragmentByTag("duration"))
                        .requireDialog();
            ((EditText) dialog.findViewById(R.id.input_value)).setText("123");
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            ((NavigationBarView) a.findViewById(R.id.navigation))
                .setSelectedItemId(R.id.nav_settings);
            ((NavigationBarView) a.findViewById(R.id.navigation))
                .setSelectedItemId(R.id.nav_record);
          });
      activity.recreate();
      activity.onActivity(
          a -> {
            Chip custom = a.findViewById(R.id.record_custom_chip);
            assertTrue(custom.isChecked());
            assertTrue(custom.getText().toString().contains("2:03"));
            assertEquals(123, AppSettings.lookbackSeconds(context));
            find(a.getWindow().getDecorView(), "5 min").performClick();
          });
    }
    try (ActivityScenario<MainActivity> reopened = ActivityScenario.launch(MainActivity.class)) {
      reopened.onActivity(
          a -> {
            assertEquals(300, AppSettings.lookbackSeconds(context));
            assertFalse(((Chip) a.findViewById(R.id.record_custom_chip)).isChecked());
            a.findViewById(R.id.record_custom_chip).performClick();
            assertEquals(123, AppSettings.lookbackSeconds(context));
          });
    }
  }

  @Test
  public void navigationAndThemeSurviveRecreationAndSystemChanges() throws Exception {
    assertEquals("system", AppSettings.prefs(context).getString("theme", "system"));
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      activity.onActivity(
          a ->
              ((NavigationBarView) a.findViewById(R.id.navigation))
                  .setSelectedItemId(R.id.nav_settings));
      activity.recreate();
      activity.onActivity(
          a ->
              assertEquals(
                  R.id.nav_settings,
                  ((NavigationBarView) a.findViewById(R.id.navigation)).getSelectedItemId()));
      theme(activity, 2);
      await(() -> AppSettings.prefs(context).getString("theme", "").equals("dark"));
      activity.recreate();
      activity.onActivity(
          a ->
              assertEquals(
                  Configuration.UI_MODE_NIGHT_YES,
                  a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK));
      theme(activity, 1);
      activity.onActivity(
          a ->
              assertEquals(
                  Configuration.UI_MODE_NIGHT_NO,
                  a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK));
      theme(activity, 0);
      shell("cmd uimode night yes");
      Thread.sleep(700);
      activity.onActivity(
          a ->
              assertEquals(
                  Configuration.UI_MODE_NIGHT_YES,
                  a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK));
      shell("cmd uimode night no");
      Thread.sleep(700);
      activity.onActivity(
          a ->
              assertEquals(
                  Configuration.UI_MODE_NIGHT_NO,
                  a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK));
    }
  }

  @Test
  public void cameraPhrasesAndNumericDraftSurviveRecreation() throws Exception {
    shell("pm grant " + context.getPackageName() + " android.permission.CAMERA");
    assertEquals(30, AppSettings.prefs(context).getInt("camera_seconds", 30));
    try (ActivityScenario<DetailActivity> activity =
        ActivityScenario.launch(DetailActivity.intent(context, "tool_camera", R.string.camera))) {
      activity.onActivity(
          a -> {
            ((View)
                    find(a.getWindow().getDecorView(), a.getString(R.string.camera_back_phrase))
                        .getParent()
                        .getParent())
                .performClick();
            a.getSupportFragmentManager().executePendingTransactions();
            AlertDialog dialog =
                (AlertDialog)
                    ((DialogFragment)
                            a.getSupportFragmentManager().findFragmentByTag("back_phrase"))
                        .requireDialog();
            ((EditText) dialog.findViewById(R.id.input_value)).setText("record the back camera");
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            ((CompoundButton) a.findViewById(R.id.camera_enabled)).setChecked(true);
          });
      activity.recreate();
      activity.onActivity(
          a -> assertTrue(((CompoundButton) a.findViewById(R.id.camera_enabled)).isChecked()));
    }
    assertTrue(AppSettings.prefs(context).getBoolean("voice_camera_enabled", false));
    assertEquals(
        "record the back camera", AppSettings.prefs(context).getString("camera_back_phrase", ""));
    try (ActivityScenario<DetailActivity> activity =
        ActivityScenario.launch(
            DetailActivity.intent(context, "history", R.string.history_quality))) {
      activity.onActivity(
          a -> {
            ((View)
                    find(a.getWindow().getDecorView(), a.getString(R.string.memory_budget))
                        .getParent()
                        .getParent())
                .performClick();
            a.getSupportFragmentManager().executePendingTransactions();
            AlertDialog dialog =
                (AlertDialog)
                    ((DialogFragment) a.getSupportFragmentManager().findFragmentByTag("value"))
                        .requireDialog();
            ((EditText) dialog.findViewById(R.id.input_value)).setText("24");
          });
      activity.recreate();
      activity.onActivity(
          a -> {
            AlertDialog dialog =
                (AlertDialog)
                    ((DialogFragment) a.getSupportFragmentManager().findFragmentByTag("value"))
                        .requireDialog();
            assertEquals(
                "24", ((EditText) dialog.findViewById(R.id.input_value)).getText().toString());
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
          });
      assertEquals(24, AppSettings.prefs(context).getInt("ram_mb", 0));
    }
  }

  @Test
  public void escapeAndBackTurnTheHiddenEffectOffAndBackThenLeavesTheScreen() throws Exception {
    try (ActivityScenario<DetailActivity> activity =
        ActivityScenario.launch(DetailActivity.intent(context, "about", R.string.about_title))) {
      activity.onActivity(
          a -> {
            View root = a.findViewById(R.id.root);
            android.graphics.drawable.Drawable plain = root.getBackground();
            View version =
                find(
                    root,
                    a.getString(
                        R.string.version_value,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE));
            assertNotNull(version);
            for (int i = 0; i < 7; i++) version.performClick();
            assertNotSame(plain, root.getBackground());
            assertTrue(
                a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE)));
            assertSame(plain, root.getBackground());
            for (int i = 0; i < 7; i++) version.performClick();
            assertNotSame(plain, root.getBackground());
            a.getOnBackPressedDispatcher().onBackPressed();
            assertSame(plain, root.getBackground());
            assertFalse(a.isFinishing());
            a.getOnBackPressedDispatcher().onBackPressed();
          });
      await(() -> activity.getState() == androidx.lifecycle.Lifecycle.State.DESTROYED);
    }
  }
}

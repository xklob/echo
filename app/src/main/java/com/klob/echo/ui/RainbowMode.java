package com.klob.echo.ui;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import com.klob.echo.R;
import java.util.LinkedHashSet;
import java.util.Set;

/** Hidden UI-only rainbow background effect, isolated from recording state and services. */
final class RainbowMode {
  private static final long CYCLE_DURATION_MS = 24_000L;
  private static final int[] LIGHT_COLORS = {
    0xFFFFD1EA, 0xFFFFE1C2, 0xFFFFF4C7, 0xFFD4FBCE, 0xFFBEF6ED, 0xFFCCE0FF, 0xFFE9D7FF, 0xFFFFD1EA
  };
  private static final int[] DARK_COLORS = {
    0xFF492343, 0xFF4A2A1A, 0xFF3F3714, 0xFF1B3F24, 0xFF183E3C, 0xFF1F3052, 0xFF352152, 0xFF492343
  };

  private static boolean enabled;
  private static final KonamiSequence konami = new KonamiSequence();
  private static final Set<Controller> controllers = new LinkedHashSet<>();

  private RainbowMode() {}

  static void attach(AppCompatActivity activity) {
    View root = activity.findViewById(R.id.root);
    if (root == null) return;
    new Controller(activity, root);
  }

  static void bindVersionTaps(View versionView) {
    TapSequence taps = new TapSequence();
    versionView.setSoundEffectsEnabled(false);
    versionView.setOnClickListener(
        v -> {
          if (taps.record(SystemClock.uptimeMillis())) {
            konami.reset();
            toggle();
          }
        });
  }

  static boolean onKeyEvent(Activity activity, KeyEvent event) {
    if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return false;
    if (event.isAltPressed()
        || event.isCtrlPressed()
        || event.isMetaPressed()
        || event.isShiftPressed()) {
      konami.reset();
      return false;
    }
    int code = event.getKeyCode();
    if (code == KeyEvent.KEYCODE_ESCAPE) {
      konami.reset();
      if (enabled) {
        setEnabled(false);
        return true;
      }
      return false;
    }
    if (activity.getCurrentFocus() instanceof EditText) {
      konami.reset();
      return false;
    }
    int token = mapKeyCode(code);
    if (konami.record(token)) {
      toggle();
      return true;
    }
    return false;
  }

  private static int mapKeyCode(int keyCode) {
    switch (keyCode) {
      case KeyEvent.KEYCODE_DPAD_UP:
        return KonamiSequence.UP;
      case KeyEvent.KEYCODE_DPAD_DOWN:
        return KonamiSequence.DOWN;
      case KeyEvent.KEYCODE_DPAD_LEFT:
        return KonamiSequence.LEFT;
      case KeyEvent.KEYCODE_DPAD_RIGHT:
        return KonamiSequence.RIGHT;
      case KeyEvent.KEYCODE_B:
      case KeyEvent.KEYCODE_BUTTON_B:
        return KonamiSequence.B;
      case KeyEvent.KEYCODE_A:
      case KeyEvent.KEYCODE_BUTTON_A:
        return KonamiSequence.A;
      default:
        return 0;
    }
  }

  private static void toggle() {
    setEnabled(!enabled);
  }

  private static void setEnabled(boolean value) {
    if (enabled == value) return;
    enabled = value;
    for (Controller controller : controllers) {
      controller.apply();
    }
  }

  private static boolean animationsDisabled(Context context) {
    if (!ValueAnimator.areAnimatorsEnabled()) return true;
    try {
      return Settings.Global.getFloat(
              context.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
          <= 0f;
    } catch (RuntimeException ignored) {
      return false;
    }
  }

  private static boolean isDark(Context context) {
    return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
        == Configuration.UI_MODE_NIGHT_YES;
  }

  private static final class Controller implements DefaultLifecycleObserver {
    private final AppCompatActivity activity;
    private final View root;
    private final Drawable originalBackground;
    private final RainbowDrawable rainbowDrawable;
    private final OnBackPressedCallback backCallback;
    private @Nullable ValueAnimator animator;

    Controller(AppCompatActivity activity, View root) {
      this.activity = activity;
      this.root = root;
      this.originalBackground = root.getBackground();
      this.rainbowDrawable = new RainbowDrawable(isDark(activity) ? DARK_COLORS : LIGHT_COLORS);
      this.backCallback =
          new OnBackPressedCallback(enabled) {
            @Override
            public void handleOnBackPressed() {
              konami.reset();
              // Name the class: a bare setEnabled(false) here is this callback's own method, which
              // only switches the callback off and leaves the effect running.
              RainbowMode.setEnabled(false);
            }
          };
      activity.getOnBackPressedDispatcher().addCallback(activity, backCallback);
      activity.getLifecycle().addObserver(this);
      controllers.add(this);
      apply();
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
      apply();
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
      stopAnimator();
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
      stopAnimator();
      controllers.remove(this);
    }

    void apply() {
      backCallback.setEnabled(enabled);
      if (!enabled) {
        stopAnimator();
        root.setBackground(originalBackground);
        return;
      }
      if (root.getBackground() != rainbowDrawable) {
        root.setBackground(rainbowDrawable);
      }
      if (!activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) {
        stopAnimator();
        return;
      }
      if (animationsDisabled(activity)) {
        stopAnimator();
        rainbowDrawable.setPhase(0f);
        return;
      }
      startAnimator();
    }

    private void startAnimator() {
      if (animator != null && animator.isRunning()) return;
      ValueAnimator next = ValueAnimator.ofFloat(0f, 1f);
      next.setDuration(CYCLE_DURATION_MS);
      next.setRepeatCount(ValueAnimator.INFINITE);
      next.setInterpolator(new LinearInterpolator());
      next.addUpdateListener(
          animation -> rainbowDrawable.setPhase((Float) animation.getAnimatedValue()));
      animator = next;
      next.start();
    }

    private void stopAnimator() {
      if (animator != null) {
        animator.cancel();
        animator = null;
      }
    }
  }

  private static final class RainbowDrawable extends Drawable {
    private final int[] colors;
    private final Paint paint = new Paint(Paint.DITHER_FLAG);
    private final Matrix matrix = new Matrix();
    private @Nullable LinearGradient shader;
    private float phase;

    RainbowDrawable(int[] colors) {
      this.colors = colors;
    }

    void setPhase(float phase) {
      if (this.phase == phase) return;
      this.phase = phase;
      updateMatrix();
      invalidateSelf();
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
      super.onBoundsChange(bounds);
      int w = bounds.width();
      int h = bounds.height();
      if (w <= 0 || h <= 0) {
        shader = null;
        paint.setShader(null);
        return;
      }
      shader = new LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.REPEAT);
      updateMatrix();
      paint.setShader(shader);
    }

    private void updateMatrix() {
      if (shader == null) return;
      Rect bounds = getBounds();
      matrix.setTranslate(phase * bounds.width(), phase * bounds.height());
      shader.setLocalMatrix(matrix);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
      Rect bounds = getBounds();
      if (bounds.isEmpty()) return;
      if (shader == null) {
        paint.setColor(colors[0]);
      }
      canvas.drawRect(bounds, paint);
    }

    @Override
    public void setAlpha(int alpha) {
      paint.setAlpha(alpha);
      invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
      paint.setColorFilter(colorFilter);
      invalidateSelf();
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
      return PixelFormat.OPAQUE;
    }
  }

  static final class TapSequence {
    static final int REQUIRED_TAPS = 7;
    static final long WINDOW_MS = 3_000L;
    private final long[] times = new long[REQUIRED_TAPS];
    private int count;

    boolean record(long nowMs) {
      if (count < REQUIRED_TAPS) {
        times[count++] = nowMs;
      } else {
        System.arraycopy(times, 1, times, 0, REQUIRED_TAPS - 1);
        times[REQUIRED_TAPS - 1] = nowMs;
      }
      if (count == REQUIRED_TAPS && nowMs >= times[0] && nowMs - times[0] <= WINDOW_MS) {
        reset();
        return true;
      }
      return false;
    }

    void reset() {
      count = 0;
    }
  }

  static final class KonamiSequence {
    static final int UP = 1;
    static final int DOWN = 2;
    static final int LEFT = 3;
    static final int RIGHT = 4;
    static final int B = 5;
    static final int A = 6;
    private static final int[] CODE = {UP, UP, DOWN, DOWN, LEFT, RIGHT, LEFT, RIGHT, B, A};
    private final int[] entered = new int[CODE.length];
    private int length;

    boolean record(int token) {
      if (token == 0) {
        reset();
        return false;
      }
      if (length == CODE.length) {
        System.arraycopy(entered, 1, entered, 0, CODE.length - 1);
        length = CODE.length - 1;
      }
      entered[length++] = token;
      while (length > 0 && !matchesPrefix()) {
        System.arraycopy(entered, 1, entered, 0, length - 1);
        length--;
      }
      if (length == CODE.length) {
        reset();
        return true;
      }
      return false;
    }

    private boolean matchesPrefix() {
      for (int i = 0; i < length; i++) {
        if (entered[i] != CODE[i]) return false;
      }
      return true;
    }

    void reset() {
      length = 0;
    }
  }
}

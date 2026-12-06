package com.klob.echo.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import androidx.core.view.*;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.textfield.*;
import com.klob.echo.R;
import java.util.Locale;

/** Shared spacing and native Material components. All dimensions are density independent. */
final class Ui {
  private Ui() {}

  static int dp(Context c, float value) {
    return Math.round(value * c.getResources().getDisplayMetrics().density);
  }

  static int color(Context c, int attr) {
    return MaterialColors.getColor(c, attr, "Echo");
  }

  static LinearLayout column(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.VERTICAL);
    return v;
  }

  static NestedScrollView scroll(Context c, LinearLayout body) {
    NestedScrollView scroll = new NestedScrollView(c);
    scroll.setFillViewport(true);
    int width = c.getResources().getConfiguration().screenWidthDp;
    int side = dp(c, Math.max(20, (width - 720) / 2));
    body.setPadding(side, dp(c, 12), side, dp(c, 28));
    scroll.addView(body, new ViewGroup.LayoutParams(-1, -2));
    return scroll;
  }

  static void insets(android.app.Activity a) {
    WindowCompat.setDecorFitsSystemWindows(a.getWindow(), false);
    View root = a.findViewById(R.id.root);
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, insets) -> {
          androidx.core.graphics.Insets bars =
              insets.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
          v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime));
          return WindowInsetsCompat.CONSUMED;
        });
    boolean light =
        (a.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            != android.content.res.Configuration.UI_MODE_NIGHT_YES;
    WindowInsetsControllerCompat control = WindowCompat.getInsetsController(a.getWindow(), root);
    control.setAppearanceLightStatusBars(light);
    control.setAppearanceLightNavigationBars(light);
  }

  static TextView text(LinearLayout parent, CharSequence text, int size, boolean muted) {
    Context c = parent.getContext();
    TextView v = new TextView(c);
    v.setText(text);
    v.setTextSize(size);
    v.setLineSpacing(dp(c, 2), 1);
    v.setTextColor(
        color(
            c,
            muted
                ? com.google.android.material.R.attr.colorOnSurfaceVariant
                : com.google.android.material.R.attr.colorOnSurface));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = dp(c, 8);
    parent.addView(v, lp);
    return v;
  }

  static TextView text(LinearLayout p, int res, int size, boolean muted) {
    return text(p, p.getContext().getText(res), size, muted);
  }

  static TextView heading(LinearLayout p, int title) {
    TextView v = text(p, title, 20, false);
    v.setTypeface(v.getTypeface(), Typeface.BOLD);
    v.setPadding(0, dp(p.getContext(), 20), 0, dp(p.getContext(), 4));
    ViewCompat.setAccessibilityHeading(v, true);
    return v;
  }

  private static final ShapeAppearanceModel SQUARE =
      ShapeAppearanceModel.builder().setAllCornerSizes(0f).build();

  static CharSequence title(Context c, int screenRes) {
    return title(c, c.getString(screenRes), true);
  }

  static CharSequence title(Context c, CharSequence screen, boolean headingCase) {
    String app = c.getString(R.string.app_name);
    String raw = screen == null ? "" : screen.toString();
    String text = headingCase ? headingCase(raw, app) : raw;
    if (text.isEmpty() || text.equals(app)) return app;
    SpannableString span = new SpannableString(app + " // " + text);
    int start = app.length() + 1;
    span.setSpan(
        new ForegroundColorSpan(color(c, androidx.appcompat.R.attr.colorPrimary)),
        start,
        start + 2,
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return span;
  }

  /** A string resource written in sentence case, shown as a heading: a dialog or picker title. */
  static String headingCase(Context c, int res) {
    return headingCase(c.getString(res), c.getString(R.string.app_name));
  }

  /**
   * Keeps a long toolbar title whole: when it would be cut off it shrinks, down to 14 sp. Call once
   * per toolbar. A new title starts again from the full size.
   */
  static void fitTitle(MaterialToolbar toolbar) {
    final float[] fullSize = {0f};
    final String[] fitted = {null};
    toolbar.addOnLayoutChangeListener(
        (bar, l, t, r, b, ol, ot, or, ob) -> {
          CharSequence title = toolbar.getTitle();
          if (title == null) return;
          for (int i = 0; i < toolbar.getChildCount(); i++) {
            View child = toolbar.getChildAt(i);
            if (!(child instanceof TextView)) continue;
            TextView view = (TextView) child;
            if (!android.text.TextUtils.equals(view.getText(), title)) continue;
            if (fullSize[0] == 0f) fullSize[0] = view.getTextSize();
            String text = title.toString();
            if (!text.equals(fitted[0])) {
              fitted[0] = text;
              if (view.getTextSize() != fullSize[0]) {
                view.post(() -> view.setTextSize(TypedValue.COMPLEX_UNIT_PX, fullSize[0]));
                return;
              }
            }
            android.text.Layout layout = view.getLayout();
            if (layout == null || layout.getLineCount() == 0 || layout.getEllipsisCount(0) == 0) {
              return;
            }
            float wanted = view.getPaint().measureText(text);
            int room = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
            float smallest = dp(view.getContext(), 14) * view.getResources().getConfiguration().fontScale;
            float target = Math.max(smallest, view.getTextSize() * room / wanted * 0.98f);
            if (target < view.getTextSize() - 0.5f) {
              view.post(() -> view.setTextSize(TypedValue.COMPLEX_UNIT_PX, target));
            }
            return;
          }
        });
  }

  static String headingCase(String input, String appName) {
    if (input == null || input.isEmpty()) return "";
    StringBuilder out = new StringBuilder(input.length());
    int i = 0;
    int len = input.length();
    while (i < len) {
      if (Character.isWhitespace(input.charAt(i))) {
        out.append(input.charAt(i++));
        continue;
      }
      int start = i;
      while (i < len && !Character.isWhitespace(input.charAt(i))) i++;
      String word = input.substring(start, i);
      if (word.equals(appName)) {
        out.append(word);
      } else {
        boolean capNext = true;
        for (int j = 0; j < word.length(); j++) {
          char ch = word.charAt(j);
          if (capNext && Character.isLetter(ch)) {
            out.append(Character.toUpperCase(ch));
            capNext = false;
          } else {
            out.append(ch);
            if (ch == '-') capNext = true;
          }
        }
      }
    }
    return out.toString();
  }

  private static ColorStateList enabledColors(int enabled, int disabled) {
    return new ColorStateList(
        new int[][] {new int[] {-android.R.attr.state_enabled}, new int[] {}},
        new int[] {disabled, enabled});
  }

  static LinearLayout card(LinearLayout parent) {
    Context c = parent.getContext();
    MaterialCardView card = new MaterialCardView(c);
    card.setRadius(0);
    card.setShapeAppearanceModel(SQUARE);
    card.setCardElevation(0);
    card.setStrokeWidth(dp(c, 1));
    card.setStrokeColor(color(c, com.google.android.material.R.attr.colorOutlineVariant));
    card.setCardBackgroundColor(Color.TRANSPARENT);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = dp(c, 16);
    parent.addView(card, lp);
    LinearLayout body = column(c);
    body.setPadding(dp(c, 20), dp(c, 20), dp(c, 20), dp(c, 16));
    card.addView(body);
    return body;
  }

  static void setPrimary(MaterialButton button, boolean primary) {
    if (Boolean.valueOf(primary).equals(button.getTag(R.id.button_primary))) return;
    button.setTag(R.id.button_primary, primary);
    Context c = button.getContext();
    button.setCornerRadius(0);
    button.setShapeAppearanceModel(SQUARE);
    button.setStrokeWidth(dp(c, 1));
    button.setElevation(0f);
    button.setStateListAnimator(null);
    button.setAllCaps(primary);
    int minHeight = dp(c, 48);
    button.setMinHeight(minHeight);
    button.setMinimumHeight(minHeight);
    int muted = c.getColor(R.color.echo_muted);
    int line = c.getColor(R.color.echo_line);
    if (primary) {
      button.setBackgroundTintList(
          enabledColors(c.getColor(R.color.brand_green), Color.TRANSPARENT));
      ColorStateList fg = enabledColors(c.getColor(R.color.on_brand_green), muted);
      button.setTextColor(fg);
      button.setIconTint(fg);
      button.setStrokeColor(enabledColors(c.getColor(R.color.echo_accent), line));
    } else {
      button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
      ColorStateList fg = enabledColors(c.getColor(R.color.echo_text), muted);
      button.setTextColor(fg);
      button.setIconTint(fg);
      button.setStrokeColor(enabledColors(c.getColor(R.color.echo_edge), line));
    }
  }

  /** The confirming button of a destructive dialog: outlined in the error color, label as written. */
  static void setDestructive(MaterialButton button) {
    setPrimary(button, false);
    ColorStateList error = ColorStateList.valueOf(button.getContext().getColor(R.color.echo_error));
    button.setTextColor(error);
    button.setIconTint(error);
    button.setStrokeColor(error);
  }

  /** Gives the stock time picker the app's dialog look: a flat outlined panel and one primary button. */
  static void styleTimePicker(androidx.fragment.app.DialogFragment picker) {
    android.app.Dialog dialog = picker.getDialog();
    View view = picker.getView();
    if (dialog == null || view == null || dialog.getWindow() == null) return;
    Context c = view.getContext();
    android.graphics.drawable.Drawable panel = dialog.getWindow().getDecorView().getBackground();
    if (panel instanceof MaterialShapeDrawable) {
      MaterialShapeDrawable shape = (MaterialShapeDrawable) panel;
      shape.setFillColor(ColorStateList.valueOf(c.getColor(R.color.echo_surface)));
      shape.setStroke(dp(c, 1), c.getColor(R.color.echo_edge));
      shape.setElevation(0f);
    }
    dialog.getWindow().setElevation(0f);
    View ok = view.findViewById(com.google.android.material.R.id.material_timepicker_ok_button);
    View cancel =
        view.findViewById(com.google.android.material.R.id.material_timepicker_cancel_button);
    if (ok instanceof MaterialButton) setPrimary((MaterialButton) ok, true);
    if (cancel instanceof MaterialButton) setPrimary((MaterialButton) cancel, false);
  }

  /** A dialog builder with the app's flat panel: surface fill, a 1 dp edge outline and no shadow. */
  static MaterialAlertDialogBuilder dialog(Context c) {
    GradientDrawable panel = new GradientDrawable();
    panel.setColor(c.getColor(R.color.echo_surface));
    panel.setStroke(dp(c, 1), c.getColor(R.color.echo_edge));
    return new MaterialAlertDialogBuilder(c).setBackground(panel);
  }

  static MaterialButton button(LinearLayout parent, int label, boolean primary, Runnable action) {
    Context c = parent.getContext();
    MaterialButton b =
        new MaterialButton(
            c,
            null,
            primary
                ? com.google.android.material.R.attr.materialButtonStyle
                : com.google.android.material.R.attr.materialButtonOutlinedStyle);
    b.setText(label);
    setPrimary(b, primary);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = dp(c, 4);
    lp.bottomMargin = dp(c, 4);
    parent.addView(b, lp);
    b.setOnClickListener(v -> action.run());
    return b;
  }

  static void styleChip(Chip chip) {
    Context c = chip.getContext();
    chip.setShapeAppearanceModel(SQUARE);
    chip.setChipCornerRadius(0f);
    chip.setChipStrokeWidth(dp(c, 1));
    chip.setEnsureMinTouchTargetSize(true);
    chip.setCheckedIconVisible(false);
    int accentSoft = c.getColor(R.color.echo_accent_soft);
    int accentBorder = c.getColor(R.color.echo_accent_border);
    int edge = c.getColor(R.color.echo_edge);
    int line = c.getColor(R.color.echo_line);
    chip.setChipBackgroundColor(
        new ColorStateList(
            new int[][] {
              new int[] {-android.R.attr.state_enabled},
              new int[] {android.R.attr.state_checked},
              new int[] {android.R.attr.state_selected},
              new int[] {}
            },
            new int[] {Color.TRANSPARENT, accentSoft, accentSoft, Color.TRANSPARENT}));
    chip.setChipStrokeColor(
        new ColorStateList(
            new int[][] {
              new int[] {-android.R.attr.state_enabled},
              new int[] {android.R.attr.state_checked},
              new int[] {android.R.attr.state_selected},
              new int[] {}
            },
            new int[] {line, accentBorder, accentBorder, edge}));
    chip.setTextColor(enabledColors(c.getColor(R.color.echo_text), c.getColor(R.color.echo_muted)));
  }

  static void styleNavigation(NavigationBarView navigation) {
    Context c = navigation.getContext();
    navigation.setElevation(0);
    navigation.setItemActiveIndicatorShapeAppearance(SQUARE);
    navigation.setItemActiveIndicatorColor(
        ColorStateList.valueOf(c.getColor(R.color.echo_accent_soft)));
    int text = c.getColor(R.color.echo_text);
    int muted = c.getColor(R.color.echo_muted);
    ColorStateList itemColors =
        new ColorStateList(
            new int[][] {
              new int[] {android.R.attr.state_checked},
              new int[] {android.R.attr.state_pressed},
              new int[] {android.R.attr.state_focused},
              new int[] {android.R.attr.state_hovered},
              new int[] {}
            },
            new int[] {text, text, text, text, muted});
    navigation.setItemIconTintList(itemColors);
    navigation.setItemTextColor(itemColors);
    applyIndicatorStroke(navigation, dp(c, 1), c.getColor(R.color.echo_accent_border), true);
  }

  private static void applyIndicatorStroke(
      View view, int strokeWidth, int strokeColor, boolean root) {
    if (!root && view.getBackground() instanceof MaterialShapeDrawable) {
      ((MaterialShapeDrawable) view.getBackground()).setStroke(strokeWidth, strokeColor);
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        applyIndicatorStroke(group.getChildAt(i), strokeWidth, strokeColor, false);
      }
    }
  }

  static View row(LinearLayout parent, int title, CharSequence detail, Runnable action) {
    return row(parent, parent.getContext().getString(title), detail, action);
  }

  static View row(LinearLayout parent, CharSequence title, CharSequence detail, Runnable action) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(dp(c, 4), dp(c, 16), dp(c, 4), dp(c, 16));
    row.setMinimumHeight(dp(c, 72));
    LinearLayout labels = column(c);
    row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
    TextView t = text(labels, title, 16, false);
    ((LinearLayout.LayoutParams) t.getLayoutParams()).bottomMargin = dp(c, 4);
    TextView subtitle = text(labels, detail, 14, true);
    ((LinearLayout.LayoutParams) subtitle.getLayoutParams()).bottomMargin = 0;
    ImageView arrow = new ImageView(c);
    arrow.setImageResource(R.drawable.ic_chevron);
    arrow.setImageTintList(
        android.content.res.ColorStateList.valueOf(
            color(c, com.google.android.material.R.attr.colorOnSurfaceVariant)));
    arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(arrow, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
    android.util.TypedValue value = new android.util.TypedValue();
    c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
    row.setBackgroundResource(value.resourceId);
    row.setFocusable(true);
    row.setOnClickListener(v -> action.run());
    row.setContentDescription(title + ". " + detail);
    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    return row;
  }

  static View row(LinearLayout p, int title, int detail, Runnable action) {
    return row(p, title, p.getContext().getString(detail), action);
  }

  /**
   * A row that opens a page or dialog titled with the row's own name. The standard treats such a
   * navigation entry as a heading, so it is shown in Heading Case like the title it leads to.
   */
  static View pageRow(LinearLayout p, int title, CharSequence detail, Runnable action) {
    return row(p, headingCase(p.getContext(), title), detail, action);
  }

  static View pageRow(LinearLayout p, int title, int detail, Runnable action) {
    return pageRow(p, title, p.getContext().getString(detail), action);
  }

  static MaterialSwitch toggle(
      LinearLayout p,
      int title,
      int detail,
      boolean checked,
      java.util.function.Consumer<Boolean> change) {
    Context c = p.getContext();
    MaterialSwitch s = new MaterialSwitch(c);
    s.setText(title);
    s.setTextSize(16);
    s.setMinHeight(dp(c, 56));
    s.setChecked(checked);
    s.setSwitchPadding(dp(c, 16));
    p.addView(s, new LinearLayout.LayoutParams(-1, -2));
    if (detail != 0) text(p, detail, 14, true);
    s.setOnCheckedChangeListener((b, on) -> change.accept(on));
    return s;
  }

  static TextInputLayout input(LinearLayout p, int label, CharSequence value, int type) {
    Context c = p.getContext();
    TextInputLayout layout =
        new TextInputLayout(c, null, com.google.android.material.R.attr.textInputOutlinedStyle);
    layout.setBoxCornerRadii(0, 0, 0, 0);
    layout.setHint(c.getString(label));
    TextInputEditText e = new TextInputEditText(layout.getContext());
    Typeface face = e.getTypeface();
    e.setInputType(type);
    // A password input type switches the field to a monospace font. Keep the app font.
    e.setTypeface(face);
    e.setText(value);
    e.setTextSize(16);
    layout.addView(e, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = dp(c, 12);
    lp.bottomMargin = dp(c, 12);
    p.addView(layout, lp);
    return layout;
  }

  static void setText(TextView v, CharSequence text) {
    if (v != null && !v.getText().toString().contentEquals(text)) v.setText(text);
  }

  static String duration(long samples) {
    long seconds = Math.max(0, samples / 48000);
    return seconds >= 3600
        ? String.format(
            Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
        : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
  }

  static String bytes(long bytes) {
    return bytes >= 1048576
        ? String.format(Locale.getDefault(), "%.1f MB", bytes / 1048576.0)
        : String.format(Locale.getDefault(), "%d KB", Math.max(1, bytes / 1024));
  }
}

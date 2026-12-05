package com.klob.echo.ui;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.*;
import com.google.android.material.button.MaterialButton;
import com.klob.echo.R;

public final class ConfirmDialog extends DialogFragment {
  static void show(FragmentManager manager, int title, int message, int positive, String action) {
    ConfirmDialog d = new ConfirmDialog();
    Bundle b = new Bundle();
    b.putInt("title", title);
    b.putInt("message", message);
    b.putInt("positive", positive);
    b.putString("action", action);
    d.setArguments(b);
    d.show(manager, "confirm");
  }

  static void show(
      FragmentManager manager, int title, String message, int positive, String action) {
    if (manager.findFragmentByTag("confirm") != null) return;
    ConfirmDialog d = new ConfirmDialog();
    Bundle b = new Bundle();
    b.putInt("title", title);
    b.putString("message_text", message);
    b.putInt("positive", positive);
    b.putString("action", action);
    d.setArguments(b);
    d.show(manager, "confirm");
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(Bundle state) {
    Bundle b = requireArguments();
    return Ui.dialog(requireContext())
        .setTitle(Ui.headingCase(requireContext(), b.getInt("title")))
        .setMessage(
            b.containsKey("message_text")
                ? b.getString("message_text")
                : getString(b.getInt("message")))
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(
            b.getInt("positive"),
            (d, w) -> getParentFragmentManager().setFragmentResult("confirmed", b))
        .create();
  }

  @Override
  public void onStart() {
    super.onStart();
    // Deleting is destructive: its confirming button takes the error color, not the green primary look.
    if (requireArguments().getInt("positive") != R.string.delete) return;
    if (!(requireDialog() instanceof androidx.appcompat.app.AlertDialog)) return;
    android.widget.Button button =
        ((androidx.appcompat.app.AlertDialog) requireDialog())
            .getButton(android.content.DialogInterface.BUTTON_POSITIVE);
    if (button instanceof MaterialButton) Ui.setDestructive((MaterialButton) button);
  }
}

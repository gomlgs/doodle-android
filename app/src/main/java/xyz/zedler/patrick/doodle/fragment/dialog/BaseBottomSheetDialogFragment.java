/*
 * This file is part of Doodle Android.
 *
 * Doodle Android is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Doodle Android is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Doodle Android. If not, see <http://www.gnu.org/licenses/>.
 *
 * Copyright (c) 2019-2025 by Patrick Zedler
 */

package xyz.zedler.patrick.doodle.fragment.dialog;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.PaintDrawable;
import android.os.Build;
import android.os.Build.VERSION_CODES;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat.Type;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import xyz.zedler.patrick.doodle.R;
import xyz.zedler.patrick.doodle.activity.MainActivity;
import xyz.zedler.patrick.doodle.util.ResUtil;
import xyz.zedler.patrick.doodle.util.UiUtil;
import xyz.zedler.patrick.doodle.util.ViewUtil;

public class BaseBottomSheetDialogFragment extends BottomSheetDialogFragment {

  private MainActivity activity;
  private BottomSheetDialog dialog;
  private View decorView;
  private ViewUtil viewUtil;
  private int backgroundColor;
  private int currentInsetTop;
  private FullWidthListener fullWidthListener;

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    activity = (MainActivity) requireActivity();
    viewUtil = new ViewUtil();
  }

  @NonNull
  @Override
  public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
    dialog = new BottomSheetDialog(requireContext(), getTheme());
    dialog.setDismissWithAnimation(true);

    Window window = dialog.getWindow();
    if (window == null) {
      return dialog;
    }
    UiUtil.layoutEdgeToEdge(window);

    decorView = window.getDecorView();
    decorView.getViewTreeObserver().addOnGlobalLayoutListener(
        new ViewTreeObserver.OnGlobalLayoutListener() {
          @Override
          public void onGlobalLayout() {
            ViewGroup container = dialog.findViewById(com.google.android.material.R.id.container);
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (container == null || sheet == null) {
              return;
            }
            backgroundColor = ResUtil.getColor(activity, R.attr.colorSurfaceContainerLow);
            PaintDrawable background = new PaintDrawable(backgroundColor);
            int radius = UiUtil.dpToPx(requireContext(), 28);
            setCornerRadius(background, radius);
            sheet.setBackground(background);

            BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
            int peekHeightHalf = UiUtil.getDisplayHeight(requireContext()) / 2;
            if (Build.VERSION.SDK_INT >= VERSION_CODES.M) {
              // Animation broken on API 21
              behavior.setPeekHeight(peekHeightHalf);
            }

            boolean isFullWidth
                = behavior.getMaxWidth() >= UiUtil.getDisplayWidth(requireContext());
            if (fullWidthListener != null) {
              fullWidthListener.onKnowIfFullWidth(isFullWidth);
            }

            // Register a single BottomSheetCallback outside the insets listener
            behavior.addBottomSheetCallback(new BottomSheetCallback() {
              @Override
              public void onStateChanged(@NonNull View bottomSheet, int newState) {
                updateCornerRadii(bottomSheet, currentInsetTop, isFullWidth, radius, background);
              }

              @Override
              public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                updateCornerRadii(bottomSheet, currentInsetTop, isFullWidth, radius, background);
              }
            });

            // Handle all system bar and IME insets on decorView without overwriting BottomSheetDialog's listener on sheet
            ViewCompat.setOnApplyWindowInsetsListener(decorView, (view, insets) -> {
              Insets systemBars = insets.getInsets(Type.systemBars() | Type.displayCutout());
              int insetTop = systemBars.top;
              int insetBottom = systemBars.bottom;
              currentInsetTop = insetTop;

              layoutEdgeToEdge(window, insetBottom);
              applyBottomInset(insetBottom);

              if (!isFullWidth) {
                // Don't let the sheet go below the status bar
                container.setPadding(systemBars.left, insetTop, systemBars.right, 0);
              } else {
                container.setPadding(systemBars.left, 0, systemBars.right, 0);
              }

              int insetImeBottom = insets.getInsets(Type.ime()).bottom;
              boolean isImeVisible = insets.isVisible(Type.ime());
              int sheetBottomPadding = isImeVisible
                  ? Math.max(0, insetImeBottom - insetBottom)
                  : 0;
              sheet.setPadding(
                  sheet.getPaddingLeft(),
                  sheet.getPaddingTop(),
                  sheet.getPaddingRight(),
                  sheetBottomPadding
              );
              behavior.setSkipCollapsed(isImeVisible);
              behavior.setPeekHeight(
                  isImeVisible ? BottomSheetBehavior.PEEK_HEIGHT_AUTO : peekHeightHalf
              );

              return insets;
            });
            ViewCompat.requestApplyInsets(decorView);

            if (decorView.getViewTreeObserver().isAlive()) {
              ViewUtil.removeOnGlobalLayoutListener(decorView, this);
            }
          }
        });

    return dialog;
  }

  private void updateCornerRadii(
      View bottomSheet, int insetTop, boolean isFullWidth, int radius, PaintDrawable background
  ) {
    if (insetTop > 0 && bottomSheet.getTop() < insetTop && isFullWidth) {
      float fraction = Math.max(0f, (float) bottomSheet.getTop() / (float) insetTop);
      setCornerRadius(background, radius * fraction);
    } else if (bottomSheet.getTop() != 0 && isFullWidth) {
      setCornerRadius(background, radius);
    }
  }

  private void setCornerRadius(PaintDrawable drawable, float radius) {
    drawable.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
  }

  private void layoutEdgeToEdge(Window window, int insetBottom) {
    if (!isAdded()) {
      return;
    }
    boolean isOrientationPortraitOrNavAtBottom =
        UiUtil.isOrientationPortrait(requireContext()) || insetBottom > 0;
    boolean isDarkModeActive = UiUtil.isDarkModeActive(requireContext());

    // Always set light/dark nav bar icon contrast explicitly via WindowInsetsControllerCompat
    UiUtil.setLightNavigationBar(
        window, !isDarkModeActive && isOrientationPortraitOrNavAtBottom
    );
    UiUtil.setLightStatusBar(window, !isDarkModeActive);

    // On Android 15+ (API 35+), edge-to-edge is system-enforced and bar color setters are no-ops
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      window.setNavigationBarContrastEnforced(false);
      return;
    }

    int colorScrim = ColorUtils.setAlphaComponent(backgroundColor, (int) (0.7f * 255));

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // 29-34
      window.setStatusBarColor(Color.TRANSPARENT);
      if (UiUtil.isNavigationModeGesture(requireContext())) {
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setNavigationBarContrastEnforced(true);
      } else {
        if (isOrientationPortraitOrNavAtBottom) {
          window.setNavigationBarColor(colorScrim);
        } else {
          window.setNavigationBarColor(
              isDarkModeActive ? UiUtil.SCRIM_DARK_DIALOG : UiUtil.SCRIM_LIGHT_DIALOG
          );
          window.setNavigationBarDividerColor(
              ResUtil.getColor(activity, R.attr.colorOutlineVariant)
          );
        }
      }
    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) { // 28
      window.setStatusBarColor(Color.TRANSPARENT);
      if (isOrientationPortraitOrNavAtBottom) {
        window.setNavigationBarColor(colorScrim);
      } else {
        window.setNavigationBarColor(
            isDarkModeActive ? UiUtil.SCRIM_DARK_DIALOG : UiUtil.SCRIM_LIGHT_DIALOG
        );
        window.setNavigationBarDividerColor(
            ResUtil.getColor(activity, R.attr.colorOutlineVariant)
        );
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { // 26-27
      window.setStatusBarColor(Color.TRANSPARENT);
      if (isOrientationPortraitOrNavAtBottom) {
        window.setNavigationBarColor(colorScrim);
      } else {
        window.setNavigationBarColor(
            isDarkModeActive ? UiUtil.SCRIM_DARK_DIALOG : UiUtil.SCRIM_LIGHT_DIALOG
        );
      }
    } else { // down to 21
      if (isOrientationPortraitOrNavAtBottom) {
        window.setNavigationBarColor(isDarkModeActive ? colorScrim : UiUtil.SCRIM);
      } else {
        window.setNavigationBarColor(
            isDarkModeActive ? UiUtil.SCRIM_DARK_DIALOG : UiUtil.SCRIM_LIGHT_DIALOG
        );
      }
    }
  }

  public SharedPreferences getSharedPrefs() {
    return activity.getSharedPrefs();
  }

  public ViewUtil getViewUtil() {
    return viewUtil;
  }

  public void performHapticClick() {
    activity.performHapticClick();
  }

  public void performHapticHeavyClick() {
    activity.performHapticHeavyClick();
  }

  public void applyBottomInset(int bottom) {
  }

  public void setFullWidthListener(FullWidthListener listener) {
    fullWidthListener = listener;
  }

  public interface FullWidthListener {
    void onKnowIfFullWidth(boolean isFullWidth);
  }
}

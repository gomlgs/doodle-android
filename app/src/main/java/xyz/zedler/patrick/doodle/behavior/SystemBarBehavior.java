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

package xyz.zedler.patrick.doodle.behavior;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat.Type;
import androidx.core.widget.NestedScrollView;
import com.google.android.material.appbar.AppBarLayout;
import xyz.zedler.patrick.doodle.R;
import xyz.zedler.patrick.doodle.util.ResUtil;
import xyz.zedler.patrick.doodle.util.UiUtil;

public class SystemBarBehavior {

  private static final String TAG = SystemBarBehavior.class.getSimpleName();

  private final Activity activity;
  private final Window window;
  int containerPaddingLeft;
  int containerPaddingTop;
  int containerPaddingRight;
  int containerPaddingBottom;
  int scrollContentPaddingLeft;
  int scrollContentPaddingRight;
  int scrollContentPaddingBottom;
  int appBarPaddingLeft;
  int appBarPaddingRight;
  private AppBarLayout appBarLayout;
  private ViewGroup container;
  private NestedScrollView scrollView;
  private ViewGroup scrollContent;
  private boolean applyAppBarInsetOnContainer;
  private boolean applyStatusBarInsetOnContainer;
  private boolean hasScrollView;
  private boolean isScrollable;
  private int addBottomInset;

  public SystemBarBehavior(@NonNull Activity activity) {
    this.activity = activity;
    window = activity.getWindow();

    // GOING EDGE TO EDGE
    UiUtil.layoutEdgeToEdge(window);

    applyAppBarInsetOnContainer = true;
    applyStatusBarInsetOnContainer = true;
    hasScrollView = false;
    isScrollable = false;
  }

  public void setAppBar(AppBarLayout appBarLayout) {
    this.appBarLayout = appBarLayout;
    if (appBarLayout != null) {
      appBarPaddingLeft = appBarLayout.getPaddingLeft();
      appBarPaddingRight = appBarLayout.getPaddingRight();
    }
  }

  public void setContainer(ViewGroup container) {
    this.container = container;
    containerPaddingLeft = container.getPaddingLeft();
    containerPaddingTop = container.getPaddingTop();
    containerPaddingRight = container.getPaddingRight();
    containerPaddingBottom = container.getPaddingBottom();
  }

  public void setScroll(@NonNull NestedScrollView scrollView, @NonNull ViewGroup scrollContent) {
    this.scrollView = scrollView;
    this.scrollContent = scrollContent;
    scrollContentPaddingLeft = scrollContent.getPaddingLeft();
    scrollContentPaddingRight = scrollContent.getPaddingRight();
    scrollContentPaddingBottom = scrollContent.getPaddingBottom();
    hasScrollView = true;

    if (container == null) {
      setContainer(scrollView);
    }
  }

  public void setAdditionalBottomInset(int additional) {
    addBottomInset = additional;
  }

  public void setUp() {
    View root = window.getDecorView().findViewById(android.R.id.content);
    if (root != null) {
      // Clear any stale root padding from previous fragments/orientations
      root.setPadding(0, 0, 0, 0);
      ViewCompat.setOnApplyWindowInsetsListener(root, null);
    }

    if (appBarLayout != null) {
      ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (v, insets) -> {
        Insets barInsets = insets.getInsets(Type.systemBars() | Type.displayCutout());

        // STATUS BAR & HORIZONTAL CUTOUT/NAV INSET
        appBarLayout.setPadding(
            appBarPaddingLeft + barInsets.left,
            barInsets.top,
            appBarPaddingRight + barInsets.right,
            appBarLayout.getPaddingBottom()
        );
        appBarLayout.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);

        // APP BAR INSET
        if (container != null && applyAppBarInsetOnContainer) {
          ViewGroup.MarginLayoutParams params
              = (ViewGroup.MarginLayoutParams) container.getLayoutParams();
          params.topMargin = appBarLayout.getMeasuredHeight();
          container.setLayoutParams(params);
        } else if (container != null) {
          container.setPadding(
              containerPaddingLeft + barInsets.left,
              containerPaddingTop + (applyStatusBarInsetOnContainer ? barInsets.top : 0),
              containerPaddingRight + barInsets.right,
              container.getPaddingBottom()
          );
        }
        return insets;
      });
    }

    if (hasScrollView && scrollContent != null) {
      // Apply bottom and horizontal system bar / cutout insets to scrollContent
      ViewCompat.setOnApplyWindowInsetsListener(scrollContent, (v, insets) -> {
        Insets barInsets = insets.getInsets(Type.systemBars() | Type.displayCutout());
        scrollContent.setPadding(
            scrollContentPaddingLeft + barInsets.left,
            scrollContent.getPaddingTop(),
            scrollContentPaddingRight + barInsets.right,
            scrollContentPaddingBottom + addBottomInset + barInsets.bottom
        );
        return insets;
      });
      // If there is no app bar, also apply top status bar inset to container
      if (appBarLayout == null && container != null) {
        ViewCompat.setOnApplyWindowInsetsListener(container, (v, insets) -> {
          Insets barInsets = insets.getInsets(Type.systemBars() | Type.displayCutout());
          int statusBarInset = applyStatusBarInsetOnContainer ? barInsets.top : 0;
          container.setPadding(
              containerPaddingLeft,
              containerPaddingTop + statusBarInset,
              containerPaddingRight,
              containerPaddingBottom
          );
          return insets;
        });
      }
    } else if (container != null) {
      // Single combined listener on container so top, bottom, and horizontal insets never overwrite each other
      ViewCompat.setOnApplyWindowInsetsListener(container, (v, insets) -> {
        Insets barInsets = insets.getInsets(Type.systemBars() | Type.displayCutout());
        int topInset = (appBarLayout == null && applyStatusBarInsetOnContainer)
            ? barInsets.top
            : 0;
        container.setPadding(
            containerPaddingLeft + barInsets.left,
            containerPaddingTop + topInset,
            containerPaddingRight + barInsets.right,
            containerPaddingBottom + addBottomInset + barInsets.bottom
        );
        return insets;
      });
    }

    if (hasScrollView) {
      // call viewTreeObserver, this updates the system bar appearance
      measureScrollView();
    } else {
      // call directly because there won't be any changes caused by scroll content
      updateSystemBars();
    }

    if (appBarLayout != null) {
      ViewCompat.requestApplyInsets(appBarLayout);
    }
    if (scrollContent != null) {
      ViewCompat.requestApplyInsets(scrollContent);
    }
    if (container != null) {
      ViewCompat.requestApplyInsets(container);
    }
  }

  private void measureScrollView() {
    scrollView.getViewTreeObserver().addOnGlobalLayoutListener(
        new ViewTreeObserver.OnGlobalLayoutListener() {
          @Override
          public void onGlobalLayout() {
            int scrollViewHeight = scrollView.getMeasuredHeight();
            int scrollContentHeight = scrollContent.getHeight();
            isScrollable = scrollViewHeight - scrollContentHeight < 0;
            updateSystemBars();
            // Kill ViewTreeObserver
            if (scrollView.getViewTreeObserver().isAlive()) {
              scrollView.getViewTreeObserver().removeOnGlobalLayoutListener(
                  this
              );
            }
          }
        });
  }

  public void applyAppBarInsetOnContainer(boolean apply) {
    applyAppBarInsetOnContainer = apply;
  }

  public void applyStatusBarInsetOnContainer(boolean apply) {
    applyStatusBarInsetOnContainer = apply;
  }

  public static void applyBottomInset(@NonNull View view) {
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
    int marginBottom = params.bottomMargin;
    int marginRight = params.rightMargin;
    int marginLeft = params.leftMargin;
    ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
      Insets barInsets = insets.getInsets(Type.systemBars() | Type.displayCutout());
      params.bottomMargin = marginBottom + barInsets.bottom;
      params.rightMargin = marginRight + barInsets.right;
      params.leftMargin = marginLeft + barInsets.left;
      view.setLayoutParams(params);
      return insets;
    });
    ViewCompat.requestApplyInsets(view);
  }

  private void updateSystemBars() {
    boolean isOrientationPortrait = UiUtil.isOrientationPortrait(activity);
    boolean isDarkModeActive = UiUtil.isDarkModeActive(activity);

    // Always set light/dark system bar icon contrast explicitly for both light and dark mode
    UiUtil.setLightStatusBar(window, !isDarkModeActive);
    UiUtil.setLightNavigationBar(window, !isDarkModeActive);

    // On Android 15+ (API 35+), edge-to-edge is system-enforced and bar color setters are no-ops
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      window.setNavigationBarContrastEnforced(false);
      return;
    }

    int colorScrim = ResUtil.getColor(activity, R.attr.colorSurface, 0.7f);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // 29-34
      window.setStatusBarColor(Color.TRANSPARENT);
      if (UiUtil.isNavigationModeGesture(activity)) {
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setNavigationBarContrastEnforced(true);
      } else {
        if (isOrientationPortrait) {
          window.setNavigationBarColor(
              isScrollable ? colorScrim : Color.parseColor("#01000000")
          );
        } else {
          window.setNavigationBarDividerColor(
              ResUtil.getColor(activity, R.attr.colorOutlineVariant)
          );
          window.setNavigationBarColor(ResUtil.getColor(activity, R.attr.colorSurface));
        }
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) { // 28
      window.setStatusBarColor(Color.TRANSPARENT);
      if (isOrientationPortrait) {
        window.setNavigationBarColor(isScrollable ? colorScrim : Color.TRANSPARENT);
      } else {
        window.setNavigationBarDividerColor(
            ResUtil.getColor(activity, R.attr.colorOutlineVariant)
        );
        window.setNavigationBarColor(ResUtil.getColor(activity, R.attr.colorSurface));
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { // 26-27
      window.setStatusBarColor(Color.TRANSPARENT);
      if (isOrientationPortrait) {
        window.setNavigationBarColor(isScrollable ? colorScrim : Color.TRANSPARENT);
      } else {
        window.setNavigationBarColor(isDarkModeActive ? Color.BLACK : UiUtil.SCRIM);
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) { // 23-25
      window.setStatusBarColor(Color.TRANSPARENT);
      if (isOrientationPortrait) {
        window.setNavigationBarColor(
            isDarkModeActive ? (isScrollable ? colorScrim : Color.TRANSPARENT) : UiUtil.SCRIM
        );
      } else {
        window.setNavigationBarColor(isDarkModeActive ? colorScrim : UiUtil.SCRIM);
      }
    } else { // 21-22
      window.setStatusBarColor(isDarkModeActive ? Color.TRANSPARENT : UiUtil.SCRIM);
      if (isOrientationPortrait) {
        window.setNavigationBarColor(
            isDarkModeActive ? (isScrollable ? colorScrim : Color.TRANSPARENT) : UiUtil.SCRIM
        );
      } else {
        window.setNavigationBarColor(Color.BLACK);
      }
    }
  }
}

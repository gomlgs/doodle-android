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

package xyz.zedler.patrick.doodle.util;

import android.content.Context;
import android.os.Build;
import android.os.Build.VERSION;
import android.os.Build.VERSION_CODES;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.VibrationEffect.Composition;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;

public class HapticUtil {

  private final Vibrator vibrator;
  private final VibrationAttributes touchAttributes;
  private boolean enabled;

  public static final long TICK = 13;
  public static final long CLICK = 20;
  public static final long HEAVY = 50;

  public HapticUtil(Context context) {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.S) {
      VibratorManager manager =
          (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
      vibrator = manager != null ? manager.getDefaultVibrator() : null;
    } else {
      vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }
    if (Build.VERSION.SDK_INT >= VERSION_CODES.TIRAMISU) {
      touchAttributes = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH);
    } else {
      touchAttributes = null;
    }
    enabled = hasVibrator();
  }

  private void vibrateEffect(VibrationEffect effect) {
    if (!enabled || vibrator == null || Build.VERSION.SDK_INT < VERSION_CODES.O) {
      return;
    }
    if (Build.VERSION.SDK_INT >= VERSION_CODES.TIRAMISU && touchAttributes != null) {
      vibrator.vibrate(effect, touchAttributes);
    } else {
      vibrator.vibrate(effect);
    }
  }

  public void vibrate(long duration) {
    if (!enabled || vibrator == null) {
      return;
    }
    if (Build.VERSION.SDK_INT >= VERSION_CODES.O) {
      vibrateEffect(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
    } else {
      vibrator.vibrate(duration);
    }
  }

  private void vibrate(int effectId) {
    if (enabled && Build.VERSION.SDK_INT >= VERSION_CODES.Q) {
      vibrateEffect(VibrationEffect.createPredefined(effectId));
    }
  }

  public void tick() {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.Q) {
      vibrate(VibrationEffect.EFFECT_TICK);
    } else {
      vibrate(TICK);
    }
  }

  public void click() {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.Q) {
      vibrate(VibrationEffect.EFFECT_CLICK);
    } else {
      vibrate(CLICK);
    }
  }

  public void doubleClick() {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.Q) {
      vibrate(VibrationEffect.EFFECT_DOUBLE_CLICK);
    } else {
      vibrate(CLICK);
      new Handler(Looper.getMainLooper()).postDelayed(() -> vibrate(CLICK), 100);
    }
  }

  public void heavyClick() {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.Q) {
      vibrate(VibrationEffect.EFFECT_HEAVY_CLICK);
    } else {
      vibrate(HEAVY);
    }
  }

  public void explode() {
    if (enabled && VERSION.SDK_INT >= VERSION_CODES.R) {
      vibrateEffect(
          VibrationEffect.startComposition().addPrimitive(Composition.PRIMITIVE_SLOW_RISE).compose()
      );
    } else {
      heavyClick();
    }
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled && hasVibrator();
  }

  public boolean hasVibrator() {
    return vibrator != null && vibrator.hasVibrator();
  }

  public static boolean areSystemHapticsTurnedOn(Context context) {
    if (Build.VERSION.SDK_INT >= VERSION_CODES.TIRAMISU) {
      // On Android 13+, Settings.System.HAPTIC_FEEDBACK_ENABLED is deprecated and unreliable;
      // the system automatically enforces touch haptic settings via VibrationAttributes.USAGE_TOUCH.
      return true;
    }
    int hapticFeedbackEnabled = Settings.System.getInt(
        context.getContentResolver(), Settings.System.HAPTIC_FEEDBACK_ENABLED, 1
    );
    return hapticFeedbackEnabled != 0;
  }
}

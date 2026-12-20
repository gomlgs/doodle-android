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

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.UserManager;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.util.Calendar;
import java.util.concurrent.TimeUnit;
import xyz.zedler.patrick.doodle.Constants.DEF;
import xyz.zedler.patrick.doodle.Constants.PREF;
import xyz.zedler.patrick.doodle.service.RandomWallpaperWorker;

public class RandomUtil {

  private static final String TAG = RandomUtil.class.getSimpleName();
  private static final String WORK_NAME = "doodle_random_wallpaper_refresh";

  private final Context context;
  private final SharedPreferences sharedPrefs;
  private final Action action;
  private long period;
  private long lastChange;

  public interface Action {

    void execute(boolean force);
  }

  public RandomUtil(
      @NonNull Context context,
      @NonNull SharedPreferences sharedPrefs,
      @NonNull Action action
  ) {
    this.context = context.getApplicationContext();
    this.sharedPrefs = sharedPrefs;
    this.action = action;
    this.lastChange = sharedPrefs.getLong(PREF.RANDOM_LAST_CHANGE, System.currentTimeMillis());
  }

  public void scheduleDaily(String time) {
    if (time == null || !time.contains(":")) {
      time = DEF.DAILY_TIME;
    }

    Calendar calendar = Calendar.getInstance();
    long now = System.currentTimeMillis();
    calendar.setTimeInMillis(now);

    try {
      String[] parts = time.split(":");
      calendar.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
      calendar.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
    } catch (NumberFormatException | IndexOutOfBoundsException e) {
      Log.w(TAG, "scheduleDaily: invalid time format " + time, e);
      calendar.set(Calendar.HOUR_OF_DAY, 3);
      calendar.set(Calendar.MINUTE, 0);
    }
    calendar.set(Calendar.SECOND, 0);
    calendar.set(Calendar.MILLISECOND, 0);

    if (calendar.getTimeInMillis() <= now) {
      calendar.add(Calendar.DATE, 1);
    }

    long initialDelay = Math.max(0L, calendar.getTimeInMillis() - now);
    this.period = AlarmManager.INTERVAL_DAY;

    calendar.add(Calendar.DAY_OF_YEAR, -1);
    long scheduledPrev = calendar.getTimeInMillis();
    long savedLast = sharedPrefs.getLong(PREF.RANDOM_LAST_CHANGE, -1L);
    if (savedLast <= 0L || savedLast > now) {
      lastChange = scheduledPrev;
      sharedPrefs.edit().putLong(PREF.RANDOM_LAST_CHANGE, lastChange).apply();
    } else {
      lastChange = savedLast;
    }

    enqueuePeriodicWork(initialDelay, AlarmManager.INTERVAL_DAY);
  }

  public void scheduleInterval(long period) {
    long safePeriod = Math.max(PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS, period);
    this.period = safePeriod;
    long now = System.currentTimeMillis();
    long savedLast = sharedPrefs.getLong(PREF.RANDOM_LAST_CHANGE, -1L);
    if (savedLast <= 0L || savedLast > now) {
      lastChange = now;
      sharedPrefs.edit().putLong(PREF.RANDOM_LAST_CHANGE, lastChange).apply();
    } else {
      lastChange = savedLast;
    }

    long elapsed = now - lastChange;
    long initialDelay = elapsed >= safePeriod ? 0L : (safePeriod - elapsed);
    enqueuePeriodicWork(initialDelay, safePeriod);
  }

  public void changeIfRequired(boolean force) {
    if (period <= 0) {
      return;
    }
    long currentTime = System.currentTimeMillis();
    if (lastChange > currentTime) {
      // Clock moved backwards; reset baseline safely
      lastChange = currentTime;
      sharedPrefs.edit().putLong(PREF.RANDOM_LAST_CHANGE, lastChange).apply();
      return;
    }
    long nextChange = lastChange + period;
    if (currentTime >= nextChange) {
      action.execute(force);
      long difference = currentTime - nextChange;
      long multiple = difference / period;
      lastChange += period + multiple * period;
      sharedPrefs.edit().putLong(PREF.RANDOM_LAST_CHANGE, lastChange).apply();
    }
  }

  public void cancel() {
    if (!isUserUnlocked()) {
      return;
    }
    try {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    } catch (IllegalStateException e) {
      Log.w(TAG, "cancel: WorkManager unavailable", e);
    }
  }

  private void enqueuePeriodicWork(long initialDelayMillis, long repeatIntervalMillis) {
    if (!isUserUnlocked()) {
      return;
    }
    try {
      PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
          RandomWallpaperWorker.class,
          repeatIntervalMillis,
          TimeUnit.MILLISECONDS
      )
          .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
          .build();
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
          WORK_NAME,
          ExistingPeriodicWorkPolicy.UPDATE,
          request
      );
    } catch (IllegalStateException e) {
      Log.w(TAG, "enqueuePeriodicWork: WorkManager unavailable", e);
    }
  }

  private boolean isUserUnlocked() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      UserManager userManager = (UserManager) context.getSystemService(Context.USER_SERVICE);
      return userManager == null || userManager.isUserUnlocked();
    }
    return true;
  }
}

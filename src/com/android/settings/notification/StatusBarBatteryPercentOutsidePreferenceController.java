/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.notification;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settings.Utils;
import com.android.settings.core.BasePreferenceController;

/**
 * Controls whether the status bar battery percentage renders next to the icon rather than inside
 * it. Automatically reflects the circular style constraint where percentage is always placed
 * beside the ring.
 */
public class StatusBarBatteryPercentOutsidePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener, DefaultLifecycleObserver {

    private TwoStatePreference mPreference;

    private final ContentObserver mObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange, Uri uri) {
                    if (mPreference != null) {
                        updateState(mPreference);
                    }
                }
            };

    public StatusBarBatteryPercentOutsidePreferenceController(
            Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        if (!Utils.isBatteryPresent(mContext)) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        return mContext.getResources().getBoolean(
                com.android.internal.R.bool.config_battery_percentage_setting_available)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        mContext.getContentResolver().registerContentObserver(
                Settings.System.getUriFor(Settings.System.SHOW_BATTERY_PERCENT),
                false, mObserver);
        mContext.getContentResolver().registerContentObserver(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_BATTERY_STYLE),
                false, mObserver);
        mContext.getContentResolver().registerContentObserver(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_LEGACY_ICONS),
                false, mObserver);
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        mContext.getContentResolver().unregisterContentObserver(mObserver);
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof TwoStatePreference toggle)) {
            return;
        }
        final boolean showPercent = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.SHOW_BATTERY_PERCENT,
                mContext.getResources().getBoolean(
                        com.android.internal.R.bool.config_defaultBatteryPercentageSetting)
                        ? 1 : 0) != 0;
        final boolean isCircle = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.STATUS_BAR_BATTERY_STYLE, 0) == 1;
        final boolean isLegacy = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.STATUS_BAR_LEGACY_ICONS, 0) != 0;
        final boolean isOutside = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.STATUS_BAR_BATTERY_PERCENT_OUTSIDE, 0) != 0;

        if (!showPercent) {
            toggle.setEnabled(false);
            toggle.setChecked(isOutside);
            toggle.setSummary(R.string.status_bar_battery_percent_outside_summary);
        } else if (isLegacy) {
            toggle.setEnabled(false);
            toggle.setChecked(true);
            toggle.setSummary(R.string.status_bar_battery_percent_outside_legacy_summary);
        } else if (isCircle) {
            toggle.setEnabled(false);
            toggle.setChecked(true);
            toggle.setSummary(R.string.status_bar_battery_percent_outside_circle_summary);
        } else {
            toggle.setEnabled(true);
            toggle.setChecked(isOutside);
            toggle.setSummary(R.string.status_bar_battery_percent_outside_summary);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean outside = Boolean.TRUE.equals(newValue);
        Settings.System.putInt(
                mContext.getContentResolver(),
                Settings.System.STATUS_BAR_BATTERY_PERCENT_OUTSIDE,
                outside ? 1 : 0);
        return true;
    }
}

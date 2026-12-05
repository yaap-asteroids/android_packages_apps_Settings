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

package com.android.settings.system;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.SliderPreferenceController;
import com.android.settings.widget.SeekBarPreference;

/** Controls {@link Settings.System#QS_TILES_CIRCULAR_SIZE} in dp [72..80]. */
public class CircularQsTileSizePreferenceController extends SliderPreferenceController {

    private static final int MIN_SIZE = 72;
    private static final int MAX_SIZE = 80;
    private static final int DEFAULT_SIZE = 72;

    private SeekBarPreference mPreference;

    public CircularQsTileSizePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof SeekBarPreference seekBar) {
            mPreference = seekBar;
            seekBar.setMin(MIN_SIZE);
            seekBar.setMax(MAX_SIZE);
            seekBar.setContinuousUpdates(true);
            seekBar.setHapticFeedbackMode(SeekBarPreference.HAPTIC_FEEDBACK_MODE_ON_TICKS);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        preference.setSummary(
                mContext.getString(
                        R.string.qs_tiles_circular_size_summary_value, getSliderPosition()));
    }

    @Override
    public int getSliderPosition() {
        final int value = Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.QS_TILES_CIRCULAR_SIZE,
                DEFAULT_SIZE);
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, value));
    }

    @Override
    public boolean setSliderPosition(int position) {
        final int clamped = Math.max(MIN_SIZE, Math.min(MAX_SIZE, position));
        Settings.System.putInt(
                mContext.getContentResolver(),
                Settings.System.QS_TILES_CIRCULAR_SIZE,
                clamped);
        if (mPreference != null) {
            mPreference.setSummary(
                    mContext.getString(R.string.qs_tiles_circular_size_summary_value, clamped));
        }
        return true;
    }

    @Override
    public int getMin() {
        return MIN_SIZE;
    }

    @Override
    public int getMax() {
        return MAX_SIZE;
    }
}

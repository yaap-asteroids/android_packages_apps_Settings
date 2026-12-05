/*
 * Copyright (C) 2026 CandyOS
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

package com.android.settings.display.fonts;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.SeekBarPreference;

/**
 * Continuous SeekBarPreference with safe min/max clamping and custom value formatting.
 */
public final class OhMyFontSliderPreference extends SeekBarPreference {

    public interface ValueFormatter {
        @NonNull String format(int value);
    }

    public interface OnValueChangedListener {
        void onValueChanged(int value);
    }

    @Nullable private ValueFormatter mFormatter;
    @Nullable private OnValueChangedListener mListener;
    @Nullable private String mDescription;
    private boolean mSuppressCallback = false;

    public OhMyFontSliderPreference(@NonNull Context context) {
        super(context);
        setPersistent(false);
        setShowSeekBarValue(false);
        setUpdatesContinuously(true);
        setOnPreferenceChangeListener((pref, newValue) -> {
            if (mSuppressCallback) return true;
            if (newValue instanceof Integer) {
                int val = (Integer) newValue;
                updateSummary(val);
                if (mListener != null) {
                    mListener.onValueChanged(val);
                }
            }
            return true;
        });
    }

    public void configure(
            @NonNull String key,
            int titleRes,
            int descRes,
            int min,
            int max,
            int step,
            int currentValue,
            @Nullable ValueFormatter formatter,
            @NonNull OnValueChangedListener listener) {
        setKey(key);
        setTitle(titleRes);
        mDescription = descRes != 0 ? getContext().getString(descRes) : null;
        mFormatter = formatter;
        mListener = listener;
        setMax(max);
        setMin(min);
        setSeekBarIncrement(Math.max(1, step));
        setCurrentValue(currentValue);
    }

    public void setCurrentValue(int value) {
        int clamped = Math.max(getMin(), Math.min(getMax(), value));
        mSuppressCallback = true;
        setValue(clamped);
        mSuppressCallback = false;
        updateSummary(clamped);
    }

    private void updateSummary(int value) {
        final String valText = mFormatter != null ? mFormatter.format(value) : String.valueOf(value);
        if (mDescription != null && !mDescription.isEmpty()) {
            setSummary(valText + " — " + mDescription);
        } else {
            setSummary(valText);
        }
    }
}

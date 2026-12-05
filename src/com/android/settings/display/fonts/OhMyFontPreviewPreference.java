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
import android.graphics.Typeface;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

/**
 * Live preview card preference rendering SF Pro (all weights, italic, condensed, OTL),
 * New York Serif, SF Mono, and Courier Prime in real time as sliders move.
 */
public final class OhMyFontPreviewPreference extends Preference {

    public interface ActionListener {
        void onApplyClicked();
        void onResetClicked();
    }

    @Nullable private OhMyFontConfigModel mModel;
    @Nullable private ActionListener mActionListener;
    private boolean mHasUnsavedChanges = false;
    private boolean mFontsMissing = false;

    @Nullable private TextView mBadge;
    @Nullable private TextView mAxesInfo;
    @Nullable private TextView mHeadline;
    @Nullable private TextView mBody;
    @Nullable private TextView mWLight;
    @Nullable private TextView mWRegular;
    @Nullable private TextView mWMedium;
    @Nullable private TextView mWBold;
    @Nullable private TextView mWBlack;
    @Nullable private TextView mItalic;
    @Nullable private TextView mCondensed;
    @Nullable private TextView mSerif;
    @Nullable private TextView mMono;
    @Nullable private TextView mSerifMono;
    @Nullable private Button mApplyBtn;
    @Nullable private Button mResetBtn;

    public OhMyFontPreviewPreference(@NonNull Context context) {
        super(context);
        setLayoutResource(R.layout.omf_font_preview_card);
        setSelectable(false);
        setPersistent(false);
    }

    public void setActionListener(@Nullable ActionListener listener) {
        mActionListener = listener;
    }

    public void updatePreview(@NonNull OhMyFontConfigModel model, boolean hasUnsavedChanges) {
        mModel = model;
        mHasUnsavedChanges = hasUnsavedChanges;
        mFontsMissing = !OhMyFontConfigModel.areFontFilesAvailable();
        applyToViews();
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);

        mBadge = (TextView) holder.findViewById(R.id.omf_preview_badge);
        mAxesInfo = (TextView) holder.findViewById(R.id.omf_preview_axes_info);
        mHeadline = (TextView) holder.findViewById(R.id.omf_preview_headline);
        mBody = (TextView) holder.findViewById(R.id.omf_preview_body);
        mWLight = (TextView) holder.findViewById(R.id.omf_preview_w_light);
        mWRegular = (TextView) holder.findViewById(R.id.omf_preview_w_regular);
        mWMedium = (TextView) holder.findViewById(R.id.omf_preview_w_medium);
        mWBold = (TextView) holder.findViewById(R.id.omf_preview_w_bold);
        mWBlack = (TextView) holder.findViewById(R.id.omf_preview_w_black);
        mItalic = (TextView) holder.findViewById(R.id.omf_preview_italic);
        mCondensed = (TextView) holder.findViewById(R.id.omf_preview_condensed);
        mSerif = (TextView) holder.findViewById(R.id.omf_preview_serif);
        mMono = (TextView) holder.findViewById(R.id.omf_preview_mono);
        mSerifMono = (TextView) holder.findViewById(R.id.omf_preview_serif_mono);
        mApplyBtn = (Button) holder.findViewById(R.id.omf_btn_apply);
        mResetBtn = (Button) holder.findViewById(R.id.omf_btn_reset);

        if (mApplyBtn != null) {
            mApplyBtn.setOnClickListener(v -> {
                if (mActionListener != null) {
                    mActionListener.onApplyClicked();
                }
            });
        }
        if (mResetBtn != null) {
            mResetBtn.setOnClickListener(v -> {
                if (mActionListener != null) {
                    mActionListener.onResetClicked();
                }
            });
        }
        applyToViews();
    }

    private void applyToViews() {
        if (mModel == null || mHeadline == null) {
            return;
        }
        final String otl = (mModel.enabled && mModel.sansEnabled) ? mModel.getOtlString() : "";

        if (mBadge != null) {
            if (mFontsMissing) {
                mBadge.setText(R.string.omf_preview_status_missing);
            } else if (mHasUnsavedChanges) {
                mBadge.setText(R.string.omf_preview_status_unsaved);
            } else if (mModel.enabled) {
                mBadge.setText(R.string.omf_preview_status_active);
            } else {
                mBadge.setText(R.string.omf_preview_status_stock);
            }
        }

        if (mApplyBtn != null) {
            mApplyBtn.setEnabled(!mFontsMissing);
        }

        if (mAxesInfo != null) {
            if (!mModel.enabled) {
                mAxesInfo.setText(R.string.omf_preview_axes_stock);
            } else if (mModel.rounded) {
                mAxesInfo.setText(String.format(java.util.Locale.US,
                        "SF Pro Rounded · Body %d · Heavy %d · GRAD %d · SPAC %d",
                        mModel.bodyWeight, mModel.heavyWeight,
                        mModel.uprightGrade, mModel.roundedSpacing));
            } else {
                mAxesInfo.setText(String.format(java.util.Locale.US,
                        "SF Pro · Body %d · Heavy %d · opsz %d%s · wdth %d%% · GRAD %d",
                        mModel.bodyWeight, mModel.heavyWeight,
                        mModel.opsz, mModel.dynamicOpsz ? "a" : "",
                        mModel.uprightWidth, mModel.uprightGrade));
            }
        }

        // Headline uses Heavy/Medium weight; Body uses Body/Regular weight
        applyTypeface(mHeadline, mModel.buildPreviewSansWithOverride(4, false, false, mModel.heavyWeight), otl);
        applyTypeface(mBody, mModel.buildPreviewSansWithOverride(3, false, false, mModel.bodyWeight), otl);
        applyTypeface(mWLight, mModel.buildPreviewSans(2, false, false), otl);
        applyTypeface(mWRegular, mModel.buildPreviewSans(3, false, false), otl);
        applyTypeface(mWMedium, mModel.buildPreviewSans(4, false, false), otl);
        applyTypeface(mWBold, mModel.buildPreviewSans(6, false, false), otl);
        applyTypeface(mWBlack, mModel.buildPreviewSans(8, false, false), otl);
        applyTypeface(mItalic, mModel.buildPreviewSans(3, true, false), otl);
        applyTypeface(mCondensed, mModel.buildPreviewSans(3, false, true), otl);
        applyTypeface(mSerif, mModel.buildPreviewSerif(false, false), "");
        applyTypeface(mMono, mModel.buildPreviewMono(false), "");
        applyTypeface(mSerifMono, mModel.buildPreviewSerifMono(), "");
    }

    private static void applyTypeface(
            @Nullable TextView view, @NonNull Typeface tf, @NonNull String otl) {
        if (view == null) return;
        view.setTypeface(tf);
        view.setFontFeatureSettings(otl.isEmpty() ? null : otl);
    }
}

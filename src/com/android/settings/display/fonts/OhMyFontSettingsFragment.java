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

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.ServiceManager;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.internal.graphics.fonts.IFontManager;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Settings -> Display -> Fonts (Oh My Font) configuration screen.
 *
 * <p>Provides a live multi-family preview card and continuous sliders/toggles for every
 * Oh My Font parameter (SF Pro, SF Pro Rounded, New York Serif, SF Mono, Courier Prime,
 * Google Sans integration, all 9 upright weights, width, grade, optical size, YAXS, SPAC,
 * and OpenType Layout features).
 */
public class OhMyFontSettingsFragment extends SettingsPreferenceFragment
        implements OhMyFontPreviewPreference.ActionListener {

    private static final String TAG = "OhMyFontSettingsFragment";
    private static final String STATE_PENDING_CONFIG = "omf_pending_config";
    private static final String STATE_SAVED_CONFIG = "omf_saved_config";

    private OhMyFontConfigModel mModel = new OhMyFontConfigModel();
    private String mSavedJson = "";

    private OhMyFontPreviewPreference mPreviewPref;

    // General & presets
    private SwitchPreferenceCompat mEnableSwitch;
    private ListPreference mPresetPref;
    private OhMyFontSliderPreference mOpszSlider;
    private SwitchPreferenceCompat mDynamicOpszSwitch;

    // Families & integration
    private SwitchPreferenceCompat mSansSwitch;
    private SwitchPreferenceCompat mRoundedSwitch;
    private SwitchPreferenceCompat mSerifSwitch;
    private SwitchPreferenceCompat mMonoSwitch;
    private SwitchPreferenceCompat mSerifMonoSwitch;
    private ListPreference mGoogleSansPref;
    private SwitchPreferenceCompat mOverrideRobotoSwitch;
    private SwitchPreferenceCompat mOverrideRobotoFlexSwitch;
    private SwitchPreferenceCompat mOverrideSourceSansSwitch;

    // SF Pro Upright
    /** Mirrors OhMyFontOverlay.MIN_BODY_HEAVY_GAP in the framework. */
    private static final int MIN_BODY_HEAVY_GAP = 100;

    private OhMyFontSliderPreference mBodyWeightSlider;
    private OhMyFontSliderPreference mHeavyWeightSlider;
    private OhMyFontSliderPreference mUprightWeightShiftSlider;
    private OhMyFontSliderPreference mUprightWidthSlider;
    private OhMyFontSliderPreference mUprightGradeSlider;
    private OhMyFontSliderPreference mRoundedSpacingSlider;
    private final OhMyFontSliderPreference[] mWeightSliders =
            new OhMyFontSliderPreference[OhMyFontConfigModel.STANDARD_WEIGHTS.length];

    // SF Pro Italic
    private OhMyFontSliderPreference mItalicWeightShiftSlider;
    private OhMyFontSliderPreference mItalicYaxsSlider;

    // SF Pro Condensed
    private OhMyFontSliderPreference mCondensedWidthSlider;
    private OhMyFontSliderPreference mCondensedGradeSlider;
    private OhMyFontSliderPreference mCondensedWeightShiftSlider;

    // New York Serif
    private OhMyFontSliderPreference mSerifWeightShiftSlider;
    private OhMyFontSliderPreference mSerifOpszSlider;
    private OhMyFontSliderPreference mSerifGradeSlider;

    // SF Mono
    private OhMyFontSliderPreference mMonoWeightShiftSlider;
    private OhMyFontSliderPreference mMonoYaxsSlider;

    // OpenType Layout
    private final Map<String, SwitchPreferenceCompat> mOtlSwitches = new LinkedHashMap<>();

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DISPLAY;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null
                && savedInstanceState.containsKey(STATE_PENDING_CONFIG)
                && savedInstanceState.containsKey(STATE_SAVED_CONFIG)) {
            mModel = OhMyFontConfigModel.fromJsonString(
                    savedInstanceState.getString(STATE_PENDING_CONFIG));
            mSavedJson = savedInstanceState.getString(STATE_SAVED_CONFIG, "");
        } else {
            loadFromFontManager();
        }
        buildPreferenceScreen();
        syncUiFromModel();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PENDING_CONFIG, mModel.toJsonString());
        outState.putString(STATE_SAVED_CONFIG, mSavedJson);
    }

    private void loadFromFontManager() {
        try {
            IFontManager fm = getFontManager();
            if (fm != null) {
                String json = fm.getOhMyFontConfig();
                mModel = OhMyFontConfigModel.fromJsonString(json);
                mSavedJson = mModel.toJsonString();
                return;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load OMF config from FontManagerService", e);
        }
        mModel = new OhMyFontConfigModel();
        mSavedJson = mModel.toJsonString();
    }

    @Nullable
    private static IFontManager getFontManager() {
        IBinder binder = ServiceManager.getService(Context.FONT_SERVICE);
        return binder != null ? IFontManager.Stub.asInterface(binder) : null;
    }

    private void buildPreferenceScreen() {
        final Context ctx = getPrefContext();
        final PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(ctx);
        screen.setTitle(R.string.omf_fonts_title);

        // 1. Live preview card
        mPreviewPref = new OhMyFontPreviewPreference(ctx);
        mPreviewPref.setKey("omf_preview");
        mPreviewPref.setActionListener(this);
        screen.addPreference(mPreviewPref);

        // 2. General & Presets
        PreferenceCategory catGeneral = addCategory(screen, ctx, "cat_omf_general",
                R.string.omf_cat_general);

        mEnableSwitch = addSwitch(catGeneral, ctx, "omf_enabled",
                R.string.omf_enable_title, R.string.omf_enable_summary, val -> {
                    mModel.enabled = val;
                    onModelChanged();
                });

        mPresetPref = new ListPreference(ctx);
        mPresetPref.setKey("omf_preset");
        mPresetPref.setTitle(R.string.omf_preset_title);
        mPresetPref.setPersistent(false);
        mPresetPref.setEntries(R.array.omf_preset_entries);
        mPresetPref.setEntryValues(R.array.omf_preset_values);
        mPresetPref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        mPresetPref.setOnPreferenceChangeListener((pref, newVal) -> {
            mModel.applyPreset(String.valueOf(newVal));
            syncUiFromModel();
            return true;
        });
        catGeneral.addPreference(mPresetPref);

        mOpszSlider = addSlider(catGeneral, ctx, "omf_opsz",
                R.string.omf_opsz_title, R.string.omf_opsz_desc,
                17, 28, 1, mModel.opsz, v -> v + " pt", v -> {
                    mModel.opsz = v;
                    onModelChanged();
                });

        mDynamicOpszSwitch = addSwitch(catGeneral, ctx, "omf_dynamic_opsz",
                R.string.omf_dynamic_opsz_title, R.string.omf_dynamic_opsz_summary, val -> {
                    mModel.dynamicOpsz = val;
                    onModelChanged();
                });

        // 3. Font Families & System Integration
        PreferenceCategory catFamilies = addCategory(screen, ctx, "cat_omf_families",
                R.string.omf_cat_families);

        mSansSwitch = addSwitch(catFamilies, ctx, "omf_sans",
                R.string.omf_sans_title, R.string.omf_sans_summary, val -> {
                    mModel.sansEnabled = val;
                    onModelChanged();
                });

        mRoundedSwitch = addSwitch(catFamilies, ctx, "omf_rounded",
                R.string.omf_rounded_title, R.string.omf_rounded_summary, val -> {
                    mModel.rounded = val;
                    onModelChanged();
                });

        mSerifSwitch = addSwitch(catFamilies, ctx, "omf_serif",
                R.string.omf_serif_title, R.string.omf_serif_summary, val -> {
                    mModel.serifEnabled = val;
                    onModelChanged();
                });

        mMonoSwitch = addSwitch(catFamilies, ctx, "omf_mono",
                R.string.omf_mono_title, R.string.omf_mono_summary, val -> {
                    mModel.monoEnabled = val;
                    onModelChanged();
                });

        mSerifMonoSwitch = addSwitch(catFamilies, ctx, "omf_serif_mono",
                R.string.omf_serif_mono_title, R.string.omf_serif_mono_summary, val -> {
                    mModel.serifMonoEnabled = val;
                    onModelChanged();
                });

        mGoogleSansPref = new ListPreference(ctx);
        mGoogleSansPref.setKey("omf_google_sans");
        mGoogleSansPref.setTitle(R.string.omf_gs_title);
        mGoogleSansPref.setPersistent(false);
        mGoogleSansPref.setEntries(R.array.omf_gs_entries);
        mGoogleSansPref.setEntryValues(R.array.omf_gs_values);
        mGoogleSansPref.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        mGoogleSansPref.setOnPreferenceChangeListener((pref, newVal) -> {
            mModel.googleSansMode = String.valueOf(newVal);
            onModelChanged();
            return true;
        });
        catFamilies.addPreference(mGoogleSansPref);

        mOverrideRobotoSwitch = addSwitch(catFamilies, ctx, "omf_override_roboto",
                R.string.omf_override_roboto_title, R.string.omf_override_roboto_summary, val -> {
                    mModel.overrideRoboto = val;
                    onModelChanged();
                });

        mOverrideRobotoFlexSwitch = addSwitch(catFamilies, ctx, "omf_override_roboto_flex",
                R.string.omf_override_roboto_flex_title,
                R.string.omf_override_roboto_flex_summary, val -> {
                    mModel.overrideRobotoFlex = val;
                    onModelChanged();
                });

        mOverrideSourceSansSwitch = addSwitch(catFamilies, ctx, "omf_override_source_sans",
                R.string.omf_override_source_sans_title,
                R.string.omf_override_source_sans_summary, val -> {
                    mModel.overrideSourceSansPro = val;
                    onModelChanged();
                });

        // 4. SF Pro Upright Axes
        PreferenceCategory catUpright = addCategory(screen, ctx, "cat_omf_upright",
                R.string.omf_cat_upright);

        mBodyWeightSlider = addSlider(catUpright, ctx, "omf_body_weight",
                R.string.omf_body_weight_title, R.string.omf_body_weight_desc,
                200, 700, 5, mModel.bodyWeight, OhMyFontSettingsFragment::formatWeightLabel, v -> {
                    mModel.bodyWeight = v;
                    // Keep headlines visibly heavier than body text.
                    if (mModel.heavyWeight < v + MIN_BODY_HEAVY_GAP) {
                        mModel.heavyWeight = Math.min(900, v + MIN_BODY_HEAVY_GAP);
                    }
                    onModelChanged();
                });

        mHeavyWeightSlider = addSlider(catUpright, ctx, "omf_heavy_weight",
                R.string.omf_heavy_weight_title, R.string.omf_heavy_weight_desc,
                400, 900, 5, mModel.heavyWeight, OhMyFontSettingsFragment::formatWeightLabel, v -> {
                    mModel.heavyWeight = v;
                    if (mModel.bodyWeight > v - MIN_BODY_HEAVY_GAP) {
                        mModel.bodyWeight = Math.max(200, v - MIN_BODY_HEAVY_GAP);
                    }
                    onModelChanged();
                });

        mUprightWeightShiftSlider = addSlider(catUpright, ctx, "omf_upright_wght_shift",
                R.string.omf_upright_wght_shift_title, R.string.omf_upright_wght_shift_desc,
                -200, 200, 5, mModel.uprightWeightShift, OhMyFontSettingsFragment::formatSigned, v -> {
                    mModel.uprightWeightShift = v;
                    onModelChanged();
                });

        mUprightWidthSlider = addSlider(catUpright, ctx, "omf_upright_wdth",
                R.string.omf_upright_wdth_title, R.string.omf_upright_wdth_desc,
                30, 150, 1, mModel.uprightWidth, v -> v + "%", v -> {
                    mModel.uprightWidth = v;
                    onModelChanged();
                });

        mUprightGradeSlider = addSlider(catUpright, ctx, "omf_upright_grad",
                R.string.omf_upright_grad_title, R.string.omf_upright_grad_desc,
                400, 1000, 5, mModel.uprightGrade, String::valueOf, v -> {
                    mModel.uprightGrade = v;
                    onModelChanged();
                });

        mRoundedSpacingSlider = addSlider(catUpright, ctx, "omf_rounded_spac",
                R.string.omf_rounded_spac_title, R.string.omf_rounded_spac_desc,
                17, 28, 1, mModel.roundedSpacing, String::valueOf, v -> {
                    mModel.roundedSpacing = v;
                    onModelChanged();
                });

        // 5. SF Pro Per-Weight Fine-Tuning (9 weights)
        PreferenceCategory catWeights = addCategory(screen, ctx, "cat_omf_weights",
                R.string.omf_cat_weights);

        final int[] weightTitleRes = {
                R.string.omf_w100_title, R.string.omf_w200_title, R.string.omf_w300_title,
                R.string.omf_w400_title, R.string.omf_w500_title, R.string.omf_w600_title,
                R.string.omf_w700_title, R.string.omf_w800_title, R.string.omf_w900_title
        };
        for (int i = 0; i < OhMyFontConfigModel.STANDARD_WEIGHTS.length; i++) {
            final int index = i;
            int slot = OhMyFontConfigModel.STANDARD_WEIGHTS[i];
            mWeightSliders[i] = addSlider(catWeights, ctx, "omf_w" + slot,
                    weightTitleRes[i], R.string.omf_weight_slot_desc,
                    1, 1000, 5, mModel.weights[i],
                    v -> "wght " + v, v -> {
                        mModel.weights[index] = v;
                        onModelChanged();
                    });
        }

        // 6. SF Pro Italic Axes
        PreferenceCategory catItalic = addCategory(screen, ctx, "cat_omf_italic",
                R.string.omf_cat_italic);

        mItalicWeightShiftSlider = addSlider(catItalic, ctx, "omf_italic_wght_shift",
                R.string.omf_italic_wght_shift_title, R.string.omf_italic_wght_shift_desc,
                -100, 100, 5, mModel.italicWeightShift, OhMyFontSettingsFragment::formatSigned, v -> {
                    mModel.italicWeightShift = v;
                    onModelChanged();
                });

        mItalicYaxsSlider = addSlider(catItalic, ctx, "omf_italic_yaxs",
                R.string.omf_italic_yaxs_title, R.string.omf_italic_yaxs_desc,
                400, 1000, 5, mModel.italicYaxs, String::valueOf, v -> {
                    mModel.italicYaxs = v;
                    onModelChanged();
                });

        // 7. SF Pro Condensed Axes
        PreferenceCategory catCondensed = addCategory(screen, ctx, "cat_omf_condensed",
                R.string.omf_cat_condensed);

        mCondensedWidthSlider = addSlider(catCondensed, ctx, "omf_condensed_wdth",
                R.string.omf_condensed_wdth_title, R.string.omf_condensed_wdth_desc,
                30, 150, 1, mModel.condensedWidth, v -> v + "%", v -> {
                    mModel.condensedWidth = v;
                    onModelChanged();
                });

        mCondensedGradeSlider = addSlider(catCondensed, ctx, "omf_condensed_grad",
                R.string.omf_condensed_grad_title, R.string.omf_condensed_grad_desc,
                400, 1000, 5, mModel.condensedGrade, String::valueOf, v -> {
                    mModel.condensedGrade = v;
                    onModelChanged();
                });

        mCondensedWeightShiftSlider = addSlider(catCondensed, ctx, "omf_condensed_wght_shift",
                R.string.omf_condensed_wght_shift_title, R.string.omf_condensed_wght_shift_desc,
                -150, 150, 5, mModel.condensedWeightShift, OhMyFontSettingsFragment::formatSigned, v -> {
                    mModel.condensedWeightShift = v;
                    onModelChanged();
                });

        // 8. New York Serif Axes
        PreferenceCategory catSerif = addCategory(screen, ctx, "cat_omf_serif",
                R.string.omf_cat_serif);

        mSerifWeightShiftSlider = addSlider(catSerif, ctx, "omf_serif_wght_shift",
                R.string.omf_serif_wght_shift_title, R.string.omf_serif_wght_shift_desc,
                -150, 150, 5, mModel.serifWeightShift, OhMyFontSettingsFragment::formatSigned, v -> {
                    mModel.serifWeightShift = v;
                    onModelChanged();
                });

        mSerifOpszSlider = addSlider(catSerif, ctx, "omf_serif_opsz",
                R.string.omf_serif_opsz_title, R.string.omf_serif_opsz_desc,
                12, 256, 2, mModel.serifOpsz, v -> v + " pt", v -> {
                    mModel.serifOpsz = v;
                    onModelChanged();
                });

        mSerifGradeSlider = addSlider(catSerif, ctx, "omf_serif_grad",
                R.string.omf_serif_grad_title, R.string.omf_serif_grad_desc,
                0, 100, 5, mModel.serifGrade,
                v -> String.format(Locale.US, "%.2f", v / 100.0f), v -> {
                    mModel.serifGrade = v;
                    onModelChanged();
                });

        // 9. SF Mono Axes
        PreferenceCategory catMono = addCategory(screen, ctx, "cat_omf_mono",
                R.string.omf_cat_mono);

        mMonoWeightShiftSlider = addSlider(catMono, ctx, "omf_mono_wght_shift",
                R.string.omf_mono_wght_shift_title, R.string.omf_mono_wght_shift_desc,
                -100, 150, 5, mModel.monoWeightShift, OhMyFontSettingsFragment::formatSigned, v -> {
                    mModel.monoWeightShift = v;
                    onModelChanged();
                });

        mMonoYaxsSlider = addSlider(catMono, ctx, "omf_mono_yaxs",
                R.string.omf_mono_yaxs_title, R.string.omf_mono_yaxs_desc,
                295, 900, 5, mModel.monoYaxs, String::valueOf, v -> {
                    mModel.monoYaxs = v;
                    onModelChanged();
                });

        // 10. OpenType Layout Features (OTL)
        PreferenceCategory catOtl = addCategory(screen, ctx, "cat_omf_otl",
                R.string.omf_cat_otl);

        final int[] otlTitleRes = {
                R.string.omf_otl_cv03_title, R.string.omf_otl_cv05_title,
                R.string.omf_otl_cv06_title, R.string.omf_otl_cv08_title,
                R.string.omf_otl_cv12_title, R.string.omf_otl_ss01_title,
                R.string.omf_otl_ss02_title, R.string.omf_otl_ss06_title,
                R.string.omf_otl_ss07_title, R.string.omf_otl_tnum_title
        };
        final int[] otlSummaryRes = {
                R.string.omf_otl_cv03_summary, R.string.omf_otl_cv05_summary,
                R.string.omf_otl_cv06_summary, R.string.omf_otl_cv08_summary,
                R.string.omf_otl_cv12_summary, R.string.omf_otl_ss01_summary,
                R.string.omf_otl_ss02_summary, R.string.omf_otl_ss06_summary,
                R.string.omf_otl_ss07_summary, R.string.omf_otl_tnum_summary
        };
        for (int i = 0; i < OhMyFontConfigModel.OTL_TAGS.length; i++) {
            final String tag = OhMyFontConfigModel.OTL_TAGS[i];
            SwitchPreferenceCompat sw = addSwitch(catOtl, ctx, "omf_otl_" + tag,
                    otlTitleRes[i], otlSummaryRes[i], val -> {
                        if (val) {
                            mModel.otlTags.add(tag);
                        } else {
                            mModel.otlTags.remove(tag);
                        }
                        onModelChanged();
                    });
            mOtlSwitches.put(tag, sw);
        }

        setPreferenceScreen(screen);
    }

    private void syncUiFromModel() {
        final boolean available = OhMyFontConfigModel.areFontFilesAvailable();
        final boolean on = available && mModel.enabled;
        final boolean sansOn = on && mModel.sansEnabled;
        final boolean serifOn = on && mModel.serifEnabled;
        final boolean monoOn = on && mModel.monoEnabled;

        mEnableSwitch.setEnabled(available);
        mEnableSwitch.setChecked(mModel.enabled);

        mPresetPref.setEnabled(on);
        mPresetPref.setValue(mModel.preset);

        mOpszSlider.setEnabled(sansOn && !mModel.rounded);
        mOpszSlider.setCurrentValue(mModel.opsz);

        mDynamicOpszSwitch.setEnabled(sansOn && !mModel.rounded);
        mDynamicOpszSwitch.setChecked(mModel.dynamicOpsz);

        mSansSwitch.setEnabled(on);
        mSansSwitch.setChecked(mModel.sansEnabled);

        mRoundedSwitch.setEnabled(sansOn);
        mRoundedSwitch.setChecked(mModel.rounded);

        mSerifSwitch.setEnabled(on);
        mSerifSwitch.setChecked(mModel.serifEnabled);

        mMonoSwitch.setEnabled(on);
        mMonoSwitch.setChecked(mModel.monoEnabled);

        mSerifMonoSwitch.setEnabled(on);
        mSerifMonoSwitch.setChecked(mModel.serifMonoEnabled);

        mGoogleSansPref.setEnabled(sansOn);
        mGoogleSansPref.setValue(mModel.googleSansMode);

        mOverrideRobotoSwitch.setEnabled(sansOn);
        mOverrideRobotoSwitch.setChecked(mModel.overrideRoboto);

        mOverrideRobotoFlexSwitch.setEnabled(sansOn);
        mOverrideRobotoFlexSwitch.setChecked(mModel.overrideRobotoFlex);

        mOverrideSourceSansSwitch.setEnabled(sansOn);
        mOverrideSourceSansSwitch.setChecked(mModel.overrideSourceSansPro);

        // Upright axes
        mBodyWeightSlider.setEnabled(sansOn);
        mBodyWeightSlider.setCurrentValue(mModel.bodyWeight);

        mHeavyWeightSlider.setEnabled(sansOn);
        mHeavyWeightSlider.setCurrentValue(mModel.heavyWeight);

        mUprightWeightShiftSlider.setEnabled(sansOn);
        mUprightWeightShiftSlider.setCurrentValue(mModel.uprightWeightShift);

        mUprightWidthSlider.setEnabled(sansOn && !mModel.rounded);
        mUprightWidthSlider.setCurrentValue(mModel.uprightWidth);

        mUprightGradeSlider.setEnabled(sansOn);
        mUprightGradeSlider.setCurrentValue(mModel.uprightGrade);

        mRoundedSpacingSlider.setEnabled(sansOn && mModel.rounded);
        mRoundedSpacingSlider.setCurrentValue(mModel.roundedSpacing);

        for (int i = 0; i < mWeightSliders.length; i++) {
            mWeightSliders[i].setEnabled(sansOn);
            mWeightSliders[i].setCurrentValue(mModel.weights[i]);
        }

        // Italic axes
        mItalicWeightShiftSlider.setEnabled(sansOn);
        mItalicWeightShiftSlider.setCurrentValue(mModel.italicWeightShift);

        mItalicYaxsSlider.setEnabled(sansOn);
        mItalicYaxsSlider.setCurrentValue(mModel.italicYaxs);

        // Condensed axes
        mCondensedWidthSlider.setEnabled(sansOn);
        mCondensedWidthSlider.setCurrentValue(mModel.condensedWidth);

        mCondensedGradeSlider.setEnabled(sansOn);
        mCondensedGradeSlider.setCurrentValue(mModel.condensedGrade);

        mCondensedWeightShiftSlider.setEnabled(sansOn);
        mCondensedWeightShiftSlider.setCurrentValue(mModel.condensedWeightShift);

        // Serif axes
        mSerifWeightShiftSlider.setEnabled(serifOn);
        mSerifWeightShiftSlider.setCurrentValue(mModel.serifWeightShift);

        mSerifOpszSlider.setEnabled(serifOn);
        mSerifOpszSlider.setCurrentValue(mModel.serifOpsz);

        mSerifGradeSlider.setEnabled(serifOn);
        mSerifGradeSlider.setCurrentValue(mModel.serifGrade);

        // Mono axes
        mMonoWeightShiftSlider.setEnabled(monoOn);
        mMonoWeightShiftSlider.setCurrentValue(mModel.monoWeightShift);

        mMonoYaxsSlider.setEnabled(monoOn);
        mMonoYaxsSlider.setCurrentValue(mModel.monoYaxs);

        // OTL switches
        for (Map.Entry<String, SwitchPreferenceCompat> e : mOtlSwitches.entrySet()) {
            e.getValue().setEnabled(sansOn);
            e.getValue().setChecked(mModel.otlTags.contains(e.getKey()));
        }

        updatePreview();
    }

    private void onModelChanged() {
        syncUiFromModel();
    }

    private void updatePreview() {
        if (mPreviewPref != null) {
            boolean dirty = !mModel.toJsonString().equals(mSavedJson);
            mPreviewPref.updatePreview(mModel, dirty);
        }
    }

    @Override
    public void onApplyClicked() {
        final String json = mModel.toJsonString();
        boolean ok = false;
        try {
            IFontManager fm = getFontManager();
            if (fm != null) {
                ok = fm.setOhMyFontConfig(json);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to apply OMF config", e);
        }

        final Context ctx = getContext();
        if (ok) {
            mSavedJson = json;
            updatePreview();
            if (ctx != null) {
                showRestartDialog(ctx);
            }
        } else if (ctx != null) {
            Toast.makeText(ctx, R.string.omf_toast_apply_failed, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Running processes (SystemUI, launcher, open apps) keep the font map they started with, so
     * the new fonts only reach the status bar, Quick Settings and open apps after a restart.
     */
    private void showRestartDialog(@NonNull Context ctx) {
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.omf_restart_title)
                .setMessage(R.string.omf_restart_message)
                .setPositiveButton(R.string.omf_restart_now, (dialog, which) -> {
                    final PowerManager pm = ctx.getSystemService(PowerManager.class);
                    if (pm != null) {
                        pm.reboot(null);
                    }
                })
                .setNegativeButton(R.string.omf_restart_later, (dialog, which) ->
                        Toast.makeText(ctx, R.string.omf_toast_applied, Toast.LENGTH_LONG).show())
                .show();
    }

    @Override
    public void onResetClicked() {
        mModel.resetToOmfDefaults(true);
        syncUiFromModel();
        final Context ctx = getContext();
        if (ctx != null) {
            Toast.makeText(ctx, R.string.omf_toast_reset, Toast.LENGTH_SHORT).show();
        }
    }

    private static PreferenceCategory addCategory(
            PreferenceScreen screen, Context ctx, String key, int titleRes) {
        PreferenceCategory cat = new PreferenceCategory(ctx);
        cat.setKey(key);
        cat.setTitle(titleRes);
        screen.addPreference(cat);
        return cat;
    }

    private interface BooleanConsumer {
        void accept(boolean value);
    }

    private static SwitchPreferenceCompat addSwitch(
            PreferenceCategory cat, Context ctx, String key, int titleRes, int summaryRes,
            BooleanConsumer onChange) {
        SwitchPreferenceCompat sw = new SwitchPreferenceCompat(ctx);
        sw.setKey(key);
        sw.setTitle(titleRes);
        sw.setSummary(summaryRes);
        sw.setPersistent(false);
        sw.setOnPreferenceChangeListener((pref, newVal) -> {
            onChange.accept(Boolean.TRUE.equals(newVal));
            return true;
        });
        cat.addPreference(sw);
        return sw;
    }

    private static OhMyFontSliderPreference addSlider(
            PreferenceCategory cat, Context ctx, String key, int titleRes, int descRes,
            int min, int max, int step, int value,
            OhMyFontSliderPreference.ValueFormatter formatter,
            OhMyFontSliderPreference.OnValueChangedListener listener) {
        OhMyFontSliderPreference slider = new OhMyFontSliderPreference(ctx);
        slider.configure(key, titleRes, descRes, min, max, step, value, formatter, listener);
        cat.addPreference(slider);
        return slider;
    }

    @NonNull
    private static String formatWeightLabel(int w) {
        String name;
        if (w < 150) name = "Thin";
        else if (w < 250) name = "ExtraLight";
        else if (w < 350) name = "Light";
        else if (w < 460) name = "Regular";
        else if (w < 555) name = "Medium";
        else if (w < 650) name = "SemiBold";
        else if (w < 780) name = "Bold";
        else if (w < 920) name = "ExtraBold";
        else name = "Black";
        return w + " (" + name + ")";
    }

    @NonNull
    private static String formatSigned(int value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }
}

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

import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.graphics.fonts.FontStyle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Client-side model for Oh My Font configuration, presets, and live preview Typeface synthesis.
 */
public final class OhMyFontConfigModel {
    private static final String TAG = "OhMyFontConfigModel";

    public static final File REGULAR_TTC = new File("/product/fonts/OMF-Regular.ttc");
    public static final File ITALIC_TTC = new File("/product/fonts/OMF-Italic.ttc");

    // Verified TTC indices
    public static final int IDX_SF_PRO = 0;
    public static final int IDX_NEW_YORK = 2;
    public static final int IDX_SF_MONO = 3;
    public static final int IDX_COURIER_REG = 4;
    public static final int IDX_COURIER_BOLD = 5;

    public static final int IDX_SF_PRO_ITALIC = 0;
    public static final int IDX_SF_ROUNDED = 1;
    public static final int IDX_NEW_YORK_ITALIC = 2;
    public static final int IDX_SF_MONO_ITALIC = 3;
    public static final int IDX_COURIER_ITALIC = 4;
    public static final int IDX_COURIER_BOLD_ITALIC = 5;

    public static final int[] STANDARD_WEIGHTS = {100, 200, 300, 400, 500, 600, 700, 800, 900};
    public static final int[] DEFAULT_SF_WEIGHTS = {31, 111, 274, 400, 510, 590, 700, 860, 1000};
    public static final int[] DYNAMIC_OPSZ_DELTAS = {-1, -1, 0, 0, 0, 1, 1, 2, 2};

    public static final String[] OTL_TAGS = {
            "cv03", "cv05", "cv06", "cv08", "cv12",
            "ss01", "ss02", "ss06", "ss07", "tnum"
    };

    public boolean enabled = false;
    public String preset = "default";

    // Global optical size
    public int opsz = 20;
    public boolean dynamicOpsz = false;

    // Families & integration
    public boolean sansEnabled = true;
    public boolean rounded = false;
    public boolean serifEnabled = true;
    public boolean monoEnabled = true;
    public boolean serifMonoEnabled = true;
    public String googleSansMode = "replace"; // "keep", "mix", "replace"
    public boolean overrideRoboto = true;
    public boolean overrideRobotoFlex = true;
    public boolean overrideSourceSansPro = true;

    // SF Pro Upright
    public int bodyWeight = 400;   // Default Regular for body text
    public int heavyWeight = 510;  // Default Medium for headlines & emphasized text
    public int uprightWeightShift = 0;
    public int uprightWidth = 100;
    public int uprightGrade = 400;
    public int roundedSpacing = 20;
    public int[] weights = DEFAULT_SF_WEIGHTS.clone();

    // SF Pro Italic
    public int italicWeightShift = 0;
    public int italicYaxs = 400;

    // SF Pro Condensed
    public int condensedWidth = 80;
    public int condensedGrade = 400;
    public int condensedWeightShift = 0;

    // New York Serif
    public int serifWeightShift = 0;
    public int serifOpsz = 20;
    public int serifGrade = 0; // 0..100 -> 0.00..1.00

    // SF Mono
    public int monoWeightShift = 0;
    public int monoYaxs = 324;

    // OpenType Layout
    public final Set<String> otlTags = new LinkedHashSet<>();

    public static boolean areFontFilesAvailable() {
        return REGULAR_TTC.isFile() && REGULAR_TTC.canRead()
                && ITALIC_TTC.isFile() && ITALIC_TTC.canRead();
    }

    public void resetToOmfDefaults(boolean keepEnabledState) {
        boolean wasEnabled = this.enabled;
        this.preset = "default";
        this.opsz = 20;
        this.dynamicOpsz = false;
        this.sansEnabled = true;
        this.rounded = false;
        this.serifEnabled = true;
        this.monoEnabled = true;
        this.serifMonoEnabled = true;
        this.googleSansMode = "replace";
        this.overrideRoboto = true;
        this.overrideRobotoFlex = true;
        this.overrideSourceSansPro = true;
        this.bodyWeight = 400;
        this.heavyWeight = 510;
        this.uprightWeightShift = 0;
        this.uprightWidth = 100;
        this.uprightGrade = 400;
        this.roundedSpacing = 20;
        System.arraycopy(DEFAULT_SF_WEIGHTS, 0, this.weights, 0, DEFAULT_SF_WEIGHTS.length);
        this.italicWeightShift = 0;
        this.italicYaxs = 400;
        this.condensedWidth = 80;
        this.condensedGrade = 400;
        this.condensedWeightShift = 0;
        this.serifWeightShift = 0;
        this.serifOpsz = 20;
        this.serifGrade = 0;
        this.monoWeightShift = 0;
        this.monoYaxs = 324;
        this.otlTags.clear();
        this.enabled = keepEnabledState && wasEnabled;
    }

    public void applyPreset(@NonNull String presetKey) {
        this.preset = presetKey;
        switch (presetKey) {
            case "rounded":
                this.rounded = true;
                this.bodyWeight = 400;
                this.heavyWeight = 510;
                this.uprightWidth = 100;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                this.roundedSpacing = 20;
                break;
            case "ios_classic":
                this.rounded = false;
                this.bodyWeight = 400;
                this.heavyWeight = 510;
                this.uprightWidth = 100;
                this.uprightGrade = 422;
                this.uprightWeightShift = 0;
                this.opsz = 20;
                this.dynamicOpsz = true;
                break;
            case "semi_condensed":
                this.rounded = false;
                this.uprightWidth = 80;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                break;
            case "condensed":
                this.rounded = false;
                this.uprightWidth = 60;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                break;
            case "compressed":
                this.rounded = false;
                this.uprightWidth = 47;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                break;
            case "semi_expanded":
                this.rounded = false;
                this.uprightWidth = 116;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                break;
            case "expanded":
                this.rounded = false;
                this.uprightWidth = 134;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                break;
            case "high_grade":
                this.rounded = false;
                this.uprightWidth = 100;
                this.uprightGrade = 466;
                this.uprightWeightShift = 0;
                this.dynamicOpsz = true;
                break;
            case "light_airy":
                this.rounded = false;
                this.bodyWeight = 330;
                this.heavyWeight = 500;
                this.uprightWidth = 100;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                this.opsz = 22;
                break;
            case "bold_display":
                this.rounded = false;
                this.bodyWeight = 450;
                this.heavyWeight = 620;
                this.uprightWidth = 100;
                this.uprightGrade = 444;
                this.uprightWeightShift = 25;
                this.opsz = 24;
                break;
            case "editorial":
                this.rounded = false;
                this.bodyWeight = 400;
                this.heavyWeight = 540;
                this.uprightWidth = 100;
                this.uprightGrade = 422;
                this.opsz = 21;
                this.dynamicOpsz = true;
                this.otlTags.clear();
                this.otlTags.add("ss06");
                this.otlTags.add("tnum");
                break;
            case "default":
            default:
                this.rounded = false;
                this.bodyWeight = 400;
                this.heavyWeight = 510;
                this.uprightWidth = 100;
                this.uprightGrade = 400;
                this.uprightWeightShift = 0;
                this.opsz = 20;
                this.dynamicOpsz = false;
                break;
        }
    }

    @NonNull
    public String getOtlString() {
        StringBuilder sb = new StringBuilder();
        for (String tag : OTL_TAGS) {
            if (otlTags.contains(tag)) {
                if (sb.length() > 0) sb.append(',');
                sb.append(tag);
            }
        }
        return sb.toString();
    }

    @NonNull
    public String toJsonString() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("enabled", enabled);
            obj.put("preset", preset);
            obj.put("opsz", opsz);
            obj.put("dynamicOpsz", dynamicOpsz);
            obj.put("sansEnabled", sansEnabled);
            obj.put("rounded", rounded);
            obj.put("serifEnabled", serifEnabled);
            obj.put("monoEnabled", monoEnabled);
            obj.put("serifMonoEnabled", serifMonoEnabled);
            obj.put("googleSansMode", googleSansMode);
            obj.put("overrideRoboto", overrideRoboto);
            obj.put("overrideRobotoFlex", overrideRobotoFlex);
            obj.put("overrideSourceSansPro", overrideSourceSansPro);
            obj.put("bodyWeight", bodyWeight);
            obj.put("heavyWeight", heavyWeight);
            obj.put("uprightWeightShift", uprightWeightShift);
            obj.put("uprightWidth", uprightWidth);
            obj.put("uprightGrade", uprightGrade);
            obj.put("roundedSpacing", roundedSpacing);
            for (int i = 0; i < STANDARD_WEIGHTS.length; i++) {
                obj.put("w" + STANDARD_WEIGHTS[i], weights[i]);
            }
            obj.put("italicWeightShift", italicWeightShift);
            obj.put("italicYaxs", italicYaxs);
            obj.put("condensedWidth", condensedWidth);
            obj.put("condensedGrade", condensedGrade);
            obj.put("condensedWeightShift", condensedWeightShift);
            obj.put("serifWeightShift", serifWeightShift);
            obj.put("serifOpsz", serifOpsz);
            obj.put("serifGrade", serifGrade);
            obj.put("monoWeightShift", monoWeightShift);
            obj.put("monoYaxs", monoYaxs);
            obj.put("otl", getOtlString());
        } catch (JSONException e) {
            Log.w(TAG, "Failed to serialize OMF config", e);
        }
        return obj.toString();
    }

    @NonNull
    public static OhMyFontConfigModel fromJsonString(@Nullable String jsonStr) {
        OhMyFontConfigModel m = new OhMyFontConfigModel();
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            return m;
        }
        try {
            JSONObject obj = new JSONObject(jsonStr);
            m.enabled = obj.optBoolean("enabled", false);
            m.preset = obj.optString("preset", "default");
            m.opsz = clamp(obj.optInt("opsz", 20), 17, 28);
            m.dynamicOpsz = obj.optBoolean("dynamicOpsz", false);
            m.sansEnabled = obj.optBoolean("sansEnabled", true);
            m.rounded = obj.optBoolean("rounded", false);
            m.serifEnabled = obj.optBoolean("serifEnabled", true);
            m.monoEnabled = obj.optBoolean("monoEnabled", true);
            m.serifMonoEnabled = obj.optBoolean("serifMonoEnabled", true);
            String gs = obj.optString("googleSansMode", "replace");
            m.googleSansMode = ("keep".equals(gs) || "mix".equals(gs)) ? gs : "replace";
            m.overrideRoboto = obj.optBoolean("overrideRoboto", true);
            m.overrideRobotoFlex = obj.optBoolean("overrideRobotoFlex", true);
            m.overrideSourceSansPro = obj.optBoolean("overrideSourceSansPro", true);
            m.bodyWeight = clamp(obj.optInt("bodyWeight", 400), 200, 700);
            m.heavyWeight = clamp(obj.optInt("heavyWeight", 510), 400, 900);
            m.uprightWeightShift = clamp(obj.optInt("uprightWeightShift", 0), -200, 200);
            m.uprightWidth = clamp(obj.optInt("uprightWidth", 100), 30, 150);
            m.uprightGrade = clamp(obj.optInt("uprightGrade", 400), 400, 1000);
            m.roundedSpacing = clamp(obj.optInt("roundedSpacing", 20), 17, 28);
            for (int i = 0; i < STANDARD_WEIGHTS.length; i++) {
                m.weights[i] = clamp(
                        obj.optInt("w" + STANDARD_WEIGHTS[i], DEFAULT_SF_WEIGHTS[i]), 1, 1000);
            }
            m.italicWeightShift = clamp(obj.optInt("italicWeightShift", 0), -100, 100);
            m.italicYaxs = clamp(obj.optInt("italicYaxs", 400), 400, 1000);
            m.condensedWidth = clamp(obj.optInt("condensedWidth", 80), 30, 150);
            m.condensedGrade = clamp(obj.optInt("condensedGrade", 400), 400, 1000);
            m.condensedWeightShift = clamp(obj.optInt("condensedWeightShift", 0), -150, 150);
            m.serifWeightShift = clamp(obj.optInt("serifWeightShift", 0), -150, 150);
            m.serifOpsz = clamp(obj.optInt("serifOpsz", 20), 12, 256);
            m.serifGrade = clamp(obj.optInt("serifGrade", 0), 0, 100);
            m.monoWeightShift = clamp(obj.optInt("monoWeightShift", 0), -100, 150);
            m.monoYaxs = clamp(obj.optInt("monoYaxs", 324), 295, 900);

            String otl = obj.optString("otl", "");
            m.otlTags.clear();
            if (!otl.isEmpty()) {
                for (String part : otl.split(",")) {
                    String tag = part.trim();
                    if (Arrays.asList(OTL_TAGS).contains(tag)) {
                        m.otlTags.add(tag);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Invalid OMF JSON, using defaults", e);
        }
        return m;
    }

    @NonNull
    public Typeface buildPreviewSans(int weightIndex, boolean italic, boolean condensed) {
        return buildPreviewSansWithOverride(weightIndex, italic, condensed, 0);
    }

    @NonNull
    public Typeface buildPreviewSansWithOverride(
            int weightIndex, boolean italic, boolean condensed, int explicitWeight) {
        if (!enabled || !sansEnabled || !areFontFilesAvailable()) {
            int w = explicitWeight > 0
                    ? clamp(explicitWeight, 100, 900)
                    : STANDARD_WEIGHTS[clamp(weightIndex, 0, STANDARD_WEIGHTS.length - 1)];
            Typeface base = condensed
                    ? Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                    : Typeface.SANS_SERIF;
            return Typeface.create(base, w, italic);
        }
        try {
            int idx = clamp(weightIndex, 0, STANDARD_WEIGHTS.length - 1);
            int slotWeight = STANDARD_WEIGHTS[idx];
            int opszVal = clamp(opsz + (dynamicOpsz ? DYNAMIC_OPSZ_DELTAS[idx] : 0), 17, 28);
            int baseWeight = explicitWeight > 0 ? explicitWeight : weights[idx];
            if (explicitWeight == 0 && !condensed) {
                if (slotWeight == 400 && bodyWeight != 400) baseWeight = bodyWeight;
                else if (slotWeight == 500 && heavyWeight != 510) baseWeight = heavyWeight;
            }
            Font font;
            if (italic && !condensed) {
                int wght = clamp(baseWeight + uprightWeightShift + italicWeightShift, 1, 1000);
                int itOpsz = clamp(opszVal + 1, 17, 28);
                String axes = String.format(Locale.US,
                        "'wght' %d, 'opsz' %d, 'YAXS' %d", wght, itOpsz, italicYaxs);
                font = new Font.Builder(ITALIC_TTC)
                        .setTtcIndex(IDX_SF_PRO_ITALIC)
                        .setWeight(slotWeight)
                        .setSlant(FontStyle.FONT_SLANT_ITALIC)
                        .setFontVariationSettings(axes)
                        .build();
            } else if (rounded && !condensed) {
                int wght = clamp(baseWeight + uprightWeightShift, 1, 1000);
                String axes = String.format(Locale.US,
                        "'wght' %d, 'GRAD' %d, 'SPAC' %d", wght, uprightGrade, roundedSpacing);
                font = new Font.Builder(ITALIC_TTC)
                        .setTtcIndex(IDX_SF_ROUNDED)
                        .setWeight(slotWeight)
                        .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                        .setFontVariationSettings(axes)
                        .build();
            } else {
                int shift = condensed ? condensedWeightShift : uprightWeightShift;
                int wdth = condensed ? condensedWidth : uprightWidth;
                int grad = condensed ? condensedGrade : uprightGrade;
                int wght = clamp(baseWeight + shift, 1, 1000);
                String axes = String.format(Locale.US,
                        "'wght' %d, 'wdth' %d, 'opsz' %d, 'GRAD' %d", wght, wdth, opszVal, grad);
                font = new Font.Builder(REGULAR_TTC)
                        .setTtcIndex(IDX_SF_PRO)
                        .setWeight(slotWeight)
                        .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                        .setFontVariationSettings(axes)
                        .build();
            }
            return new Typeface.CustomFallbackBuilder(new FontFamily.Builder(font).build())
                    .setSystemFallback("sans-serif")
                    .build();
        } catch (Exception e) {
            Log.w(TAG, "Failed to build SF Pro preview typeface", e);
            return Typeface.SANS_SERIF;
        }
    }

    @NonNull
    public Typeface buildPreviewSerif(boolean bold, boolean italic) {
        if (!enabled || !serifEnabled || !areFontFilesAvailable()) {
            return Typeface.create(Typeface.SERIF, bold ? 700 : 400, italic);
        }
        try {
            int baseW = bold ? 674 : 400;
            int wght = clamp(baseW + serifWeightShift, 400, 1000);
            int opszVal = clamp(serifOpsz + (bold ? 16 : 0), 12, 256);
            float grad = clamp(serifGrade, 0, 100) / 100.0f;
            String axes = String.format(Locale.US,
                    "'wght' %d, 'opsz' %d, 'GRAD' %.2f", wght, opszVal, grad);
            Font font = new Font.Builder(italic ? ITALIC_TTC : REGULAR_TTC)
                    .setTtcIndex(italic ? IDX_NEW_YORK_ITALIC : IDX_NEW_YORK)
                    .setWeight(bold ? 700 : 400)
                    .setSlant(italic ? FontStyle.FONT_SLANT_ITALIC : FontStyle.FONT_SLANT_UPRIGHT)
                    .setFontVariationSettings(axes)
                    .build();
            return new Typeface.CustomFallbackBuilder(new FontFamily.Builder(font).build())
                    .setSystemFallback("serif")
                    .build();
        } catch (Exception e) {
            Log.w(TAG, "Failed to build New York preview typeface", e);
            return Typeface.SERIF;
        }
    }

    @NonNull
    public Typeface buildPreviewMono(boolean bold) {
        if (!enabled || !monoEnabled || !areFontFilesAvailable()) {
            return Typeface.create(Typeface.MONOSPACE, bold ? 700 : 400, false);
        }
        try {
            int baseW = bold ? 683 : 400;
            int wght = clamp(baseW + monoWeightShift, 295, 900);
            int yaxs = clamp(monoYaxs + (bold ? 12 : 0), 295, 900);
            String axes = String.format(Locale.US, "'wght' %d, 'YAXS' %d", wght, yaxs);
            Font font = new Font.Builder(REGULAR_TTC)
                    .setTtcIndex(IDX_SF_MONO)
                    .setWeight(bold ? 700 : 400)
                    .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                    .setFontVariationSettings(axes)
                    .build();
            return new Typeface.CustomFallbackBuilder(new FontFamily.Builder(font).build())
                    .setSystemFallback("monospace")
                    .build();
        } catch (Exception e) {
            Log.w(TAG, "Failed to build SF Mono preview typeface", e);
            return Typeface.MONOSPACE;
        }
    }

    @NonNull
    public Typeface buildPreviewSerifMono() {
        if (!enabled || !serifMonoEnabled || !areFontFilesAvailable()) {
            return Typeface.create("serif-monospace", Typeface.NORMAL);
        }
        try {
            Font font = new Font.Builder(REGULAR_TTC)
                    .setTtcIndex(IDX_COURIER_REG)
                    .setWeight(400)
                    .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                    .build();
            return new Typeface.CustomFallbackBuilder(new FontFamily.Builder(font).build())
                    .setSystemFallback("serif-monospace")
                    .build();
        } catch (Exception e) {
            Log.w(TAG, "Failed to build Courier Prime preview typeface", e);
            return Typeface.MONOSPACE;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

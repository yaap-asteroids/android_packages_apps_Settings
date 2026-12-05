/*
 * SPDX-FileCopyrightText: 2026 CandyOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display.darkmode

import android.content.Context
import android.provider.Settings
import android.util.Log
import androidx.preference.ListPreference
import androidx.preference.Preference
import com.android.settings.R
import com.android.settingslib.datastore.AbstractKeyedDataObservable
import com.android.settingslib.datastore.DataChangeReason
import com.android.settingslib.datastore.HandlerExecutor
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.metadata.DiscreteStringValue
import com.android.settingslib.metadata.PersistentPreference
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.PreferenceSummaryProvider
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.preference.PreferenceBinding
import org.json.JSONException
import org.json.JSONObject

/**
 * Monet color style. Stored in the theme_style field of
 * [Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES], the same place ThemePicker writes it,
 * so SystemUI's ThemeOverlayController picks it up and re-applies the palette live.
 */
class MonetStylePreference(context: Context) :
    PersistentPreference<String>,
    DiscreteStringValue,
    PreferenceBinding,
    PreferenceSummaryProvider {

    private val styleStorage = MonetStyleStorage(context)

    override val key: String
        get() = KEY

    override val purpose: Int
        get() = R.string.monet_style_purpose

    override val title: Int
        get() = R.string.monet_style_title

    override val values: Int
        get() = R.array.monet_style_values

    override val valuesDescription: Int
        get() = R.array.monet_style_entries

    override val valueType: Class<String>
        get() = String::class.javaObjectType

    override val sensitivityLevel
        get() = SensitivityLevel.NO_SENSITIVITY

    override fun storage(context: Context): KeyValueStore = styleStorage

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override val supportsWrite = true

    // THEME_CUSTOMIZATION_OVERLAY_PACKAGES is already backed up by SettingsProvider.
    override fun allowBackup(context: Context) = false

    override fun getSummary(context: Context): CharSequence? = "%s"

    override fun createWidget(context: Context) = ListPreference(context)

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference as ListPreference
        // Refresh on external changes (e.g. ThemePicker); writes go through storage().
        preference.value = styleStorage.getString(KEY)
    }

    companion object {
        const val KEY = "monet_theme_style"
    }
}

@Suppress("UNCHECKED_CAST")
class MonetStyleStorage(private val context: Context) :
    AbstractKeyedDataObservable<String>(), KeyedObserver<String>, KeyValueStore {
    private val settingsStore = SettingsSecureStore.get(context)

    override fun contains(key: String) = true

    override fun <T : Any> getValue(key: String, valueType: Class<T>): T? {
        val style = readJson().optString(THEME_STYLE_FIELD)
        val valid = context.resources.getStringArray(R.array.monet_style_values)
        return (if (style in valid) style else DEFAULT_STYLE) as T
    }

    override fun <T : Any> setValue(key: String, valueType: Class<T>, value: T?) {
        val style = value as? String ?: return
        // Keep every other field (color source, preset palette, ...) untouched.
        val json = readJson()
        try {
            json.put(THEME_STYLE_FIELD, style)
            json.put(TIMESTAMP_FIELD, System.currentTimeMillis())
        } catch (e: JSONException) {
            Log.w(TAG, "Failed to update theme style", e)
            return
        }
        Settings.Secure.putString(context.contentResolver, SETTING, json.toString())
    }

    private fun readJson(): JSONObject {
        val raw = Settings.Secure.getString(context.contentResolver, SETTING)
        if (raw.isNullOrEmpty()) return JSONObject()
        return try {
            JSONObject(raw)
        } catch (e: JSONException) {
            Log.w(TAG, "Invalid $SETTING, starting fresh", e)
            JSONObject()
        }
    }

    override fun onFirstObserverAdded() {
        settingsStore.addObserver(SETTING, this, HandlerExecutor.main)
    }

    override fun onLastObserverRemoved() {
        settingsStore.removeObserver(SETTING, this)
    }

    override fun onKeyChanged(key: String, reason: Int) {
        notifyChange(DataChangeReason.UPDATE)
    }

    companion object {
        private const val TAG = "MonetStyleStorage"
        private const val SETTING = Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES
        // Keys shared with SystemUI ThemeOverlayController and ThemePicker.
        private const val THEME_STYLE_FIELD = "android.theme.customization.theme_style"
        private const val TIMESTAMP_FIELD = "_applied_timestamp"
        private const val DEFAULT_STYLE = "TONAL_SPOT"
    }
}

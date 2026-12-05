/*
 * SPDX-FileCopyrightText: 2026 CandyOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display.darkmode

import android.content.Context
import android.provider.Settings.Secure.SYSTEM_BLACK_THEME
import com.android.settings.R
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.SwitchPreference

/** Pure black dark theme; applied by SystemUI's ThemeOverlayController. */
class BlackThemePreference :
    SwitchPreference(
        SYSTEM_BLACK_THEME,
        purpose = R.string.black_theme_purpose,
        title = R.string.black_theme_title,
        summary = R.string.black_theme_summary,
    ) {

    override fun storage(context: Context): KeyValueStore =
        SettingsSecureStore.get(context).apply { setDefaultValue(SYSTEM_BLACK_THEME, false) }

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override val sensitivityLevel
        get() = SensitivityLevel.NO_SENSITIVITY
}

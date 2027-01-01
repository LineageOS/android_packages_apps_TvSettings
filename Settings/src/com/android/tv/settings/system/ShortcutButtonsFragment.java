/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.tv.settings.system;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Keep;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import com.android.tv.settings.R;
import com.android.tv.settings.SettingsPreferenceFragment;

import java.util.Map;

/**
 * Lists the remote shortcut keys, such as streaming app buttons, with their actions and long press
 * actions.
 */
@Keep
public class ShortcutButtonsFragment extends SettingsPreferenceFragment {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Context context = getPreferenceManager().getContext();
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(context);
        screen.setTitle(R.string.shortcut_buttons_title);
        addKeys(screen, false);
        PreferenceCategory longPress = new PreferenceCategory(context);
        longPress.setTitle(R.string.shortcut_button_long_press);
        screen.addPreference(longPress);
        addKeys(longPress, true);
        setPreferenceScreen(screen);
    }

    private void addKeys(PreferenceGroup group, boolean longPress) {
        Context context = group.getContext();
        for (ShortcutButtons.Key key : ShortcutButtons.getKeys(context)) {
            Preference preference = new Preference(context);
            preference.setKey(getPreferenceKey(key, longPress));
            preference.setTitle(getString(R.string.shortcut_button_title, key.name));
            preference.setFragment(ShortcutButtonActionFragment.class.getName());
            preference.getExtras().putInt(ShortcutButtonActionFragment.ARG_KEY_CODE, key.keyCode);
            preference.getExtras().putBoolean(
                    ShortcutButtonActionFragment.ARG_LONG_PRESS, longPress);
            group.addPreference(preference);
        }
    }

    private static String getPreferenceKey(ShortcutButtons.Key key, boolean longPress) {
        return (longPress ? "long_press_" : "") + key.keyCode;
    }

    @Override
    public void onResume() {
        super.onResume();
        updateSummaries(false);
        updateSummaries(true);
    }

    private void updateSummaries(boolean longPress) {
        Context context = getContext();
        Map<Integer, String> actions = ShortcutButtons.getActions(context, longPress);
        for (ShortcutButtons.Key key : ShortcutButtons.getKeys(context)) {
            Preference preference = findPreference(getPreferenceKey(key, longPress));
            if (preference != null) {
                preference.setSummary(ShortcutButtons.describe(
                        context, key, longPress, actions.get(key.keyCode)));
            }
        }
    }
}

/*
 * Copyright 2025 The Android Open Source Project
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

package com.android.tv.settings.device.apps;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import com.android.tv.settings.R;
import com.android.tv.settings.SettingsPreferenceFragment;
import com.android.tv.settings.util.DirectOpenable;
import com.android.tv.twopanelsettings.KtAsyncTask;

import java.util.ArrayList;
import java.util.List;

/** A fragment that displays apps disabled by TvWatchdogService and allows re-enabling them. */
@DirectOpenable
public class TvWatchdogDisabledAppsFragment extends SettingsPreferenceFragment {

    private static final String TAG = "TvWatchdogDisabledAppsFragment";
    private static final String KEY_PACKAGES_DISABLED_ON_RESOURCE_OVERUSE =
            "android.tv.KEY_PACKAGES_DISABLED_ON_RESOURCE_OVERUSE";
    private static final String KEY_TV_WATCHDOG_ENABLED = "android.tv.KEY_TV_WATCHDOG_ENABLED";
    private static final String PACKAGES_DISABLED_ON_RESOURCE_OVERUSE_SEPARATOR = ";";

    private PackageManager mPm;

    private final ContentObserver mSettingsObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    refreshDisabledApps();
                }
            };

    private static class AppEntry {
        String mPackageName;
        CharSequence mLabel;
        Drawable mIcon;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        // The preference screen is built dynamically, so no XML inflation is needed here.
        setPreferenceScreen(getPreferenceManager().createPreferenceScreen(getContext()));
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context context = getContext();
        if (context != null) {
            mPm = context.getPackageManager();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getContext() != null) {
            getContext()
                    .getContentResolver()
                    .registerContentObserver(
                            Settings.Secure.getUriFor(KEY_PACKAGES_DISABLED_ON_RESOURCE_OVERUSE),
                            false,
                            mSettingsObserver,
                            ActivityManager.getCurrentUser());
        }
        refreshDisabledApps();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getContext() != null) {
            getContext().getContentResolver().unregisterContentObserver(mSettingsObserver);
        }
    }

    private void refreshDisabledApps() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        // Fetch the disabled apps on a background thread to avoid blocking the UI.
        new LoadDisabledAppsTask(context).execute();
    }

    private void populateDisabledApps(List<AppEntry> disabledApps) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        PreferenceScreen preferenceScreen = getPreferenceScreen();
        if (preferenceScreen == null) {
            return;
        }
        preferenceScreen.removeAll(); // Clear any existing preferences.

        SwitchPreference masterToggle = new SwitchPreference(context);
        masterToggle.setTitle(R.string.tv_watchdog_master_toggle_title);
        masterToggle.setSummary(R.string.tv_watchdog_master_toggle_summary);
        masterToggle.setPersistent(false);

        boolean isWatchdogEnabled =
                Settings.Global.getInt(context.getContentResolver(), KEY_TV_WATCHDOG_ENABLED, 1)
                        == 1;
        masterToggle.setChecked(isWatchdogEnabled);

        masterToggle.setOnPreferenceChangeListener(
                (preference, newValue) -> {
                    boolean enable = (Boolean) newValue;
                    Settings.Global.putInt(
                            context.getContentResolver(), KEY_TV_WATCHDOG_ENABLED, enable ? 1 : 0);
                    return true;
                });

        preferenceScreen.addPreference(masterToggle);

        // Add a description at the top.
        Preference description = new Preference(context);
        description.setTitle(R.string.tv_watchdog_disabled_apps_description);
        description.setSelectable(false);
        preferenceScreen.addPreference(description);

        if (disabledApps == null || disabledApps.isEmpty()) {
            // Show a message indicating no apps are currently disabled.
            Preference message = new Preference(context);
            message.setTitle(R.string.tv_watchdog_no_disabled_apps_title);
            message.setSelectable(false);
            preferenceScreen.addPreference(message);
            return;
        }

        for (AppEntry entry : disabledApps) {
            SwitchPreference pref = new SwitchPreference(context);

            // Use the pre-loaded data
            pref.setTitle(entry.mLabel);
            pref.setIcon(entry.mIcon);
            pref.setKey(entry.mPackageName);
            pref.setSummary(R.string.tv_watchdog_disabled_app_summary);

            // Prevent the SwitchPreference from restoring stale state (e.g. "true")
            // from SharedPreferences if the user previously toggled this package.
            pref.setPersistent(false);

            // The app is currently disabled, so the switch should be off (unchecked).
            // User toggles it ON to enable the app.
            pref.setChecked(false);

            pref.setOnPreferenceChangeListener(
                    (preference, newValue) -> {
                        boolean enabled = (Boolean) newValue;
                        if (enabled && mPm != null) {
                            preference.setEnabled(false);

                            mPm.setApplicationEnabledSetting(
                                    entry.mPackageName,
                                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                                    0);
                            return true;
                        }
                        return false;
                    });

            preferenceScreen.addPreference(pref);
        }
    }

    /** AsyncTask to load the list of disabled apps from secure settings in the background. */
    private class LoadDisabledAppsTask extends KtAsyncTask<List<AppEntry>> {

        private final ContentResolver mContentResolver;

        LoadDisabledAppsTask(Context context) {
            super(TvWatchdogDisabledAppsFragment.this);
            mContentResolver = context.getContentResolver();
        }

        @Override
        public List<AppEntry> doInBackground() {
            String setting =
                    Settings.Secure.getStringForUser(
                            mContentResolver,
                            KEY_PACKAGES_DISABLED_ON_RESOURCE_OVERUSE,
                            ActivityManager.getCurrentUser());

            if (TextUtils.isEmpty(setting)) {
                return new ArrayList<>();
            }

            String[] packages = setting.split(PACKAGES_DISABLED_ON_RESOURCE_OVERUSE_SEPARATOR);
            List<AppEntry> resultEntries = new ArrayList<>();

            for (String rawPkg : packages) {
                if (isCancelled()) {
                    break;
                }

                if (TextUtils.isEmpty(rawPkg)) {
                    continue;
                }

                String pkg = rawPkg.trim();

                try {
                    ApplicationInfo appInfo = mPm.getApplicationInfo(pkg, 0);

                    // The app is disabled if the enabled setting is one of the disabled states.
                    // Check !enabled to catch all disabled states (DISABLED, DISABLED_USER,
                    // DISABLED_UNTIL_USED)
                    if (!appInfo.enabled) {
                        // Load Label and Icon HERE (Background Thread)
                        AppEntry entry = new AppEntry();
                        entry.mPackageName = pkg;
                        entry.mLabel = appInfo.loadLabel(mPm);
                        entry.mIcon = appInfo.loadIcon(mPm);
                        resultEntries.add(entry);
                    }
                } catch (PackageManager.NameNotFoundException e) {
                    // Do not self heal, the backend handles this
                }
            }

            return resultEntries;
        }

        @Override
        public void onPostExecute(List<AppEntry> disabledApps) {
            if (isAdded() && !isDetached()) {
                populateDisabledApps(disabledApps);
            }
        }
    }
}

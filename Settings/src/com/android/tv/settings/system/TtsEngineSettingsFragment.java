/*
 * Copyright (C) 2015 The Android Open Source Project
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
 * limitations under the License
 */

package com.android.tv.settings.system;

import static com.android.tv.settings.library.util.ThreadUtils.postOnBackgroundThread;
import static com.android.tv.settings.util.InstrumentationUtils.logEntrySelected;

import android.app.tvsettings.TvSettingsEnums;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.TtsEngines;
import android.speech.tts.Voice;
import android.text.TextUtils;
import android.util.Log;
import android.util.Pair;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.tv.settings.R;
import com.android.tv.settings.SettingsPreferenceFragment;
import com.android.tv.twopanelsettings.KtAsyncTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The text-to-speech engine settings screen in TV Settings.
 */
@Keep
public class TtsEngineSettingsFragment extends SettingsPreferenceFragment implements
        Preference.OnPreferenceClickListener, Preference.OnPreferenceChangeListener {
    private static final String TAG = "TtsEngineSettings";
    private static final boolean DBG = false;

    /**
     * Key for the name of the TTS engine passed in to the engine
     * settings fragment {@link TtsEngineSettingsFragment}.
     */
    private static final String ARG_ENGINE_NAME = "engineName";

    /**
     * Key for the label of the TTS engine passed in to the engine
     * settings fragment. This is used as the title of the fragment
     * {@link TtsEngineSettingsFragment}.
     */
    private static final String ARG_ENGINE_LABEL = "engineLabel";


    private static final String KEY_ENGINE_LOCALE = "tts_default_lang";
    private static final String KEY_ENGINE_SETTINGS = "tts_engine_settings";
    private static final String KEY_INSTALL_DATA = "tts_install_data";

    private static final String STATE_KEY_LOCALE_ENTRIES = "locale_entries";
    private static final String STATE_KEY_LOCALE_ENTRY_VALUES= "locale_entry_values";
    private static final String STATE_KEY_LOCALE_VALUE = "locale_value";

    private TtsEngines mEnginesHelper;
    private ListPreference mLocalePreference;
    private Preference mEngineSettingsPreference;
    private Preference mInstallVoicesPreference;

    private TextToSpeech mTts;

    private int mSelectedLocaleIndex = -1;

    private final TextToSpeech.OnInitListener mTtsInitListener = new TextToSpeech.OnInitListener() {
        @Override
        public void onInit(int status) {
            final android.app.Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            if (status != TextToSpeech.SUCCESS) {
                activity.runOnUiThread(() -> {
                    if (isAdded()) {
                        getFragmentManager().popBackStack();
                    }
                });
            } else {
                activity.runOnUiThread(() -> {
                    if (isAdded()) {
                        mLocalePreference.setEnabled(true);
                        updateVoicesAndLanguagePicker();
                    }
                });
            }
        }
    };

    private final BroadcastReceiver mLanguagesChangedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // Installed or uninstalled some data packs
            if (TextToSpeech.Engine.ACTION_TTS_DATA_INSTALLED.equals(intent.getAction())) {
                updateVoicesAndLanguagePicker();
            }
        }
    };

    public static void prepareArgs(@NonNull Bundle args, String engineName, String engineLabel) {
        args.clear();

        args.putString(ARG_ENGINE_NAME, engineName);
        args.putString(ARG_ENGINE_LABEL, engineLabel);
    }

    public TtsEngineSettingsFragment() {}

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {

        addPreferencesFromResource(R.xml.tts_engine_settings);

        final PreferenceScreen screen = getPreferenceScreen();
        screen.setTitle(getEngineLabel());
        screen.setKey(getEngineName());

        mLocalePreference = (ListPreference) findPreference(KEY_ENGINE_LOCALE);
        mLocalePreference.setOnPreferenceChangeListener(this);
        mEngineSettingsPreference = findPreference(KEY_ENGINE_SETTINGS);
        mEngineSettingsPreference.setOnPreferenceClickListener(this);
        mInstallVoicesPreference = findPreference(KEY_INSTALL_DATA);
        mInstallVoicesPreference.setOnPreferenceClickListener(this);

        mEngineSettingsPreference.setTitle(getResources().getString(
                R.string.tts_engine_settings_title, getEngineLabel()));
        final Intent settingsIntent = mEnginesHelper.getSettingsIntent(getEngineName());
        mEngineSettingsPreference.setIntent(settingsIntent);
        if (settingsIntent == null) {
            mEngineSettingsPreference.setEnabled(false);
        }

        Intent installIntent = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
        installIntent.setPackage(getEngineName());
        mInstallVoicesPreference.setEnabled(
                getActivity().getPackageManager().resolveActivity(installIntent, 0) != null);

        if (savedInstanceState == null) {
            mLocalePreference.setEnabled(false);
            mLocalePreference.setEntries(new CharSequence[0]);
            mLocalePreference.setEntryValues(new CharSequence[0]);
        } else {
            // Repopulate mLocalePreference with saved state. Will be updated later with
            // up-to-date values when checkTtsData() calls back with results.
            final CharSequence[] entries =
                    savedInstanceState.getCharSequenceArray(STATE_KEY_LOCALE_ENTRIES);
            final CharSequence[] entryValues =
                    savedInstanceState.getCharSequenceArray(STATE_KEY_LOCALE_ENTRY_VALUES);
            final CharSequence value =
                    savedInstanceState.getCharSequence(STATE_KEY_LOCALE_VALUE);

            mLocalePreference.setEntries(entries);
            mLocalePreference.setEntryValues(entryValues);
            mLocalePreference.setValue(value != null ? value.toString() : null);
            mLocalePreference.setEnabled(entries.length > 0);
        }

    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        mEnginesHelper = new TtsEngines(getActivity());

        super.onCreate(savedInstanceState);

        mTts = new TextToSpeech(getActivity().getApplicationContext(), mTtsInitListener,
                getEngineName());

        getActivity().registerReceiver(mLanguagesChangedReceiver,
                new IntentFilter(TextToSpeech.Engine.ACTION_TTS_DATA_INSTALLED),
                Context.RECEIVER_EXPORTED_UNAUDITED);
    }

    @Override
    public void onDestroy() {
        getActivity().unregisterReceiver(mLanguagesChangedReceiver);
        if (mTts != null) {
            final TextToSpeech ttsToShutdown = mTts;
            mTts = null;
            var unused = postOnBackgroundThread(() -> {
                try {
                    ttsToShutdown.shutdown();
                } catch (Exception e) {
                    Log.e(TAG, "Error shutting down TTS asynchronously", e);
                }
            });
        }
        super.onDestroy();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        // Save the mLocalePreference values, so we can repopulate it with entries.
        outState.putCharSequenceArray(STATE_KEY_LOCALE_ENTRIES,
                mLocalePreference.getEntries());
        outState.putCharSequenceArray(STATE_KEY_LOCALE_ENTRY_VALUES,
                mLocalePreference.getEntryValues());
        outState.putCharSequence(STATE_KEY_LOCALE_VALUE,
                mLocalePreference.getValue());
    }

    private void updateVoicesAndLanguagePicker() {
        final Context context = getContext();
        if (context == null) return;

        final Context appContext = context.getApplicationContext();

        new KtAsyncTask<VoicesLoadResult>(this) {
            @Override
            public VoicesLoadResult doInBackground() {
                java.util.Set<Voice> voices = null;
                if (mTts != null) {
                    try {
                        voices = mTts.getVoices();
                    } catch (Exception e) {
                        Log.e(TAG, "Error getting voices", e);
                    }
                }

                final List<Pair<String, Locale>> entryPairs =
                        voices == null ? Collections.emptyList()
                        : voices.stream()
                                .map(Voice::getLocale)
                                .filter(Objects::nonNull)
                                .map(locale -> mEnginesHelper.parseLocaleString(locale.toString()))
                                .filter(Objects::nonNull)
                                .map(locale -> new Pair<>(locale.getDisplayName(), locale))
                                .sorted((lhs, rhs) -> lhs.first.compareToIgnoreCase(rhs.first))
                                .collect(Collectors.toList());

                final Locale currentLocale =
                        mEnginesHelper.isLocaleSetToDefaultForEngine(getEngineName())
                        ? null
                        : mEnginesHelper.getLocalePrefForEngine(getEngineName());

                final int totalCount = entryPairs.size() + 1;
                final CharSequence[] entries = new CharSequence[totalCount];
                final CharSequence[] entryValues = new CharSequence[totalCount];

                entries[0] = appContext.getString(R.string.tts_lang_use_system);
                entryValues[0] = "";

                int selectedLocaleIndex = 0;
                int idx = 1;
                for (Pair<String, Locale> entry : entryPairs) {
                    if (entry.second.equals(currentLocale)) {
                        selectedLocaleIndex = idx;
                    }
                    entries[idx] = entry.first;
                    entryValues[idx++] = entry.second.toString();
                }

                return new VoicesLoadResult(entries, entryValues, selectedLocaleIndex);
            }

            @Override
            public void onPostExecute(VoicesLoadResult result) {
                if (result != null && isAdded() && mLocalePreference != null) {
                    mLocalePreference.setEntries(result.entries);
                    mLocalePreference.setEntryValues(result.entryValues);
                    mLocalePreference.setEnabled(true);
                    setLocalePreference(result.selectedLocaleIndex);
                }
            }
        }.execute();
    }

    private void updateDefaultLocalePref(ArrayList<String> availableLangs) {
        if (availableLangs == null || availableLangs.size() == 0) {
            mLocalePreference.setEnabled(false);
            return;
        }
        Locale currentLocale = null;
        if (!mEnginesHelper.isLocaleSetToDefaultForEngine(getEngineName())) {
            currentLocale = mEnginesHelper.getLocalePrefForEngine(getEngineName());
        }

        ArrayList<Pair<String, Locale>> entryPairs =
                new ArrayList<>(availableLangs.size());
        for (int i = 0; i < availableLangs.size(); i++) {
            Locale locale = mEnginesHelper.parseLocaleString(availableLangs.get(i));
            if (locale != null){
                entryPairs.add(new Pair<>(locale.getDisplayName(), locale));
            }
        }

        // Sort it
        entryPairs.sort((lhs, rhs) -> lhs.first.compareToIgnoreCase(rhs.first));

        // Get two arrays out of one of pairs
        mSelectedLocaleIndex = 0; // Will point to the R.string.tts_lang_use_system value
        CharSequence[] entries = new CharSequence[availableLangs.size()+1];
        CharSequence[] entryValues = new CharSequence[availableLangs.size()+1];

        entries[0] = getString(R.string.tts_lang_use_system);
        entryValues[0] = "";

        int i = 1;
        for (Pair<String, Locale> entry : entryPairs) {
            if (entry.second.equals(currentLocale)) {
                mSelectedLocaleIndex = i;
            }
            entries[i] = entry.first;
            entryValues[i++] = entry.second.toString();
        }

        mLocalePreference.setEntries(entries);
        mLocalePreference.setEntryValues(entryValues);
        mLocalePreference.setEnabled(true);
        setLocalePreference(mSelectedLocaleIndex);
    }

    /** Set entry from entry table in mLocalePreference */
    private void setLocalePreference(int index) {
        if (index < 0) {
            mLocalePreference.setValue("");
            mLocalePreference.setSummary(R.string.tts_lang_not_selected);
        } else {
            mLocalePreference.setValueIndex(index);
            mLocalePreference.setSummary(mLocalePreference.getEntries()[index]);
        }
    }

    /**
     * Ask the current default engine to launch the matching INSTALL_TTS_DATA activity
     * so the required TTS files are properly installed.
     */
    private void installVoiceData() {
        if (TextUtils.isEmpty(getEngineName())) return;
        Intent intent = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
        intent.setPackage(getEngineName());
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ex) {
            Log.e(TAG, "Failed to install TTS data, no activity found for " + intent + ")");
        }
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        if (preference == mInstallVoicesPreference) {
            logEntrySelected(TvSettingsEnums.SYSTEM_A11Y_TTS_ENGINE_CONFIG_INSTALL_VOICE_DATA);
            installVoiceData();
            return true;
        } else if (preference == mEngineSettingsPreference) {
            logEntrySelected(TvSettingsEnums.SYSTEM_A11Y_TTS_ENGINE_CONFIG_SETTINGS_GTTS_ENGINE);
            return false;
        }

        return false;
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mLocalePreference) {
            logEntrySelected(
                    TvSettingsEnums.SYSTEM_A11Y_TTS_ENGINE_CONFIG_LANGUAGE_CHOOSE_LANGUAGE);
            String localeString = (String) newValue;
            updateLanguageTo((!TextUtils.isEmpty(localeString) ?
                    mEnginesHelper.parseLocaleString(localeString) : null));
            return true;
        }
        return false;
    }

    private void updateLanguageTo(Locale locale) {
        int selectedLocaleIndex = -1;
        String localeString = (locale != null) ? locale.toString() : "";
        for (int i=0; i < mLocalePreference.getEntryValues().length; i++) {
            if (localeString.equalsIgnoreCase(mLocalePreference.getEntryValues()[i].toString())) {
                selectedLocaleIndex = i;
                break;
            }
        }

        if (selectedLocaleIndex == -1) {
            Log.w(TAG, "updateLanguageTo called with unknown locale argument");
            return;
        }
        mLocalePreference.setSummary(mLocalePreference.getEntries()[selectedLocaleIndex]);
        mSelectedLocaleIndex = selectedLocaleIndex;

        mEnginesHelper.updateLocalePrefForEngine(getEngineName(), locale);

        if (getEngineName().equals(mTts.getCurrentEngine())) {
            // Null locale means "use system default"
            mTts.setLanguage((locale != null) ? locale : Locale.getDefault());
        }
    }

    private String getEngineName() {
        return getArguments().getString(ARG_ENGINE_NAME, "");
    }

    private String getEngineLabel() {
        return getArguments().getString(ARG_ENGINE_LABEL, "");
    }

    @Override
    protected int getPageId() {
        return TvSettingsEnums.SYSTEM_A11Y_TTS_ENGINE_CONFIG;
    }

    private static class VoicesLoadResult {
        final CharSequence[] entries;
        final CharSequence[] entryValues;
        final int selectedLocaleIndex;

        VoicesLoadResult(CharSequence[] entries, CharSequence[] entryValues,
                int selectedLocaleIndex) {
            this.entries = entries;
            this.entryValues = entryValues;
            this.selectedLocaleIndex = selectedLocaleIndex;
        }
    }
}

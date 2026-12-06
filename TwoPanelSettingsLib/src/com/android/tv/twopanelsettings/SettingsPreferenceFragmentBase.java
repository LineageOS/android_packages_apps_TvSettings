/*
 * Copyright (C) 2019 The Android Open Source Project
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

package com.android.tv.twopanelsettings;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.android.tv.settings.library.instrumentation.InstrumentedPreferenceFragment;
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat;

/**
 * Child preference fragment should extend this class to make two panel settings functionality work,
 * otherwise preview panel would not show up.
 */
public abstract class SettingsPreferenceFragmentBase extends InstrumentedPreferenceFragment {
    private final KeyboardShortcutManager mKeyboardShortcutManager = new KeyboardShortcutManager();

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);
        if (view != null) {
            KeyInterceptFrameLayout interceptLayout =
                    new KeyInterceptFrameLayout(view.getContext());
            interceptLayout.addView(view);
            interceptLayout.setOnKeyListener((v, keyCode, event) -> {
                return mKeyboardShortcutManager.handleKeyEvent(getPreferenceScreen(), event);
            });
            return interceptLayout;
        }
        return null;
    }

    @Override
    public void onResume() {
        super.onResume();
        mKeyboardShortcutManager.reset();
        if (getCallbackFragment() instanceof TwoPanelSettingsFragment) {
            TwoPanelSettingsFragment parentFragment =
                    (TwoPanelSettingsFragment) getCallbackFragment();
            parentFragment.addListenerForFragment(this);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getCallbackFragment() instanceof TwoPanelSettingsFragment) {
            TwoPanelSettingsFragment parentFragment =
                    (TwoPanelSettingsFragment) getCallbackFragment();
            parentFragment.removeListenerForFragment(this);
        }
    }
}

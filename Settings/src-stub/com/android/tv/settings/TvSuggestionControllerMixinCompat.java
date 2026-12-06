/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.tv.settings;

import android.content.ComponentName;
import android.content.Context;
import android.service.settings.suggestions.Suggestion;

import androidx.annotation.Nullable;
import androidx.loader.app.LoaderManager;

import com.android.settingslib.core.lifecycle.Lifecycle;

import java.util.List;

/**
 * Stub version of TvSuggestionControllerMixinCompat for targets (like GTV Two Panel)
 * that do not support SettingsIntelligence suggestions. This avoids building and linking
 * the suggestion-related libraries and dependencies into the target APK.
 */
public class TvSuggestionControllerMixinCompat {

    /**
     * Host interface for the suggestion controller.
     */
    public interface SuggestionControllerHost {
        /**
         * Called when suggestions are ready.
         */
        void onSuggestionReady(List<Suggestion> data);

        /**
         * Returns the loader manager associated with the host.
         */
        @Nullable
        LoaderManager getLoaderManager();
    }

    public TvSuggestionControllerMixinCompat(Context context, SuggestionControllerHost host,
            Lifecycle lifecycle, ComponentName componentName) {
    }

    /**
     * Returns whether suggestions have been loaded.
     */
    public boolean isSuggestionLoaded() {
        return false;
    }

    /**
     * Dismisses a suggestion.
     */
    public void dismissSuggestion(Suggestion suggestion) {
    }

    /**
     * Launches a suggestion.
     */
    public void launchSuggestion(Suggestion suggestion) {
    }
}

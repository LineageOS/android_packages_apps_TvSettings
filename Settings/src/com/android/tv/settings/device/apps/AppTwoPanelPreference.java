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

package com.android.tv.settings.device.apps;

import android.content.Context;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;

import androidx.annotation.Keep;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.tv.settings.overlay.FlavorUtils;

/**
 * Custom preference for app entries in the All Apps page that applies hardware GPU
 * circular outline clipping to the preference icon.
 */
@Keep
public class AppTwoPanelPreference extends Preference {

    private static final ViewOutlineProvider CIRCULAR_OUTLINE_PROVIDER =
            new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            };

    public AppTwoPanelPreference(Context context) {
        super(context);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        if (!FlavorUtils.isTwoPanel(getContext())) {
            return;
        }
        View iconView = holder.findViewById(android.R.id.icon);
        if (iconView instanceof ImageView) {
            iconView.setOutlineProvider(CIRCULAR_OUTLINE_PROVIDER);
            iconView.setClipToOutline(true);
        }
    }
}

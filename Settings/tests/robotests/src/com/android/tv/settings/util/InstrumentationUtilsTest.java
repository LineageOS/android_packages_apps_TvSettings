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

package com.android.tv.settings.util;

import static com.google.common.truth.Truth.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.tvsettings.TvSettingsEnums;
import android.content.Context;
import android.content.Intent;

import com.android.tv.settings.R;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class InstrumentationUtilsTest {

    private Context mMockContext;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mMockContext = mock(Context.class);
        when(mMockContext.getApplicationContext()).thenReturn(mMockContext);
    }

    @Test
    public void logEntrySelected_broadcastConfigured_sendsBroadcast() {
        when(mMockContext.getString(R.string.config_loggingBroadcastPackage))
                .thenReturn("com.test.pkg");
        when(mMockContext.getString(R.string.config_loggingBroadcastAction))
                .thenReturn("com.test.action");
        InstrumentationUtils.initialize(mMockContext);

        InstrumentationUtils.logEntrySelected(TvSettingsEnums.SYSTEM_ABOUT_BUILD);

        ArgumentCaptor<Intent> intentCaptor = ArgumentCaptor.forClass(Intent.class);
        verify(mMockContext).sendBroadcast(intentCaptor.capture());

        Intent intent = intentCaptor.getValue();
        assertThat(intent.getPackage()).isEqualTo("com.test.pkg");
        assertThat(intent.getAction()).isEqualTo("com.test.action");
        assertThat(intent.getStringExtra("action_type")).isEqualTo("ENTRY_SELECTED");
        assertThat(intent.getIntExtra("setting_id", -1))
                .isEqualTo(TvSettingsEnums.SYSTEM_ABOUT_BUILD);
        assertThat(intent.getStringExtra("setting_name")).isEqualTo("SYSTEM_ABOUT_BUILD");
        assertThat(intent.hasExtra("new_value")).isFalse();
    }

    @Test
    public void logToggleInteracted_broadcastConfigured_sendsBroadcastWithNewValue() {
        when(mMockContext.getString(R.string.config_loggingBroadcastPackage))
                .thenReturn("com.test.pkg");
        when(mMockContext.getString(R.string.config_loggingBroadcastAction))
                .thenReturn("com.test.action");
        InstrumentationUtils.initialize(mMockContext);

        InstrumentationUtils.logToggleInteracted(
                TvSettingsEnums.SYSTEM_DATE_TIME_USE_24_HOUR_FORMAT, true);

        ArgumentCaptor<Intent> intentCaptor = ArgumentCaptor.forClass(Intent.class);
        verify(mMockContext).sendBroadcast(intentCaptor.capture());

        Intent intent = intentCaptor.getValue();
        assertThat(intent.getPackage()).isEqualTo("com.test.pkg");
        assertThat(intent.getAction()).isEqualTo("com.test.action");
        assertThat(intent.getStringExtra("action_type")).isEqualTo("TOGGLE_INTERACTED");
        assertThat(intent.getIntExtra("setting_id", -1))
                .isEqualTo(TvSettingsEnums.SYSTEM_DATE_TIME_USE_24_HOUR_FORMAT);
        assertThat(intent.getStringExtra("setting_name"))
                .isEqualTo("SYSTEM_DATE_TIME_USE_24_HOUR_FORMAT");
        assertThat(intent.getBooleanExtra("new_value", false)).isTrue();
    }

    @Test
    public void logPageFocused_broadcastConfigured_sendsBroadcastWithNewValue() {
        when(mMockContext.getString(R.string.config_loggingBroadcastPackage))
                .thenReturn("com.test.pkg");
        when(mMockContext.getString(R.string.config_loggingBroadcastAction))
                .thenReturn("com.test.action");
        InstrumentationUtils.initialize(mMockContext);

        InstrumentationUtils.logPageFocused(TvSettingsEnums.SYSTEM_ABOUT, true);

        ArgumentCaptor<Intent> intentCaptor = ArgumentCaptor.forClass(Intent.class);
        verify(mMockContext).sendBroadcast(intentCaptor.capture());

        Intent intent = intentCaptor.getValue();
        assertThat(intent.getPackage()).isEqualTo("com.test.pkg");
        assertThat(intent.getAction()).isEqualTo("com.test.action");
        assertThat(intent.getStringExtra("action_type")).isEqualTo("PAGE_FOCUSED");
        assertThat(intent.getIntExtra("setting_id", -1)).isEqualTo(TvSettingsEnums.SYSTEM_ABOUT);
        assertThat(intent.getStringExtra("setting_name")).isEqualTo("SYSTEM_ABOUT");
        assertThat(intent.getBooleanExtra("new_value", false)).isTrue();
    }

    @Test
    public void logEntrySelected_broadcastPackageEmpty_noBroadcast() {
        when(mMockContext.getString(R.string.config_loggingBroadcastPackage))
                .thenReturn("");
        when(mMockContext.getString(R.string.config_loggingBroadcastAction))
                .thenReturn("com.test.action");
        InstrumentationUtils.initialize(mMockContext);

        InstrumentationUtils.logEntrySelected(TvSettingsEnums.SYSTEM_ABOUT_BUILD);

        verify(mMockContext, never()).sendBroadcast(any(Intent.class));
    }

    @Test
    public void logEntrySelected_broadcastActionEmpty_noBroadcast() {
        when(mMockContext.getString(R.string.config_loggingBroadcastPackage))
                .thenReturn("com.test.pkg");
        when(mMockContext.getString(R.string.config_loggingBroadcastAction))
                .thenReturn("");
        InstrumentationUtils.initialize(mMockContext);

        InstrumentationUtils.logEntrySelected(TvSettingsEnums.SYSTEM_ABOUT_BUILD);

        verify(mMockContext, never()).sendBroadcast(any(Intent.class));
    }

    @Test
    public void logEntrySelected_notInitialized_noBroadcast() {
        // Reset sContext by passing null
        InstrumentationUtils.initialize(null);

        InstrumentationUtils.logEntrySelected(TvSettingsEnums.SYSTEM_ABOUT_BUILD);

        verify(mMockContext, never()).sendBroadcast(any(Intent.class));
    }
}

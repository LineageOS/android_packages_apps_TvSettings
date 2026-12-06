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

package com.android.tv.settings.system;

import static com.google.common.truth.Truth.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;

import androidx.preference.Preference;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.androidx.fragment.FragmentController;

@RunWith(RobolectricTestRunner.class)
public class CaptionFragmentTest {

    private Context mContext;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = RuntimeEnvironment.application;
    }

    @Test
    public void testCreatePreferences_sliceInvalid_loadsCaptionXml() {
        CaptionFragment fragment = spy(new CaptionFragment());
        doReturn(mContext).when(fragment).getContext();
        doReturn(mContext.getResources()).when(fragment).getResources();

        PackageManager mockPackageManager = mock(PackageManager.class);
        Context spyContext = spy(mContext);
        doReturn(mockPackageManager).when(spyContext).getPackageManager();
        doReturn(null).when(mockPackageManager)
                .resolveContentProvider(anyString(), anyInt());
        doReturn(spyContext).when(fragment).getContext();

        FragmentController.of(fragment)
                .create()
                .start();

        // Fallback captions_display preference should be present
        Preference captionsDisplayPref = fragment.findPreference("captions_display");
        assertThat(captionsDisplayPref).isNotNull();
    }
}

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

import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;

import android.content.ComponentName;
import android.content.Context;

import com.android.settingslib.core.lifecycle.Lifecycle;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@RunWith(RobolectricTestRunner.class)
public class TvSuggestionControllerMixinCompatTest {

    private Context mContext;
    private TvSuggestionControllerMixinCompat.SuggestionControllerHost mMockHost;
    private Lifecycle mLifecycle;
    private ComponentName mComponentName;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = RuntimeEnvironment.application;
        mMockHost = mock(TvSuggestionControllerMixinCompat.SuggestionControllerHost.class);
        mLifecycle = mock(Lifecycle.class);
        mComponentName = new ComponentName("com.android.settings.intelligence",
                "com.android.settings.intelligence.suggestions.SuggestionService");
    }

    @Test
    public void testControllerInstantiationAndDefaultState() {
        TvSuggestionControllerMixinCompat controller = new TvSuggestionControllerMixinCompat(
                mContext, mMockHost, mLifecycle, mComponentName);

        // Suggestion loaded state should initially be false
        assertFalse(controller.isSuggestionLoaded());
    }
}

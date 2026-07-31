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

import static com.google.common.truth.Truth.assertThat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.EnforcingAdmin;

import com.android.settingslib.RestrictedLockUtils.EnforcedAdmin;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

/**
 * Unit tests for {@link ActionDisabledByAdminDialogHelper}.
 */
@RunWith(RobolectricTestRunner.class)
public class ActionDisabledByAdminDialogHelperTest {

    private Activity mActivity;
    private ActionDisabledByAdminDialogHelper mHelper;

    @Before
    public void setUp() {
        mActivity = Robolectric.buildActivity(Activity.class).setup().get();
        mHelper = new ActionDisabledByAdminDialogHelper(mActivity);
    }

    @Test
    public void prepareDialogBuilder_withEnforcingAdmin_doesNotThrowNpe() {
        EnforcingAdmin admin = null;
        AlertDialog.Builder builder = mHelper.prepareDialogBuilder("restriction", admin);
        assertThat(builder).isNotNull();
    }

    @Test
    public void prepareDialogBuilder_withEnforcedAdmin_doesNotThrowNpe() {
        EnforcedAdmin admin = new EnforcedAdmin();
        AlertDialog.Builder builder = mHelper.prepareDialogBuilder("restriction", admin);
        assertThat(builder).isNotNull();
    }
}

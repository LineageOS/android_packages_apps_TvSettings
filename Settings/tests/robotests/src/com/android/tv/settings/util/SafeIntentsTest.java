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

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowPackageManager;

@RunWith(RobolectricTestRunner.class)
public class SafeIntentsTest {

    private Context context;
    private ShadowPackageManager shadowPackageManager;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        shadowPackageManager = Shadows.shadowOf(context.getPackageManager());
    }

    @Test
    public void testLaunchIfSystemApp_systemAppFound_returnsTrue() {
        Intent intent = new Intent("com.google.android.gms.settings.ADS_PRIVACY");

        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.packageName = "com.google.android.gms";
        resolveInfo.activityInfo.name =
                "com.google.android.gms.adsidentity.settings.AdsIdentitySettingsChimeraActivity";
        resolveInfo.activityInfo.applicationInfo = new ApplicationInfo();
        resolveInfo.activityInfo.applicationInfo.flags = ApplicationInfo.FLAG_SYSTEM;

        shadowPackageManager.addResolveInfoForIntent(intent, resolveInfo);

        boolean result = SafeIntents.launchIfSystemApp(context, intent);

        assertThat(result).isTrue();

        // Verify that an explicit intent was launched
        Intent launchedIntent = Shadows.shadowOf((Application) context).getNextStartedActivity();
        assertThat(launchedIntent).isNotNull();
        assertThat(launchedIntent.getComponent().getPackageName())
                .isEqualTo("com.google.android.gms");
        assertThat(launchedIntent.getComponent().getClassName())
                .isEqualTo(
                        "com.google.android.gms.adsidentity.settings"
                                + ".AdsIdentitySettingsChimeraActivity");
    }

    @Test
    public void testLaunchIfSystemApp_nonSystemAppOnly_returnsFalse() {
        Intent intent = new Intent("com.google.android.gms.settings.ADS_PRIVACY");

        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.packageName = "com.evil.app";
        resolveInfo.activityInfo.name = "EvilActivity";
        resolveInfo.activityInfo.applicationInfo = new ApplicationInfo();
        resolveInfo.activityInfo.applicationInfo.flags = 0; // Not system

        shadowPackageManager.addResolveInfoForIntent(intent, resolveInfo);

        boolean result = SafeIntents.launchIfSystemApp(context, intent);

        assertThat(result).isFalse();

        // Verify that no activity was launched
        Intent launchedIntent = Shadows.shadowOf((Application) context).getNextStartedActivity();
        assertThat(launchedIntent).isNull();
    }

    @Test
    public void testLaunchIfSystemApp_noAppFound_returnsFalse() {
        Intent intent = new Intent("com.google.android.gms.settings.ADS_PRIVACY");

        boolean result = SafeIntents.launchIfSystemApp(context, intent);

        assertThat(result).isFalse();

        // Verify that no activity was launched
        Intent launchedIntent = Shadows.shadowOf((Application) context).getNextStartedActivity();
        assertThat(launchedIntent).isNull();
    }

    @Test
    public void testLaunchIfSystemApp_updatedSystemAppFound_returnsTrue() {
        Intent intent = new Intent("com.google.android.gms.settings.ADS_PRIVACY");

        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.packageName = "com.google.android.gms";
        resolveInfo.activityInfo.name =
                "com.google.android.gms.adsidentity.settings.AdsIdentitySettingsChimeraActivity";
        resolveInfo.activityInfo.applicationInfo = new ApplicationInfo();
        resolveInfo.activityInfo.applicationInfo.flags = ApplicationInfo.FLAG_UPDATED_SYSTEM_APP;

        shadowPackageManager.addResolveInfoForIntent(intent, resolveInfo);

        boolean result = SafeIntents.launchIfSystemApp(context, intent);

        assertThat(result).isTrue();

        // Verify that an explicit intent was launched
        Intent launchedIntent = Shadows.shadowOf((Application) context).getNextStartedActivity();
        assertThat(launchedIntent).isNotNull();
        assertThat(launchedIntent.getComponent().getPackageName())
                .isEqualTo("com.google.android.gms");
    }
}

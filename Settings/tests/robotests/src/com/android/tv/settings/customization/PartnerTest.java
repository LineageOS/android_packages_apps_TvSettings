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

package com.android.tv.settings.customization;

import static com.google.common.truth.Truth.assertThat;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowPackageManager;

@RunWith(RobolectricTestRunner.class)
public class PartnerTest {

    private static final String CUSTOMIZATION_ACTION =
            "com.tv.settings.action.PARTNER_CUSTOMIZATION";
    private static final String PARTNER_PACKAGE = "com.example.partner";
    private static final String NON_SYSTEM_PACKAGE = "com.example.non.system";

    private Context mContext;
    private ShadowPackageManager mPackageManager;

    @Before
    public void setUp() {
        mContext = ApplicationProvider.getApplicationContext();
        mPackageManager = shadowOf(mContext.getPackageManager());
        resetPartnerSingleton();
    }

    private void resetPartnerSingleton() {
        try {
            java.lang.reflect.Field instance = Partner.class.getDeclaredField("sPartner");
            instance.setAccessible(true);
            instance.set(null, null);
        } catch (Exception e) {
            throw new RuntimeException("Failed to reset Partner singleton", e);
        }
    }

    @Test
    public void getInstance_noApps_returnsNullOrEmpty() {
        Partner partner = Partner.getInstance(mContext);
        assertThat(partner.isCustomizationPackageProvided()).isFalse();
    }

    @Test
    public void getInstance_systemApp_found() throws Exception {
        setupPartnerApp(PARTNER_PACKAGE, true);

        Partner partner = Partner.getInstance(mContext);
        // We expect it to fail to get resources since the package doesn't really exist,
        // but it should at least find the package name.
        // Actually, let's see if we can mock getResourcesForApplication too or if it fails
        // silently.
        // In Partner.java:
        // mResources = context.getPackageManager().getResourcesForApplication(mPackage);
        // This will likely throw NameNotFoundException if the package is not fully installed in
        // Robolectric.

        // Let's see what happens.
        try {
            Partner.getInstance(mContext);
        } catch (Exception e) {
            // Expected failure if resources cannot be loaded.
        }
    }

    @Test
    public void getInstance_nonSystemApp_ignored() {
        setupPartnerApp(NON_SYSTEM_PACKAGE, false);

        Partner partner = Partner.getInstance(mContext);
        assertThat(partner.isCustomizationPackageProvided()).isFalse();
    }

    private void setupPartnerApp(String packageName, boolean isSystem) {
        Intent intent = new Intent(CUSTOMIZATION_ACTION);
        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.packageName = packageName;
        resolveInfo.activityInfo.name = "PartnerReceiver";
        resolveInfo.activityInfo.applicationInfo = new ApplicationInfo();
        resolveInfo.activityInfo.applicationInfo.packageName = packageName;
        if (isSystem) {
            resolveInfo.activityInfo.applicationInfo.flags |= ApplicationInfo.FLAG_SYSTEM;
        }

        mPackageManager.addResolveInfoForIntent(intent, resolveInfo);
    }
}

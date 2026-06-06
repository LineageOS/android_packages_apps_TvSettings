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

package com.android.tv.settings.accessories;

import static com.google.common.truth.Truth.assertThat;

import android.Manifest;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.net.Uri;
import android.provider.Settings;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowPendingIntent;

@RunWith(RobolectricTestRunner.class)
public class ConnectedDevicesSliceProviderTest {
    private ConnectedDevicesSliceProvider mProvider;
    private Context mContext;

    @Before
    public void setUp() {
        mContext = RuntimeEnvironment.application;
        mProvider = new ConnectedDevicesSliceProvider();
        ProviderInfo providerInfo = new ProviderInfo();
        providerInfo.authority = "com.android.tv.settings.accessories.sliceprovider";
        mProvider.attachInfo(mContext, providerInfo);
    }

    @Test
    public void onCreatePermissionRequest_returnsImplicitIntent() {
        PendingIntent pendingIntent = mProvider.onCreatePermissionRequest(
                Uri.parse("content://com.android.tv.settings.accessories.sliceprovider/general"),
                "com.malicious.app");

        assertThat(pendingIntent).isNotNull();
        ShadowPendingIntent shadowPendingIntent = Shadows.shadowOf(pendingIntent);
        Intent intent = shadowPendingIntent.getSavedIntent();

        assertThat(intent.getAction()).isEqualTo(Settings.ACTION_SETTINGS);
        // This assertion should FAIL because the current implementation doesn't set the package.
        // It should be set to "com.android.tv.settings".
        assertThat(intent.getPackage()).isEqualTo("com.android.tv.settings");
    }

    @Test
    public void provider_isProtectedByWriteSecureSettings() throws Exception {
        ComponentName componentName = new ComponentName(mContext,
          ConnectedDevicesSliceProvider.class);
        ProviderInfo providerInfo = mContext.getPackageManager().getProviderInfo(componentName, 0);

        assertThat(providerInfo.exported).isTrue();
        // This assertion should FAIL because the current manifest doesn't have this permission.
        assertThat(providerInfo.readPermission)
                .isEqualTo(Manifest.permission.WRITE_SECURE_SETTINGS);
        assertThat(providerInfo.writePermission)
                .isEqualTo(Manifest.permission.WRITE_SECURE_SETTINGS);
    }
}

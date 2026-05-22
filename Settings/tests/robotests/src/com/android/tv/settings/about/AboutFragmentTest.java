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

package com.android.tv.settings.about;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.robolectric.shadow.api.Shadow.extract;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.os.UserManager;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import com.android.tv.twopanelsettings.slices.EmbeddedSlicePreference;
import com.android.tv.twopanelsettings.slices.SlicePreference;
import com.android.settings.testutils.shadow.ShadowUserManager;
import com.android.tv.settings.R;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {ShadowUserManager.class})
public class AboutFragmentTest {
    @Spy
    private AboutFragment mAboutFragment;

    private ShadowUserManager mUserManager;
    private Context mMockContext;
    private PackageManager mMockPackageManager;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mUserManager = extract(RuntimeEnvironment.application.getSystemService(UserManager.class));
        mUserManager.setIsAdminUser(true);

        mMockContext = mock(Context.class);
        mMockPackageManager = mock(PackageManager.class);
        doReturn(mMockPackageManager).when(mMockContext).getPackageManager();
        doReturn(mMockContext).when(mAboutFragment).getContext();
        doReturn(RuntimeEnvironment.application.getResources()).when(mAboutFragment).getResources();

        java.lang.reflect.Field umField = AboutFragment.class.getDeclaredField("mUm");
        umField.setAccessible(true);
        umField.set(mAboutFragment,
                RuntimeEnvironment.application.getSystemService(UserManager.class));
    }

    @Test
    public void testUpdateSystemUpdateSettings_sliceValid_adminUser_showsSliceHidesSystemUpdate() {
        final Preference updateSettingsPref = mock(Preference.class);
        final SlicePreference updateSettingsSlicePref = mock(SlicePreference.class);
        final PreferenceScreen mockPreferenceScreen = mock(PreferenceScreen.class);

        doReturn(updateSettingsPref).when(mAboutFragment)
                .findPreference("system_update_settings");
        doReturn(updateSettingsSlicePref).when(mAboutFragment)
                .findPreference("system_update_settings_slice");
        doReturn(mockPreferenceScreen).when(mAboutFragment).getPreferenceScreen();

        doReturn("content://my.slice.provider/system_update")
                .when(updateSettingsSlicePref).getUri();
        doReturn(new ProviderInfo()).when(mMockPackageManager)
                .resolveContentProvider(eq("my.slice.provider"), anyInt());

        mAboutFragment.updateSystemUpdateSettings();

        verify(updateSettingsSlicePref, atLeastOnce()).setVisible(true);
        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsPref);
    }

    @Test
    public void testUpdateSystemUpdateSettings_sliceInvalid_admin_handled_showsSystemUpdate() {
        final Preference updateSettingsPref = mock(Preference.class);
        final SlicePreference updateSettingsSlicePref = mock(SlicePreference.class);
        final PreferenceScreen mockPreferenceScreen = mock(PreferenceScreen.class);

        doReturn(updateSettingsPref).when(mAboutFragment)
                .findPreference("system_update_settings");
        doReturn(updateSettingsSlicePref).when(mAboutFragment)
                .findPreference("system_update_settings_slice");
        doReturn(mockPreferenceScreen).when(mAboutFragment).getPreferenceScreen();

        doReturn("content://my.slice.provider/system_update")
                .when(updateSettingsSlicePref).getUri();
        doReturn(null).when(mMockPackageManager)
                .resolveContentProvider(eq("my.slice.provider"), anyInt());

        // Mock PackageManager to handle the system update intent as a system app
        List<ResolveInfo> resolveInfos = new ArrayList<>();
        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.applicationInfo = new ApplicationInfo();
        resolveInfo.activityInfo.applicationInfo.flags |= ApplicationInfo.FLAG_SYSTEM;
        resolveInfos.add(resolveInfo);

        doReturn(resolveInfos).when(mMockPackageManager)
                .queryIntentActivities(any(Intent.class), eq(0));

        mAboutFragment.updateSystemUpdateSettings();

        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsSlicePref);
        verify(updateSettingsPref, atLeastOnce()).setVisible(true);
    }

    @Test
    public void testUpdateSystemUpdateSettings_sliceInvalid_admin_notHandled_removesBoth() {
        final Preference updateSettingsPref = mock(Preference.class);
        final SlicePreference updateSettingsSlicePref = mock(SlicePreference.class);
        final PreferenceScreen mockPreferenceScreen = mock(PreferenceScreen.class);

        doReturn(updateSettingsPref).when(mAboutFragment)
                .findPreference("system_update_settings");
        doReturn(updateSettingsSlicePref).when(mAboutFragment)
                .findPreference("system_update_settings_slice");
        doReturn(mockPreferenceScreen).when(mAboutFragment).getPreferenceScreen();

        doReturn("content://my.slice.provider/system_update")
                .when(updateSettingsSlicePref).getUri();
        doReturn(null).when(mMockPackageManager)
                .resolveContentProvider(eq("my.slice.provider"), anyInt());

        // Mock PackageManager to not handle the intent
        doReturn(new ArrayList<>()).when(mMockPackageManager)
                .queryIntentActivities(any(Intent.class), eq(0));

        mAboutFragment.updateSystemUpdateSettings();

        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsSlicePref);
        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsPref);
    }

    @Test
    public void testUpdateSystemUpdateSettings_notAdmin_removesBoth() {
        mUserManager.setIsAdminUser(false);

        final Preference updateSettingsPref = mock(Preference.class);
        final SlicePreference updateSettingsSlicePref = mock(SlicePreference.class);
        final PreferenceScreen mockPreferenceScreen = mock(PreferenceScreen.class);

        doReturn(updateSettingsPref).when(mAboutFragment)
                .findPreference("system_update_settings");
        doReturn(updateSettingsSlicePref).when(mAboutFragment)
                .findPreference("system_update_settings_slice");
        doReturn(mockPreferenceScreen).when(mAboutFragment).getPreferenceScreen();

        mAboutFragment.updateSystemUpdateSettings();

        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsPref);
        verify(mockPreferenceScreen, atLeastOnce()).removePreference(updateSettingsSlicePref);
    }

    @Test
    public void testUpdateResetSettings_sliceValid_showsSliceHidesStandard() {
        final Preference resetPref = mock(Preference.class);
        final Preference resetOptionsPref = mock(Preference.class);
        final EmbeddedSlicePreference resetSlicePref = mock(EmbeddedSlicePreference.class);

        doReturn(resetPref).when(mAboutFragment).findPreference("reset");
        doReturn(resetOptionsPref).when(mAboutFragment).findPreference("reset_options");
        doReturn(resetSlicePref).when(mAboutFragment).findPreference("reset_slice");
        doReturn("content://my.slice.provider/reset").when(resetSlicePref).getUri();

        doReturn(new ProviderInfo()).when(mMockPackageManager)
                .resolveContentProvider(eq("my.slice.provider"), anyInt());

        mAboutFragment.updateResetSettings();

        verify(resetSlicePref, atLeastOnce()).setVisible(true);
        verify(resetPref, atLeastOnce()).setVisible(false);
        verify(resetOptionsPref, atLeastOnce()).setVisible(false);
    }

    @Test
    public void testUpdateResetSettings_sliceInvalid_hidesSliceShowsStandard() {
        final Preference resetPref = mock(Preference.class);
        final Preference resetOptionsPref = mock(Preference.class);
        final EmbeddedSlicePreference resetSlicePref = mock(EmbeddedSlicePreference.class);

        doReturn(resetPref).when(mAboutFragment).findPreference("reset");
        doReturn(resetOptionsPref).when(mAboutFragment).findPreference("reset_options");
        doReturn(resetSlicePref).when(mAboutFragment).findPreference("reset_slice");
        doReturn("content://my.slice.provider/reset").when(resetSlicePref).getUri();

        doReturn(null).when(mMockPackageManager)
                .resolveContentProvider(eq("my.slice.provider"), anyInt());

        mAboutFragment.updateResetSettings();

        verify(resetSlicePref, atLeastOnce()).setVisible(false);
        verify(resetPref, atLeastOnce()).setVisible(true);
        verify(resetOptionsPref, atLeastOnce()).setVisible(true);
    }
}

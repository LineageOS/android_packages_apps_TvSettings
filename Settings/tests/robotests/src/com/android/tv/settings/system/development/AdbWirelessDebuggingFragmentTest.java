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

package com.android.tv.settings.system.development;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.when;

import android.content.ContentResolver;
import android.content.Context;
import android.debug.FingerprintAndPairDevice;
import android.debug.IAdbManager;
import android.debug.PairDevice;
import android.icu.text.MessageFormat;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.os.RemoteException;
import android.provider.Settings;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowContextImpl;
import org.robolectric.shadows.ShadowServiceManager;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
public class AdbWirelessDebuggingFragmentTest {

    private static final String PREF_KEY_ADB_CODE_PAIRING = "adb_pair_method_code_pref";
    private static final String PREF_KEY_ADB_DEVICE_NAME = "adb_device_name_pref";
    private static final String PREF_KEY_ADB_ADDR = "adb_addr_pref";
    private static final String PREF_KEY_PAIRED_DEVICES_CATEGORY = "adb_paired_devices_category";

    @Spy
    private AdbWirelessDebuggingFragment mFragment;
    private Context mContext;
    private ContentResolver mContentResolver;
    private ActivityController<FragmentActivity> mActivityController;

    @Mock
    private IAdbManager mAdbManager;
    @Mock
    private ConnectivityManager mConnectivityManager;
    @Mock
    private Network mMockNetwork;
    @Mock
    private LinkProperties mMockLinkProperties;

    @Before
    public void setup() {
        MockitoAnnotations.initMocks(this);
        mContext = ApplicationProvider.getApplicationContext();
        mContentResolver = mContext.getContentResolver();

        ShadowServiceManager.addBinderService(Context.ADB_SERVICE, IAdbManager.class, mAdbManager);

        ShadowContextImpl shadowContext = Shadow.extract(((android.app.Application) mContext)
                .getBaseContext());
        shadowContext.setSystemService(Context.CONNECTIVITY_SERVICE, mConnectivityManager);

        when(mConnectivityManager.getActiveNetwork()).thenReturn(mMockNetwork);
        when(mConnectivityManager.getLinkProperties(mMockNetwork)).thenReturn(mMockLinkProperties);
        when(mMockLinkProperties.getAllLinkAddresses()).thenReturn(new ArrayList<>());

        mFragment = new AdbWirelessDebuggingFragment();

        mActivityController =
                Robolectric.buildActivity(FragmentActivity.class)
                        .create()
                        .start()
                        .resume()
                        .postCreate(null);
    }

    @Test
    public void adbWiFiDisabled_debuggingPreferencesShouldBeHidden() {
        Settings.Global.putInt(
                mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 0 /* setting disabled */);

        startFragment();

        Preference codePairingPref = mFragment.findPreference(PREF_KEY_ADB_CODE_PAIRING);
        Preference deviceNamePref = mFragment.findPreference(PREF_KEY_ADB_DEVICE_NAME);
        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);
        PreferenceCategory pairedDevicesCategory = mFragment.findPreference(
                PREF_KEY_PAIRED_DEVICES_CATEGORY);

        assertThat(codePairingPref.isVisible()).isFalse();
        assertThat(deviceNamePref.isVisible()).isFalse();
        assertThat(deviceAddrPref.isVisible()).isFalse();
        assertThat(pairedDevicesCategory.isVisible()).isFalse();
    }

    @Test
    public void adbWiFiEnabled_debuggingPreferencesShouldBeShown() throws RemoteException {
        Settings.Global.putInt(
                mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 1 /* setting enabled */);

        String guid = "test_guid";
        PairDevice pairDevice = new PairDevice();
        pairDevice.name = "test_device";
        pairDevice.guid = guid;
        pairDevice.connected = false;

        FingerprintAndPairDevice[] devicePreferences = new FingerprintAndPairDevice[1];
        devicePreferences[0] = new FingerprintAndPairDevice();
        devicePreferences[0].keyFingerprint = guid;
        devicePreferences[0].device = pairDevice;

        when(mAdbManager.getPairedDevices()).thenReturn(devicePreferences);

        startFragment();

        Preference codePairingPref = mFragment.findPreference(PREF_KEY_ADB_CODE_PAIRING);
        Preference deviceNamePref = mFragment.findPreference(PREF_KEY_ADB_DEVICE_NAME);
        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);
        PreferenceCategory pairedDevicesCategory = mFragment.findPreference(
                PREF_KEY_PAIRED_DEVICES_CATEGORY);

        assertThat(codePairingPref.isVisible()).isTrue();
        assertThat(deviceNamePref.isVisible()).isTrue();
        assertThat(deviceAddrPref.isVisible()).isTrue();
        assertThat(pairedDevicesCategory.isVisible()).isTrue();
        assertThat(pairedDevicesCategory.getPreferenceCount()).isEqualTo(1);
    }

    private void startFragment() {
        mActivityController
                .get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, mFragment)
                .commitNow();
    }

    @Test
    public void adbDeviceAddressListFragment_getGuidanceTitle_returnsCorrectTitle() {
        AdbWirelessDebuggingFragment.AdbDeviceAddressListFragment fragment =
                new AdbWirelessDebuggingFragment.AdbDeviceAddressListFragment();
        mActivityController
                .get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, fragment)
                .commitNow();

        assertThat(fragment.getGuidanceTitle()).isEqualTo(
                mContext.getString(
                        com.android.settingslib.R.string.adb_wireless_device_addresses_title));
    }

    @Test
    public void adbDeviceAddressListFragment_getPort_returnsAdbManagerPort()
            throws RemoteException {
        when(mAdbManager.getAdbWirelessPort()).thenReturn(5555);
        AdbWirelessDebuggingFragment.AdbDeviceAddressListFragment fragment =
                new AdbWirelessDebuggingFragment.AdbDeviceAddressListFragment();
        mActivityController
                .get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, fragment)
                .commitNow();

        assertThat(fragment.getPort()).isEqualTo(5555);
    }

    @Test
    public void pairingCodeFragment_getGuidanceTitle_returnsCorrectTitle() {
        AdbWirelessDebuggingFragment.PairingCodeFragment fragment =
                new AdbWirelessDebuggingFragment.PairingCodeFragment();
        mActivityController
                .get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, fragment)
                .commitNow();

        assertThat(fragment.getGuidanceTitle()).isEqualTo(
                mContext.getString(
                        com.android.tv.settings.R.string.adb_pairing_device_dialog_title));
    }

    @Test
    public void pairingCodeFragment_getPort_initiallyReturnsZero() {
        AdbWirelessDebuggingFragment.PairingCodeFragment fragment =
                new AdbWirelessDebuggingFragment.PairingCodeFragment();
        mActivityController
                .get()
                .getSupportFragmentManager()
                .beginTransaction()
                .replace(android.R.id.content, fragment)
                .commitNow();

        assertThat(fragment.getPort()).isEqualTo(0);
    }

    @Test
    public void updateAdbDeviceAddressPreference_emptyAddresses_showsDisconnected()
            throws RemoteException {
        Settings.Global.putInt(mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 1);
        when(mAdbManager.getPairedDevices()).thenReturn(new FingerprintAndPairDevice[0]);
        startFragment();

        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);

        assertThat(deviceAddrPref.isEnabled()).isFalse();
        assertThat(deviceAddrPref.getSummary()).isEqualTo(
                mContext.getString(
                        com.android.settingslib.R.string.adb_wireless_unavailable_disconnected));
    }

    @Test
    public void updateAdbDeviceAddressPreference_portZero_showsNotAllowed() throws Exception {
        Settings.Global.putInt(mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 1);
        when(mAdbManager.getPairedDevices()).thenReturn(new FingerprintAndPairDevice[0]);
        when(mAdbManager.getAdbWirelessHostName()).thenReturn("test-host-name");
        when(mAdbManager.getAdbWirelessPort()).thenReturn(0);

        startFragment();

        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);

        assertThat(deviceAddrPref.isEnabled()).isFalse();
        assertThat(deviceAddrPref.getSummary()).isEqualTo(
                mContext.getString(
                        com.android.settingslib.R.string.adb_wireless_unavailable_not_allowed));
    }

    @Test
    public void updateAdbDeviceAddressPreference_singleAddress_showsAddress() throws Exception {
        Settings.Global.putInt(mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 1);
        when(mAdbManager.getPairedDevices()).thenReturn(new FingerprintAndPairDevice[0]);
        when(mAdbManager.getAdbWirelessHostName()).thenReturn("test-host-name");
        when(mAdbManager.getAdbWirelessPort()).thenReturn(5555);

        startFragment();

        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);

        assertThat(deviceAddrPref.isEnabled()).isTrue();
        assertThat(deviceAddrPref.getSummary()).isEqualTo("test-host-name:5555");
    }

    @Test
    public void updateAdbDeviceAddressPreference_multipleAddresses_showsSummary() throws Exception {
        Settings.Global.putInt(mContentResolver, Settings.Global.ADB_WIFI_ENABLED, 1);
        when(mAdbManager.getPairedDevices()).thenReturn(new FingerprintAndPairDevice[0]);
        when(mAdbManager.getAdbWirelessHostName()).thenReturn("test-host-name");
        when(mAdbManager.getAdbWirelessPort()).thenReturn(5555);

        List<LinkAddress> linkAddresses = new ArrayList<>();
        LinkAddress mockLinkAddress = Mockito.mock(LinkAddress.class);
        when(mockLinkAddress.getAddress()).thenReturn(InetAddress.getByName("192.168.1.100"));
        linkAddresses.add(mockLinkAddress);
        when(mMockLinkProperties.getAllLinkAddresses()).thenReturn(linkAddresses);

        startFragment();

        Preference deviceAddrPref = mFragment.findPreference(PREF_KEY_ADB_ADDR);

        assertThat(deviceAddrPref.isEnabled()).isTrue();
        Map<String, Object> arguments = new HashMap<>();
        arguments.put("count", 1);
        arguments.put("first_address", "test-host-name:5555");
        String expectedSummary = MessageFormat.format(mContext.getString(
                com.android.settingslib.R.string.adb_wireless_device_addresses_summary_more),
                arguments);
        assertThat(deviceAddrPref.getSummary()).isEqualTo(expectedSummary);
    }
}

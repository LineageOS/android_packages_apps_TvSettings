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

package com.android.tv.settings.connectivity;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;

import androidx.preference.TwoStatePreference;

import com.android.tv.settings.R;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowContextImpl;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowPackageManager;
import org.robolectric.shadows.androidx.fragment.FragmentController;

import java.lang.reflect.Field;
import java.util.ArrayList;

@RunWith(RobolectricTestRunner.class)
public class NetworkFragmentTest {

    private Context mContext;
    private NetworkFragment mFragment;
    private FragmentController<NetworkFragment> mController;

    @Mock
    private ConnectivityListener mConnectivityListener;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = RuntimeEnvironment.application;

        ShadowPackageManager shadowPackageManager = shadowOf(mContext.getPackageManager());
        shadowPackageManager.setSystemFeature(PackageManager.FEATURE_WIFI, true);

        ShadowContextImpl shadowContext =
                Shadow.extract(((android.app.Application) mContext).getBaseContext());
        WifiManager realWifiManager = mContext.getSystemService(WifiManager.class);
        WifiManager spyWifiManager = spy(realWifiManager);
        doReturn(new ArrayList<>()).when(spyWifiManager).getPasspointConfigurations();
        doReturn(new ArrayList<>()).when(spyWifiManager).getScanResults();
        shadowContext.setSystemService(Context.WIFI_SERVICE, spyWifiManager);

        mFragment = new NetworkFragment();
        mController = FragmentController.of(mFragment);
        mController.create();
    }

    private void injectConnectivityListener() {
        try {
            Field listenerField = NetworkFragment.class.getDeclaredField("mConnectivityListener");
            listenerField.setAccessible(true);
            listenerField.set(mFragment, mConnectivityListener);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testWifiWarning_ethernetValidated_wifiEnabled_warningShown() {
        when(mConnectivityListener.isWifiEnabledOrEnabling()).thenReturn(true);
        when(mConnectivityListener.isEthernetConnected()).thenReturn(true);
        when(mConnectivityListener.isEthernetValidated()).thenReturn(true);

        mController.start();
        injectConnectivityListener();
        mController.resume();
        ShadowLooper.idleMainLooper();

        TwoStatePreference enableWifiPref = mFragment.findPreference("wifi_enable");
        assertThat(enableWifiPref).isNotNull();
        assertThat(enableWifiPref.getSummary())
                .isEqualTo(mContext.getString(R.string.wifi_warning_both_connected));
    }

    @Test
    public void testWifiWarning_ethernetNotValidated_noWarning() {
        when(mConnectivityListener.isWifiEnabledOrEnabling()).thenReturn(true);
        when(mConnectivityListener.isEthernetConnected()).thenReturn(true);
        when(mConnectivityListener.isEthernetValidated()).thenReturn(false);

        mController.start();
        injectConnectivityListener();
        mController.resume();
        ShadowLooper.idleMainLooper();

        TwoStatePreference enableWifiPref = mFragment.findPreference("wifi_enable");
        assertThat(enableWifiPref).isNotNull();
        assertThat(enableWifiPref.getSummary()).isNull();
    }

    @Test
    public void testWifiResults_hiddenWhenEthernetHasInternet() {
        when(mConnectivityListener.isWifiEnabledOrEnabling()).thenReturn(true);
        when(mConnectivityListener.isEthernetConnected()).thenReturn(true);
        when(mConnectivityListener.isEthernetValidated()).thenReturn(true);

        mController.start();
        injectConnectivityListener();
        mController.resume();
        ShadowLooper.idleMainLooper();

        assertThat(mFragment.findPreference("wifi_list").isVisible()).isFalse();
    }

    @Test
    public void testWifiResults_visibleWhenEthernetHasNoInternet() {
        when(mConnectivityListener.isWifiEnabledOrEnabling()).thenReturn(true);
        when(mConnectivityListener.isEthernetConnected()).thenReturn(true);
        when(mConnectivityListener.isEthernetValidated()).thenReturn(false);

        mController.start();
        injectConnectivityListener();
        mController.resume();
        ShadowLooper.idleMainLooper();

        assertThat(mFragment.findPreference("wifi_list").isVisible()).isTrue();
    }
}

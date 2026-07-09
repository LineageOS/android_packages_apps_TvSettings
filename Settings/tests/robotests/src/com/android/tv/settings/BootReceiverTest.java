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

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.EthernetManager;

import com.android.tv.settings.connectivity.NetworkFragment;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@RunWith(RobolectricTestRunner.class)
public class BootReceiverTest {

    private BootReceiver mBootReceiver;

    private Context mContext;
    @Mock
    private SharedPreferences mSharedPreferences;
    @Mock
    private ConnectivityManager mConnectivityManager;
    @Mock
    private EthernetManager mEthernetManager;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mBootReceiver = new BootReceiver();

        mContext = spy(RuntimeEnvironment.application);
        doReturn(mSharedPreferences).when(mContext)
                .getSharedPreferences(NetworkFragment.ETHERNET_SHARED_PREFS, Context.MODE_PRIVATE);
        doReturn(mConnectivityManager).when(mContext).getSystemService(ConnectivityManager.class);
        doReturn(mEthernetManager).when(mContext).getSystemService(EthernetManager.class);
    }

    @Test
    public void testBootReceiver_ethernetEnabledDefault() {
        when(mSharedPreferences.getBoolean(NetworkFragment.ETHERNET_ENABLED_KEY, true))
                .thenReturn(true);

        mBootReceiver.onReceive(mContext, new Intent(Intent.ACTION_BOOT_COMPLETED));

        verify(mEthernetManager).setEthernetEnabled(true);
    }

    @Test
    public void testBootReceiver_ethernetDisabled() {
        when(mSharedPreferences.getBoolean(NetworkFragment.ETHERNET_ENABLED_KEY, true))
                .thenReturn(false);

        mBootReceiver.onReceive(mContext, new Intent(Intent.ACTION_BOOT_COMPLETED));

        verify(mEthernetManager).setEthernetEnabled(false);
    }
}

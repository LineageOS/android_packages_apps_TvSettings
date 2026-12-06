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

package com.android.tv.settings.connectivity.setup;

import static android.net.wifi.WifiConfiguration.NetworkSelectionStatus.DISABLED_AUTHENTICATION_FAILURE;
import static android.net.wifi.WifiConfiguration.NetworkSelectionStatus.DISABLED_BY_WRONG_PASSWORD;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.robolectric.shadow.api.Shadow.extract;

import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiConfiguration.NetworkSelectionStatus;
import android.net.wifi.WifiManager;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProviders;

import com.android.tv.settings.connectivity.util.State;
import com.android.tv.settings.connectivity.util.StateMachine;
import com.android.tv.settings.library.util.ThreadUtils;
import com.android.tv.settings.testutils.ShadowStateMachine;
import com.android.wifitrackerlib.WifiEntry;
import com.android.wifitrackerlib.WifiTrackerInjector;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = ShadowStateMachine.class)
public class ConnectStateTest {
    private FragmentActivity mActivity;
    private ConnectState.ConnectToWifiFragment mConnectToWifiFragment;
    private UserChoiceInfo mUserChoiceInfo;
    @Mock
    private State.StateCompleteListener mStateCompleteListener;
    @Mock
    private WifiManager mMockWifiManager;
    @Mock
    private WifiTrackerInjector mWifiTrackerInjector;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mActivity = Robolectric.buildActivity(FragmentActivity.class).get();
        StateMachine stateMachine = ViewModelProviders.of(mActivity).get(StateMachine.class);
        mUserChoiceInfo = ViewModelProviders.of(mActivity).get(UserChoiceInfo.class);
        mUserChoiceInfo.init();

        ShadowStateMachine shadowStateMachine = extract(stateMachine);
        shadowStateMachine.setListener(mStateCompleteListener);

        mConnectToWifiFragment = spy(ConnectState.ConnectToWifiFragment.newInstance("", false));
        mConnectToWifiFragment.mStateMachine = stateMachine;
        mConnectToWifiFragment.mUserChoiceInfo = mUserChoiceInfo;
        mConnectToWifiFragment.mWifiManager = mMockWifiManager;
        doReturn(mActivity).when(mConnectToWifiFragment).getActivity();
        doReturn(mActivity).when(mConnectToWifiFragment).getContext();
    }

    @Test
    public void testDiagnoseConnectionFailure_authFailure() {
        WifiConfiguration targetConfig = new WifiConfiguration();
        targetConfig.networkId = 10;
        NetworkSelectionStatus selectionStatus = mock(NetworkSelectionStatus.class);
        when(selectionStatus.getNetworkSelectionStatus())
                .thenReturn(NetworkSelectionStatus.NETWORK_SELECTION_TEMPORARY_DISABLED);
        when(selectionStatus.getDisableReasonCounter(DISABLED_AUTHENTICATION_FAILURE))
                .thenReturn(1);
        targetConfig.setNetworkSelectionStatus(selectionStatus);

        when(mMockWifiManager.getConfiguredNetworks())
                .thenReturn(Collections.singletonList(targetConfig));

        WifiEntry wifiEntry = makeWifiEntry(targetConfig);

        boolean result = mConnectToWifiFragment.diagnoseConnectionFailure(wifiEntry);

        assertTrue(result);
        assertEquals(UserChoiceInfo.ConnectionFailedStatus.AUTHENTICATION,
                mUserChoiceInfo.getConnectionFailedStatus());
    }

    @Test
    public void testDiagnoseConnectionFailure_wrongPassword() {
        WifiConfiguration targetConfig = new WifiConfiguration();
        targetConfig.networkId = 12;
        NetworkSelectionStatus selectionStatus = mock(NetworkSelectionStatus.class);
        when(selectionStatus.getNetworkSelectionStatus())
                .thenReturn(NetworkSelectionStatus.NETWORK_SELECTION_TEMPORARY_DISABLED);
        when(selectionStatus.getDisableReasonCounter(DISABLED_BY_WRONG_PASSWORD))
                .thenReturn(1);
        targetConfig.setNetworkSelectionStatus(selectionStatus);

        when(mMockWifiManager.getConfiguredNetworks())
                .thenReturn(Collections.singletonList(targetConfig));

        WifiEntry wifiEntry = makeWifiEntry(targetConfig);

        boolean result = mConnectToWifiFragment.diagnoseConnectionFailure(wifiEntry);

        assertTrue(result);
        assertEquals(UserChoiceInfo.ConnectionFailedStatus.AUTHENTICATION,
                mUserChoiceInfo.getConnectionFailedStatus());
    }

    @Test
    public void testDiagnoseConnectionFailure_rejected() {
        WifiConfiguration targetConfig = new WifiConfiguration();
        targetConfig.networkId = 15;
        NetworkSelectionStatus selectionStatus = mock(NetworkSelectionStatus.class);
        when(selectionStatus.getNetworkSelectionStatus())
                .thenReturn(NetworkSelectionStatus.NETWORK_SELECTION_TEMPORARY_DISABLED);
        when(selectionStatus.getNetworkSelectionDisableReason())
                .thenReturn(NetworkSelectionStatus.DISABLED_ASSOCIATION_REJECTION);
        targetConfig.setNetworkSelectionStatus(selectionStatus);

        when(mMockWifiManager.getConfiguredNetworks())
                .thenReturn(Collections.singletonList(targetConfig));

        WifiEntry wifiEntry = makeWifiEntry(targetConfig);

        boolean result = mConnectToWifiFragment.diagnoseConnectionFailure(wifiEntry);

        assertTrue(result);
        assertEquals(UserChoiceInfo.ConnectionFailedStatus.REJECTED,
                mUserChoiceInfo.getConnectionFailedStatus());
    }

    private WifiEntry makeWifiEntry(WifiConfiguration wifiConfig) {
        return new WifiEntry(mWifiTrackerInjector,
                ThreadUtils.getUiThreadHandler(), mMockWifiManager, false) {
            @Override
            public WifiConfiguration getWifiConfiguration() {
                return wifiConfig;
            }
        };
    }
}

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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiManager;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowLooper;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
public class ConnectivityListenerTest {

    private ConnectivityListener mConnectivityListener;
    private Context mContext;

    @Mock
    private ConnectivityListener.Listener mListener;
    @Mock
    private ConnectivityManager mConnectivityManager;
    @Mock
    private WifiManager mWifiManager;

    private LifecycleOwner mLifecycleOwner;
    private LifecycleRegistry mLifecycleRegistry;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = spy(RuntimeEnvironment.application);
        doReturn(mConnectivityManager).when(mContext)
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        doReturn(mWifiManager).when(mContext).getSystemService(WifiManager.class);

        mLifecycleOwner = mock(LifecycleOwner.class);
        mLifecycleRegistry = new LifecycleRegistry(mLifecycleOwner);
        when(mLifecycleOwner.getLifecycle()).thenReturn(mLifecycleRegistry);

        mConnectivityListener = new ConnectivityListener(mContext, mListener, mLifecycleRegistry);
    }

    @Test
    public void testCallbacksRegisteredOnStart() {
        ArgumentCaptor<NetworkRequest> requestCaptor =
                ArgumentCaptor.forClass(NetworkRequest.class);
        ArgumentCaptor<ConnectivityManager.NetworkCallback> callbackCaptor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        verify(mConnectivityManager, times(2)).registerNetworkCallback(
                requestCaptor.capture(),
                callbackCaptor.capture(),
                any()
        );

        List<NetworkRequest> requests = requestCaptor.getAllValues();
        assertTrue(requests.get(0).hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        assertTrue(requests.get(1).hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    @Test
    public void testEthernetValidationCallback() {
        ArgumentCaptor<NetworkRequest> requestCaptor =
                ArgumentCaptor.forClass(NetworkRequest.class);
        ArgumentCaptor<ConnectivityManager.NetworkCallback> callbackCaptor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        verify(mConnectivityManager, times(2)).registerNetworkCallback(
                requestCaptor.capture(),
                callbackCaptor.capture(),
                any()
        );

        List<ConnectivityManager.NetworkCallback> callbacks = callbackCaptor.getAllValues();
        ConnectivityManager.NetworkCallback ethernetCallback = callbacks.get(0);

        Network mockNetwork = mock(Network.class);
        NetworkCapabilities ncValidated = mock(NetworkCapabilities.class);
        when(ncValidated.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                .thenReturn(true);

        assertFalse(mConnectivityListener.isEthernetValidated());

        // Trigger validated
        ethernetCallback.onCapabilitiesChanged(mockNetwork, ncValidated);
        ShadowLooper.idleMainLooper();

        assertTrue(mConnectivityListener.isEthernetValidated());
        verify(mListener).onConnectivityChange();

        // Trigger lost
        ethernetCallback.onLost(mockNetwork);
        ShadowLooper.idleMainLooper();

        assertFalse(mConnectivityListener.isEthernetValidated());
        verify(mListener, times(2)).onConnectivityChange();
    }

    @Test
    public void testWifiValidationCallback() {
        ArgumentCaptor<NetworkRequest> requestCaptor =
                ArgumentCaptor.forClass(NetworkRequest.class);
        ArgumentCaptor<ConnectivityManager.NetworkCallback> callbackCaptor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        verify(mConnectivityManager, times(2)).registerNetworkCallback(
                requestCaptor.capture(),
                callbackCaptor.capture(),
                any()
        );

        List<ConnectivityManager.NetworkCallback> callbacks = callbackCaptor.getAllValues();
        ConnectivityManager.NetworkCallback wifiCallback = callbacks.get(1);

        Network mockNetwork = mock(Network.class);
        NetworkCapabilities ncValidated = mock(NetworkCapabilities.class);
        when(ncValidated.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                .thenReturn(true);

        assertFalse(mConnectivityListener.isWifiValidated());

        // Trigger validated
        wifiCallback.onCapabilitiesChanged(mockNetwork, ncValidated);
        ShadowLooper.idleMainLooper();

        assertTrue(mConnectivityListener.isWifiValidated());
        verify(mListener).onConnectivityChange();

        // Trigger lost
        wifiCallback.onLost(mockNetwork);
        ShadowLooper.idleMainLooper();

        assertFalse(mConnectivityListener.isWifiValidated());
        verify(mListener, times(2)).onConnectivityChange();
    }

    @Test
    public void testWifiRequestNetworkOnStartWhenWifiEnabled() {
        when(mWifiManager.getWifiState()).thenReturn(WifiManager.WIFI_STATE_ENABLED);

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        verify(mConnectivityManager).requestNetwork(
                any(NetworkRequest.class),
                any(ConnectivityManager.NetworkCallback.class)
        );
    }

    @Test
    public void testWifiRequestNetworkUnregisteredOnStop() {
        when(mWifiManager.getWifiState()).thenReturn(WifiManager.WIFI_STATE_ENABLED);
        ArgumentCaptor<ConnectivityManager.NetworkCallback> callbackCaptor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);
        verify(mConnectivityManager).requestNetwork(
                any(NetworkRequest.class),
                callbackCaptor.capture()
        );

        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP);
        verify(mConnectivityManager).unregisterNetworkCallback(callbackCaptor.getValue());
    }

    @Test
    public void testWifiRequestNetworkToggled() {
        when(mWifiManager.getWifiState()).thenReturn(WifiManager.WIFI_STATE_DISABLED);
        mLifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START);

        ArgumentCaptor<ConnectivityManager.NetworkCallback> callbackCaptor =
                ArgumentCaptor.forClass(ConnectivityManager.NetworkCallback.class);

        mConnectivityListener.setWifiEnabled(true);
        when(mWifiManager.getWifiState()).thenReturn(WifiManager.WIFI_STATE_ENABLED);
        mConnectivityListener.onWifiStateChanged(WifiManager.WIFI_STATE_ENABLED);

        verify(mConnectivityManager).requestNetwork(
                any(NetworkRequest.class),
                callbackCaptor.capture()
        );

        mConnectivityListener.setWifiEnabled(false);
        when(mWifiManager.getWifiState()).thenReturn(WifiManager.WIFI_STATE_DISABLED);
        mConnectivityListener.onWifiStateChanged(WifiManager.WIFI_STATE_DISABLED);

        verify(mConnectivityManager).unregisterNetworkCallback(callbackCaptor.getValue());
    }
}

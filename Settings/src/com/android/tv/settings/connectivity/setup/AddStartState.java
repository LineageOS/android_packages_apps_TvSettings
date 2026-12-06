/*
 * Copyright (C) 2017 The Android Open Source Project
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

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProviders;

import com.android.tv.settings.connectivity.security.WifiSecurityHelper;
import com.android.tv.settings.connectivity.util.State;
import com.android.tv.settings.connectivity.util.StateMachine;
import com.android.tv.settings.library.network.AccessPoint;
import com.android.tv.settings.connectivity.util.WifiSecurityUtil;
import android.util.Log;
import android.net.wifi.WifiConfiguration;
import android.text.TextUtils;

/**
 * State responsible for starting the network configuration.
 */
public class AddStartState implements State {
    private static String TAG = AddStartState.class.getSimpleName();
    private final FragmentActivity mActivity;
    private final StateMachine mStateMachine;
    private final UserChoiceInfo mUserChoiceInfo;
    private Fragment mFragment;

    public AddStartState(FragmentActivity activity) {
        mActivity = activity;
        mUserChoiceInfo = ViewModelProviders.of(mActivity).get(UserChoiceInfo.class);
        mStateMachine = ViewModelProviders.of(mActivity).get(StateMachine.class);
    }

    public void processForward() {
        mFragment = null;

        int wifiSecurity = mUserChoiceInfo.getWifiSecurity();
        Log.d(TAG, "wifiSecurity: " + wifiSecurity);
        Log.d(TAG, "needs Wifi Configuration: "
            + mUserChoiceInfo.getWifiEntry().needsWifiConfiguration());
        WifiConfiguration configuration = mUserChoiceInfo.getWifiConfiguration();

        if (mUserChoiceInfo.getWifiEntry().needsWifiConfiguration()
                && ((wifiSecurity == AccessPoint.SECURITY_WEP
                && TextUtils.isEmpty(configuration.wepKeys[0]))
                || (!WifiSecurityUtil.isOpen(wifiSecurity)
                && wifiSecurity != AccessPoint.SECURITY_WEP
                && TextUtils.isEmpty(configuration.preSharedKey)))) {
            Log.d(TAG, "processForward StateMachine.PASSWORD");
            if (AccessPoint.SECURITY_EAP == wifiSecurity) {
                if (TextUtils.isEmpty(configuration.enterpriseConfig.getPassword())) {
                    Log.d(TAG, "processForward enterpriseConfig");
                    mStateMachine.getListener().onComplete(this, StateMachine.IDENTITY);
                } else {
                    mStateMachine.getListener().onComplete(this, StateMachine.CONNECT);
                }
            } else {
                mStateMachine.getListener().onComplete(this, StateMachine.PASSWORD);
            }
        } else {
            // For saved EAP (enterprise) networks that need credential re-entry
            // (shouldEditBeforeConnect is true after connection failure), route to
            // IDENTITY first so the user can re-enter both identity and password.
            // For other cases, use the original logic (PASSWORD or CONNECT).
            if (AccessPoint.SECURITY_EAP == wifiSecurity
                    && mUserChoiceInfo.getWifiEntry().shouldEditBeforeConnect()) {
                Log.d(TAG, "processForward else branch, saved EAP needs edit, go to IDENTITY");
                mStateMachine.getListener().onComplete(this, StateMachine.IDENTITY);
            } else {
                mStateMachine.getListener().onComplete(
                        this, mUserChoiceInfo.getWifiEntry().shouldEditBeforeConnect()
                                || mUserChoiceInfo.getWifiEntry().needsWifiConfiguration()
                                ? StateMachine.PASSWORD : StateMachine.CONNECT);
            }
        }
    }

    @Override
    public void processBackward() {
        mStateMachine.back();
    }

    @Override
    public Fragment getFragment() {
        return mFragment;
    }
}

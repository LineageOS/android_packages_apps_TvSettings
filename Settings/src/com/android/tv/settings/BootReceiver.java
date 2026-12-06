/*
 * Copyright (C) 2020 The Android Open Source Project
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

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.EthernetManager;
import android.util.Log;

import com.android.tv.settings.connectivity.NetworkFragment;
import com.android.tv.settings.device.display.daydream.EnergySaverFragment;
import com.android.tv.settings.device.eco.EnergyModesHelper;

/** The {@BroadcastReceiver} for performing actions upon device boot. */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";
    private static final boolean DEBUG = false;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (DEBUG) {
            Log.i(TAG, "onReceive");
        }
        if (context == null) {
            return;
        }
        EthernetDetectionUtil.registerEthernetDetection(context);

        boolean ethernetEnabled = context.getSharedPreferences(
                NetworkFragment.ETHERNET_SHARED_PREFS, Context.MODE_PRIVATE)
                .getBoolean(NetworkFragment.ETHERNET_ENABLED_KEY, true);
        EthernetManager ethernetManager = context.getSystemService(EthernetManager.class);
        if (ethernetManager != null) {
            ethernetManager.setEthernetEnabled(ethernetEnabled);
        }

        EnergyModesHelper energyModesHelper = new EnergyModesHelper(context);
        energyModesHelper.updateEnergyMode();

        EnergySaverFragment.resetAttentiveTimeoutIfHidden(context);
    }
}
